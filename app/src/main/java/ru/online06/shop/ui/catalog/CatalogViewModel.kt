package ru.online06.shop.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.online06.shop.domain.model.Category
import ru.online06.shop.domain.repository.CategoryRepository
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/**
 * ViewModel каталога: список категорий с количеством товаров.
 */
@HiltViewModel
class CatalogViewModel @Inject constructor(
    categoryRepository: CategoryRepository
) : ViewModel() {

    val state: StateFlow<UiState<List<Category>>> = categoryRepository.observeAll()
        .map { categories -> if (categories.isEmpty()) UiState.Empty else UiState.Success(categories) }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )
}
