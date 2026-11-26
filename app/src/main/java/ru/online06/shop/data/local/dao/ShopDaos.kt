package ru.online06.shop.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import ru.online06.shop.data.local.entity.CartItemEntity
import ru.online06.shop.data.local.entity.CustomerEntity
import ru.online06.shop.data.local.entity.FavoriteEntity
import ru.online06.shop.data.local.entity.SearchQueryEntity

/*
 * DAO для «живых» данных: корзина, избранное, клиент, поиск.
 * Возвращают Flow — UI обновляется сам при любом изменении таблицы.
 */

@Dao
interface CartDao {

    @Query("SELECT * FROM cart_items ORDER BY added_at DESC")
    fun observeAll(): Flow<List<CartItemEntity>>

    @Query("SELECT COALESCE(SUM(quantity), 0) FROM cart_items")
    fun observeTotalQuantity(): Flow<Int>

    @Query("SELECT * FROM cart_items WHERE product_id = :productId")
    suspend fun find(productId: String): CartItemEntity?

    @Upsert
    suspend fun upsert(entity: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE product_id = :productId")
    suspend fun delete(productId: String)

    @Query("DELETE FROM cart_items")
    suspend fun clear()
}

@Dao
interface FavoriteDao {

    @Query("SELECT * FROM favorites ORDER BY added_at DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT product_id FROM favorites")
    fun observeIds(): Flow<List<String>>

    @Query("SELECT COUNT(*) > 0 FROM favorites WHERE product_id = :productId")
    suspend fun exists(productId: String): Boolean

    @Upsert
    suspend fun insert(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE product_id = :productId")
    suspend fun delete(productId: String)
}

@Dao
interface CustomerDao {

    @Query("SELECT * FROM customer LIMIT 1")
    fun observe(): Flow<CustomerEntity?>

    @Query("SELECT * FROM customer LIMIT 1")
    suspend fun get(): CustomerEntity?

    @Upsert
    suspend fun upsert(entity: CustomerEntity)

    @Query("DELETE FROM customer")
    suspend fun clear()
}

@Dao
interface SearchDao {

    @Query("SELECT * FROM search_queries ORDER BY used_at DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SearchQueryEntity>>

    @Upsert
    suspend fun upsert(entity: SearchQueryEntity)

    @Query("DELETE FROM search_queries WHERE text = :text")
    suspend fun delete(text: String)

    @Query("DELETE FROM search_queries")
    suspend fun clear()
}
