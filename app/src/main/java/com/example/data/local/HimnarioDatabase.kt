package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CantoEntity::class,
        EstribilloEntity::class,
        CoritoEntity::class,
        AppThemeEntity::class,
        AudioCacheEntity::class,
        InstitucionalEntity::class,
        HistorialEntity::class,
        HymnPlaylistEntity::class,
        HymnPlaylistItemEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class HimnarioDatabase : RoomDatabase() {
    abstract fun cantoDao(): CantoDao
    abstract fun estribilloDao(): EstribilloDao
    abstract fun coritoDao(): CoritoDao
    abstract fun appThemeDao(): AppThemeDao
    abstract fun audioCacheDao(): AudioCacheDao
    abstract fun institucionalDao(): InstitucionalDao
    abstract fun historialDao(): HistorialDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cantos ADD COLUMN docId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cantos ADD COLUMN category TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cantos ADD COLUMN audioUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE cantos ADD COLUMN audioDurationSec INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cantos ADD COLUMN reviewStatus TEXT NOT NULL DEFAULT 'verified'")
                db.execSQL("ALTER TABLE cantos ADD COLUMN contentVersion INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE cantos ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `estribillos` (
                        `docId` TEXT NOT NULL,
                        `numero` INTEGER NOT NULL,
                        `titulo` TEXT NOT NULL,
                        `subtitulo` TEXT NOT NULL,
                        `letra` TEXT NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `audioDurationSec` INTEGER NOT NULL,
                        `reviewStatus` TEXT NOT NULL,
                        `contentVersion` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`docId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `coritos` (
                        `docId` TEXT NOT NULL,
                        `numero` TEXT NOT NULL,
                        `numeroBase` INTEGER NOT NULL,
                        `titulo` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `letraJson` TEXT NOT NULL,
                        `lyricsPlain` TEXT NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `audioDurationSec` INTEGER NOT NULL,
                        `reviewStatus` TEXT NOT NULL,
                        `contentVersion` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `favoritos` INTEGER NOT NULL,
                        `vecesUsado` INTEGER NOT NULL,
                        PRIMARY KEY(`docId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_themes` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `occasion` TEXT NOT NULL,
                        `motto` TEXT NOT NULL,
                        `primaryColor` TEXT NOT NULL,
                        `accentColor` TEXT NOT NULL,
                        `surfaceMode` TEXT NOT NULL,
                        `bannerImageUrl` TEXT NOT NULL,
                        `logoImageUrl` TEXT NOT NULL,
                        `announcementText` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audio_cache` (
                        `docId` TEXT NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `localFilePath` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `contentVersion` INTEGER NOT NULL,
                        `downloadedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`docId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `institucional_cache` (
                        `key` TEXT NOT NULL,
                        `jsonPayload` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`key`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cantos ADD COLUMN numberSuffix TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE estribillos ADD COLUMN numberSuffix TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE coritos ADD COLUMN numberSuffix TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE historial ADD COLUMN docId TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hymn_playlists` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hymn_playlist_items` (
                        `playlistId` INTEGER NOT NULL,
                        `songDocId` TEXT NOT NULL,
                        `section` TEXT NOT NULL,
                        `addedAtMillis` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`playlistId`, `songDocId`),
                        FOREIGN KEY(`playlistId`) REFERENCES `hymn_playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hymn_playlist_items_playlistId` ON `hymn_playlist_items` (`playlistId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hymn_playlist_items_songDocId` ON `hymn_playlist_items` (`songDocId`)")
            }
        }

        @Volatile
        private var INSTANCE: HimnarioDatabase? = null

        fun getInstance(context: Context): HimnarioDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HimnarioDatabase::class.java,
                    "himnario_cantar_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
