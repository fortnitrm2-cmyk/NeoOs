package com.neoos.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.neoos.launcher.home.HomeSettingsViewModel
import com.neoos.launcher.ui.HomeScreen
import com.neoos.launcher.ui.theme.NeoOSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NeoOSTheme {
                val settingsViewModel: HomeSettingsViewModel = viewModel()

                Surface(color = MaterialTheme.colorScheme.background) {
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