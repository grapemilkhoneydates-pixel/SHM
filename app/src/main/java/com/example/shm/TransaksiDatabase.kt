package com.example.shm

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// 1. ENTITY: Cetakan Tabel "riwayat_order" di SQLite
@Entity(tableName = "riwayat_order")
data class TransaksiOrder(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val kodeSaham: String,
    val jenisOrder: String, // "BUY" atau "SELL"
    val jumlahLot: Int,
    val hargaEksekusi: Int,
    val totalNilai: Long,
    val waktuTransaksi: Long = System.currentTimeMillis()
)

// 2. DAO: Perintah Baca, Tambah, & Hapus Riwayat Order
@Dao
interface TransaksiDao {
    @Insert
    suspend fun simpanOrder(order: TransaksiOrder)

    @Query("SELECT * FROM riwayat_order ORDER BY waktuTransaksi DESC")
    fun ambilSemuaRiwayat(): Flow<List<TransaksiOrder>>

    @Query("DELETE FROM riwayat_order")
    suspend fun hapusSemuaRiwayat()
}

// 3. DATABASE: Mesin Utama Penghubung ke SQLite HP Android
@Database(entities = [TransaksiOrder::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transaksiDao(): TransaksiDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "idx_portofolio_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
