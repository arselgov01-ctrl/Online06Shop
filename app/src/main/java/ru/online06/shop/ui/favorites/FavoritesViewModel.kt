package ru.online06.shop.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.FavoriteRepository
import ru.online06.shop.domain.repository.ProductRepository
import ru.online06.shop.ui.common.ProductListActions
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/** Данные экрана «Избранное». */
data class FavoritesUiState(
    val products: List<Product>,
    val favoriteIds: Set<String>
)

/**
 * ViewModel избранного.
 *
 * Список собирается из двух потоков: избранные id (Room) и каталог.
 * В таблице избранного лежит только id, поэтому цена и наличие
 * всегда актуальные — как в каталоге.
 */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    favoriteRepository: FavoriteRepository,
    productRepository: ProductRepository,
    cartRepository: CartRepository
) : ViewModel() {

    val actions = ProductListActions(cartRepository, favoriteRepository, viewModelScope)
    val messages = actions.messages

    val state: StateFlow<UiState<FavoritesUiState>> =
        combine(
            favoriteRepository.observeFavoriteIds(),
            productRepository.observeAll()
        ) { favoriteIds, products ->
            // Порядок избранного задаётся таблицей favorites, поэтому
            // товары подставляем именно по ней, а не по порядку каталога.
            val byId = products.associateBy { it.id }
            val ordered = favoriteIds.mapNotNull { id -> byId[id] }

            if (ordered.isEmpty()) UiState.Empty else UiState.Success(
                FavoritesUiState(products = ordered, favoriteIds = favoriteIds)
            )
        }
            .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = UiState.Loading
            )
}
