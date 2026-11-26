package ru.online06.shop.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.online06.shop.AppConfig
import ru.online06.shop.domain.model.Category
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.CategoryRepository
import ru.online06.shop.domain.repository.FavoriteRepository
import ru.online06.shop.domain.repository.ProductRepository
import ru.online06.shop.ui.common.ProductListActions
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/** Один блок главной: категория + несколько товаров для горизонтальной прокрутки. */
data class CategorySection(
    val category: Category,
    val products: List<Product>
)

/** Данные главной страницы. */
data class HomeUiState(
    val popular: List<Product> = emptyList(),
    val sections: List<CategorySection> = emptyList(),
    val favoriteIds: Set<String> = emptySet()
)

/**
 * ViewModel главной страницы.
 *
 * Данные приходят только через репозитории — ViewModel не знает,
 * что товары лежат в assets/products.json. Увеличение счётчика [refreshKey]
 * заставляет потоки перечитаться: так работает кнопка «Повторить».
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    categoryRepository: CategoryRepository,
    cartRepository: CartRepository,
    favoriteRepository: FavoriteRepository
) : ViewModel() {

    /** Ключ перезагрузки: кнопка «Повторить» увеличивает его. */
    private val refreshKey = MutableStateFlow(0)

    /** Общие действия списков: корзина и избранное. */
    val actions = ProductListActions(cartRepository, favoriteRepository, viewModelScope)

    /** Сообщения для snackbar («Товар добавлен в корзину»). */
    val messages = actions.messages

    val state: StateFlow<UiState<HomeUiState>> = combine(
        productRepository.observeAll(),
        categoryRepository.observeAll(),
        favoriteRepository.observeFavoriteIds(),
        refreshKey
    ) { products, categories, favoriteIds, _ ->
        if (products.isEmpty()) {
            UiState.Empty
        } else {
            val popular = products
                .filter { it.isPopular && it.canBeOrdered }
                .take(AppConfig.HOME_POPULAR_LIMIT)

            val sections = categories
                .filter { it.productCount > 0 }
                .map { category ->
                    CategorySection(
                        category = category,
                        products = products
                            .filter { it.categorySlug == category.slug }
                            .take(AppConfig.HOME_CATEGORY_SECTION_LIMIT)
                    )
                }

            UiState.Success(HomeUiState(popular = popular, sections = sections, favoriteIds = favoriteIds))
        }
    }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    /** Повторная загрузка после ошибки. */
    fun retry() {
        viewModelScope.launch {
            productRepository.refresh()
            refreshKey.value += 1
        }
    }
}