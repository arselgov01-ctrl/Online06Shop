package ru.online06.shop.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import ru.online06.shop.domain.model.ThemeMode
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * Общая ViewModel приложения.
 *
 * Отвечает за то, что видно на всех экранах:
 *  - режим темы (светлая/тёмная/как в системе) — применяется в MainActivity;
 *  - количество товаров в корзине — бейдж на нижней панели.
 *
 * SharingStarted.WhileSubscribed(5000) останавливает подписку, когда экран
 * не виден, и мгновенно отдаёт последнее значение при возвращении.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    cartRepository: CartRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsRepository.observeThemeMode()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM
        )

    val cartCount: StateFlow<Int> = cartRepository.observeCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )
}
