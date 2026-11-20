package com.example.data.preferences

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lifemateDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "lifemate_preferences")

enum class FileSortOrder(val key: String) {
  DATE_DESC("date_desc"),
  NAME_ASC("name_asc"),
  SIZE_DESC("size_desc");

  companion object {
    fun fromKey(key: String?): FileSortOrder =
      entries.firstOrNull { it.key == key } ?: DATE_DESC
  }
}

data class AppPreferences(
  val language: AppLanguage = AppLanguage.BENGALI,
  val hasCompletedLanguageOnboarding: Boolean = false,
  val appearanceMode: AppearanceMode = AppearanceMode.LIGHT,
  val isGuestMode: Boolean = false,
  val deviceName: String = defaultDeviceLabel(),
  val pinHash: String? = null,
  val pinSalt: String? = null,
  val biometricEnabled: Boolean = false,
  val autoBackupEnabled: Boolean = true,
  val wifiOnlyBackup: Boolean = true,
  val notificationsEnabled: Boolean = true,
  val defaultGridView: Boolean = false,
  val sortOrder: FileSortOrder = FileSortOrder.DATE_DESC,
  val showHiddenFiles: Boolean = false,
  val fontScaleMultiplier: Float = 1.0f,
  val customCloudEndpoint: String = ""
) {
  val isPinLockEnabled: Boolean
    get() = !pinHash.isNullOrBlank() && !pinSalt.isNullOrBlank()

  companion object {
    fun defaultDeviceLabel(): String {
      val model = Build.MODEL?.trim().orEmpty()
      val brand = Build.MANUFACTURER?.trim().orEmpty()
      return when {
        model.isNotBlank() && brand.isNotBlank() && !model.startsWith(brand, ignoreCase = true) ->
          "$brand $model"
        model.isNotBlank() -> model
        else -> "LIFEMATE Device"
      }.take(40)
    }
  }
}

class AppPreferencesStore(private val context: Context) {
  private object Keys {
    val LANGUAGE_CODE = stringPreferencesKey("language_code")
    val LANGUAGE_ONBOARDING_DONE = booleanPreferencesKey("language_onboarding_done")
    val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
    val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
    val DEVICE_NAME = stringPreferencesKey("device_name")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val PIN_SALT = stringPreferencesKey("pin_salt")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val AUTO_BACKUP = booleanPreferencesKey("auto_backup_enabled")
    val WIFI_ONLY_BACKUP = booleanPreferencesKey("wifi_only_backup")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val DEFAULT_GRID_VIEW = booleanPreferencesKey("default_grid_view")
    val SORT_ORDER = stringPreferencesKey("sort_order")
    val SHOW_HIDDEN_FILES = booleanPreferencesKey("show_hidden_files")
    val FONT_SCALE = floatPreferencesKey("font_scale_multiplier")
    val CUSTOM_CLOUD_ENDPOINT = stringPreferencesKey("custom_cloud_endpoint")
  }

  val preferencesFlow: Flow<AppPreferences> =
    context.lifemateDataStore.data.map { prefs ->
      AppPreferences(
        language = AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE]),
        hasCompletedLanguageOnboarding = prefs[Keys.LANGUAGE_ONBOARDING_DONE] ?: false,
        appearanceMode = AppearanceMode.fromKey(prefs[Keys.APPEARANCE_MODE]),
        isGuestMode = prefs[Keys.IS_GUEST_MODE] ?: false,
        deviceName = prefs[Keys.DEVICE_NAME]?.takeIf { it.isNotBlank() } ?: AppPreferences.defaultDeviceLabel(),
        pinHash = prefs[Keys.PIN_HASH],
        pinSalt = prefs[Keys.PIN_SALT],
        biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
        autoBackupEnabled = prefs[Keys.AUTO_BACKUP] ?: true,
        wifiOnlyBackup = prefs[Keys.WIFI_ONLY_BACKUP] ?: true,
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        defaultGridView = prefs[Keys.DEFAULT_GRID_VIEW] ?: false,
        sortOrder = FileSortOrder.fromKey(prefs[Keys.SORT_ORDER]),
        showHiddenFiles = prefs[Keys.SHOW_HIDDEN_FILES] ?: false,
        fontScaleMultiplier = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.9f, 1.3f),
        customCloudEndpoint = prefs[Keys.CUSTOM_CLOUD_ENDPOINT].orEmpty()
      )
    }

  suspend fun setLanguage(language: AppLanguage) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.LANGUAGE_CODE] = language.code }
  }

  suspend fun completeLanguageOnboarding(language: AppLanguage) {
    context.lifemateDataStore.edit { prefs ->
      prefs[Keys.LANGUAGE_CODE] = language.code
      prefs[Keys.LANGUAGE_ONBOARDING_DONE] = true
    }
  }

  suspend fun setAppearanceMode(mode: AppearanceMode) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.APPEARANCE_MODE] = mode.key }
  }

  suspend fun setGuestMode(enabled: Boolean) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.IS_GUEST_MODE] = enabled }
  }

  suspend fun setDeviceName(name: String) {
    val clean = name.trim().take(40).ifBlank { AppPreferences.defaultDeviceLabel() }
    context.lifemateDataStore.edit { prefs -> prefs[Keys.DEVICE_NAME] = clean }
  }

  suspend fun setPinCredentials(hash: String?, salt: String?) {
    context.lifemateDataStore.edit { prefs ->
      if (hash.isNullOrBlank() || salt.isNullOrBlank()) {
        prefs.remove(Keys.PIN_HASH)
        prefs.remove(Keys.PIN_SALT)
        prefs[Keys.BIOMETRIC_ENABLED] = false
      } else {
        prefs[Keys.PIN_HASH] = hash
        prefs[Keys.PIN_SALT] = salt
      }
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setAutoBackupEnabled(enabled: Boolean) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.AUTO_BACKUP] = enabled }
  }

  suspend fun setWifiOnlyBackup(enabled: Boolean) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.WIFI_ONLY_BACKUP] = enabled }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setDefaultGridView(enabled: Boolean) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.DEFAULT_GRID_VIEW] = enabled }
  }

  suspend fun setSortOrder(order: FileSortOrder) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.SORT_ORDER] = order.key }
  }

  suspend fun setShowHiddenFiles(show: Boolean) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.SHOW_HIDDEN_FILES] = show }
  }

  suspend fun setFontScaleMultiplier(scale: Float) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.FONT_SCALE] = scale.coerceIn(0.9f, 1.3f) }
  }

  suspend fun setCustomCloudEndpoint(endpoint: String) {
    context.lifemateDataStore.edit { prefs -> prefs[Keys.CUSTOM_CLOUD_ENDPOINT] = endpoint.trim().take(240) }
  }

  suspend fun clearAllPreferencesPreserveOnboarding() {
    context.lifemateDataStore.edit { prefs ->
      val lang = prefs[Keys.LANGUAGE_CODE]
      val onboarded = prefs[Keys.LANGUAGE_ONBOARDING_DONE] ?: true
      prefs.clear()
      if (lang != null) prefs[Keys.LANGUAGE_CODE] = lang
      prefs[Keys.LANGUAGE_ONBOARDING_DONE] = onboarded
    }
  }
}
