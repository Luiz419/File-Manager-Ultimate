package com.luiz419.filemanagerultimate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { FileManagerHome() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerHome() {
    val sections = listOf(
        "Armazenamento interno" to "Navegue pelas pastas e arquivos do dispositivo",
        "Downloads" to "Acesse seus arquivos baixados",
        "Imagens" to "Visualize imagens",
        "Vídeos" to "Visualize vídeos",
        "Arquivos compactados" to "ZIP, RAR e formatos compatíveis",
        "Servidor FTP" to "Transferência de arquivos pela rede (em breve)"
    )
    Scaffold(topBar = {
        TopAppBar(title = {
            Column {
                Text("File Manager Ultimate")
                Text("Gerenciador de arquivos", style = MaterialTheme.typography.labelSmall)
            }
        })
    }) { padding ->
        Surface(Modifier.fillMaxSize().padding(padding), color = MaterialTheme.colorScheme.background) {
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text("Seus arquivos, do seu jeito", style = MaterialTheme.typography.titleLarge)
                            Text("A base do aplicativo está pronta para receber ferramentas avançadas.")
                        }
                    }
                }
                items(sections) { (title, description) ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.padding(18.dp)) {
                            Column {
                                Text(title, style = MaterialTheme.typography.titleMedium)
                                Text(description, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
