package ru.online06.shop.ui.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.online06.shop.domain.model.Category
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.CategoryRepository
import ru.online06.shop.domain.repository.FavoriteRepository
import ru.online06.shop.domain.repository.ProductRepository
import ru.online06.shop.ui.common.ProductListActions
import ru.online06.shop.ui.navigation.Routes
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Данные экрана товаров категории. */
data class CategoryUiState(
    val category: Category? = null,
    /** Отфильтрованные и отсортированные товары — их и рисуем. */
    val products: List<Product> = emptyList(),
    /** Сколько товаров есть в категории до фильтров. */
    val totalCount: Int = 0,
    /** Границы цен в категории — для слайдера фильтра. */
    val priceBounds: ClosedFloatingPointRange<Float> = 0f..0f,
    /** Выбранный диапазон цен (уже пересечён с границами). */
    val selectedPriceRange: ClosedFloatingPointRange<Float> = 0f..0f,
    val sort: SortOption = SortOption.POPULAR,
    val favoriteIds: Set<String> = emptySet()
) {
    /** Изменился ли диапазон цен относительно полного. */
    val priceFilterActive: Boolean
        get() = selectedPriceRange.start > priceBounds.start + 0.5f ||
                selectedPriceRange.endInclusive < priceBounds.endInclusive - 0.5f
}

/**
 * ViewModel товаров одной категории: сортировка и фильтр по цене.
 *
 * Сортировка и диапазон цен — состояние интерфейса, поэтому живут во ViewModel
 * (переживают поворот экрана), а не в композабле.
 */
@HiltViewModel
class CategoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    categoryRepository: CategoryRepository,
    cartRepository: CartRepository,
    favoriteRepository: FavoriteRepository
) : ViewModel() {

    /** Slug категории приходит из маршрута category/{slug}. */
    private val slug: String = savedStateHandle.get<String>(Routes.ARG_SLUG).orEmpty()

    private val refreshKey = MutableStateFlow(0)
    private val sort = MutableStateFlow(SortOption.POPULAR)

    /** null — фильтр не применён (используется весь диапазон). */
    private val selectedRange = MutableStateFlow<ClosedFloatingPointRange<Float>?>(null)

    private val categoryInfo = MutableStateFlow<Category?>(null)

    val actions = ProductListActions(cartRepository, favoriteRepository, viewModelScope)
    val messages = actions.messages

    val state: StateFlow<UiState<CategoryUiState>> = combine(
        productRepository.observeByCategory(slug),
        favoriteRepository.observeFavoriteIds(),
        combine(sort, selectedRange, categoryInfo) { s, range, category -> Triple(s, range, category) },
        refreshKey
    ) { products, favoriteIds, (sortValue, range, category), _ ->
        if (products.isEmpty()) {
            UiState.Empty
        } else {
            val minPrice = products.minOf { it.price }.toFloat()
            val maxPrice = products.maxOf { it.price }.toFloat()
            val bounds = minPrice..maxPrice

            // Диапазон пользователя всегда пересекаем с границами каталога:
            // если товары подгрузились заново, фильтр не «улетит» за пределы.
            val effective = range
                ?.let { max(it.start, bounds.start)..min(it.endInclusive, bounds.endInclusive) }
                ?: bounds

            val filtered = products.filter { product ->
                product.price.toFloat() >= effective.start && product.price.toFloat() <= effective.endInclusive
            }

            UiState.Success(
                CategoryUiState(
                    category = category,
                    products = sortValue.apply(filtered),
                    totalCount = products.size,
                    priceBounds = bounds,
                    selectedPriceRange = effective,
                    sort = sortValue,
                    favoriteIds = favoriteIds
                )
            )
        }
    }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    init {
        // Категория нужна для заголовка; грузится один раз.
        viewModelScope.launch {
            categoryInfo.value = runCatching { categoryRepository.getBySlug(slug) }.getOrNull()
        }
    }

    /** Переключает сортировку. */
    fun setSort(option: SortOption) {
        sort.value = option
    }

    /** Задаёт диапазон цен (null — снять фильтр). */
    fun setPriceRange(range: ClosedFloatingPointRange<Float>?) {
        selectedRange.value = range
    }

    /** Сбрасывает фильтр по цене. */
    fun resetPriceFilter() {
        selectedRange.value = null
    }

    /** Повторная загрузка после ошибки. */
    fun retry() {
        viewModelScope.launch {
            productRepository.refresh()
            refreshKey.value += 1
        }
    }

    companion object {
        /** Округление значений слайдера до рублей. */
        fun roundUp(value: Float): Long = ceil(value).toLong()
        fun roundDown(value: Float): Long = floor(value).toLong()
    }
}