package ru.online06.shop.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.domain.model.ThemeMode
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore для мелких настроек: тема и мессенджер по умолчанию.
 * Персональные данные клиента здесь НЕ хранятся — они в Room
 * (см. CustomerRepository), и тоже не покидают телефон.
 */
private val Context.settingsDataStore by preferencesDataStore(name = "online06_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PREFERRED_MESSENGER = stringPreferencesKey("preferred_messenger")
    }

    /** Режим темы; по умолчанию — как в системе. */
    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { preferences ->
        preferences[Keys.THEME_MODE]
            ?.let { safeEnum<ThemeMode>(it) }
            ?: ThemeMode.SYSTEM
    }

    /** Мессенджер, выбранный клиентом; по умолчанию WhatsApp. */
    val preferredMessenger: Flow<PreferredMessenger> = context.settingsDataStore.data.map { preferences ->
        preferences[Keys.PREFERRED_MESSENGER]
            ?.let { safeEnum<PreferredMessenger>(it) }
            ?: PreferredMessenger.WHATSAPP
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { preferences -> preferences[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPreferredMessenger(messenger: PreferredMessenger) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.PREFERRED_MESSENGER] = messenger.name
        }
    }

    /**
     * Осторожное чтение enum: если значение в файле устарело, приложение
     * не упадёт, а вернёт null.
     */
    private inline fun <reified T : Enum<T>> safeEnum(raw: String): T? =
        runCatching { enumValueOf<T>(raw) }.getOrNull()
}
