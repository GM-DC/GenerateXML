package com.owlcode.generatorxml.presentation.viewmodel

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.owlcode.generatorxml.core.DrawioExporter
import com.owlcode.generatorxml.domain.usecase.GetGreetingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.yaml.snakeyaml.Yaml
import java.io.File
import javax.inject.Inject

@HiltViewModel
class GreetingViewModel @Inject constructor(
    private val getGreetingUseCase: GetGreetingUseCase
) : ViewModel() {

    private val _greeting = MutableStateFlow("")
    val greeting: StateFlow<String> = _greeting

    private val _exportResult = MutableStateFlow<String?>(null)
    val exportResult: StateFlow<String?> = _exportResult

    private var lastAst: Map<String, Any?>? = null

    init {
        //refreshGreeting()
    }

    fun refreshGreeting() {
        viewModelScope.launch {
            val result = getGreetingUseCase()
            _greeting.value = result
            // Intentar guardar el último AST si es válido
            val yaml = Yaml()
            try {
                val ast = yaml.load<Map<String, Any?>>(result)
                lastAst = ast
            } catch (_: Exception) {
                lastAst = null
            }
        }
    }

    fun exportDrawioWithPermission(activity: Activity, onRequestPermission: (()->Unit)? = null) {
        viewModelScope.launch {
            val ast = lastAst
            if (ast == null) {
                _exportResult.value = "No hay AST válido para exportar."
                return@launch
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // Android 10+ (Scoped Storage): usar MediaStore en Descargas, no requiere permisos
                    val resolver = activity.contentResolver
                    val contentValues = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, "export.drawio")
                        put(MediaStore.Downloads.MIME_TYPE, "application/xml")
                    }
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                    if (uri == null) {
                        _exportResult.value = "Error al crear entrada en Descargas (MediaStore)"
                        return@launch
                    }
                    resolver.openOutputStream(uri).use { out ->
                        if (out == null) {
                            _exportResult.value = "Error al abrir OutputStream (MediaStore)"
                            return@launch
                        }
                        // Crear archivo temporal y exportar a él, luego copiar al stream
                        val cacheFile = File(activity.cacheDir, "export.drawio")
                        val ok = DrawioExporter.exportToDrawio(ast, cacheFile)
                        if (!ok) {
                            _exportResult.value = "Error al exportar .drawio (generación fallida)"
                            return@launch
                        }
                        cacheFile.inputStream().use { input ->
                            input.copyTo(out)
                        }
                        _exportResult.value = "Archivo export.drawio guardado en Descargas (MediaStore)"
                    }
                } else {
                    // Android 9 o menor: requiere permiso WRITE_EXTERNAL_STORAGE
                    val permission = ContextCompat.checkSelfPermission(
                        activity, Manifest.permission.WRITE_EXTERNAL_STORAGE
                    )
                    if (permission != PackageManager.PERMISSION_GRANTED) {
                        onRequestPermission?.invoke()
                        _exportResult.value = "Permiso de almacenamiento requerido"
                        return@launch
                    }
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!downloadsDir.exists()) downloadsDir.mkdirs()
                    val outputFile = File(downloadsDir, "export.drawio")
                    val ok = DrawioExporter.exportToDrawio(ast, outputFile)
                    _exportResult.value = if (ok) {
                        "Archivo export.drawio generado en: ${outputFile.absolutePath}"
                    } else {
                        "Error al exportar el archivo .drawio (fallo en exportToDrawio)"
                    }
                }
            } catch (e: Exception) {
                _exportResult.value = "Error al exportar: ${e.message}"
            }
        }
    }
}
