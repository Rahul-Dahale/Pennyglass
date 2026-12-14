package com.pennyglass.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * type: ADD (money added to fund), EXPENSE (money spent), LENT (paid for a friend), RECEIVED (friend paid me back).
 * Fund balance = ADD + RECEIVED - EXPENSE - LENT.  A friend owes me LENT - RECEIVED.
 * The extra columns hold details for some categories: recharge (phone, validity, endDate),
 * travel (mode, fromPlace, toPlace) and fuel (sub = fuel type, vehicle).
 */
@Entity(tableName = "txn")
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val amount: Double,
    val category: String = "",
    val sub: String = "",
    val title: String = "",
    val note: String = "",
    val ts: Long = System.currentTimeMillis(),
    val friendId: Long = 0,
    val phone: String = "",
    val validity: Int = 0,
    val endDate: Long = 0,
    val mode: String = "",
    val fromPlace: String = "",
    val toPlace: String = "",
    val vehicle: String = ""
)

@Entity(tableName = "friend")
data class Friend(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(tableName = "product", indices = [Index(value = ["barcode"], unique = true)])
data class Product(@PrimaryKey(autoGenerate = true) val id: Long = 0, val barcode: String?, val name: String, val price: Double)

/** name is "TOTAL" for the monthly budget, or a category key for a category budget. */
@Entity(tableName = "budget")
data class Budget(@PrimaryKey val name: String, val cap: Double)

@Dao
interface LedgerDao {
    @Insert suspend fun insertTxn(t: Txn): Long
    @Update suspend fun updateTxn(t: Txn)
    @Delete suspend fun deleteTxn(t: Txn)
    @Query("SELECT * FROM txn ORDER BY ts DESC") fun txns(): Flow<List<Txn>>

    @Insert suspend fun insertFriend(f: Friend): Long
    @Delete suspend fun deleteFriend(f: Friend)
    @Query("SELECT * FROM friend ORDER BY name COLLATE NOCASE") fun friends(): Flow<List<Friend>>
    @Query("DELETE FROM txn WHERE friendId = :id") suspend fun deleteFriendTxns(id: Long)

    @Query("SELECT * FROM product ORDER BY name COLLATE NOCASE") fun products(): Flow<List<Product>>
    @Query("SELECT * FROM product WHERE barcode = :code LIMIT 1") suspend fun productByCode(code: String): Product?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveProduct(p: Product): Long
    @Delete suspend fun deleteProduct(p: Product)

    @Query("SELECT * FROM budget") fun budgets(): Flow<List<Budget>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveBudget(b: Budget)
    @Query("DELETE FROM budget WHERE name = :n") suspend fun deleteBudget(n: String)
}

@Database(entities = [Txn::class, Friend::class, Product::class, Budget::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): LedgerDao

    companion object {
        @Volatile private var inst: AppDb? = null
        fun get(c: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "pennyglass.db").fallbackToDestructiveMigration().build().also { inst = it }
        }
    }
}
