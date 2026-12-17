package com.example

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.CloudSyncRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.navigation.VibeAuraRoot
import com.example.ui.theme.VibeAuraTheme
import com.example.ui.viewmodel.VibeAuraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                VibeAuraAppEntry()
            }
        }
    }
}

@Composable
fun VibeAuraAppEntry() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("vibe_aura_prefs", Context.MODE_PRIVATE)
    }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isGuestMode by remember { mutableStateOf(prefs.getBoolean("guest_mode", false)) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null && !isGuestMode) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isGuestMode = false
                    prefs.edit().putBoolean("guest_mode", false).apply()
                },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null && !isGuestMode) {
        VibeAuraTheme {
            AuthScreen(
                onAuthSuccess = {
                    isGuestMode = false
                    prefs.edit().putBoolean("guest_mode", false).apply()
                },
                onContinueAsGuest = {
                    isGuestMode = true
                    prefs.edit().putBoolean("guest_mode", true).apply()
                }
            )
        }
    } else {
        val uid = user?.uid?.takeIf { it.isNotBlank() }
        val sessionKey = if (uid != null) "user_$uid" else "guest"
        key(sessionKey) {
            val viewModel: VibeAuraViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as VibeAuraApp
                        val cloudRepo = if (uid != null) {
                            val databaseId = app.getString(R.string.firestore_database_id)
                            CloudSyncRepository(FirebaseFirestore.getInstance(databaseId))
                        } else null
                        VibeAuraViewModel(
                            appContext = app,
                            repository = app.repository,
                            playbackController = app.playbackController,
                            cloudSyncRepository = cloudRepo,
                            currentUserId = uid,
                            userDisplayName = user?.displayName,
                            userEmail = user?.email,
                            isGuestMode = uid == null
                        )
                    }
                }
            )

            VibeAuraRoot(
                viewModel = viewModel,
                onGoogleSignInCompleted = {
                    isGuestMode = false
                    prefs.edit().putBoolean("guest_mode", false).apply()
                },
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        isGuestMode = false
                        prefs.edit().putBoolean("guest_mode", false).apply()
                    }
                },
                onSwitchToGuest = {
                    signOutUser(credentialManager, scope) {
                        isGuestMode = true
                        prefs.edit().putBoolean("guest_mode", true).apply()
                    }
                }
            )
        }
    }
}
