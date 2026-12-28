package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mistriPrefs by preferencesDataStore(name = "mistri_bhai_prefs")

class PreferencesStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language")
    private val keyAreaId = stringPreferencesKey("selected_area_id")
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_done")
    private val keyNotificationsEnabled = booleanPreferencesKey("notifications_enabled")

    val language: Flow<AppLanguage> = context.mistriPrefs.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    val selectedAreaId: Flow<String?> = context.mistriPrefs.data.map { prefs ->
        prefs[keyAreaId]
    }

    val onboardingDone: Flow<Boolean> = context.mistriPrefs.data.map { prefs ->
        prefs[keyOnboardingDone] ?: false
    }

    val notificationsEnabled: Flow<Boolean> = context.mistriPrefs.data.map { prefs ->
        prefs[keyNotificationsEnabled] ?: true
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.mistriPrefs.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }

    suspend fun setSelectedArea(areaId: String?) {
        context.mistriPrefs.edit { prefs ->
            if (areaId == null) prefs.remove(keyAreaId) else prefs[keyAreaId] = areaId
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.mistriPrefs.edit { prefs ->
            prefs[keyOnboardingDone] = done
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.mistriPrefs.edit { prefs ->
            prefs[keyNotificationsEnabled] = enabled
        }
    }
}

