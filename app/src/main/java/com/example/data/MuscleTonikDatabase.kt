package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val key: String, // "${productId}::${flavor}"
    val productId: String,
    val flavor: String,
    val quantity: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val productId: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderNumber: String,
    val itemsSummary: String,
    val itemCount: Int,
    val totalInr: Int,
    val paymentMethod: String,
    val status: String,
    val deliveryCity: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_intake")
data class DailyIntakeEntity(
    @PrimaryKey val slotId: String,
    val completed: Boolean
)

@Dao
interface MuscleTonikDao {
    @Query("SELECT * FROM cart_items ORDER BY addedAt DESC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE `key` = :key LIMIT 1")
    suspend fun getCartItem(key: String): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE `key` = :key")
    suspend fun deleteCartItem(key: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("SELECT productId FROM favorites ORDER BY savedAt DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE productId = :productId")
    suspend fun removeFavorite(productId: String)

    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Query("SELECT * FROM daily_intake")
    fun observeDailyIntake(): Flow<List<DailyIntakeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyIntake(intake: DailyIntakeEntity)
}

@Database(
    entities = [
        CartItemEntity::class,
        FavoriteEntity::class,
        OrderEntity::class,
        DailyIntakeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MuscleTonikDatabase : RoomDatabase() {
    abstract fun dao(): MuscleTonikDao

    companion object {
        @Volatile
        private var instance: MuscleTonikDatabase? = null

        fun getInstance(context: Context): MuscleTonikDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MuscleTonikDatabase::class.java,
                    "muscle_tonik_db"
                ).build().also { instance = it }
            }
        }
    }
}

class MuscleTonikRepository(private val dao: MuscleTonikDao) {
    val cartItems: Flow<List<CartItemEntity>> = dao.observeCartItems()
    val favoriteIds: Flow<List<String>> = dao.observeFavoriteIds()
    val orders: Flow<List<OrderEntity>> = dao.observeOrders()
    val dailyIntake: Flow<List<DailyIntakeEntity>> = dao.observeDailyIntake()

    suspend fun addToCart(productId: String, flavor: String, delta: Int = 1) {
        val key = "$productId::$flavor"
        val existing = dao.getCartItem(key)
        val newQty = (existing?.quantity ?: 0) + delta
        if (newQty <= 0) {
            dao.deleteCartItem(key)
        } else {
            dao.upsertCartItem(
                CartItemEntity(
                    key = key,
                    productId = productId,
                    flavor = flavor,
                    quantity = newQty
                )
            )
        }
    }

    suspend fun updateCartQuantity(key: String, newQty: Int) {
        val existing = dao.getCartItem(key) ?: return
        if (newQty <= 0) {
            dao.deleteCartItem(key)
        } else {
            dao.upsertCartItem(existing.copy(quantity = newQty))
        }
    }

    suspend fun removeCartItem(key: String) = dao.deleteCartItem(key)

    suspend fun clearCart() = dao.clearCart()

    suspend fun toggleFavorite(productId: String, isCurrentlyFavorite: Boolean) {
        if (isCurrentlyFavorite) {
            dao.removeFavorite(productId)
        } else {
            dao.addFavorite(FavoriteEntity(productId = productId))
        }
    }

    suspend fun placeOrder(order: OrderEntity) {
        dao.insertOrder(order)
        dao.clearCart()
    }

    suspend fun setIntakeCompleted(slotId: String, completed: Boolean) {
        dao.upsertDailyIntake(DailyIntakeEntity(slotId = slotId, completed = completed))
    }
}
