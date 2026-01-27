package com.owlcode.generatorxml.presentation.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.owlcode.generatorxml.permission.hasLegacyWritePermission
import com.owlcode.generatorxml.permission.needsLegacyWritePermission
import com.owlcode.generatorxml.permission.rememberExportPermissionRequester
import com.owlcode.generatorxml.presentation.viewmodel.GreetingViewModel

@Composable
fun MarkdownToJsonScreen(
    viewModel: GreetingViewModel = hiltViewModel(),
) {
    val exportResult = viewModel.exportResult.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    val textState = viewModel.greeting.collectAsState()
    val useAi = viewModel.useAi.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()

    val requestPermission = rememberExportPermissionRequester(
        onGranted = { activity?.let { viewModel.exportDrawio(it) } },
        onDenied = { /* opcional: mostrar toast */ }
    )

    LaunchedEffect(Unit) {
        if (needsLegacyWritePermission() && activity != null && !hasLegacyWritePermission(context)) {
            requestPermission()
        }
    }

    val editorScroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Toggle IA + Botón de verificación
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Usar IA")
            Row {
                Switch(
                    checked = useAi.value,
                    onCheckedChange = { viewModel.setUseAi(it) },
                    colors = SwitchDefaults.colors()
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = { viewModel.checkIaHealth() }) {
                    Text("Verificar IA")
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Botón procesar
        Button(onClick = { viewModel.refreshGreetingFromText(textState.value) }, enabled = !isProcessing) {
            Text(if (isProcessing) "Procesando…" else "Procesar Markdown")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Botón exportar
        Button(onClick = {
            activity?.let {
                if (needsLegacyWritePermission() && !hasLegacyWritePermission(context)) {
                    requestPermission()
                } else {
                    viewModel.exportDrawio(it)
                }
            }
        }) {
            Text("Exportar a Draw.io")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Mensaje de estatus
        exportResult.value?.let { status ->
            Text(text = status)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Campo de texto scroleable enlazado al ViewModel dentro de un contenedor con scroll
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(editorScroll)
        ) {
            OutlinedTextField(
                value = textState.value,
                onValueChange = { viewModel.setInputText(it) },
                modifier = Modifier
                    .fillMaxWidth(),
                label = { Text("Texto (Markdown/Markmap/YAML y resultado)") },
                minLines = 12,
                maxLines = Int.MAX_VALUE,
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace)
            )
        }
    }
}
