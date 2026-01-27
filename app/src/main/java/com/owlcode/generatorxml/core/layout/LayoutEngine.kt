package com.owlcode.generatorxml.core.layout

interface LayoutEngine {
    fun computePositions(
        nodes: List<Map<String, Any?>>,
        edges: List<Map<String, Any?>>,
        cfg: LayoutConfig
    ): Map<String, Pair<Int, Int>>
}
