package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CantoDao {
    @Query("SELECT * FROM cantos ORDER BY numeroBase ASC, numero ASC")
    fun observeAllCantos(): Flow<List<CantoEntity>>

    @Query("SELECT * FROM cantos WHERE favoritos = 1 ORDER BY numeroBase ASC, numero ASC")
    fun observeFavorites(): Flow<List<CantoEntity>>

    @Query("SELECT * FROM cantos WHERE id = :id LIMIT 1")
    suspend fun getCantoById(id: Int): CantoEntity?

    @Query("SELECT COUNT(*) FROM cantos")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cantos: List<CantoEntity>)

    @Query("UPDATE cantos SET favoritos = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Int, isFavorite: Boolean)

    @Query("UPDATE cantos SET vecesUsado = vecesUsado + 1 WHERE id = :id")
    suspend fun incrementUsage(id: Int)

    @Query("SELECT * FROM cantos")
    suspend fun getAllSnapshot(): List<CantoEntity>
}

@Dao
interface HistorialDao {
    @Query("SELECT * FROM historial ORDER BY timestampMillis DESC LIMIT 50")
    fun observeRecentHistory(): Flow<List<HistorialEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: HistorialEntity)

    @Query("DELETE FROM historial WHERE id NOT IN (SELECT id FROM historial ORDER BY timestampMillis DESC LIMIT 50)")
    suspend fun trimToLast50()

    @Query("DELETE FROM historial")
    suspend fun clearHistory()
}
