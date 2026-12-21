package com.maden.office.ui.documents

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maden.office.data.DocumentEntity
import com.maden.office.data.MarkdownText
import com.maden.office.ui.theme.OnlyofficeBlue
import com.maden.office.ui.theme.OnlyofficeTeal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DocumentDetailScreen(doc: DocumentEntity, viewModel: DocumentsViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var preview by rememberSaveable { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<DocumentEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        pendingExport?.let { current ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.bufferedWriter().write(current.content)
                    }
                }
            }
        }
        pendingExport = null
    }

    Scaffold(modifier = modifier, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(OnlyofficeBlue, OnlyofficeTeal)))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                IconButton(onClick = viewModel::back) {
                    Icon(Icons.Filled.ArrowBack, "Kembali", tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text(doc.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(
                        "${doc.kind} · diubah ${doc.updatedAt.formatDateTime()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                TextButton(onClick = { preview = !preview }) {
                    Text(if (preview) "Edit" else "Pratinjau", color = Color.White)
                }
                IconButton(onClick = { shareDoc(context, doc) }) {
                    Icon(Icons.Filled.Share, "Bagikan", tint = Color.White)
                }
            }

            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (preview) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            MarkdownText.render(doc.content),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                        )
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormatButton("B") { viewModel.updateContent(doc.id, MarkdownText.toggleWrap(doc.content, "**")) }
                        FormatButton("I") { viewModel.updateContent(doc.id, MarkdownText.toggleWrap(doc.content, "*")) }
                        FormatButton("U") { viewModel.updateContent(doc.id, MarkdownText.toggleWrap(doc.content, "__")) }
                        FormatButton("H1") { viewModel.updateContent(doc.id, MarkdownText.toggleHeading(doc.content, "# ")) }
                        FormatButton("H2") { viewModel.updateContent(doc.id, MarkdownText.toggleHeading(doc.content, "## ")) }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = doc.content,
                            onValueChange = { viewModel.updateContent(doc.id, it) },
                            label = { Text("Isi dokumen (mendukung **tebal**, *miring*, __garis__, # judul)") },
                            minLines = 10,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { pendingExport = doc; exportLauncher.launch("${doc.title}.txt") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Save, null); Spacer(Modifier.width(6.dp)); Text("Simpan .txt")
                    }
                    OutlinedButton(
                        onClick = { shareDoc(context, doc) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, null); Spacer(Modifier.width(6.dp)); Text("Bagikan")
                    }
                }
                TextButton(
                    onClick = { viewModel.delete(doc) },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Delete, null); Spacer(Modifier.width(6.dp)); Text("Pindahkan ke Sampah")
                }
            }
        }
    }
}

@Composable
private fun FormatButton(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(label, fontWeight = FontWeight.Bold) }
}

private fun shareDoc(context: Context, doc: DocumentEntity) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, doc.title)
        putExtra(Intent.EXTRA_TEXT, doc.content)
    }
    context.startActivity(Intent.createChooser(send, "Bagikan melalui"))
}

private fun Long.formatDateTime(): String =
    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id")).format(Date(this))
