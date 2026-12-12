package com.neoos.launcher.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf

class HomeSettingsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = HomeSettingsRepository(application)

    private val _settings = mutableStateOf(repository.load())
    val settings: State<HomeSettings> = _settings

    fun updateSettings(
        transform: (HomeSettings) -> HomeSettings
    ) {
        val updated = transform(_settings.value)
        _settings.value = updated
        repository.save(updated)
    }
}