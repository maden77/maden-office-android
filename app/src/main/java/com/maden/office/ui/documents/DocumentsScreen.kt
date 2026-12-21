package com.maden.office.ui.documents

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.History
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maden.office.data.DocumentEntity
import com.maden.office.data.FolderEntity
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

private data class MenuAction(
    val label: String,
    val icon: ImageVector? = null,
    val danger: Boolean = false,
    val onClick: () -> Unit
)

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
    var pendingExport by remember { mutableStateOf<DocumentEntity?>(null) }
    var renameDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var moveDoc by remember { mutableStateOf<DocumentEntity?>(null) }

    val openFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri)
            val title = displayName(uri, context).substringBeforeLast('.')
            when {
                mime == "application/pdf" -> runCatching { viewModel.importPdf(context, uri, title) }
                mime == "text/csv" || mime?.endsWith("csv", true) == true ->
                    viewModel.importSheet(title, runCatching { openText(uri, context) }.getOrDefault(""))
                mime?.contains("wordprocessingml", true) == true -> {
                    val text = runCatching {
                        context.contentResolver.openInputStream(uri)?.use { OfficeTextReader.readDocx(it) }
                    }.getOrNull().orEmpty()
                    viewModel.importOfficeText("DOCX", title, text)
                }
                mime?.contains("spreadsheetml", true) == true -> {
                    val text = runCatching {
                        context.contentResolver.openInputStream(uri)?.use { OfficeTextReader.readXlsx(it) }
                    }.getOrNull().orEmpty()
                    viewModel.importOfficeText("XLSX", title, text)
                }
                else -> viewModel.importDocument(title, runCatching { openText(uri, context) }.getOrDefault(""), "TXT")
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        pendingExport?.let { doc ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.bufferedWriter().write(doc.content)
                    }
                }
            }
        }
        pendingExport = null
    }

    val shown = items.filter { chip == "Semua" || it.kind.equals(chip, true) }
    val rootDocs = state.items.filter { it.folderId == null }
    val folderDocs = state.items.filter { it.folderId == state.currentFolderId }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = OnlyofficeBlue) {
                NavigationBarItem(
                    selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.History, null) },
                    label = { Text("Terbaru") }, colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.Folder, null) },
                    label = { Text("Folder") }, colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 2, onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Star, null) },
                    label = { Text("Favorit") }, colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 3, onClick = { tab = 3 },
                    icon = { Icon(Icons.Filled.Delete, null) },
                    label = { Text("Sampah") }, colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 4, onClick = { tab = 4 },
                    icon = { Icon(Icons.Filled.Settings, null) },
                    label = { Text("Pengaturan") }, colors = navColors()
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
                onCreateFolder = { viewModel.openFolderDialog(true) },
                onOpenFile = {
                    openFileLauncher.launch(
                        arrayOf(
                            "text/plain", "text/markdown", "text/csv", "application/pdf",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*"
                        )
                    )
                }
            )

            when (tab) {
                1 -> FolderBrowser(
                    folders = state.folders,
                    rootDocs = rootDocs,
                    folderDocs = folderDocs,
                    currentFolderId = state.currentFolderId,
                    onOpenFolder = viewModel::openFolder,
                    onCloseFolder = viewModel::closeFolder,
                    onDeleteFolder = viewModel::deleteFolder,
                    onOpen = { viewModel.open(it.id) },
                    actions = { doc ->
                        activeActions(
                            doc = doc,
                            onOpen = { viewModel.open(doc.id) },
                            onToggleFav = { viewModel.toggleFavorite(doc) },
                            onShare = { shareDoc(context, doc) },
                            onExport = { pendingExport = doc; exportLauncher.launch("${doc.title}.txt") },
                            onTrash = { viewModel.delete(doc) },
                            onRename = { renameDoc = doc },
                            onDuplicate = { viewModel.duplicate(doc) },
                            onMove = { moveDoc = doc }
                        )
                    }
                )
                2 -> SimpleList(
                    title = "Favorit",
                    docs = state.favorites,
                    emptyText = "Belum ada dokumen berbintang. Tekan bintang pada daftar dokumen.",
                    onOpen = { viewModel.open(it.id) },
                    actions = { doc ->
                        listOf(
                            MenuAction("Buka") { viewModel.open(doc.id) },
                            MenuAction("Hapus bintang", Icons.Filled.Star) { viewModel.toggleFavorite(doc) },
                            MenuAction("Pindah ke Sampah", Icons.Filled.Delete, danger = true) { viewModel.delete(doc) }
                        )
                    }
                )
                3 -> SimpleList(
                    title = "Sampah",
                    docs = state.trashed,
                    emptyText = "Sampah kosong. Dokumen yang dihapus ada di sini.",
                    onOpen = {},
                    actions = { doc ->
                        listOf(
                            MenuAction("Pulihkan", Icons.Filled.CreateNewFolder) { viewModel.restore(doc) },
                            MenuAction("Hapus permanen", Icons.Filled.Delete, danger = true) { viewModel.purge(doc) }
                        )
                    }
                )
                4 -> SettingsPanel(
                    darkTheme = darkTheme,
                    onToggleDark = onToggleDark,
                    docCount = state.items.size,
                    folderCount = state.folders.size,
                    onOpenFile = {
                        openFileLauncher.launch(arrayOf("text/plain", "text/csv", "application/pdf", "*/*"))
                    },
                    onSendCrashLog = { sendCrashLog(context) }
                )
                else -> SimpleList(
                    title = "Terbaru",
                    docs = shown,
                    emptyText = if (query.isBlank()) "Belum ada dokumen. Tekan tombol oranye “Baru”." else "Tidak ada hasil untuk \"$query\".",
                    onOpen = { viewModel.open(it.id) },
                    actions = { doc ->
                        activeActions(
                            doc = doc,
                            onOpen = { viewModel.open(doc.id) },
                            onToggleFav = { viewModel.toggleFavorite(doc) },
                            onShare = { shareDoc(context, doc) },
                            onExport = { pendingExport = doc; exportLauncher.launch("${doc.title}.txt") },
                            onTrash = { viewModel.delete(doc) },
                            onRename = { renameDoc = doc },
                            onDuplicate = { viewModel.duplicate(doc) },
                            onMove = { moveDoc = doc }
                        )
                    }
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
    if (state.showFolderDialog) {
        FolderNameDialog(
            onDismiss = { viewModel.openFolderDialog(false) },
            onCreate = { viewModel.createFolder(it) }
        )
    }
    renameDoc?.let { doc ->
        RenameDialog(
            initial = doc.title,
            onDismiss = { renameDoc = null },
            onRename = { viewModel.rename(doc, it); renameDoc = null }
        )
    }
    moveDoc?.let { doc ->
        MoveDialog(
            folders = state.folders,
            currentFolderId = doc.folderId,
            onDismiss = { moveDoc = null },
            onPick = { folderId -> viewModel.moveToFolder(doc, folderId); moveDoc = null }
        )
    }
}

private fun activeActions(
    doc: DocumentEntity,
    onOpen: () -> Unit,
    onToggleFav: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onTrash: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onMove: () -> Unit
) = listOf(
    MenuAction("Buka") { onOpen() },
    MenuAction(
        if (doc.favorite) "Hapus bintang" else "Tandai favorit",
        Icons.Filled.Star
    ) { onToggleFav() },
    MenuAction("Bagikan") { onShare() },
    MenuAction("Simpan .txt", Icons.Filled.Save) { onExport() },
    MenuAction("Duplikat", Icons.Filled.ContentCopy) { onDuplicate() },
    MenuAction("Ganti nama", Icons.Filled.Edit) { onRename() },
    MenuAction("Pindah ke folder", Icons.Filled.DriveFileMove) { onMove() },
    MenuAction("Pindah ke Sampah", Icons.Filled.Delete, danger = true) { onTrash() }
)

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
    onCreateFolder: () -> Unit,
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
                Modifier.size(52.dp).clip(CircleShape).background(OnlyofficeOrange),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Star, null, tint = Color.White)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Halo, Maden", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                Text(todayLabel(), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
            }
            IconButton(onCreateFolder) { Icon(Icons.Filled.CreateNewFolder, "Folder baru", tint = Color.White) }
            IconButton(onOpenFile) { Icon(Icons.Filled.FolderOpen, "Buka file", tint = Color.White) }
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Dokumen", total.toString(), Modifier.weight(1f))
            StatCard("Format", formats.toString(), Modifier.weight(1f))
            StatCard("Penyimpanan", "Lokal", Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        Surface(shape = MaterialTheme.shapes.large, color = Color.White, tonalElevation = 2.dp) {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                placeholder = { Text("Cari judul atau isi dokumen") },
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
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Semua", "DOCX", "XLSX", "PPTX", "PDF", "SHEET", "SLIDE", "TXT").forEach { k ->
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
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = Color.White.copy(alpha = 0.14f), contentColor = Color.White) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun FolderBrowser(
    folders: List<FolderEntity>,
    rootDocs: List<DocumentEntity>,
    folderDocs: List<DocumentEntity>,
    currentFolderId: Long?,
    onOpenFolder: (Long?) -> Unit,
    onCloseFolder: () -> Unit,
    onDeleteFolder: (FolderEntity) -> Unit,
    onOpen: (DocumentEntity) -> Unit,
    actions: (DocumentEntity) -> List<MenuAction>
) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (currentFolderId == null) {
            item { SectionLabel("Folder (${folders.size})") }
            items(folders, key = { "folder-${it.id}" }) { folder ->
                Card(
                    onClick = { onOpenFolder(folder.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Folder, null, tint = OnlyofficeBlue)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(folder.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${folderDocsIn(folders, folder, rootDocs + folderDocs)} dokumen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteFolder(folder) }) {
                            Icon(Icons.Filled.Delete, "Hapus folder", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item { SectionLabel("Dokumen tanpa folder") }
            val docs = rootDocs
            if (docs.isEmpty()) {
                item { EmptyNote("Belum ada dokumen di root.") }
            }
            items(docs, key = { "doc-${it.id}" }) { doc -> DocRow(doc, actions(doc)) { onOpen(doc) } }
        } else {
            item {
                TextButton(onClick = onCloseFolder) {
                    Icon(Icons.Filled.Folder, null); Spacer(Modifier.width(6.dp)); Text("← Semua folder")
                }
            }
            if (folderDocs.isEmpty()) {
                item { EmptyNote("Folder ini kosong. Tekan “Baru” untuk membuat dokumen.") }
            }
            items(folderDocs, key = { "doc-${it.id}" }) { doc -> DocRow(doc, actions(doc)) { onOpen(doc) } }
        }
    }
}

private fun folderDocsIn(folders: List<FolderEntity>, folder: FolderEntity, docs: List<DocumentEntity>) =
    docs.count { it.folderId == folder.id }

@Composable
private fun SimpleList(
    title: String,
    docs: List<DocumentEntity>,
    emptyText: String,
    onOpen: (DocumentEntity) -> Unit,
    actions: (DocumentEntity) -> List<MenuAction>
) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionLabel("$title (${docs.size})") }
        if (docs.isEmpty()) {
            item { EmptyNote(emptyText) }
        }
        items(docs, key = { "doc-${it.id}" }) { doc -> DocRow(doc, actions(doc), { onOpen(doc) }) }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun EmptyNote(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Text(text, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DocRow(
    doc: DocumentEntity,
    actions: List<MenuAction>,
    onOpen: () -> Unit
) {
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FileBadge(doc.kind)
            Column(Modifier.weight(1f)) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${doc.kind} · ${doc.updatedAt.formatDateTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Box {
                var menuOpen by remember { mutableStateOf(false) }
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, "Lainnya", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    actions.forEach { action ->
                        DropdownMenuItem(
                            text = { Text(action.label, color = if (action.danger) MaterialTheme.colorScheme.error else Color.Unspecified) },
                            leadingIcon = action.icon?.let { { Icon(it, null) } },
                            onClick = { menuOpen = false; action.onClick() }
                        )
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
        "SHEET" -> Color(0xFF107C41) to "S"
        "SLIDE" -> Color(0xFF7B3FB9) to "L"
        else -> Color(0xFF5A6B7B) to "T"
    }
    Box(Modifier.size(42.dp).background(background, MaterialTheme.shapes.small), contentAlignment = Alignment.Center) {
        Text(letter, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingsPanel(
    darkTheme: Boolean,
    onToggleDark: () -> Unit,
    docCount: Int,
    folderCount: Int,
    onOpenFile: () -> Unit,
    onSendCrashLog: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Pengaturan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Maden Office", fontWeight = FontWeight.SemiBold)
                Text("$docCount dokumen · $folderCount folder tersimpan lokal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Mode gelap", style = MaterialTheme.typography.titleSmall)
                Switch(checked = darkTheme, onCheckedChange = { onToggleDark() })
            }
        }
        OutlinedButton(onClick = onOpenFile, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Edit, null); Spacer(Modifier.width(8.dp)); Text("Buka file .txt / .csv / .pdf")
        }
        OutlinedButton(onClick = onSendCrashLog, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Settings, null); Spacer(Modifier.width(8.dp)); Text("Kirim log crash terakhir")
        }
        Text(
            "APK debug dan AAB rilis dibangun oleh GitHub Actions. AAB produksi perlu keystore di repository Secrets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AddDocumentDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("DOCX") }
    val kinds = listOf("DOCX", "XLSX", "PPTX", "SHEET", "SLIDE")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dokumen Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Jenis dokumen", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        confirmButton = { TextButton(onClick = { onAdd(title.ifBlank { "Tanpa Judul" }, kind) }) { Text("Buat", color = OnlyofficeBlue, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun FolderNameDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Folder Baru") },
        text = { OutlinedTextField(name, { name = it }, label = { Text("Nama folder") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name.trim()) },
                enabled = name.isNotBlank()
            ) { Text("Buat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun RenameDialog(initial: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ganti Nama") },
        text = { OutlinedTextField(name, { name = it }, label = { Text("Judul baru") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { onRename(name) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun MoveDialog(
    folders: List<FolderEntity>,
    currentFolderId: Long?,
    onDismiss: () -> Unit,
    onPick: (Long?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pindahkan ke Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onPick(null) }) { Text("Tanpa folder" + if (currentFolderId == null) " ✓" else "") }
                folders.forEach { folder ->
                    TextButton(onClick = { onPick(folder.id) }) {
                        Icon(Icons.Filled.Folder, null); Spacer(Modifier.width(8.dp))
                        Text(folder.name + if (folder.id == currentFolderId) " ✓" else "")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

private fun shareDoc(context: Context, doc: DocumentEntity) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, doc.title)
        putExtra(Intent.EXTRA_TEXT, doc.content)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, "Bagikan melalui"))
    }
}

private fun sendCrashLog(context: Context) {
    val file = File(context.filesDir, "crash-log.txt")
    if (!file.exists()) return
    runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Maden Office crash log")
            putExtra(Intent.EXTRA_TEXT, file.readText().take(20_000))
        }
        context.startActivity(Intent.createChooser(send, "Kirim log crash"))
    }
}

private const val MAX_IMPORTED_TEXT_CHARS = 200_000

private fun openText(uri: Uri, context: Context): String = runCatching {
    context.contentResolver.openInputStream(uri)?.use { input ->
        input.bufferedReader().use { it.readText().take(MAX_IMPORTED_TEXT_CHARS) }
    }.orEmpty()
}.getOrDefault("")

private fun displayName(uri: Uri, context: Context): String = runCatching {
    var name = "dokumen.txt"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && index >= 0) name = cursor.getString(index)
    }
    name
}.getOrDefault("dokumen")

private fun todayLabel(): String =
    SimpleDateFormat("EEEE, d MMM yyyy", Locale("id")).format(Date())

private fun Long.formatDateTime(): String =
    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id")).format(Date(this))
