package com.neoos.launcher.home

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf

class HomeSettingsViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = HomeSettingsRepository(application)
    private val preferences = application.getSharedPreferences(
        "neoos_home_settings",
        Context.MODE_PRIVATE
    )

    private val _settings = mutableStateOf(repository.load())
    val settings: State<HomeSettings> = _settings

    private val preferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            _settings.value = repository.load()
        }

    init {
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener)
    }

    fun updateSettings(
        transform: (HomeSettings) -> HomeSettings
    ) {
        val updated = transform(_settings.value)
        _settings.value = updated
        repository.save(updated)
    }

    override fun onCleared() {
        preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        super.onCleared()
    }
}
