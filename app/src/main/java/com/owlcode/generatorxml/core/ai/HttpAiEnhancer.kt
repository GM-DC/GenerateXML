package com.owlcode.generatorxml.core.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject

class HttpAiEnhancer @Inject constructor(
    private val client: OkHttpClient,
    private val endpoint: String,
    private val apiKey: String?
) : AiEnhancer {

    override suspend fun enhance(ast: Map<String, Any?>): AiEnhancerResult {
        return withContext(Dispatchers.IO) {
            try {
                val prompt = buildPrompt(ast)
                val payload = JSONObject().apply {
                    put("model", "gpt-4o-mini")
                    put("temperature", 0)
                    put("max_tokens", 800)
                    // Usar json_object (compatible con chat/completions) para forzar JSON
                    put("response_format", JSONObject().apply { put("type", "json_object") })
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", "Devuelve un PATCH mínimo. Incluye solo claves con datos reales: diagramType si aporta valor; layoutParams solo con claves distintas a defaults; canonicalAst restringido a nodes/edges (omítelo si no hay nodos). No repitas defaults ni añadas texto.")
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", prompt)
                        })
                    })
                }
                val body = payload.toString().toRequestBody("application/json".toMediaType())
                val req = Request.Builder()
                    .url(endpoint)
                    .addHeader("Content-Type", "application/json")
                    .apply { if (!apiKey.isNullOrBlank()) addHeader("Authorization", "Bearer $apiKey") }
                    .post(body)
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val raw = resp.body?.string()
                        val err = try {
                            JSONObject(raw ?: "{}").optJSONObject("error")?.optString("message")
                        } catch (_: Exception) { null }
                        val message = err ?: when (resp.code) {
                            401 -> "API key inválida o faltante (HTTP 401)."
                            404 -> "Endpoint inválido (HTTP 404)."
                            429 -> "IA saturada (HTTP 429)."
                            in 500..599 -> "IA temporalmente no disponible (HTTP ${resp.code})."
                            else -> "IA HTTP ${resp.code}"
                        }
                        return@withContext AiEnhancerResult(error = message, rawContent = raw)
                    }
                    val txt = resp.body?.string() ?: return@withContext AiEnhancerResult(error = "IA vacío")
                    val obj = JSONObject(txt)
                    val choices = obj.optJSONArray("choices")
                    if (choices == null || choices.length() == 0) return@withContext AiEnhancerResult(error = "IA sin choices")
                    val content = choices.getJSONObject(0)
                        .optJSONObject("message")
                        ?.optString("content", "") ?: ""
                    val jsonText = extractJson(content)
                    if (jsonText.isBlank()) return@withContext AiEnhancerResult(error = "IA sin JSON", rawContent = content)

                    // Sanitizar PATCH: conservar solo campos útiles y no vacíos
                    val patch = sanitizePatch(JSONObject(jsonText))

                    return@withContext AiEnhancerResult(
                        diagramType = patch.optString("diagramType").takeIf { it.isNotBlank() },
                        styles = patch.optJSONObject("styles")?.takeIf { it.length() > 0 }?.toMap(),
                        layoutParams = patch.optJSONObject("layoutParams")?.takeIf { it.length() > 0 }?.toMap(),
                        canonicalAst = patch.optJSONObject("canonicalAst")?.toMap(),
                        rawContent = content
                    )
                }
            } catch (e: SocketTimeoutException) {
                AiEnhancerResult(error = "IA: timeout de red. Revisa tu conexión e intenta de nuevo.")
            } catch (e: UnknownHostException) {
                AiEnhancerResult(error = "IA: sin conexión o DNS. Verifica Internet.")
            } catch (e: Exception) {
                AiEnhancerResult(error = e.message ?: "IA error")
            }
        }
    }

    private fun buildPrompt(ast: Map<String, Any?>): String {
        val inputJson = JSONObject(ast).toString(0)
        return """
        Tarea: Produce un PATCH mínimo para completar una plantilla canónica en cliente.
        Reglas:
        - Devuelve SOLO un objeto JSON con cualquier subconjunto de estas claves: diagramType, styles, layoutParams, canonicalAst.
        - Omite cualquier clave que no tenga datos. No repitas valores por defecto.
        - Dentro de canonicalAst SOLO permite nodes y edges. Si no hay nodos, omite canonicalAst.
        - En nodes requiere id y label. En edges requiere id, from, to. El resto opcional.
        Entrada:
        $inputJson
        """.trimIndent()
    }
}

private fun JSONObject.toMap(): Map<String, Any?> =
    keys().asSequence().associateWith { key ->
        when (val v = this.get(key)) {
            is JSONObject -> v.toMap()
            is JSONArray -> v.toList()
            else -> v
        }
    }

