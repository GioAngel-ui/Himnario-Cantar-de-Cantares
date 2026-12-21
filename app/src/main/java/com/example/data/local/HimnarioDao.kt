package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CantoDao {
    @Query("SELECT * FROM cantos ORDER BY numeroBase ASC, numberSuffix ASC, docId ASC")
    fun observeAllCantos(): Flow<List<CantoEntity>>

    @Query("SELECT * FROM cantos WHERE favoritos = 1 ORDER BY numeroBase ASC, numberSuffix ASC, docId ASC")
    fun observeFavorites(): Flow<List<CantoEntity>>

    @Query("SELECT * FROM cantos WHERE id = :id LIMIT 1")
    suspend fun getCantoById(id: Int): CantoEntity?

    @Query("SELECT * FROM cantos WHERE docId = :docId LIMIT 1")
    suspend fun getCantoByDocId(docId: String): CantoEntity?

    @Query("SELECT COUNT(*) FROM cantos")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cantos: List<CantoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(canto: CantoEntity)

    @Query("DELETE FROM cantos WHERE docId NOT IN (:validDocIds) AND docId != ''")
    suspend fun deleteRemovedByDocIds(validDocIds: List<String>)

    @Query("UPDATE cantos SET favoritos = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Int, isFavorite: Boolean)

    @Query("UPDATE cantos SET favoritos = :isFavorite WHERE docId = :docId")
    suspend fun updateFavoriteByDocId(docId: String, isFavorite: Boolean)

    @Query("UPDATE cantos SET vecesUsado = vecesUsado + 1 WHERE id = :id")
    suspend fun incrementUsage(id: Int)

    @Query("UPDATE cantos SET vecesUsado = vecesUsado + 1 WHERE docId = :docId")
    suspend fun incrementUsageByDocId(docId: String)

    @Query("SELECT * FROM cantos")
    suspend fun getAllSnapshot(): List<CantoEntity>

    @Query("DELETE FROM cantos")
    suspend fun deleteAll()
}

@Dao
interface EstribilloDao {
    @Query("SELECT * FROM estribillos ORDER BY numero ASC, numberSuffix ASC, docId ASC")
    fun observeAllEstribillos(): Flow<List<EstribilloEntity>>

    @Query("SELECT * FROM estribillos WHERE numero = :numero ORDER BY numberSuffix ASC LIMIT 1")
    suspend fun getByNumber(numero: Int): EstribilloEntity?

    @Query("SELECT * FROM estribillos WHERE docId = :docId LIMIT 1")
    suspend fun getByDocId(docId: String): EstribilloEntity?

    @Query("SELECT * FROM estribillos")
    suspend fun getAllSnapshot(): List<EstribilloEntity>

    @Query("SELECT COUNT(*) FROM estribillos")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<EstribilloEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: EstribilloEntity)

    @Query("DELETE FROM estribillos WHERE docId NOT IN (:validDocIds)")
    suspend fun deleteRemovedByDocIds(validDocIds: List<String>)

    @Query("DELETE FROM estribillos")
    suspend fun deleteAll()
}

@Dao
interface CoritoDao {
    @Query("SELECT * FROM coritos ORDER BY numeroBase ASC, numberSuffix ASC, titulo ASC")
    fun observeAllCoritos(): Flow<List<CoritoEntity>>

    @Query("SELECT * FROM coritos WHERE favoritos = 1 ORDER BY numeroBase ASC, numberSuffix ASC, titulo ASC")
    fun observeFavoriteCoritos(): Flow<List<CoritoEntity>>

    @Query("SELECT * FROM coritos WHERE docId = :docId LIMIT 1")
    suspend fun getByDocId(docId: String): CoritoEntity?

    @Query("SELECT * FROM coritos")
    suspend fun getAllSnapshot(): List<CoritoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CoritoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CoritoEntity)

    @Query("UPDATE coritos SET favoritos = :isFavorite WHERE docId = :docId")
    suspend fun updateFavorite(docId: String, isFavorite: Boolean)

    @Query("UPDATE coritos SET vecesUsado = vecesUsado + 1 WHERE docId = :docId")
    suspend fun incrementUsage(docId: String)

    @Query("DELETE FROM coritos WHERE docId NOT IN (:validDocIds)")
    suspend fun deleteRemovedByDocIds(validDocIds: List<String>)

    @Query("DELETE FROM coritos")
    suspend fun deleteAll()
}

@Dao
interface AppThemeDao {
    @Query("SELECT * FROM app_themes ORDER BY isActive DESC, name ASC")
    fun observeAllThemes(): Flow<List<AppThemeEntity>>

    @Query("SELECT * FROM app_themes WHERE isActive = 1 LIMIT 1")
    fun observeActiveTheme(): Flow<AppThemeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AppThemeEntity>)

    @Query("DELETE FROM app_themes")
    suspend fun clearAll()
}

@Dao
interface AudioCacheDao {
    @Query("SELECT * FROM audio_cache")
    fun observeAllAudioCache(): Flow<List<AudioCacheEntity>>

    @Query("SELECT * FROM audio_cache WHERE docId = :docId LIMIT 1")
    suspend fun getByDocId(docId: String): AudioCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AudioCacheEntity)

    @Query("DELETE FROM audio_cache WHERE docId = :docId")
    suspend fun deleteByDocId(docId: String)
}

@Dao
interface InstitucionalDao {
    @Query("SELECT * FROM institucional_cache WHERE `key` = :key LIMIT 1")
    suspend fun getByKey(key: String): InstitucionalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: InstitucionalEntity)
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

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM hymn_playlists ORDER BY updatedAtMillis DESC, id DESC")
    fun observeAllPlaylists(): Flow<List<HymnPlaylistEntity>>

    @Query("SELECT * FROM hymn_playlist_items ORDER BY sortOrder ASC, addedAtMillis ASC")
    fun observeAllPlaylistItems(): Flow<List<HymnPlaylistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: HymnPlaylistEntity): Long

    @Query("UPDATE hymn_playlists SET name = :newName, updatedAtMillis = :updatedAtMillis WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, newName: String, updatedAtMillis: Long)

    @Query("UPDATE hymn_playlists SET updatedAtMillis = :updatedAtMillis WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAtMillis: Long)

    @Query("DELETE FROM hymn_playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: HymnPlaylistItemEntity)

    @Query("DELETE FROM hymn_playlist_items WHERE playlistId = :playlistId AND songDocId = :songDocId")
    suspend fun deletePlaylistItem(playlistId: Long, songDocId: String)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM hymn_playlist_items WHERE playlistId = :playlistId")
    suspend fun nextSortOrder(playlistId: Long): Int
}

