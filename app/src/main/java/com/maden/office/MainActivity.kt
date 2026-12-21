package com.maden.office

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.maden.office.data.Injection
import com.maden.office.ui.documents.DocumentsScreen
import com.maden.office.ui.documents.DocumentsViewModel
import com.maden.office.ui.theme.MadenOfficeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DocumentsViewModel by viewModels {
        DocumentsViewModel.Factory(Injection.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        Injection.init(applicationContext)
        super.onCreate(savedInstanceState)
        setContent {
            MadenOfficeTheme {
                DocumentsScreen(viewModel = viewModel)
            }
        }
    }
}
