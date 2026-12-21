package com.maden.office.ui.documents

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
import androidx.compose.ui.unit.dp
import com.maden.office.data.DocumentEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(viewModel: DocumentsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val selected = state.items.firstOrNull { it.id == state.selectedId }

    if (selected == null) {
        DocumentListScreen(state, viewModel, modifier)
    } else {
        DocumentDetailScreen(selected, viewModel, modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentListScreen(
    state: DocUiState,
    viewModel: DocumentsViewModel,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Maden Office") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.openAddDialog(true) }) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        }
    ) { padding ->
        if (state.items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada dokumen. Tekan + untuk membuat.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.items, key = { it.id }) { doc ->
                    Card(
                        onClick = { viewModel.open(doc.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(doc.title, style = MaterialTheme.typography.titleMedium)
                            Text(doc.kind, style = MaterialTheme.typography.bodySmall)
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
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(doc.title) },
                navigationIcon = {
                    TextButton(onClick = viewModel::back) { Text("‹ Kembali") }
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
            Text(doc.kind, style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = doc.content,
                onValueChange = { viewModel.updateContent(doc.id, it) },
                label = { Text("Isi dokumen") },
                modifier = Modifier.fillMaxWidth().weight(1f),
                minLines = 8
            )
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
