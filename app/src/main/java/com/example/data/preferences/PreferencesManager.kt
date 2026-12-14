package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppPreferences
import com.example.domain.model.CurrencyUnit
import com.example.domain.model.NumeralMode
import com.example.domain.model.PersianDateFormat
import com.example.ui.theme.ThemeMode
import com.example.util.PinSecurityHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "my_archive_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val NUMERAL_MODE = stringPreferencesKey("numeral_mode")
        val CURRENCY_UNIT = stringPreferencesKey("currency_unit")
        val CUSTOM_CURRENCY_LABEL = stringPreferencesKey("custom_currency_label")
        val IS_PIN_ENABLED = booleanPreferencesKey("is_pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val IS_BIOMETRIC_ENABLED = booleanPreferencesKey("is_biometric_enabled")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name)
            }.getOrDefault(ThemeMode.LIGHT),
            dateFormat = PersianDateFormat.fromString(prefs[Keys.DATE_FORMAT] ?: PersianDateFormat.LONG.name),
            numeralMode = NumeralMode.fromString(prefs[Keys.NUMERAL_MODE] ?: NumeralMode.PERSIAN.name),
            currencyUnit = CurrencyUnit.fromString(prefs[Keys.CURRENCY_UNIT] ?: CurrencyUnit.TOMAN.name),
            customCurrencyLabel = prefs[Keys.CUSTOM_CURRENCY_LABEL] ?: "",
            isPinEnabled = prefs[Keys.IS_PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            isBiometricEnabled = prefs[Keys.IS_BIOMETRIC_ENABLED] ?: false
        )
    }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDateFormat(format: PersianDateFormat) {
        context.dataStore.edit { it[Keys.DATE_FORMAT] = format.name }
    }

    suspend fun setNumeralMode(mode: NumeralMode) {
        context.dataStore.edit { it[Keys.NUMERAL_MODE] = mode.name }
    }

    suspend fun setCurrency(unit: CurrencyUnit, customLabel: String = "") {
        context.dataStore.edit {
            it[Keys.CURRENCY_UNIT] = unit.name
            if (unit == CurrencyUnit.CUSTOM) {
                it[Keys.CUSTOM_CURRENCY_LABEL] = customLabel
            }
        }
    }

    suspend fun setPin(pin: String) {
        val salt = PinSecurityHelper.generateSalt()
        val hash = PinSecurityHelper.hashPin(pin, salt)
        context.dataStore.edit {
            it[Keys.IS_PIN_ENABLED] = true
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun disablePin() {
        context.dataStore.edit {
            it[Keys.IS_PIN_ENABLED] = false
            it[Keys.PIN_SALT] = ""
            it[Keys.PIN_HASH] = ""
            it[Keys.IS_BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun restorePreferences(prefs: AppPreferences) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.DATE_FORMAT] = prefs.dateFormat.name
            it[Keys.NUMERAL_MODE] = prefs.numeralMode.name
            it[Keys.CURRENCY_UNIT] = prefs.currencyUnit.name
            it[Keys.CUSTOM_CURRENCY_LABEL] = prefs.customCurrencyLabel
            it[Keys.IS_PIN_ENABLED] = prefs.isPinEnabled
            it[Keys.PIN_HASH] = prefs.pinHash
            it[Keys.PIN_SALT] = prefs.pinSalt
            it[Keys.IS_BIOMETRIC_ENABLED] = prefs.isBiometricEnabled
        }
    }
}
