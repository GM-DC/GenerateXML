package com.owlcode.generatorxml.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.owlcode.generatorxml.core.DiagramValidator
import org.yaml.snakeyaml.Yaml
import com.google.gson.Gson
import java.io.File
import java.io.InputStreamReader
import javax.inject.Inject

class GreetingRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : GreetingRepository {
    override suspend fun getGreeting(): String {
        return try {
            val inputStream = context.assets.open("diagram_login.yaml")
            val yaml = Yaml()
            val data: Any = yaml.load(InputStreamReader(inputStream))
            val ast = data as? Map<String, Any?> ?: return "Error: Formato YAML inválido"
            val (errors, warnings) = DiagramValidator.validateAll(ast)
            if (errors.isNotEmpty()) {
                return "Errores:\n" + errors.joinToString("\n") { it.message }
            }
            val normalization = DiagramValidator.normalizeDiagram(ast)
            val gson = Gson()
            val json = gson.toJson(normalization.normalized)
            val warningsText = if (warnings.isNotEmpty() || normalization.warnings.isNotEmpty()) {
                "\nWarnings:\n" + (warnings + normalization.warnings).joinToString("\n") { it.message }
            } else ""
            json + warningsText
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }
}
