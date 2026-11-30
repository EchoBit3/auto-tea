package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.auth.UserProfileRepository
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.ui.RoverLinkApp
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.RoverLinkTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Single-activity Compose entry point enforcing Google Sign-In authentication gating
 * before instantiating RoverLink cockpit screens or ViewModels.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            RoverAuthGate(
                onKeepScreenOnChanged = { keepOn ->
                    if (keepOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                },
                onDarkModeChanged = { isDark ->
                    val style = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
            )
        }
    }
}

@Composable
private fun RoverAuthGate(
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profileRepository = remember(context) { UserProfileRepository(context) }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        RoverLinkTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { /* AuthStateListener emits updated FirebaseUser */ })
        }
    } else {
        val fallbackName = stringResource(R.string.auth_operator_fallback)
        val displayName = user.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackName

        LaunchedEffect(user.uid) {
            profileRepository.syncSignedInProfile(user)
        }

        key(user.uid) {
            RoverLinkApp(
                currentUserId = user.uid,
                userDisplayName = displayName,
                userEmail = user.email,
                onSignOut = { onBeforeSignOut ->
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onBeforeSignOut = onBeforeSignOut
                    )
                },
                onKeepScreenOnChanged = onKeepScreenOnChanged,
                onDarkModeChanged = onDarkModeChanged
            )
        }
    }
}
