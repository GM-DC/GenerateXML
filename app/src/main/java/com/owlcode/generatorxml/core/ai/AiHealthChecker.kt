package com.owlcode.generatorxml.core.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

class AiHealthChecker @Inject constructor(
    private val client: OkHttpClient,
    private val endpoint: String,
    private val apiKey: String?
) {
    suspend fun check(): String {
        return withContext(Dispatchers.IO) {
            try {
                if (endpoint.isBlank()) return@withContext "IA_ENDPOINT vacío"
                if (apiKey.isNullOrBlank()) return@withContext "OPENAI_API_KEY vacío o faltante"
                val payload = JSONObject().apply {
                    put("model", "gpt-4o-mini")
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", "ping")
                        })
                    })
                }
                val body = payload.toString().toRequestBody("application/json".toMediaType())
                val req = Request.Builder()
                    .url(endpoint)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .post(body)
                    .build()
                client.newCall(req).execute().use { resp ->
                    return@withContext if (resp.isSuccessful) {
                        "IA OK (${resp.code})"
                    } else {
                        "IA FAIL (${resp.code})"
                    }
                }
            } catch (e: Exception) {
                "IA ERROR: ${e.message}"
            }
        }
    }
}
