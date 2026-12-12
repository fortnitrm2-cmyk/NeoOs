package com.neoos.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.neoos.launcher.home.HomeSettingsViewModel
import com.neoos.launcher.ui.HomeScreen
import com.neoos.launcher.ui.theme.NeoOSTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
}