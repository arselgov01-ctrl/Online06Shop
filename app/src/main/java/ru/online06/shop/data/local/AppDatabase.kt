package ru.online06.shop.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import ru.online06.shop.data.local.dao.CartDao
import ru.online06.shop.data.local.dao.CustomerDao
import ru.online06.shop.data.local.dao.FavoriteDao
import ru.online06.shop.data.local.dao.OrderDao
import ru.online06.shop.data.local.dao.SearchDao
import ru.online06.shop.data.local.entity.CartItemEntity
import ru.online06.shop.data.local.entity.CustomerEntity
import ru.online06.shop.data.local.entity.FavoriteEntity
import ru.online06.shop.data.local.entity.OrderEntity
import ru.online06.shop.data.local.entity.OrderItemEntity
import ru.online06.shop.data.local.entity.SearchQueryEntity

/**
 * Единственная база данных приложения.
 * Хранит корзину, избранное, данные клиента, историю заказов и поисковые запросы.
 *
 * Схема экспортируется в app/schemas (настроено в app/build.gradle.kts через ksp arg),
 * что упрощает отслеживание изменений между версиями.
 */
@Database(
    entities = [
        CartItemEntity::class,
        FavoriteEntity::class,
        CustomerEntity::class,
        SearchQueryEntity::class,
        OrderEntity::class,
        OrderItemEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cartDao(): CartDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun customerDao(): CustomerDao
    abstract fun searchDao(): SearchDao
    abstract fun orderDao(): OrderDao

    companion object {
        /** Имя файла базы данных. */
        const val NAME = "online06.db"
    }
}
