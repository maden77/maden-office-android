package com.maden.office.ui.documents

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.maden.office.data.DocumentEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(viewModel: DocumentsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val selected = state.items.firstOrNull { it.id == state.selectedId }

    if (selected == null) {
        DocumentListScreen(viewModel, modifier)
    } else {
        DocumentDetailScreen(selected, viewModel, modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentListScreen(viewModel: DocumentsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val query by viewModel.query.collectAsState()
    val items by viewModel.filteredItems.collectAsState()
    val context = LocalContext.current

    val openFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader().readText()
            }.orEmpty()
            val name = displayName(uri, context)
            viewModel.importDocument(name.substringBeforeLast('.'), text, "TXT")
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Maden Office") },
                actions = {
                    TextButton(onClick = {
                        openFileLauncher.launch(arrayOf("text/plain", "text/markdown", "*/*"))
                    }) {
                        Text("Buka file")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.openAddDialog(true) }) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text("Cari judul / isi dokumen") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (query.isBlank())
                            "Belum ada dokumen. Tekan + atau Buka file."
                        else
                            "Tidak ada hasil untuk \"$query\"."
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items, key = { it.id }) { doc ->
                        Card(
                            onClick = { viewModel.open(doc.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(doc.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${doc.kind} · ${doc.updatedAt.formatDateTime()}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showAddDialog) {
        AddDocumentDialog(
            onDismiss = { viewModel.openAddDialog(false) },
            onAdd = { title, kind -> viewModel.addDocument(title, kind) }
        )
    }
}

@Composable
private fun AddDocumentDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("DOCX") }
    val kinds = listOf("DOCX", "XLSX", "PPTX", "PDF")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dokumen Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Jenis", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    kinds.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(k) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(title, kind) }) { Text("Buat") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentDetailScreen(
    doc: DocumentEntity,
    viewModel: DocumentsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.bufferedWriter().write(doc.content)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(doc.title) },
                navigationIcon = {
                    TextButton(onClick = viewModel::back) { Text("‹") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "${doc.kind} · diubah ${doc.updatedAt.formatDateTime()}",
                style = MaterialTheme.typography.labelMedium
            )
            OutlinedTextField(
                value = doc.content,
                onValueChange = { viewModel.updateContent(doc.id, it) },
                label = { Text("Isi dokumen") },
                modifier = Modifier.fillMaxWidth().weight(1f),
                minLines = 8
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { exportLauncher.launch("${doc.title}.txt") },
                    modifier = Modifier.weight(1f)
                ) { Text("Simpan .txt") }
                OutlinedButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, doc.title)
                            putExtra(Intent.EXTRA_TEXT, doc.content)
                        }
                        context.startActivity(Intent.createChooser(send, "Bagikan melalui"))
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Bagikan") }
            }
            Button(
                onClick = { viewModel.delete(doc) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Hapus dokumen") }
        }
    }
}

private fun displayName(uri: Uri, context: Context): String {
    var name = "dokumen.txt"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && index >= 0) {
            name = cursor.getString(index)
        }
    }
    return name
}

private fun Long.formatDateTime(): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id")).format(Date(this))
