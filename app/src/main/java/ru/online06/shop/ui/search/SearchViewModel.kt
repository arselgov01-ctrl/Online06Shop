package ru.online06.shop.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.online06.shop.AppConfig
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.FavoriteRepository
import ru.online06.shop.domain.repository.ProductRepository
import ru.online06.shop.domain.repository.SearchRepository
import ru.online06.shop.ui.common.ProductListActions
import ru.online06.shop.ui.navigation.Routes
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/** Данные вкладки «Поиск». */
data class SearchUiState(
    /** Запрос, по которому показываются результаты. */
    val query: String = "",
    val results: List<ru.online06.shop.domain.model.Product> = emptyList(),
    /** Последние запросы клиента (Room). */
    val recentQueries: List<String> = emptyList(),
    val favoriteIds: Set<String> = emptySet()
) {
    /** Есть ли введённый текст (определяет, что показывать: подсказки или результаты). */
    val hasQuery: Boolean get() = query.isNotBlank()

    /** Ничего не найдено по запросу. */
    val noResults: Boolean get() = hasQuery && results.isEmpty()
}

/**
 * ViewModel поиска.
 *
 * Запрос прогоняется через debounce(250 мс): за это время пользователь
 * успевает допечатать слово, и лишних проходов по каталогу не происходит.
 * flatMapLatest отменяет предыдущий поиск при вводе нового символа.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    private val searchRepository: SearchRepository,
    cartRepository: CartRepository,
    favoriteRepository: FavoriteRepository
) : ViewModel() {

    private val refreshKey = MutableStateFlow(0)

    /** Текст в поле ввода — обновляется на каждый символ. */
    private val query = MutableStateFlow(savedStateHandle.get<String>(Routes.ARG_QUERY).orEmpty())

    val actions = ProductListActions(cartRepository, favoriteRepository, viewModelScope)
    val messages = actions.messages

    /** Значение поля ввода для экрана. */
    val queryText: StateFlow<String> = query

    val state: StateFlow<UiState<SearchUiState>> = query
        .debounce(250)
        .flatMapLatest { currentQuery ->
            combine(
                productRepository.search(currentQuery),
                searchRepository.observeRecent(AppConfig.SEARCH_HISTORY_LIMIT),
                favoriteRepository.observeFavoriteIds(),
                refreshKey
            ) { results, recent, favoriteIds, _ ->
                SearchUiState(
                    query = currentQuery,
                    results = results,
                    recentQueries = recent,
                    favoriteIds = favoriteIds
                )
            }
        }
        // Тип указан явно, чтобы catch мог отдать UiState.Error.
        .map<SearchUiState, UiState<SearchUiState>> { value -> UiState.Success(value) }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    init {
        // Первый запрос к свежей базе наполняет историю: делаем «прогрев» подпиской.
        searchRepository.observeRecent(AppConfig.SEARCH_HISTORY_LIMIT)
            .launchIn(viewModelScope)
    }

    /** Обновляет текст запроса (на каждый ввод символа). */
    fun setQuery(value: String) {
        query.value = value
    }

    /** Подставляет готовый запрос (чипс, история). */
    fun applyQuery(value: String) {
        val normalized = value.trim()
        query.value = normalized
        // Запрос из подсказки сразу попадает в историю.
        if (normalized.isNotEmpty()) {
            viewModelScope.launch { searchRepository.add(normalized) }
        }
    }

    /** Нажатие «поиск» на клавиатуре: запрос фиксируется в истории. */
    fun submit() {
        saveCurrentQuery()
    }

    /** Открыли товар из результатов — тоже фиксируем запрос. */
    fun onProductOpened() {
        saveCurrentQuery()
    }

    /** Записывает текущий запрос в историю (повторы поднимаются вверх). */
    private fun saveCurrentQuery() {
        val normalized = query.value.trim()
        if (normalized.isEmpty()) return
        viewModelScope.launch { searchRepository.add(normalized) }
    }

    fun removeRecent(queryValue: String) {
        viewModelScope.launch { searchRepository.remove(queryValue) }
    }

    fun clearHistory() {
        viewModelScope.launch { searchRepository.clear() }
    }
}