private fun JSONArray.toList(): List<Any?> =
    (0 until this.length()).map { idx ->
        when (val v = this.get(idx)) {
            is JSONObject -> v.toMap()
            is JSONArray -> v.toList()
            else -> v
        }
    }

private fun extractJson(content: String): String {
    val fenced = Regex("```json\n([\u0000-\uFFFF]*?)```", RegexOption.DOT_MATCHES_ALL).find(content)?.groupValues?.get(1)
    if (!fenced.isNullOrBlank()) return fenced.trim()
    val start = content.indexOf('{')
    val end = content.lastIndexOf('}')
    return if (start >= 0 && end > start) content.substring(start, end + 1) else ""
}

// Esquema minimalista del PATCH
private fun buildPatchSchema(): JSONObject = JSONObject().apply {
    put("type", "object")
    put("additionalProperties", false)
    put("properties", JSONObject().apply {
        put("diagramType", JSONObject().apply {
            put("type", "string")
            put("enum", JSONArray(listOf("flowchart", "architecture_layers", "graph_generic")))
        })
        put("styles", JSONObject().apply { put("type", "object") })
        put("layoutParams", JSONObject().apply { put("type", "object") })
        put("canonicalAst", JSONObject().apply {
            put("type", "object")
            put("additionalProperties", false)
            put("properties", JSONObject().apply {
                put("nodes", JSONObject().apply {
                    put("type", "array")
                    put("items", JSONObject().apply {
                        put("type", "object")
                        put("additionalProperties", true)
                        put("required", JSONArray(listOf("id", "label")))
                        put("properties", JSONObject().apply {
                            put("id", JSONObject().apply { put("type", "string") })
                            put("label", JSONObject().apply { put("type", "string") })
                        })
                    })
                })
                put("edges", JSONObject().apply {
                    put("type", "array")
                    put("items", JSONObject().apply {
                        put("type", "object")
                        put("additionalProperties", true)
                        put("required", JSONArray(listOf("id", "from", "to")))
                        put("properties", JSONObject().apply {
                            put("id", JSONObject().apply { put("type", "string") })
                            put("from", JSONObject().apply { put("type", "string") })
                            put("to", JSONObject().apply { put("type", "string") })
                        })
                    })
                })
            })
        })
    })
}

// Quitar defaults y objetos vacíos; limitar canonicalAst a nodes/edges (y solo si hay nodos)
private fun sanitizePatch(obj: JSONObject): JSONObject {
    val out = JSONObject()
    obj.optString("diagramType")?.takeIf { it.isNotBlank() }?.let { out.put("diagramType", it) }
    obj.optJSONObject("styles")?.let { s -> if (s.length() > 0) out.put("styles", s) }
    obj.optJSONObject("layoutParams")?.let { lp ->
        val cleaned = dropEmptyObjects(lp)
        if (cleaned.length() > 0) out.put("layoutParams", cleaned)
    }
    obj.optJSONObject("canonicalAst")?.let { ca ->
        val nodes = ca.optJSONArray("nodes") ?: JSONArray()
        val edges = ca.optJSONArray("edges") ?: JSONArray()
        if (nodes.length() > 0) {
            val caOut = JSONObject()
            caOut.put("nodes", nodes)
            if (edges.length() > 0) caOut.put("edges", edges)
            out.put("canonicalAst", caOut)
        }
    }
    return out
}

private fun dropEmptyObjects(input: JSONObject): JSONObject {
    val out = JSONObject()
    input.keys().forEach { k ->
        when (val v = input.get(k)) {
            is JSONObject -> {
                val cleaned = dropEmptyObjects(v)
                if (cleaned.length() > 0) out.put(k, cleaned)
            }
            is JSONArray -> {
                val arr = JSONArray()
                for (i in 0 until v.length()) {
                    when (val item = v.get(i)) {
                        is JSONObject -> {
                            val cleaned = dropEmptyObjects(item)
                            if (cleaned.length() > 0) arr.put(cleaned)
                        }
                        is JSONArray -> {
                            val nested = pruneEmptyFromArray(item)
                            if (nested.length() > 0) arr.put(nested)
                        }
                        else -> if (item != JSONObject.NULL) arr.put(item)
                    }
                }
                if (arr.length() > 0) out.put(k, arr)
            }
            else -> if (v != JSONObject.NULL) out.put(k, v)
        }
    }
    return out
}

private fun pruneEmptyFromArray(arr: JSONArray): JSONArray {
    val out = JSONArray()
    for (i in 0 until arr.length()) {
        when (val item = arr.get(i)) {
            is JSONObject -> {
                val cleaned = dropEmptyObjects(item)
                if (cleaned.length() > 0) out.put(cleaned)
            }
            is JSONArray -> {
                val nested = pruneEmptyFromArray(item)
                if (nested.length() > 0) out.put(nested)
            }
            else -> if (item != JSONObject.NULL) out.put(item)
        }
    }
    return out
}
