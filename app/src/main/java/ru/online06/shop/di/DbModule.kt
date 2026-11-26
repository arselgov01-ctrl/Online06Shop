package ru.online06.shop.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import ru.online06.shop.data.assets.ProductsJsonDataSource
import ru.online06.shop.data.local.AppDatabase
import ru.online06.shop.data.local.dao.CartDao
import ru.online06.shop.data.local.dao.CustomerDao
import ru.online06.shop.data.local.dao.FavoriteDao
import ru.online06.shop.data.local.dao.OrderDao
import ru.online06.shop.data.local.dao.SearchDao
import javax.inject.Singleton

/**
 * Провайдеры базы данных и зависимостей данных.
 * Экраны сюда не заглядывают — они работают только с интерфейсами из domain/repository.
 */
@Module
@InstallIn(SingletonComponent::class)
object DbModule {

    /** Единственная база приложения. */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            // В разработке при смене схемы база пересоздаётся, чтобы не писать миграции.
            // Перед релизом заменить на настоящие Migration-объекты!
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideCartDao(database: AppDatabase): CartDao = database.cartDao()

    @Provides
    fun provideFavoriteDao(database: AppDatabase): FavoriteDao = database.favoriteDao()

    @Provides
    fun provideCustomerDao(database: AppDatabase): CustomerDao = database.customerDao()

    @Provides
    fun provideSearchDao(database: AppDatabase): SearchDao = database.searchDao()

    @Provides
    fun provideOrderDao(database: AppDatabase): OrderDao = database.orderDao()

    /** JSON-парсер с «мягкими» настройками: новые поля в products.json не сломают приложение. */
    @Provides
    @Singleton
    fun provideJson(): Json = ProductsJsonDataSource.defaultJson
}
