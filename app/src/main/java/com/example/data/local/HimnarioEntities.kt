package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "cantos")
data class CantoEntity(
    @PrimaryKey val id: Int,
    val numero: String,
    val numeroBase: Int,
    val numberSuffix: String = "",
    val titulo: String,
    val letraJson: String,
    val tagsJson: String,
    val favoritos: Boolean,
    val vecesUsado: Int,
    val docId: String = "",
    val category: String = "",
    val audioUrl: String = "",
    val audioDurationSec: Int = 0,
    val reviewStatus: String = "verified",
    val contentVersion: Long = 1L,
    val updatedAtMillis: Long = 0L
)

@Entity(tableName = "estribillos")
data class EstribilloEntity(
    @PrimaryKey val docId: String,
    val numero: Int,
    val numberSuffix: String = "",
    val titulo: String,
    val subtitulo: String,
    val letra: String,
    val audioUrl: String = "",
    val audioDurationSec: Int = 0,
    val reviewStatus: String = "verified",
    val contentVersion: Long = 1L,
    val updatedAtMillis: Long = 0L
)

@Entity(tableName = "coritos")
data class CoritoEntity(
    @PrimaryKey val docId: String,
    val numero: String,
    val numeroBase: Int,
    val numberSuffix: String = "",
    val titulo: String,
    val category: String,
    val letraJson: String,
    val lyricsPlain: String,
    val audioUrl: String = "",
    val audioDurationSec: Int = 0,
    val reviewStatus: String = "verified",
    val contentVersion: Long = 1L,
    val updatedAtMillis: Long = 0L,
    val favoritos: Boolean = false,
    val vecesUsado: Int = 0
)

@Entity(tableName = "app_themes")
data class AppThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val occasion: String,
    val motto: String,
    val primaryColor: String,
    val accentColor: String,
    val surfaceMode: String,
    val bannerImageUrl: String,
    val logoImageUrl: String,
    val announcementText: String,
    val isActive: Boolean
)

@Entity(tableName = "audio_cache")
data class AudioCacheEntity(
    @PrimaryKey val docId: String,
    val audioUrl: String,
    val localFilePath: String,
    val sizeBytes: Long,
    val contentVersion: Long,
    val downloadedAtMillis: Long
)

@Entity(tableName = "institucional_cache")
data class InstitucionalEntity(
    @PrimaryKey val key: String,
    val jsonPayload: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "historial")
data class HistorialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cantoId: Int,
    val docId: String = "",
    val numero: String,
    val titulo: String,
    val timestampMillis: Long
)

@Entity(tableName = "hymn_playlists")
data class HymnPlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "hymn_playlist_items",
    primaryKeys = ["playlistId", "songDocId"],
    foreignKeys = [
        ForeignKey(
            entity = HymnPlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["playlistId"]), Index(value = ["songDocId"])]
)
data class HymnPlaylistItemEntity(
    val playlistId: Long,
    val songDocId: String,
    val section: String,
    val addedAtMillis: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)

