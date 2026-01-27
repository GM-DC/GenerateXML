package com.owlcode.generatorxml.core

import android.app.Activity
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class ExportResult(
    val success: Boolean,
    val message: String,
    val uri: Uri? = null,
    val absolutePath: String? = null
)

@Singleton
class DrawioExportManager @Inject constructor() {
    fun export(activity: Activity, ast: Map<String, Any?>): ExportResult {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = activity.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, "export.drawio")
                    put(MediaStore.Downloads.MIME_TYPE, "application/xml")
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return ExportResult(false, "Error al crear entrada en Descargas (MediaStore)")
                resolver.openOutputStream(uri).use { out ->
                    if (out == null) return ExportResult(false, "Error al abrir OutputStream (MediaStore)")
                    val cacheFile = File(activity.cacheDir, "export.drawio")
                    val ok = DrawioExporter.exportToDrawio(ast, cacheFile)
                    if (!ok) return ExportResult(false, "Error al exportar .drawio (generación fallida)")
                    cacheFile.inputStream().use { input -> input.copyTo(out) }
                }
                ExportResult(true, "Archivo export.drawio guardado en Descargas (MediaStore)", uri = uri)
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val outputFile = File(downloadsDir, "export.drawio")
                val ok = DrawioExporter.exportToDrawio(ast, outputFile)
                if (ok) ExportResult(true, "Archivo export.drawio generado en: ${outputFile.absolutePath}", absolutePath = outputFile.absolutePath)
                else ExportResult(false, "Error al exportar el archivo .drawio (fallo en exportToDrawio)")
            }
        } catch (e: Exception) {
            ExportResult(false, "Error al exportar: ${e.message}")
        }
    }
}
