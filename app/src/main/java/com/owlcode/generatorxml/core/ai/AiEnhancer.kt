package com.owlcode.generatorxml.core.ai

data class AiEnhancerResult(
    val diagramType: String? = null,
    val styles: Map<String, Any?>? = null,
    val layoutParams: Map<String, Any?>? = null,
    val canonicalAst: Map<String, Any?>? = null,
    val error: String? = null,
    val rawContent: String? = null
)

interface AiEnhancer {
    suspend fun enhance(ast: Map<String, Any?>): AiEnhancerResult
}
