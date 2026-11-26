package ru.online06.shop.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.online06.shop.data.local.dao.CustomerDao
import ru.online06.shop.data.local.dao.SearchDao
import ru.online06.shop.data.local.entity.SearchQueryEntity
import ru.online06.shop.data.local.mapper.toDomain
import ru.online06.shop.data.local.mapper.toEntity
import ru.online06.shop.data.prefs.SettingsDataStore
import ru.online06.shop.domain.model.Customer
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.domain.model.ThemeMode
import ru.online06.shop.domain.repository.CustomerRepository
import ru.online06.shop.domain.repository.SearchRepository
import ru.online06.shop.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ЛОКАЛЬНАЯ реализация данных клиента.
 * Имя, телефон и адрес хранятся только в базе на телефоне и никуда не отправляются
 * до тех пор, пока клиент сам не отправит заказ менеджеру в мессенджер.
 */
@Singleton
class LocalCustomerRepository @Inject constructor(
    private val customerDao: CustomerDao
) : CustomerRepository {

    override fun observeCustomer(): Flow<Customer?> =
        customerDao.observe().map { entity -> entity?.toDomain() }

    override suspend fun save(customer: Customer) {
        customerDao.upsert(customer.toEntity(System.currentTimeMillis()))
    }

    override suspend fun clear() {
        customerDao.clear()
    }
}

/** ЛОКАЛЬНАЯ реализация истории поисковых запросов. */
@Singleton
class LocalSearchRepository @Inject constructor(
    private val searchDao: SearchDao
) : SearchRepository {

    override fun observeRecent(limit: Int): Flow<List<String>> =
        searchDao.observeRecent(limit).map { rows ->
            rows.map { it.text }
        }

    override suspend fun add(query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        searchDao.upsert(SearchQueryEntity(text = normalized, usedAt = System.currentTimeMillis()))
    }

    override suspend fun remove(query: String) {
        searchDao.delete(query.trim())
    }

    override suspend fun clear() {
        searchDao.clear()
    }
}

/** ЛОКАЛЬНАЯ реализация настроек: делегирует DataStore. */
@Singleton
class LocalSettingsRepository @Inject constructor(
    private val dataStore: SettingsDataStore
) : SettingsRepository {

    override fun observeThemeMode(): Flow<ThemeMode> = dataStore.themeMode

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.setThemeMode(mode)
    }

    override fun observePreferredMessenger(): Flow<PreferredMessenger> = dataStore.preferredMessenger

    override suspend fun setPreferredMessenger(messenger: PreferredMessenger) {
        dataStore.setPreferredMessenger(messenger)
    }
}
