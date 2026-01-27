package com.owlcode.generatorxml.core.parser

data class CanonicalDefaults(
    val diagramType: String = "flowchart",
    val direction: String = "TB",
    val gridSize: Int = 10,
    val spacingX: Int = 80,
    val spacingY: Int = 60,
    val containerPadding: Int = 20,
    val nodeWidth: Int = 180,
    val nodeHeight: Int = 60,
    val nodeMinWidth: Int = 120,
    val nodeMinHeight: Int = 40,
    val edgeStyle: String = "orthogonal"
)

object CanonicalBuilder {
    fun buildTemplate(def: CanonicalDefaults = CanonicalDefaults()): MutableMap<String, Any?> {
        return mutableMapOf(
            "version" to "1.0",
            "meta" to mapOf("source" to "markdown", "mode" to "adjust"),
            "diagram" to mutableMapOf(
                "type" to def.diagramType,
                "layout" to mutableMapOf(
                    "direction" to def.direction,
                    "gridSize" to def.gridSize,
                    "spacing" to mapOf("x" to def.spacingX, "y" to def.spacingY, "containerPadding" to def.containerPadding),
                    "node" to mapOf(
                        "width" to def.nodeWidth,
                        "height" to def.nodeHeight,
                        "minWidth" to def.nodeMinWidth,
                        "minHeight" to def.nodeMinHeight
                    ),
                    "edge" to mapOf("style" to def.edgeStyle)
                )
            ),
            "styles" to mapOf(
                "default" to emptyMap<String, Any?>(),
                "header" to emptyMap<String, Any?>(),
                "warning" to emptyMap<String, Any?>(),
                "error" to emptyMap<String, Any?>(),
                "success" to emptyMap<String, Any?>(),
                "container" to emptyMap<String, Any?>()
            ),
            "containers" to emptyList<Any?>(),
            "nodes" to mutableListOf<Map<String, Any?>>(),
            "edges" to mutableListOf<Map<String, Any?>>()
        )
    }

    fun applyAiPatch(template: MutableMap<String, Any?>, aiResult: Map<String, Any?>): MutableMap<String, Any?> {
        val diagram = (template["diagram"] as MutableMap<String, Any?>)
        (aiResult["diagramType"] as? String)?.let { diagram["type"] = it }
        val layout = (diagram["layout"] as MutableMap<String, Any?>)
        (aiResult["layoutParams"] as? Map<*, *>)?.forEach { (k, v) -> layout[k as String] = v }

        val canonical = aiResult["canonicalAst"] as? Map<*, *>
        if (canonical != null) {
            (canonical["nodes"] as? List<*>)?.let { nodes ->
                val list = (template["nodes"] as MutableList<Map<String, Any?>>)
                list.clear()
                nodes.forEach { n ->
                    val m = (n as? Map<*, *>) ?: return@forEach
                    val id = m["id"] as? String ?: return@forEach
                    val label = m["label"] as? String ?: return@forEach
                    list += mapOf(
                        "id" to id,
                        "label" to label,
                        "style" to (m["style"] ?: "default"),
                        "containerId" to (m["containerId"] ?: null),
                        "kind" to (m["kind"] ?: "process"),
                        "data" to (m["data"] ?: emptyMap<String, Any?>()),
                        "hints" to (m["hints"] ?: emptyMap<String, Any?>())
                    )
                }
            }
            (canonical["edges"] as? List<*>)?.let { edges ->
                val list = (template["edges"] as MutableList<Map<String, Any?>>)
                list.clear()
                edges.forEach { e ->
                    val m = (e as? Map<*, *>) ?: return@forEach
                    val id = m["id"] as? String ?: return@forEach
                    val from = m["from"] as? String ?: return@forEach
                    val to = m["to"] as? String ?: return@forEach
                    list += mapOf(
                        "id" to id,
                        "from" to from,
                        "to" to to,
                        "label" to (m["label"] ?: null),
                        "style" to (m["style"] ?: "default"),
                        "kind" to (m["kind"] ?: "directed"),
                        "hints" to (m["hints"] ?: emptyMap<String, Any?>())
                    )
                }
            }
        }
        return template
    }

    fun isValid(ast: Map<String, Any?>): Boolean {
        val nodes = ast["nodes"] as? List<*> ?: return false
        if (nodes.isEmpty()) return false
        val first = nodes.first() as? Map<*, *> ?: return false
        return first["id"] is String && first["label"] is String
    }
}
