package com.maden.office.ui.documents

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maden.office.data.DocumentEntity
import com.maden.office.data.SheetCsv
import com.maden.office.ui.theme.OnlyofficeBlue
import com.maden.office.ui.theme.OnlyofficeTeal
import java.util.Locale

@Composable
fun SheetEditorScreen(doc: DocumentEntity, viewModel: DocumentsViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val rows = remember(doc.content) { SheetCsv.parse(doc.content) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(200_000) }
            }.getOrNull().orEmpty()
            val name = runCatching { sheetDisplayName(uri, context).substringBeforeLast('.') }.getOrDefault("sheet")
            viewModel.importSheet(name, text)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(SheetCsv.write(rows).toByteArray())
                }
            }
        }
    }

    Scaffold(modifier = modifier, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(OnlyofficeBlue, OnlyofficeTeal)))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = viewModel::back) {
                    Icon(Icons.Filled.ArrowBack, "Kembali", tint = Color.White)
                }
                Text("Sheet · ${doc.title}", Modifier.weight(1f), color = Color.White, maxLines = 1)
                IconButton(onClick = { importLauncher.launch(arrayOf("text/csv", "text/plain", "*/*")) }) {
                    Icon(Icons.Filled.FileOpen, "Impor CSV", tint = Color.White)
                }
                IconButton(onClick = { exportLauncher.launch("${doc.title}.csv") }) {
                    Icon(Icons.Filled.Save, "Ekspor CSV", tint = Color.White)
                }
            }

            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.width(34.dp))
                    ('A'..'F').forEach { c ->
                        Text(
                            c.toString(),
                            Modifier.weight(1f).padding(4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                rows.forEachIndexed { r, _ ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            (r + 1).toString(),
                            Modifier.width(34.dp),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        rows[r].forEachIndexed { c, value ->
                            OutlinedTextField(
                                value = value,
                                onValueChange = { viewModel.updateSheetCell(doc, r, c, it) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                textStyle = MaterialTheme.typography.bodySmall,
                                singleLine = true
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetStat("Jumlah angka", SheetCsv.countNumbers(rows).toString())
                    SheetStat("Total", String.format(Locale("id"), "%.2f", SheetCsv.numericSum(rows)))
                    SheetStat("Rata-rata", String.format(Locale("id"), "%.2f", SheetCsv.numericAverage(rows)))
                }
            }
        }
    }
}

@Composable
private fun SheetStat(label: String, value: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun sheetDisplayName(uri: Uri, context: Context): String {
    var name = "sheet.csv"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && idx >= 0) name = cursor.getString(idx)
    }
    return name
}
