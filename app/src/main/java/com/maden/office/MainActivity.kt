package com.maden.office

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.maden.office.data.Injection
import com.maden.office.ui.SplashScreen
import com.maden.office.ui.documents.DocumentsScreen
import com.maden.office.ui.documents.DocumentsViewModel
import com.maden.office.ui.theme.MadenOfficeTheme
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: DocumentsViewModel by viewModels {
        DocumentsViewModel.Factory(Injection.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger()
        Injection.init(applicationContext)
        setContent {
            var darkTheme by rememberSaveable { mutableStateOf(false) }
            var showSplash by rememberSaveable { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(1500)
                showSplash = false
            }

            MadenOfficeTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (showSplash) {
                        SplashScreen()
                    } else {
                        DocumentsScreen(
                            viewModel = viewModel,
                            darkTheme = darkTheme,
                            onToggleDark = { darkTheme = !darkTheme }
                        )
                    }
                }
            }
        }
    }

    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val writer = StringWriter()
                throwable.printStackTrace(PrintWriter(writer))
                File(filesDir, "crash-log.txt").writeText(writer.toString())
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
