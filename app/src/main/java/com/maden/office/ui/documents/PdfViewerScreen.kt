package com.maden.office.ui.documents

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.maden.office.ui.theme.OnlyofficeBlue
import com.maden.office.ui.theme.OnlyofficeTeal
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

private const val MAX_PDF_PAGES = 18
private const val MAX_PAGE_WIDTH = 720
private const val MAX_PAGE_HEIGHT = 960

@Composable
fun PdfViewerScreen(path: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val pages = remember { mutableStateListOf<Bitmap>() }
    var error by remember { mutableStateOf<String?>(null) }
    var rendering by remember { mutableStateOf(true) }

    DisposableEffect(path) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val job = scope.launch {
            val rendered = runCatching { renderPdf(path) }
            withContext(Dispatchers.Main) {
                pages.forEach { runCatching { it.recycle() } }
                pages.clear()
                rendered.onSuccess { pages.addAll(it) }
                error = rendered.exceptionOrNull()?.let {
                    "PDF tidak bisa dibuka (${it.javaClass.simpleName}). Berkas mungkin rusak atau terlindungi kata sandi."
                }
                rendering = false
            }
        }
        onDispose {
            job.cancel()
            pages.forEach { runCatching { it.recycle() } }
            pages.clear()
        }
    }

    Scaffold(modifier = modifier, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            androidx.compose.foundation.layout.Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(OnlyofficeBlue, OnlyofficeTeal)))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, "Kembali", tint = Color.White)
                }
                Text("PDF Viewer", Modifier.fillMaxWidth().weight(1f), color = Color.White)
            }

            when {
                rendering -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Memuat PDF…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        error.orEmpty(),
                        Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                pages.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("PDF kosong atau berkas tidak tersedia.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                else -> LazyColumn(
                    Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(pages, key = { index, _ -> index }) { _, bitmap ->
                        AndroidView(
                            factory = { ctx ->
                                ImageView(ctx).apply {
                                    scaleType = ImageView.ScaleType.FIT_CENTER
                                    setImageBitmap(bitmap)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            onRelease = { it.setImageBitmap(null) }
                        )
                    }
                    if (pages.size >= MAX_PDF_PAGES) {
                        item {
                            Text(
                                "Halaman berikutnya tidak dirender agar aplikasi tidak kehabisan memori.",
                                Modifier.fillMaxWidth().padding(8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun renderPdf(path: String): List<Bitmap> = withContext(Dispatchers.IO) {
    val file = File(path)
    if (!file.exists()) throw IllegalStateException("MissingPdf")

    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
        PdfRenderer(fd).use { renderer ->
            val count = min(renderer.pageCount, MAX_PDF_PAGES).coerceAtLeast(0)
            val out = ArrayList<Bitmap>(count)
            repeat(count) { index ->
                renderer.openPage(index).use { page ->
                    val scale = minOf(
                        MAX_PAGE_WIDTH / page.width.toFloat(),
                        MAX_PAGE_HEIGHT / page.height.toFloat(),
                        1.25f
                    ).coerceAtLeast(0.1f)
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    out += bitmap
                }
            }
            out
        }
    }
}
