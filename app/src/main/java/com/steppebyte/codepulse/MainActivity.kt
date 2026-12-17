package com.steppebyte.codepulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.steppebyte.codepulse.ui.auth.AuthScreen
import com.steppebyte.codepulse.ui.auth.AuthViewModel
import com.steppebyte.codepulse.ui.main.MainAppScreen
import com.steppebyte.codepulse.ui.theme.CodePulseTheme
import com.steppebyte.codepulse.ui.theme.ThemePrefs
import io.github.jan.supabase.auth.status.SessionStatus

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themeMode by remember { mutableStateOf(ThemePrefs.load(this@MainActivity)) }

            CodePulseTheme(themeMode = themeMode) {
                val authViewModel: AuthViewModel = viewModel()
                val sessionStatus by authViewModel.sessionStatus.collectAsState()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (val status = sessionStatus) {
                        is SessionStatus.Initializing -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        is SessionStatus.Authenticated -> {
                            val userId = status.session.user?.id ?: "default"
                            MainAppScreen(
                                userId = userId,
                                onSignOut = { authViewModel.signOut() },
                                themeMode = themeMode,
                                onThemeModeChange = { mode ->
                                    themeMode = mode
                                    ThemePrefs.save(this@MainActivity, mode)
                                }
                            )
                        }

                        else -> {
                            AuthScreen(viewModel = authViewModel)
                        }
                    }
                }
            }
        }
    }
}