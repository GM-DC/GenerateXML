package com.owlcode.generatorxml.presentation.viewmodel

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import com.owlcode.generatorxml.core.DrawioExportManager
import com.owlcode.generatorxml.core.ai.AiHealthChecker
import com.owlcode.generatorxml.core.parser.ParserCoordinator
import com.owlcode.generatorxml.domain.usecase.GetGreetingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.yaml.snakeyaml.Yaml
import java.io.StringReader
import javax.inject.Inject

@HiltViewModel
class GreetingViewModel @Inject constructor(
    private val getGreetingUseCase: GetGreetingUseCase,
    private val exportManager: DrawioExportManager,
    private val parserCoordinator: ParserCoordinator,
    private val aiHealthChecker: AiHealthChecker
) : ViewModel() {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    private val _greeting = MutableStateFlow("")
    val greeting: StateFlow<String> = _greeting

    private val _exportResult = MutableStateFlow<String?>(null)
    val exportResult: StateFlow<String?> = _exportResult

    private var lastAst: Map<String, Any?>? = null

    private val _useAi = MutableStateFlow(false)
    val useAi: StateFlow<Boolean> = _useAi

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing

    init {
        refreshGreeting()
    }

    fun refreshGreeting() {
        viewModelScope.launch {
            val result = getGreetingUseCase()
            _greeting.value = result
            val yaml = Yaml()
            try { lastAst = yaml.load<Map<String, Any?>>(result) } catch (_: Exception) { lastAst = null }
        }
    }

    fun setUseAi(enabled: Boolean) {
        _useAi.value = enabled
    }

    fun checkIaHealth() {
        viewModelScope.launch {
            _isProcessing.value = true
            val status = aiHealthChecker.check()
            _exportResult.value = status
            _isProcessing.value = false
        }
    }

    private fun computeLineCol(text: String, index: Int): Pair<Int, Int> {
        var line = 1
        var col = 1
        var i = 0
        while (i < index && i < text.length) {
            if (text[i] == '\n') { line++; col = 1 } else { col++ }
            i++
        }
        return line to col
    }

    private fun buildMarkedSnippet(text: String, index: Int, radius: Int = 60): String {
        val start = (index - radius).coerceAtLeast(0)
        val end = (index + radius).coerceAtMost(text.length)
        val prefix = text.substring(start, index)
        val suffix = text.substring(index, end)
        return prefix + "<<<HERE>>>" + suffix
    }

    private fun buildContextSnippet(text: String, index: Int, radius: Int = 60): String {
        val start = (index - radius).coerceAtLeast(0)
        val end = (index + radius).coerceAtMost(text.length)
        return text.substring(start, end)
    }

    private fun autoRepairJson(text: String): String {
        // Balancear corchetes y llaves al final si faltan
        var repaired = text
        val openSquares = text.count { it == '[' }
        val closeSquares = text.count { it == ']' }
        val openBraces = text.count { it == '{' }
        val closeBraces = text.count { it == '}' }
        val squaresDiff = openSquares - closeSquares
        val bracesDiff = openBraces - closeBraces
        if (squaresDiff > 0) {
            repaired += "]".repeat(squaresDiff)
        }
        if (bracesDiff > 0) {
            repaired += "}".repeat(bracesDiff)
        }
        return repaired
    }

    private fun parseJsonToMapOrNull(text: String): Map<String, Any?>? {
        return try {
            val type = object : TypeToken<Map<String, Any?>>() {}.type
            gson.fromJson<Map<String, Any?>>(text, type)
        } catch (e: JsonSyntaxException) {
            val msg = e.message ?: "JSON inválido"
            val regex = Regex("at character (\\d+)")
            val idx = regex.find(msg)?.groupValues?.get(1)?.toIntOrNull()
            val (line, col) = if (idx != null) computeLineCol(text, idx) else (null to null)
            val marked = if (idx != null) buildMarkedSnippet(text, idx) else "(sin contexto)"
            Log.e("JSON-PARSE", "JsonSyntaxException: $msg; idx=$idx; line=$line; col=$col; marked=$marked")
            // Intento de auto-reparación si parece truncado
            if (msg.contains("Unterminated") || msg.contains("End of input")) {
                val repaired = autoRepairJson(text)
                val type2 = object : TypeToken<Map<String, Any?>>() {}.type
                return try {
                    val parsed = gson.fromJson<Map<String, Any?>>(repaired, type2)
                    _exportResult.value = "JSON truncado reparado automáticamente (verifica resultado)."
                    parsed
                } catch (_: Exception) {
                    _exportResult.value = buildString {
                        append("JSON inválido: ")
                        append(msg.take(200))
                        append('\n')
                        append("Posición: índice=")
                        append(idx ?: "?")
                        append(", línea=")
                        append(line ?: "?")
                        append(", columna=")
                        append(col ?: "?")
                        append('\n')
                        append("Snippet: ")
                        append(marked.take(240))
                    }
                    null
                }
            } else {
                _exportResult.value = buildString {
                    append("JSON inválido: ")
                    append(msg.take(200))
                    append('\n')
                    append("Posición: índice=")
                    append(idx ?: "?")
                    append(", línea=")
                    append(line ?: "?")
                    append(", columna=")
                    append(col ?: "?")
                    append('\n')
                    append("Snippet: ")
                    append(marked.take(240))
                }
                null
            }
        } catch (e: Exception) {
            Log.e("JSON-PARSE", "Exception: ${e.message}")
            _exportResult.value = "JSON inválido: ${e.message?.take(200)}"
            null
        }
    }

    fun exportDrawio(activity: Activity) {
        viewModelScope.launch {
            val currentText = greeting.value
            val trimmed = currentText.trim()
            if (trimmed.startsWith("{")) {
                val parsed = parseJsonToMapOrNull(trimmed)
                if (parsed == null) {
                    _exportResult.value = "JSON inválido en el editor. Corrige el contenido antes de exportar."
                    return@launch
                }
                val result = exportManager.export(activity, parsed)
                _exportResult.value = result.message
                return@launch
            }
            val ast = lastAst
            if (ast == null) { _exportResult.value = "No hay AST/JSON válido para exportar."; return@launch }
            val result = exportManager.export(activity, ast)
            _exportResult.value = result.message
        }
    }

    fun setInputText(text: String) {
        _greeting.value = text
    }

    fun refreshGreetingFromText(markdownText: String) {
        viewModelScope.launch {
            if (_isProcessing.value) return@launch
            _isProcessing.value = true
            _greeting.value = markdownText
            val trimmed = markdownText.trim()
            try {
                // 1) Si parece JSON, validarlo primero
                if (trimmed.startsWith("{")) {
                    val map = parseJsonToMapOrNull(trimmed)
                    if (map != null) {
                        lastAst = map
                        _greeting.value = gson.toJson(map)
                        _exportResult.value = null
                        return@launch
                    } else {
                        // JSON inválido: no continuar a YAML/IA
                        return@launch
                    }
                }
                // 2) Intentar YAML estricto
                val yaml = Yaml()
                val strictAst = yaml.load<Map<String, Any?>>(StringReader(markdownText))
                val (enhanced, aiError) = parserCoordinator.enhanceIfEnabled(strictAst, useAi.value)
                _exportResult.value = aiError?.let {
                    Log.d("IA", "IA: $it")
                    "IA: $it"
                }

                lastAst = enhanced
                enhanced?.let { _greeting.value = gson.toJson(it) }
            } catch (_: Exception) {
                // 3) Libre + IA (si está habilitada)
                if (useAi.value) {
                    val freeform = mapOf(
                        "meta" to mapOf(
                            "source" to "markdown",
                            "mode" to "adjust"
                        ),
                        "freeform_markdown" to markdownText
                    )
                    val (enhanced, aiError) = parserCoordinator.enhanceIfEnabled(freeform, true)
                    if (aiError != null) {
                        Log.d("IA", "IA: $aiError")
                        _exportResult.value = "IA: $aiError"
                        lastAst = null
                    } else {
                        _exportResult.value = null
                        lastAst = enhanced
                        enhanced?.let { _greeting.value = gson.toJson(it) }
                    }
                } else {
                    lastAst = null
                    _exportResult.value = "El texto no es YAML válido. Activa 'Usar IA' para convertir Markdown libre."
                }
            } finally {
                _isProcessing.value = false
            }
        }
    }
}
