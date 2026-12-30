package com.oneauth.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsState(
    val biometricEnabled: Boolean = true,
    val screenCaptureEnabled: Boolean = false,
    val autoClearClipboard: Boolean = true,
    val autoClearSeconds: Int = 30,
    val lockAfterSeconds: Int = 30,
    val dynamicColorEnabled: Boolean = true,
    val darkTheme: Int = 0,  // 0=System, 1=Light, 2=Dark
    val inactivityLockEnabled: Boolean = false,
    val inactivitySeconds: Int = 30
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : ViewModel() {

    companion object {
        val KEY_BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val KEY_SCREEN_CAPTURE = booleanPreferencesKey("screen_capture_enabled")
        val KEY_AUTO_CLEAR = booleanPreferencesKey("auto_clear_clipboard")
        val KEY_AUTO_CLEAR_SECONDS = intPreferencesKey("auto_clear_seconds")
        val KEY_INACTIVITY_LOCK = booleanPreferencesKey("inactivity_lock_enabled")
        val KEY_INACTIVITY_SECONDS = intPreferencesKey("inactivity_seconds")
        val KEY_LOCK_AFTER = intPreferencesKey("lock_after_seconds")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val KEY_DARK_THEME = intPreferencesKey("dark_theme")
    }

    val settingsState: StateFlow<SettingsState> = dataStore.data.map { prefs ->
        SettingsState(
            biometricEnabled = prefs[KEY_BIOMETRIC] ?: true,
            screenCaptureEnabled = prefs[KEY_SCREEN_CAPTURE] ?: false,
            autoClearClipboard = prefs[KEY_AUTO_CLEAR] ?: true,
            autoClearSeconds = prefs[KEY_AUTO_CLEAR_SECONDS] ?: 30,
            inactivityLockEnabled = prefs[KEY_INACTIVITY_LOCK] ?: false,
            inactivitySeconds = prefs[KEY_INACTIVITY_SECONDS] ?: 30,
            lockAfterSeconds = prefs[KEY_LOCK_AFTER] ?: 0,
            dynamicColorEnabled = prefs[KEY_DYNAMIC_COLOR] ?: true,
            darkTheme = prefs[KEY_DARK_THEME] ?: 0
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsState())

    fun setBiometricEnabled(enabled: Boolean) = update { prefs ->
        prefs[KEY_BIOMETRIC] = enabled
    }

    fun setScreenCaptureEnabled(enabled: Boolean) = update { prefs ->
        prefs[KEY_SCREEN_CAPTURE] = enabled
    }

    fun setAutoClearClipboard(enabled: Boolean) = update { prefs ->
        prefs[KEY_AUTO_CLEAR] = enabled
    }

    fun setAutoClearSeconds(seconds: Int) = update { prefs ->
        prefs[KEY_AUTO_CLEAR_SECONDS] = seconds
    }

    fun setInactivityLockEnabled(enabled: Boolean) = update { prefs ->
        prefs[KEY_INACTIVITY_LOCK] = enabled
    }

    fun setInactivitySeconds(seconds: Int) = update { prefs ->
        prefs[KEY_INACTIVITY_SECONDS] = seconds
    }

    fun setLockAfterSeconds(seconds: Int) = update { prefs ->
        prefs[KEY_LOCK_AFTER] = seconds
    }

    fun setDynamicColor(enabled: Boolean) = update { prefs ->
        prefs[KEY_DYNAMIC_COLOR] = enabled
    }

    fun setDarkTheme(mode: Int) = update { prefs ->
        prefs[KEY_DARK_THEME] = mode
    }

    private fun update(block: suspend (MutablePreferences) -> Unit) {
        viewModelScope.launch {
            dataStore.edit { block(it) }
        }
    }
}
