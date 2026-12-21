package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.SecureCredentialStore
import com.example.data.StudyHubDatabase
import com.example.data.StudySiteRepository
import com.example.data.UserPreferences
import com.example.ui.StudyHubScreen
import com.example.ui.StudyHubViewModel
import com.example.ui.StudyHubViewModelFactory
import com.example.ui.theme.StudyHubTheme

class MainActivity : ComponentActivity() {
    private val viewModel: StudyHubViewModel by viewModels {
        val database = StudyHubDatabase.getInstance(applicationContext)
        val userPrefs = UserPreferences(applicationContext)
        val credentialVault = SecureCredentialStore(applicationContext)
        StudyHubViewModelFactory(
            repository = StudySiteRepository(database.studySiteDao()),
            userPreferences = userPrefs,
            credentialVault = credentialVault
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudyHubTheme {
                StudyHubScreen(viewModel = viewModel)
            }
        }
    }
}
