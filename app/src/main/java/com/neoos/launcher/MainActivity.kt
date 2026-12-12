package com.neoos.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.neoos.launcher.home.HomeSettingsViewModel
import com.neoos.launcher.ui.HomeScreen
import com.neoos.launcher.ui.theme.NeoOSTheme
import com.neoos.launcher.widgets.HomeWidgetHost

class MainActivity : ComponentActivity() {

    lateinit var neoWidgetHost: HomeWidgetHost
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        neoWidgetHost = HomeWidgetHost(this)

        setContent {
            val settingsViewModel: HomeSettingsViewModel = viewModel()
            val settings by settingsViewModel.settings

            NeoOSTheme(
                themeMode = settings.themeMode,
                accentColor = settings.accentColor
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.background
                ) {
                    HomeScreen(
                        appRepository = LauncherAppRepository(
                            packageManager = packageManager
                        ),
                        settingsViewModel = settingsViewModel
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        neoWidgetHost.startListening()
    }

    override fun onStop() {
        neoWidgetHost.stopListening()
        super.onStop()
    }
}