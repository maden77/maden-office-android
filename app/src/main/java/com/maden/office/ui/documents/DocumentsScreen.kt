package com.maden.office.ui.documents

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maden.office.data.DocumentEntity
import com.maden.office.data.OfficeTextReader
import com.maden.office.ui.theme.OnlyofficeBlue
import com.maden.office.ui.theme.OnlyofficeOrange
import com.maden.office.ui.theme.OnlyofficeTeal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DocumentsScreen(
    viewModel: DocumentsViewModel,
    darkTheme: Boolean,
    onToggleDark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val selected = state.items.firstOrNull { it.id == state.selectedId }

    when {
        selected == null -> HomeScreen(viewModel, darkTheme, onToggleDark, modifier)
        selected.kind == "SHEET" -> SheetEditorScreen(selected, viewModel, modifier)
        selected.kind == "SLIDE" -> SlidesScreen(selected, viewModel, modifier)
        selected.kind == "PDF" -> PdfViewerScreen(selected.content, viewModel::back, modifier)
        else -> DocumentDetailScreen(selected, viewModel, modifier)
    }
}

@Composable
private fun HomeScreen(
    viewModel: DocumentsViewModel,
    darkTheme: Boolean,
    onToggleDark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val query by viewModel.query.collectAsState()
    val items by viewModel.filteredItems.collectAsState()
    val context = LocalContext.current

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var chip by rememberSaveable { mutableStateOf("Semua") }
    var grid by rememberSaveable { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<DocumentEntity?>(null) }
    var pendingExport by remember { mutableStateOf<DocumentEntity?>(null) }

    val openFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri)
            val title = displayName(uri, context).substringBeforeLast('.')
            when {
                mime == "application/pdf" -> viewModel.importPdf(context, uri, title)
                mime == "text/csv" || mime?.endsWith("csv", true) == true ->
                    viewModel.importSheet(title, openText(uri, context))
                mime?.contains("wordprocessingml", true) == true -> {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.use { OfficeTextReader.readDocx(it) }.orEmpty()
                    viewModel.importOfficeText("DOCX", title, text)
                }
                mime?.contains("spreadsheetml", true) == true -> {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.use { OfficeTextReader.readXlsx(it) }.orEmpty()
                    viewModel.importOfficeText("XLSX", title, text)
                }
                else -> viewModel.importDocument(title, openText(uri, context), "TXT")
            }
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

    val shown = items.filter { chip == "Semua" || it.kind.equals(chip, ignoreCase = true) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = OnlyofficeBlue) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.History, null) },
                    label = { Text("Terbaru") },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.Smartphone, null) },
                    label = { Text("Perangkat") },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Settings, null) },
                    label = { Text("Pengaturan") },
                    colors = navColors()
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openAddDialog(true) },
                containerColor = OnlyofficeOrange,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("Baru", fontWeight = FontWeight.SemiBold)
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Header(
                total = state.items.size,
                formats = state.items.map { it.kind }.distinct().size,
                query = query,
                onQuery = viewModel::setQuery,
                chip = chip,
                onChip = { chip = it },
                grid = grid,
                onToggleGrid = { grid = !grid },
                onOpenFile = {
                    openFileLauncher.launch(
                        arrayOf(
                            "text/plain", "text/markdown", "text/csv", "application/pdf",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "*/*"
                        )
                    )
                }
            )

            when (tab) {
                2 -> SettingsPanel(
                    darkTheme = darkTheme,
                    onToggleDark = onToggleDark,
                    docCount = state.items.size,
                    onOpenFile = {
                        openFileLauncher.launch(
                        arrayOf(
                            "text/plain", "text/markdown", "text/csv", "application/pdf",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "*/*"
                        )
                    )
                    }
                )
                else -> DocumentBody(
                    items = shown,
                    query = query,
                    grid = grid,
                    menuFor = menuFor,
                    onMenuChange = { menuFor = it },
                    onOpen = { viewModel.open(it.id) },
                    onShare = { shareDoc(context, it) },
                    onExport = { doc ->
                        pendingExport = doc
                        exportLauncher.launch("${doc.title}.txt")
                    },
                    onDelete = { viewModel.delete(it) },
                    onNew = { viewModel.openAddDialog(true) }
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
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Color.White,
    selectedTextColor = Color.White,
    indicatorColor = Color(0x33FFFFFF),
    unselectedIconColor = Color(0xB3FFFFFF),
    unselectedTextColor = Color(0xB3FFFFFF)
)

@Composable
private fun Header(
    total: Int,
    formats: Int,
    query: String,
    onQuery: (String) -> Unit,
    chip: String,
    onChip: (String) -> Unit,
    grid: Boolean,
    onToggleGrid: () -> Unit,
    onOpenFile: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(OnlyofficeBlue, OnlyofficeTeal)))
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(OnlyofficeOrange),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Description, null, tint = Color.White)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    "Halo, Maden",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    todayLabel(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Dokumen", total.toString(), Modifier.weight(1f))
            StatCard("Format", formats.toString(), Modifier.weight(1f))
            StatCard("Penyimpanan", "Lokal", Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            shape = MaterialTheme.shapes.large,
            color = Color.White,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) {
                            Icon(Icons.Filled.Clear, "Bersihkan")
                        }
                    }
                },
                placeholder = { Text("Cari judul atau isi dokumen", style = MaterialTheme.typography.bodyMedium) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Semua", "DOCX", "XLSX", "PPTX", "PDF", "TXT").forEach { k ->
                FilterChip(
                    selected = chip == k,
                    onClick = { onChip(k) },
                    label = { Text(k) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OnlyofficeOrange,
                        containerColor = Color.White.copy(alpha = 0.18f),
                        labelColor = Color.White,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Terbaru", style = MaterialTheme.typography.titleSmall, color = Color.White)
            IconButton(onClick = onToggleGrid) {
                Icon(
                    if (grid) Icons.Filled.ViewList else Icons.Filled.GridView,
                    "Ubah tampilan",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = Color.White.copy(alpha = 0.14f),
        contentColor = Color.White
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun DocumentBody(
    items: List<DocumentEntity>,
    query: String,
    grid: Boolean,
    menuFor: DocumentEntity?,
    onMenuChange: (DocumentEntity?) -> Unit,
    onOpen: (DocumentEntity) -> Unit,
    onShare: (DocumentEntity) -> Unit,
    onExport: (DocumentEntity) -> Unit,
    onDelete: (DocumentEntity) -> Unit,
    onNew: () -> Unit
) {
    if (items.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier.size(116.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Description, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                if (query.isBlank()) "Belum ada dokumen" else "Tidak ada hasil",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (query.isBlank()) "Tekan tombol oranye “Baru” atau ikon folder untuk membuka file .txt / .md."
                else "Coba kata kunci lain atau filter format yang berbeda.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            OutlinedButton(onClick = onNew) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Buat dokumen")
            }
        }
        return
    }

    if (!grid) {
        LazyColumn(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { it.id }) { doc ->
                DocumentRow(
                    doc = doc,
                    menuOpen = menuFor?.id == doc.id,
                    onMenuChange = onMenuChange,
                    onOpen = { onOpen(doc) },
                    onShare = { onShare(doc) },
                    onExport = { onExport(doc) },
                    onDelete = { onDelete(doc) }
                )
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            gridItems(items, key = { it.id }) { doc ->
                GridCard(
                    doc = doc,
                    menuOpen = menuFor?.id == doc.id,
                    onMenuChange = onMenuChange,
                    onOpen = { onOpen(doc) },
                    onShare = { onShare(doc) },
                    onExport = { onExport(doc) },
                    onDelete = { onDelete(doc) }
                )
            }
        }
    }
}

@Composable
private fun DocumentRow(
    doc: DocumentEntity,
    menuOpen: Boolean,
    onMenuChange: (DocumentEntity?) -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FileBadge(doc.kind)
            Column(Modifier.weight(1f)) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${doc.updatedAt.formatDateTime()} · ${doc.kind}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            RowMenu(menuOpen, onMenuChange, doc, onShare, onExport, onDelete)
        }
    }
}

@Composable
private fun GridCard(
    doc: DocumentEntity,
    menuOpen: Boolean,
    onMenuChange: (DocumentEntity?) -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FileBadge(doc.kind)
                RowMenu(menuOpen, onMenuChange, doc, onShare, onExport, onDelete, compact = true)
            }
            Spacer(Modifier.height(12.dp))
            Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text(
                doc.updatedAt.formatDateTime(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RowMenu(
    menuOpen: Boolean,
    onMenuChange: (DocumentEntity?) -> Unit,
    doc: DocumentEntity,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    compact: Boolean = false
) {
    Box {
        IconButton(onClick = { onMenuChange(doc) }) {
            Icon(Icons.Filled.MoreVert, "Lainnya", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenuChange(null) }) {
            DropdownMenuItem(text = { Text("Bagikan") }, leadingIcon = { Icon(Icons.Filled.Share, null) }, onClick = { onMenuChange(null); onShare() })
            DropdownMenuItem(text = { Text("Simpan .txt") }, leadingIcon = { Icon(Icons.Filled.Save, null) }, onClick = { onMenuChange(null); onExport() })
            DropdownMenuItem(
                text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = { onMenuChange(null); onDelete() }
            )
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
        "SHEET" -> Color(0xFF107C41) to "S"
        "SLIDE" -> Color(0xFF7B3FB9) to "L"
        else -> Color(0xFF5A6B7B) to "T"
    }
    Box(
        Modifier.size(42.dp).background(background, MaterialTheme.shapes.small),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingsPanel(
    darkTheme: Boolean,
    onToggleDark: () -> Unit,
    docCount: Int,
    onOpenFile: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Pengaturan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Maden Office", fontWeight = FontWeight.SemiBold)
                Text("Versi 1.0.0 · $docCount dokumen tersimpan lokal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DarkMode, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Mode gelap", style = MaterialTheme.typography.titleSmall)
                        Text("Tema malam yang nyaman dibaca", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Switch(checked = darkTheme, onCheckedChange = { onToggleDark() })
            }
        }
        OutlinedButton(onClick = onOpenFile, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.FolderOpen, null)
            Spacer(Modifier.width(8.dp))
            Text("Buka file .txt / .md")
        }
        Text(
            "APK debug dan AAB rilis dibangun otomatis oleh GitHub Actions. Tambahkan keystore di repository Secrets untuk menandatangani AAB produksi Play Store.",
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
    val kinds = listOf("DOCX", "XLSX", "PPTX", "PDF", "SHEET", "SLIDE")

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
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    kinds.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(k) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OnlyofficeBlue,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(title.ifBlank { "Tanpa Judul" }, kind) }) {
                Text("Buat", color = OnlyofficeBlue, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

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

    Scaffold(modifier = modifier, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(OnlyofficeBlue, OnlyofficeTeal)))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = viewModel::back) {
                        Icon(Icons.Filled.ArrowBack, "Kembali", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1)
                        Text(
                            "${doc.kind} · diubah ${doc.updatedAt.formatDateTime()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(onClick = { shareDoc(context, doc) }) {
                        Icon(Icons.Filled.Share, "Bagikan", tint = Color.White)
                    }
                }
            }

            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = doc.content,
                        onValueChange = { viewModel.updateContent(doc.id, it) },
                        label = { Text("Isi dokumen") },
                        minLines = 10,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            pendingExport = doc
                            exportLauncher.launch("${doc.title}.txt")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Save, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan .txt")
                    }
                    OutlinedButton(
                        onClick = { shareDoc(context, doc) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, null)
                        Spacer(Modifier.width(6.dp))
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
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus dokumen")
                }
            }
        }
    }
}

private fun shareDoc(context: Context, doc: DocumentEntity) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, doc.title)
        putExtra(Intent.EXTRA_TEXT, doc.content)
    }
    context.startActivity(Intent.createChooser(send, "Bagikan melalui"))
}

private fun openText(uri: Uri, context: Context): String =
    context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()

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

private fun todayLabel(): String =
    SimpleDateFormat("EEEE, d MMM yyyy", Locale("id")).format(Date())

private fun Long.formatDateTime(): String =
    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id")).format(Date(this))
