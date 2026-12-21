package com.maden.office.ui.documents

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.maden.office.data.DocumentEntity
import com.maden.office.data.SlidesCodec
import com.maden.office.ui.theme.OnlyofficeBlue
import com.maden.office.ui.theme.OnlyofficeTeal

@Composable
fun SlidesScreen(doc: DocumentEntity, viewModel: DocumentsViewModel, modifier: Modifier = Modifier) {
    val slides = remember(doc.content) { SlidesCodec.parse(doc.content) }
    val pagerState = rememberPagerState(pageCount = { slides.size })
    LaunchedEffect(slides.size) {
        if (slides.isNotEmpty() && pagerState.currentPage >= slides.size) {
            pagerState.scrollToPage(slides.size - 1)
        }
    }
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(SlidesCodec.toHtml(slides).toByteArray())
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
                Text(
                    "Slide ${pagerState.currentPage + 1} / ${slides.size}",
                    Modifier.weight(1f),
                    color = Color.White
                )
                IconButton(onClick = { viewModel.addSlide(doc) }) {
                    Icon(Icons.Filled.FileOpen, "Slide baru", tint = Color.White)
                }
                IconButton(onClick = { exportLauncher.launch("${doc.title}.html") }) {
                    Icon(Icons.Filled.Save, "Ekspor HTML", tint = Color.White)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                if (page in slides.indices) {
                    Card(
                        Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = slides[page].title,
                                onValueChange = { viewModel.updateSlide(doc, page, it, slides[page].body) },
                                label = { Text("Judul slide") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = slides[page].body,
                                onValueChange = { viewModel.updateSlide(doc, page, slides[page].title, it) },
                                label = { Text("Isi poin-poin") },
                                minLines = 8,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.deleteSlide(doc, page) },
                                enabled = slides.size > 1
                            ) {
                                Icon(Icons.Filled.Delete, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Hapus slide ini")
                            }
                        }
                    }
                }
            }
            Text(
                "Geser ke kiri/kanan untuk pindah slide",
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
