package com.owlcode.generatorxml.core.layout

data class LayoutConfig(
    val direction: String,
    val spaceX: Int,
    val spaceY: Int,
    val nodeW: Int,
    val nodeH: Int,
    val padX: Int = 40,
    val padY: Int = 40
)
