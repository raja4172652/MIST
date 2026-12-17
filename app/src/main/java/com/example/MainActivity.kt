package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.data.repository.FirestoreRepository
import com.example.ui.MainAppShell
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOut
import com.example.ui.theme.ArthaTheme
import com.example.ui.viewmodel.AiDeskViewModel
import com.example.ui.viewmodel.MarketViewModel
import com.example.ui.viewmodel.TradingWorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            ArthaTheme {
                val currentUser by remember { Firebase.auth.authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
                val credentialManager = remember { CredentialManager.create(this@MainActivity) }
                val appScope = rememberCoroutineScope()

                val activeUser = currentUser
                if (activeUser == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    key(activeUser.uid) {
                        val marketVm: MarketViewModel = viewModel(
                            key = "market_${activeUser.uid}"
                        )
                        val aiDeskVm: AiDeskViewModel = viewModel(
                            key = "ai_desk_${activeUser.uid}"
                        )
                        val workspaceVm: TradingWorkspaceViewModel = viewModel(
                            key = "workspace_${activeUser.uid}",
                            factory = viewModelFactory {
                                initializer {
                                    TradingWorkspaceViewModel(
                                        firestoreRepository = FirestoreRepository(applicationContext),
                                        currentUserId = activeUser.uid,
                                        userDisplayName = activeUser.displayName ?: "",
                                        userEmail = activeUser.email ?: ""
                                    )
                                }
                            }
                        )

                        MainAppShell(
                            marketViewModel = marketVm,
                            aiDeskViewModel = aiDeskVm,
                            workspaceViewModel = workspaceVm,
                            onSignOut = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = appScope
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
