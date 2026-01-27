package com.owlcode.generatorxml.presentation.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.owlcode.generatorxml.presentation.viewmodel.GreetingViewModel
import androidx.compose.runtime.collectAsState
import java.io.File
import kotlin.text.compareTo

@Composable
fun MarkdownToJsonScreen(
    viewModel: GreetingViewModel = hiltViewModel(),
) {
    val jsonResult = viewModel.greeting.collectAsState()
    val exportResult = viewModel.exportResult.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity
    var lastExportedFile by remember { mutableStateOf<File?>(null) }

    // Solicitar permiso de almacenamiento al iniciar el screen si es necesario
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            if (activity != null) viewModel.exportDrawioWithPermission(activity)
        } else {
            Toast.makeText(context, "Permiso de almacenamiento denegado", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && activity != null) {
            val permission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
            if (permission != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Button(onClick = { viewModel.refreshGreeting() }) {
            Text("Procesar Markdown")
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && activity != null) {
                val permission = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
                if (permission != PackageManager.PERMISSION_GRANTED) {
                    permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else {
                    viewModel.exportDrawioWithPermission(activity)
                }
            } else if (activity != null) {
                viewModel.exportDrawioWithPermission(activity)
            }
        }) {
            Text("Exportar a Draw.io")
        }
        Spacer(modifier = Modifier.height(16.dp))
        // Mensaje de estatus
        exportResult.value?.let {
            Text(text = it)
            if (it.startsWith("Archivo export.drawio generado")) {
                Button(onClick = {
                    val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                    val file = File(downloadsDir, "export.drawio")
                    val uri = FileProvider.getUriForFile(
                        context,
                        context.packageName + ".provider",
                        file
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/xml"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Compartir archivo Draw.io"))
                }) {
                    Text("Compartir archivo .drawio")
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        // Resultado JSON scroleable
        Box(modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = jsonResult.value,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
