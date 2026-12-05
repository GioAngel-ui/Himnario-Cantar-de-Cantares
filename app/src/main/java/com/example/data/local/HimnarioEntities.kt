package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cantos")
data class CantoEntity(
    @PrimaryKey val id: Int,
    val numero: String,
    val numeroBase: Int,
    val titulo: String,
    val letraJson: String,
    val tagsJson: String,
    val favoritos: Boolean,
    val vecesUsado: Int
)

@Entity(tableName = "historial")
data class HistorialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cantoId: Int,
    val numero: String,
    val titulo: String,
    val timestampMillis: Long
)
