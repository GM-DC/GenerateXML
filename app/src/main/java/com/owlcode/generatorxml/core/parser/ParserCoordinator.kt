package com.owlcode.generatorxml.core.parser

import com.owlcode.generatorxml.core.ai.AiEnhancer
import com.owlcode.generatorxml.core.ai.AiEnhancerResult
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

class ParserCoordinator @Inject constructor(
    private val aiEnhancer: AiEnhancer
) {
    fun mergeAst(base: Map<String, Any?>, ai: AiEnhancerResult): Map<String, Any?> {
        var ast = base.toMutableMap()
        val diagram = (ast["diagram"] as? MutableMap<String, Any?>) ?: mutableMapOf()
        if (ai.diagramType != null) {
            diagram["type"] = ai.diagramType
        }
        val layout = (diagram["layout"] as? MutableMap<String, Any?>) ?: mutableMapOf()
        ai.layoutParams?.forEach { (k, v) -> layout[k] = v }
        diagram["layout"] = layout
        if (ai.styles != null) ast["styles"] = ai.styles
        if (ai.canonicalAst != null) ast = ai.canonicalAst.toMutableMap()
        ast["diagram"] = diagram
        return ast
    }

    private fun hasCanonicalNodes(ast: Map<String, Any?>): Boolean {
        val nodes = ast["nodes"] as? List<*> ?: return false
        if (nodes.isEmpty()) return false
        val first = nodes.first() as? Map<*, *> ?: return false
        return first["id"] is String && first["label"] is String
    }

    private fun autoRepair(text: String): String {
        var repaired = text
        val openSquares = text.count { it == '[' }
        val closeSquares = text.count { it == ']' }
        val openBraces = text.count { it == '{' }
        val closeBraces = text.count { it == '}' }
        if (openSquares > closeSquares) repaired += "]".repeat(openSquares - closeSquares)
        if (openBraces > closeBraces) repaired += "}".repeat(openBraces - closeBraces)
        return repaired
    }

    private fun tryExtractCanonicalFromRaw(raw: String?): Map<String, Any?>? {
        if (raw.isNullOrBlank()) return null
        // Primero intenta parsear directo
        fun parseObj(txt: String): JSONObject? = try { JSONObject(txt) } catch (_: Exception) { null }
        val direct = parseObj(raw) ?: parseObj(autoRepair(raw)) ?: return null
        val canonical = direct.optJSONObject("canonicalAst") ?: return null
        // Convertir JSONObject a Map
        fun JSONObject.toMap(): Map<String, Any?> =
            keys().asSequence().associateWith { key ->
                when (val v = this.get(key)) {
                    is JSONObject -> v.toMap()
                    is org.json.JSONArray -> (0 until v.length()).map { idx -> v.get(idx) }
                    else -> v
                }
            }
        val map = canonical.toMap()
        return if (hasCanonicalNodes(map)) map else null
    }

    private fun tryMapTreeToCanonical(raw: String?): Map<String, Any?>? {
        if (raw.isNullOrBlank()) return null
        // Intentar parsear formato "type":"root" con children -> values -> nameValuePairs
        val rootObj = try { JSONObject(raw) } catch (_: Exception) { return null }
        if (rootObj.optString("type") != "root" && rootObj.has("canonicalAst").not()) return null
        // Recolectar pasos como nodes lineales
        val nodes = mutableListOf<Map<String, Any?>>()
        val edges = mutableListOf<Map<String, Any?>>()
        fun addNode(id: String, label: String) { nodes += mapOf(
            "id" to id, "label" to label,
            "style" to "default", "containerId" to null, "kind" to "process",
            "data" to emptyMap<String, Any?>(), "hints" to emptyMap<String, Any?>()
        ) }
        fun addEdge(id: String, from: String, to: String, label: String? = null) { edges += mapOf(
            "id" to id, "from" to from, "to" to to, "label" to label, "style" to "default",
            "kind" to "directed", "hints" to emptyMap<String, Any?>()
        ) }
        // Navegar children si existen
        val children = rootObj.optJSONObject("children")?.optJSONArray("values") ?: JSONArray()
        var lastId: String? = null
        var count = 1
        for (i in 0 until children.length()) {
            val nv = children.optJSONObject(i)?.optJSONObject("nameValuePairs") ?: continue
            val type = nv.optString("type")
            val title = nv.optString("title", type)
            val id = "N$count"; count++
            addNode(id, title.ifBlank { type })
            lastId?.let { addEdge("E${count-2}", it, id, null) }
            lastId = id
        }
        if (nodes.isEmpty()) return null
        val canonical = mutableMapOf<String, Any?>(
            "version" to "1.0",
            "meta" to mapOf("source" to "markdown", "mode" to "adjust"),
            "diagram" to mapOf("type" to "flowchart", "layout" to mapOf(
                "direction" to "TB",
                "gridSize" to 10,
                "spacing" to mapOf("x" to 80, "y" to 60, "containerPadding" to 20),
                "node" to mapOf("width" to 180, "height" to 60, "minWidth" to 120, "minHeight" to 40),
                "edge" to mapOf("style" to "orthogonal")
            )),
            "styles" to mapOf(
                "default" to emptyMap<String, Any?>(),
                "header" to emptyMap<String, Any?>(),
                "warning" to emptyMap<String, Any?>(),
                "error" to emptyMap<String, Any?>(),
                "success" to emptyMap<String, Any?>(),
                "container" to emptyMap<String, Any?>()
            ),
            "containers" to emptyList<Any?>(),
            "nodes" to nodes,
            "edges" to edges
        )
        return canonical
    }

    suspend fun enhanceIfEnabled(ast: Map<String, Any?>, enabled: Boolean): Pair<Map<String, Any?>, String?> {
        if (!enabled) return ast to null
        val res = aiEnhancer.enhance(ast)
        if (res.error != null) return ast to res.error

        // 1) Construir plantilla con defaults y aplicar parche mínimo IA
        val template = CanonicalBuilder.buildTemplate()
        val patched = CanonicalBuilder.applyAiPatch(template, mapOf(
            "diagramType" to res.diagramType,
            "layoutParams" to res.layoutParams,
            "canonicalAst" to res.canonicalAst
        ))
        if (isValidTemplate(patched)) return patched to null

        // 2) Intento merge directo
        var merged = mergeAst(ast, res)
        if (hasCanonicalNodes(merged)) return merged to null

        // 3) Extraer canonical del Raw IA (directo o auto-reparado)
        val rawCanonical = tryExtractCanonicalFromRaw(res.rawContent)
        if (rawCanonical != null) { merged = rawCanonical; return merged to null }

        // 4) Mapper fallback tree→canonical
        val mapped = tryMapTreeToCanonical(res.rawContent)
        if (mapped != null) return mapped to null

        // 5) Error con contenido bruto
        val rawMsg = res.rawContent?.let { "\nRaw IA:\n" + it.take(2000) } ?: ""
        return ast to ("IA devolvió JSON no canónico (sin 'nodes'). Ajusta el prompt o revisa la cuota." + rawMsg)
    }

    private fun isValidTemplate(ast: Map<String, Any?>): Boolean = CanonicalBuilder.isValid(ast)
}
