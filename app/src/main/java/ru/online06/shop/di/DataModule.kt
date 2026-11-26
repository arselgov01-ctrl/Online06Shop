package ru.online06.shop.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.online06.shop.data.assets.LocalCategoryRepository
import ru.online06.shop.data.assets.LocalProductRepository
import ru.online06.shop.data.repository.LocalCartRepository
import ru.online06.shop.data.repository.LocalCustomerRepository
import ru.online06.shop.data.repository.LocalFavoriteRepository
import ru.online06.shop.data.repository.LocalOrderRepository
import ru.online06.shop.data.repository.LocalSearchRepository
import ru.online06.shop.data.repository.LocalSettingsRepository
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.CategoryRepository
import ru.online06.shop.domain.repository.CustomerRepository
import ru.online06.shop.domain.repository.FavoriteRepository
import ru.online06.shop.domain.repository.OrderRepository
import ru.online06.shop.domain.repository.ProductRepository
import ru.online06.shop.domain.repository.SearchRepository
import ru.online06.shop.domain.repository.SettingsRepository
import javax.inject.Singleton

/**
 * ============================================================================
 *  ТОЧКА ПОДМЕНЫ ДАННЫХ.
 * ============================================================================
 *
 * Сегодня за интерфейсами стоят локальные реализации (assets + Room + DataStore).
 * Когда появится российский REST-сервер, нужно:
 *
 *   1. добавить data/remote: Retrofit-сервисы + RemoteProductRepository и т. д.;
 *   2. поменять здесь тип параметра на Remote... — всё остальное останется как было;
 *   3. экраны, ViewModel и вёрстка не изменятся вообще.
 *
 * Пример будущего кода:
 *   @Binds @Singleton
 *   abstract fun bindProductRepository(impl: RemoteProductRepository): ProductRepository
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindProductRepository(impl: LocalProductRepository): ProductRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(impl: LocalCategoryRepository): CategoryRepository

    @Binds
    @Singleton
    abstract fun bindCartRepository(impl: LocalCartRepository): CartRepository

    @Binds
    @Singleton
    abstract fun bindFavoriteRepository(impl: LocalFavoriteRepository): FavoriteRepository

    @Binds
    @Singleton
    abstract fun bindCustomerRepository(impl: LocalCustomerRepository): CustomerRepository

    @Binds
    @Singleton
    abstract fun bindOrderRepository(impl: LocalOrderRepository): OrderRepository

    @Binds
    @Singleton
    abstract fun bindSearchRepository(impl: LocalSearchRepository): SearchRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: LocalSettingsRepository): SettingsRepository
}
