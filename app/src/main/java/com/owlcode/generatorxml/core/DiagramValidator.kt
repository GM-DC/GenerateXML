package com.owlcode.generatorxml.core

import com.google.gson.Gson

sealed class ValidationResult(val message: String) {
    class Error(message: String) : ValidationResult(message)
    class Warning(message: String) : ValidationResult(message)
}

data class NormalizationResult(
    val normalized: Map<String, Any?>,
    val warnings: List<ValidationResult.Warning>
)

object DiagramValidator {
    fun validateIds(ast: Map<String, Any?>): List<ValidationResult> {
        val errors = mutableListOf<ValidationResult>()
        val nodeIds = (ast["nodes"] as? List<Map<String, Any?>>)?.mapNotNull { it["id"] as? String } ?: emptyList()
        val edgeIds = (ast["edges"] as? List<Map<String, Any?>>)?.mapNotNull { it["id"] as? String } ?: emptyList()
        val allIds = nodeIds + edgeIds
        val duplicates = allIds.groupBy { it }.filter { it.value.size > 1 }.keys
        if (duplicates.isNotEmpty()) {
            errors.add(ValidationResult.Error("IDs duplicados: ${duplicates.joinToString(", ")}"))
        }
        return errors
    }

    fun validateEdges(ast: Map<String, Any?>): List<ValidationResult> {
        val errors = mutableListOf<ValidationResult>()
        val nodeIds = (ast["nodes"] as? List<Map<String, Any?>>)?.mapNotNull { it["id"] as? String }?.toSet() ?: emptySet()
        val edges = ast["edges"] as? List<Map<String, Any?>> ?: emptyList()
        for (edge in edges) {
            val from = edge["from"] as? String
            val to = edge["to"] as? String
            if (from != null && from !in nodeIds) {
                errors.add(ValidationResult.Error("Edge '${edge["id"]}' tiene 'from' inexistente: $from"))
            }
            if (to != null && to !in nodeIds) {
                errors.add(ValidationResult.Error("Edge '${edge["id"]}' tiene 'to' inexistente: $to"))
            }
        }
        return errors
    }

    fun validateTexts(ast: Map<String, Any?>): List<ValidationResult> {
        val errors = mutableListOf<ValidationResult>()
        val nodes = ast["nodes"] as? List<Map<String, Any?>> ?: emptyList()
        for (node in nodes) {
            val label = node["label"] as? String
            if (label == null || label.isBlank()) {
                errors.add(ValidationResult.Error("Node '${node["id"]}' tiene label vacío"))
            }
        }
        return errors
    }

    fun validateSizes(ast: Map<String, Any?>): List<ValidationResult> {
        val warnings = mutableListOf<ValidationResult>()
        val diagram = ast["diagram"] as? Map<String, Any?> ?: return warnings
        val layout = diagram["layout"] as? Map<String, Any?> ?: return warnings
        val node = layout["node"] as? Map<String, Any?>
        if (node == null || node["width"] == null || node["height"] == null) {
            warnings.add(ValidationResult.Warning("Faltan tamaños de nodo, se aplicarán defaults"))
        }
        return warnings
    }

    fun normalizeDiagram(ast: Map<String, Any?>): NormalizationResult {
        val normalized = ast.toMutableMap()
        val warnings = mutableListOf<ValidationResult.Warning>()
        // Normalizar layout
        val diagram = (normalized["diagram"] as? MutableMap<String, Any?>) ?: mutableMapOf()
        val layout = (diagram["layout"] as? MutableMap<String, Any?>) ?: mutableMapOf()
        // Defaults
        if (layout["direction"] == null) {
            layout["direction"] = when (diagram["type"]) {
                "flowchart" -> "TB"
                "architecture_layers", "graph_generic" -> "LR"
                else -> "TB"
            }
            warnings.add(ValidationResult.Warning("direction faltante, se asigna default"))
        }
        if (layout["gridSize"] == null) {
            layout["gridSize"] = 10
            warnings.add(ValidationResult.Warning("gridSize faltante, se asigna 10"))
        }
        val spacing = (layout["spacing"] as? MutableMap<String, Any?>) ?: mutableMapOf()
        if (spacing["x"] == null) spacing["x"] = 80
        if (spacing["y"] == null) spacing["y"] = 60
        if (spacing["containerPadding"] == null) spacing["containerPadding"] = 20
        layout["spacing"] = spacing
        val node = (layout["node"] as? MutableMap<String, Any?>) ?: mutableMapOf()
        if (node["width"] == null) node["width"] = 180
        if (node["height"] == null) node["height"] = 60
        if (node["minWidth"] == null) node["minWidth"] = 120
        if (node["minHeight"] == null) node["minHeight"] = 40
        layout["node"] = node
        val edge = (layout["edge"] as? MutableMap<String, Any?>) ?: mutableMapOf()
        if (edge["style"] == null) edge["style"] = "orthogonal"
        layout["edge"] = edge
        diagram["layout"] = layout
        normalized["diagram"] = diagram
        // Normalizar style en nodos
        val nodes = (normalized["nodes"] as? MutableList<MutableMap<String, Any?>>) ?: mutableListOf()
        for (nodeMap in nodes) {
            if (nodeMap["style"] == null) {
                nodeMap["style"] = "default"
                warnings.add(ValidationResult.Warning("Node '${nodeMap["id"]}' sin style, se asigna 'default'"))
            }
        }
        normalized["nodes"] = nodes
        return NormalizationResult(normalized, warnings)
    }

    fun validateAll(ast: Map<String, Any?>): Pair<List<ValidationResult>, List<ValidationResult>> {
        val errors = mutableListOf<ValidationResult>()
        val warnings = mutableListOf<ValidationResult>()
        errors += validateIds(ast)
        errors += validateEdges(ast)
        errors += validateTexts(ast)
        warnings += validateSizes(ast)
        return errors to warnings
    }
}
