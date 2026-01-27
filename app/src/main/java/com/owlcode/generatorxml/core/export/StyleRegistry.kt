package com.owlcode.generatorxml.core.export

object StyleRegistry {
    fun styleForNode(styleKey: String?, kind: String?): String = when (styleKey) {
        "header" -> "rounded=1;fillColor=#dae8fc;strokeColor=#6c8ebf;"
        "warning" -> "rounded=1;fillColor=#fff2cc;strokeColor=#d6b656;"
        "error" -> "rounded=1;fillColor=#f8cecc;strokeColor=#b85450;"
        "success" -> "rounded=1;fillColor=#d5e8d4;strokeColor=#82b366;"
        else -> "rounded=1;fillColor=#ffffff;strokeColor=#000000;"
    }
}
