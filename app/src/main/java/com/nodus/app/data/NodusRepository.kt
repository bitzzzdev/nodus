package com.nodus.app.data

import com.nodus.app.data.db.BlockDao
import com.nodus.app.data.db.BoardDao
import com.nodus.app.data.db.ConnectionDao
import com.nodus.app.data.db.FolderDao
import com.nodus.app.domain.model.Block
import com.nodus.app.domain.model.Board
import com.nodus.app.domain.model.Connection
import com.nodus.app.domain.model.Folder
import kotlinx.coroutines.flow.Flow

/** Single entry point for the UI layer into persisted data. */
class NodusRepository(
    private val folderDao: FolderDao,
    private val boardDao: BoardDao,
    private val blockDao: BlockDao,
    private val connectionDao: ConnectionDao,
) {
    // Folders
    fun observeFolders(): Flow<List<Folder>> = folderDao.observeAll()
    fun observeFolder(id: String): Flow<Folder?> = folderDao.observeById(id)
    suspend fun saveFolder(folder: Folder) = folderDao.upsert(folder)
    suspend fun deleteFolder(folder: Folder) = folderDao.delete(folder)

    /** Removes the folder and un-files its boards (they move back to the home list). */
    suspend fun deleteFolderAndContents(folder: Folder) {
        boardDao.clearFolder(folder.id)
        folderDao.delete(folder)
    }

    // Boards
    fun observeBoards(): Flow<List<Board>> = boardDao.observeAll()
    fun observeFavorites(): Flow<List<Board>> = boardDao.observeFavorites()
    fun observeRecent(limit: Int): Flow<List<Board>> = boardDao.observeRecent(limit)
    fun observeBoardsInFolder(folderId: String): Flow<List<Board>> = boardDao.observeByFolder(folderId)
    fun observeBoard(id: String): Flow<Board?> = boardDao.observeById(id)
    fun searchBoards(query: String): Flow<List<Board>> = boardDao.observeSearch(query)
    suspend fun saveBoard(board: Board) = boardDao.upsert(board)
    suspend fun deleteBoard(id: String) = boardDao.deleteById(id)

    // Blocks
    fun observeBlocks(boardId: String): Flow<List<Block>> = blockDao.observeByBoard(boardId)
    suspend fun countBlocks(boardId: String): Int = blockDao.countByBoard(boardId)
    suspend fun saveBlock(block: Block) = blockDao.insert(block)
    suspend fun saveBlocks(blocks: List<Block>) = blockDao.insertAll(blocks)
    suspend fun updateBlock(block: Block) = blockDao.update(block)
    suspend fun updateBlocks(blocks: List<Block>) = blockDao.updateAll(blocks)
    suspend fun deleteBlocks(ids: List<String>) = blockDao.deleteByIds(ids)

    // Connections
    fun observeConnections(boardId: String): Flow<List<Connection>> = connectionDao.observeByBoard(boardId)
    suspend fun saveConnection(connection: Connection) = connectionDao.insert(connection)
    suspend fun deleteConnection(connection: Connection) = connectionDao.delete(connection)
    suspend fun deleteConnectionBetween(boardId: String, from: String, to: String) =
        connectionDao.deleteBetween(boardId, from, to)
}