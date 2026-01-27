package com.owlcode.generatorxml.core.ai

import javax.inject.Inject

class NoOpAiEnhancer @Inject constructor() : AiEnhancer {
    override suspend fun enhance(ast: Map<String, Any?>): AiEnhancerResult = AiEnhancerResult()
}
