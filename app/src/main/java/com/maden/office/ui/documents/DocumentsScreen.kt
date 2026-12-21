package com.maden.office.ui.documents

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maden.office.data.DocumentEntity
import com.maden.office.ui.theme.OnlyofficeBlue
import com.maden.office.ui.theme.OnlyofficeBlueDark
import com.maden.office.ui.theme.OnlyofficeOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DocumentsScreen(viewModel: DocumentsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val selected = state.items.firstOrNull { it.id == state.selectedId }

    if (selected == null) {
        HomeScreen(viewModel, modifier)
    } else {
        DocumentDetailScreen(selected, viewModel, modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(viewModel: DocumentsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val query by viewModel.query.collectAsState()
    val items by viewModel.filteredItems.collectAsState()
    val context = LocalContext.current

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingExport by remember { mutableStateOf<DocumentEntity?>(null) }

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

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        pendingExport?.let { doc ->
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.bufferedWriter().write(doc.content)
                }
            }
        }
        pendingExport = null
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Dokumen", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menu")
                    }
                },
                actions = {
                    IconButton(onClick = { searchVisible = !searchVisible }) {
                        Icon(Icons.Filled.Search, contentDescription = "Cari")
                    }
                    IconButton(onClick = {
                        openFileLauncher.launch(arrayOf("text/plain", "text/markdown", "*/*"))
                    }) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = "Buka file")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OnlyofficeBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = OnlyofficeBlue) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.History, contentDescription = null) },
                    label = { Text("Terbaru") },
                    colors = onlyofficeNavColors()
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.Smartphone, contentDescription = null) },
                    label = { Text("Perangkat") },
                    colors = onlyofficeNavColors()
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text("Pengaturan") },
                    colors = onlyofficeNavColors()
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openAddDialog(true) },
                containerColor = OnlyofficeOrange,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Dokumen baru")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (searchVisible) {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::setQuery,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setQuery("") }) {
                                Icon(Icons.Filled.Clear, "Bersihkan")
                            }
                        }
                    },
                    placeholder = { Text("Cari judul atau isi dokumen") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            when (tab) {
                2 -> SettingsPanel(
                    docCount = state.items.size,
                    onOpenFile = {
                        openFileLauncher.launch(arrayOf("text/plain", "text/markdown", "*/*"))
                    }
                )
                else -> DocumentList(
                    items = items,
                    query = query,
                    onOpen = { viewModel.open(it.id) },
                    onShare = { shareDoc(context, it) },
                    onExport = { doc ->
                        pendingExport = doc
                        exportLauncher.launch("${doc.title}.txt")
                    },
                    onDelete = { viewModel.delete(it) },
                    menuFor = menuFor,
                    onMenuChange = { menuFor = it }
                )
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
private fun onlyofficeNavColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Color.White,
    selectedTextColor = Color.White,
    indicatorColor = Color(0x33FFFFFF),
    unselectedIconColor = Color(0xB3FFFFFF),
    unselectedTextColor = Color(0xB3FFFFFF)
)

@Composable
private fun DocumentList(
    items: List<DocumentEntity>,
    query: String,
    onOpen: (DocumentEntity) -> Unit,
    onShare: (DocumentEntity) -> Unit,
    onExport: (DocumentEntity) -> Unit,
    onDelete: (DocumentEntity) -> Unit,
    menuFor: DocumentEntity?,
    onMenuChange: (DocumentEntity?) -> Unit
) {
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                if (query.isBlank()) "Belum ada dokumen. Tekan + untuk membuat."
                else "Tidak ada hasil untuk \"$query\".",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Text(
                "Dokumen Saya",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }
        items(items, key = { it.id }) { doc ->
            Card(
                onClick = { onOpen(doc) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FileBadge(doc.kind)
                    Column(Modifier.weight(1f)) {
                        Text(
                            doc.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${doc.updatedAt.formatDateTime()} · ${doc.kind}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Box {
                        IconButton(onClick = { onMenuChange(doc) }) {
                            Icon(Icons.Filled.MoreVert, "Lainnya", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        DropdownMenu(
                            expanded = menuFor?.id == doc.id,
                            onDismissRequest = { onMenuChange(null) }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Buka") },
                                onClick = { onMenuChange(null); onOpen(doc) }
                            )
                            DropdownMenuItem(
                                text = { Text("Bagikan") },
                                onClick = { onMenuChange(null); onShare(doc) }
                            )
                            DropdownMenuItem(
                                text = { Text("Simpan sebagai .txt") },
                                leadingIcon = { Icon(Icons.Filled.Save, null) },
                                onClick = { onMenuChange(null); onExport(doc) }
                            )
                            DropdownMenuItem(
                                text = { Text("Hapus") },
                                leadingIcon = { Icon(Icons.Filled.Delete, null) },
                                onClick = { onMenuChange(null); onDelete(doc) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileBadge(kind: String) {
    val (background, letter) = when (kind.uppercase()) {
        "DOCX" -> Color(0xFF2B579A) to "W"
        "XLSX" -> Color(0xFF217346) to "X"
        "PPTX" -> Color(0xFFD24726) to "P"
        "PDF" -> Color(0xFFC0392B) to "F"
        else -> Color(0xFF5A6B7B) to "T"
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .background(background, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingsPanel(docCount: Int, onOpenFile: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pengaturan", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Maden Office", fontWeight = FontWeight.SemiBold)
                Text("Versi 1.0.0 · $docCount dokumen tersimpan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        OutlinedButton(onClick = onOpenFile, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.FolderOpen, null)
            Spacer(Modifier.size(8.dp))
            Text("Buka file .txt / .md")
        }
        Text(
            "APK debug dan AAB rilis dibangun otomatis lewat GitHub Actions. AAB rilis dapat ditandatangani keystore Play Store melalui repository Secrets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                Text("Jenis dokumen", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    kinds.forEach { k ->
                        TextButton(onClick = { kind = k }) {
                            Text(
                                k,
                                color = if (kind == k) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(title.ifBlank { "Tanpa Judul" }, kind) }) {
                Text("Buat", color = OnlyofficeBlue)
            }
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
    var pendingExport by remember { mutableStateOf<DocumentEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        pendingExport?.let { current ->
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.bufferedWriter().write(current.content)
                }
            }
        }
        pendingExport = null
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(doc.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = viewModel::back) {
                        Icon(Icons.Filled.ArrowBack, "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { shareDoc(context, doc) }) {
                        Icon(Icons.Filled.Share, "Bagikan")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = OnlyofficeBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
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
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = doc.content,
                onValueChange = { viewModel.updateContent(doc.id, it) },
                label = { Text("Isi dokumen") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                minLines = 8
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        pendingExport = doc
                        exportLauncher.launch("${doc.title}.txt")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Save, null)
                    Spacer(Modifier.size(8.dp))
                    Text("Simpan .txt")
                }
                OutlinedButton(
                    onClick = { shareDoc(context, doc) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, null)
                    Spacer(Modifier.size(8.dp))
                    Text("Bagikan")
                }
            }
            TextButton(
                onClick = { viewModel.delete(doc) },
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Delete, null)
                Spacer(Modifier.size(8.dp))
                Text("Hapus dokumen")
            }
        }
    }
}

private fun shareDoc(context: android.content.Context, doc: DocumentEntity) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, doc.title)
        putExtra(Intent.EXTRA_TEXT, doc.content)
    }
    context.startActivity(Intent.createChooser(send, "Bagikan melalui"))
}

private fun displayName(uri: Uri, context: android.content.Context): String {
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
    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id")).format(Date(this))
