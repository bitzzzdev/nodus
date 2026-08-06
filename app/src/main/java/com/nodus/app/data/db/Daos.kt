package com.nodus.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.nodus.app.domain.model.Block
import com.nodus.app.domain.model.Board
import com.nodus.app.domain.model.Connection
import com.nodus.app.domain.model.Folder
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Folder>>

    @Query("SELECT * FROM folders WHERE id = :id")
    fun observeById(id: String): Flow<Folder?>

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun getById(id: String): Folder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: Folder)

    @Delete
    suspend fun delete(folder: Folder)
}

@Dao
interface BoardDao {
    @Query("SELECT * FROM boards WHERE isArchived = 0 ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<Board>>

    @Query("SELECT * FROM boards WHERE isArchived = 0 AND isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<Board>>

    @Query("SELECT * FROM boards WHERE isArchived = 0 ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<Board>>

    @Query("SELECT * FROM boards WHERE isArchived = 0 AND folderId = :folderId ORDER BY updatedAt DESC")
    fun observeByFolder(folderId: String): Flow<List<Board>>

    @Query("SELECT * FROM boards WHERE id = :id")
    suspend fun getById(id: String): Board?

    @Query("SELECT * FROM boards WHERE id = :id")
    fun observeById(id: String): Flow<Board?>

    @Query("SELECT * FROM boards WHERE isArchived = 0 AND (title LIKE '%' || :query || '%') ORDER BY updatedAt DESC")
    fun observeSearch(query: String): Flow<List<Board>>

    @Query("UPDATE boards SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolder(folderId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(board: Board)

    @Update
    suspend fun update(board: Board)

    @Delete
    suspend fun delete(board: Board)

    @Query("DELETE FROM boards WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM boards WHERE isArchived = 1")
    suspend fun purgeArchived()
}

@Dao
interface BlockDao {
    @Query("SELECT * FROM blocks WHERE boardId = :boardId ORDER BY zIndex, createdAt")
    fun observeByBoard(boardId: String): Flow<List<Block>>

    @Query("SELECT * FROM blocks WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<Block>

    @Query("SELECT COUNT(*) FROM blocks WHERE boardId = :boardId")
    suspend fun countByBoard(boardId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(block: Block)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blocks: List<Block>)

    @Update
    suspend fun update(block: Block)

    @Update
    suspend fun updateAll(blocks: List<Block>)

    @Delete
    suspend fun delete(block: Block)

    @Query("DELETE FROM blocks WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM blocks WHERE boardId = :boardId")
    suspend fun deleteByBoard(boardId: String)
}

@Dao
interface ConnectionDao {
    @Query("SELECT * FROM connections WHERE boardId = :boardId")
    fun observeByBoard(boardId: String): Flow<List<Connection>>

    @Query("SELECT * FROM connections WHERE boardId = :boardId AND (fromBlockId = :blockId OR toBlockId = :blockId)")
    suspend fun getForBlock(boardId: String, blockId: String): List<Connection>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(connection: Connection)

    @Delete
    suspend fun delete(connection: Connection)

    @Query("DELETE FROM connections WHERE boardId = :boardId AND fromBlockId = :from AND toBlockId = :to")
    suspend fun deleteBetween(boardId: String, from: String, to: String)

    @Query("DELETE FROM connections WHERE boardId = :boardId")
    suspend fun deleteByBoard(boardId: String)
}