package com.luiz419.filemanagerultimate

import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.github.junrar.Junrar
import java.io.File
import android.os.Bundle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { FileManagerHome() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerHome() {
    val context = LocalContext.current
    var currentFolder by remember { mutableStateOf<DocumentFile?>(null) }
    val folderStack = remember { mutableStateListOf<DocumentFile>() }
    var renameTarget by remember { mutableStateOf<DocumentFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            } catch (_: SecurityException) { }
            currentFolder = DocumentFile.fromTreeUri(context, uri)
            folderStack.clear()
            refreshKey++
        }
    }

    val rarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            Toast.makeText(context, "Extraindo arquivo RAR…", Toast.LENGTH_SHORT).show()
            Thread {
                try {
                    val input = context.contentResolver.openInputStream(uri) ?: throw IllegalStateException("Não foi possível abrir o RAR")
                    val tempRar = File(context.cacheDir, "selected_archive.rar")
                    input.use { source -> tempRar.outputStream().use { target -> source.copyTo(target) } }
                    val destination = File(context.getExternalFilesDir(null), "Arquivos extraídos")
                    destination.mkdirs()
                    Junrar.extract(tempRar, destination)
                    tempRar.delete()
                    context.mainExecutor.execute {
                        Toast.makeText(context, "RAR extraído para: ${destination.absolutePath}", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    context.mainExecutor.execute {
                        Toast.makeText(context, "Falha ao extrair RAR: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }
    }

    val files = remember(currentFolder, refreshKey) {
        currentFolder?.listFiles()?.sortedWith(compareBy<DocumentFile> { !it.isDirectory }.thenBy { it.name?.lowercase() }) ?: emptyList()
    }

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Column {
                    Text("File Manager Ultimate")
                    Text(currentFolder?.name ?: "Visualizador e processador de arquivos", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            navigationIcon = {
                if (folderStack.isNotEmpty()) {
                    TextButton(onClick = { currentFolder = folderStack.removeAt(folderStack.lastIndex); refreshKey++ }) { Text("‹ Voltar") }
                }
            }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Arquivos no Android", style = MaterialTheme.typography.titleLarge)
                    Text("Navegue pelas pastas, abra arquivos, renomeie ou exclua itens. O acesso é concedido pelo seletor seguro do Android.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { folderPicker.launch(null) }) { Text("Escolher pasta") }
                        OutlinedButton(onClick = { rarPicker.launch(arrayOf("application/vnd.rar", "application/x-rar-compressed", "*/*")) }) { Text("Abrir RAR") }
                    }
                }
            }

            if (currentFolder == null) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("Toque em “Escolher pasta” para conceder acesso aos arquivos.") }
            } else if (files.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("Esta pasta está vazia.") }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(files, key = { it.uri.toString() }) { file ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable {
                                    if (file.isDirectory) {
                                        currentFolder?.let { folderStack.add(it) }
                                        currentFolder = file
                                        refreshKey++
                                    } else openFile(context, file)
                                }.padding(vertical = 6.dp)) {
                                    Text((if (file.isDirectory) "📁 " else "📄 ") + (file.name ?: "Sem nome"), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(if (file.isDirectory) "Pasta" else readableSize(file.length()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { renameTarget = file; renameText = file.name ?: "" }) { Text("Renomear") }
                                TextButton(onClick = {
                                    val deleted = file.delete()
                                    Toast.makeText(context, if (deleted) "Item excluído" else "Não foi possível excluir", Toast.LENGTH_SHORT).show()
                                    refreshKey++
                                }) { Text("Excluir") }
                            }
                        }
                    }
                }
            }
            Text("RAR: extração para a pasta privada do aplicativo “Arquivos extraídos”.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Renomear arquivo") },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text("Novo nome") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val target = renameTarget
                    val newName = renameText.trim()
                    if (target != null && newName.isNotBlank()) {
                        val success = target.renameTo(newName)
                        Toast.makeText(context, if (success) "Renomeado" else "Falha ao renomear", Toast.LENGTH_SHORT).show()
                        refreshKey++
                    }
                    renameTarget = null
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancelar") } }
        )
    }
}

private fun openFile(context: android.content.Context, file: DocumentFile) {
    val extension = file.name?.substringAfterLast('.', "")?.lowercase().orEmpty()
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "*/*"
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(file.uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try { context.startActivity(Intent.createChooser(intent, "Abrir arquivo")) }
    catch (_: Exception) { Toast.makeText(context, "Não há aplicativo para abrir este arquivo.", Toast.LENGTH_SHORT).show() }
}

private fun readableSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024 * 1024) return "%.1f KB".format(bytes / 1024.0)
    if (bytes < 1024L * 1024L * 1024L) return "%.1f MB".format(bytes / (1024.0 * 1024.0))
    return "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
}
