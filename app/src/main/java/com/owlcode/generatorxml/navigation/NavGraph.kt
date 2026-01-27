package com.owlcode.generatorxml.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.owlcode.generatorxml.presentation.ui.screens.MarkdownToJsonScreen

const val ROUTE_MARKDOWN_TO_JSON = "markdown_to_json"

@Composable
fun AppNavHost(
    modifier : Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = ROUTE_MARKDOWN_TO_JSON
    ) {
        composable(ROUTE_MARKDOWN_TO_JSON) {
            MarkdownToJsonScreen()
        }
    }
}
