package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.export.BackupRestoreManager
import com.example.data.export.PdfExportHelper
import com.example.data.local.EduSphereDatabase
import com.example.data.repository.EduSphereRepository
import com.example.data.security.SecureCredentialVault
import com.example.data.security.SessionManager
import com.example.ui.EduSphereApp
import com.example.ui.viewmodel.EduSphereViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = EduSphereDatabase.getInstance(applicationContext)
        val sessionManager = SessionManager(applicationContext)
        val credentialVault = SecureCredentialVault(applicationContext)
        val backupManager = BackupRestoreManager(applicationContext, database)
        val pdfHelper = PdfExportHelper(applicationContext)
        val repository = EduSphereRepository(
            db = database,
            sessionManager = sessionManager,
            credentialVault = credentialVault,
            backupManager = backupManager
        )

        setContent {
            val viewModel: EduSphereViewModel = viewModel(
                factory = EduSphereViewModel.factory(repository, pdfHelper)
            )
            EduSphereApp(viewModel = viewModel)
        }
    }
}
