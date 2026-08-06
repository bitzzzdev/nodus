package com.nodus.app.domain.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class Folder(
    @PrimaryKey val id: String,
    val name: String,
    val updatedAt: Long,
)

@Entity(tableName = "boards")
data class Board(
    @PrimaryKey val id: String,
    val title: String,
    val folderId: String? = null,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val createdAt: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "blocks",
    foreignKeys = [
        ForeignKey(
            entity = Board::class,
            parentColumns = ["id"],
            childColumns = ["boardId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("boardId")],
)
data class Block(
    @PrimaryKey val id: String,
    val boardId: String,
    val type: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val zIndex: Int,
    val color: String? = null,
    val data: String = "",
    val title: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "connections",
    foreignKeys = [
        ForeignKey(
            entity = Block::class,
            parentColumns = ["id"],
            childColumns = ["fromBlockId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Block::class,
            parentColumns = ["id"],
            childColumns = ["toBlockId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("boardId"), Index("fromBlockId"), Index("toBlockId")],
)
data class Connection(
    @PrimaryKey val id: String,
    val boardId: String,
    val fromBlockId: String,
    val toBlockId: String,
    val label: String = "",
    val colorIndex: Int = 0,
)

enum class ThemePreference { SYSTEM, LIGHT, DARK }