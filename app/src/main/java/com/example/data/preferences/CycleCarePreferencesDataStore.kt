package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cycleCareDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cyclecare_preferences"
)

data class AppLaunchPreferences(
    val onboardingCompleted: Boolean = false,
    val privacyConsentAccepted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val discreetNotifications: Boolean = true,
    val dismissedConfirmDateIso: String = ""
)

class CycleCarePreferencesDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PRIVACY_CONSENT_ACCEPTED = booleanPreferencesKey("privacy_consent_accepted")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISCREET_NOTIFICATIONS = booleanPreferencesKey("discreet_notifications")
        val DISMISSED_CONFIRM_DATE = stringPreferencesKey("dismissed_confirm_date")
    }

    val preferencesFlow: Flow<AppLaunchPreferences> = context.cycleCareDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        AppLaunchPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            privacyConsentAccepted = prefs[Keys.PRIVACY_CONSENT_ACCEPTED] ?: false,
            themeMode = themeMode,
            discreetNotifications = prefs[Keys.DISCREET_NOTIFICATIONS] ?: true,
            dismissedConfirmDateIso = prefs[Keys.DISMISSED_CONFIRM_DATE] ?: ""
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean, privacyConsent: Boolean) {
        context.cycleCareDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
            prefs[Keys.PRIVACY_CONSENT_ACCEPTED] = privacyConsent
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.cycleCareDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDiscreetNotifications(discreet: Boolean) {
        context.cycleCareDataStore.edit { prefs ->
            prefs[Keys.DISCREET_NOTIFICATIONS] = discreet
        }
    }

    suspend fun setDismissedConfirmDate(isoDate: String) {
        context.cycleCareDataStore.edit { prefs ->
            prefs[Keys.DISMISSED_CONFIRM_DATE] = isoDate
        }
    }

    suspend fun resetAll() {
        context.cycleCareDataStore.edit { it.clear() }
    }
}
