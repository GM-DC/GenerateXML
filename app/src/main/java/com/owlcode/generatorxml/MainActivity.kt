package com.owlcode.generatorxml

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.owlcode.generatorxml.navigation.AppNavHost
import com.owlcode.generatorxml.ui.theme.GeneratorXMLTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeneratorXMLTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Scaffold {
                        AppNavHost(modifier = Modifier.padding(it) )
                    }
                }
            }
        }
    }
}
