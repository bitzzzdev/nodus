package com.nodus.app.ui.canvas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.geometry.Offset
import com.nodus.app.data.BlockContent
import com.nodus.app.data.NodusRepository
import com.nodus.app.domain.model.Block
import com.nodus.app.domain.model.BlockType
import com.nodus.app.domain.model.Board
import com.nodus.app.domain.model.Connection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class Viewport(val pan: Offset, val zoom: Float)

data class CanvasUiState(
    val isLoading: Boolean = true,
    val board: Board? = null,
    val blocks: List<Block> = emptyList(),
    val connections: List<Connection> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val editingBlockId: String? = null,
    val connectFromId: String? = null,
    val blockCount: Int = 0,
)

/** Undo/redo operates on whole-canvas snapshots. */
private data class Snapshot(val blocks: List<Block>, val connections: List<Connection>)

class CanvasViewModel(
    private val boardId: String,
    private val repository: NodusRepository,
) : ViewModel() {

    private val boardFlow = repository.observeBoard(boardId)
    private val blocksFlow = repository.observeBlocks(boardId)
    private val connectionsFlow = repository.observeConnections(boardId)

    val uiState: StateFlow<CanvasUiState> =
        combine(boardFlow, blocksFlow, connectionsFlow) { board, blocks, connections ->
            CanvasUiState(
                isLoading = board == null,
                board = board,
                blocks = blocks,
                connections = connections,
                blockCount = blocks.size,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, CanvasUiState())

    private val _selectedIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedIds: StateFlow<Set<String>> = _selectedIds.asStateFlow()

    private val _editingBlockId = MutableStateFlow<String?>(null)
    val editingBlockId: StateFlow<String?> = _editingBlockId.asStateFlow()

    private val _connectFromId = MutableStateFlow<String?>(null)
    val connectFromId: StateFlow<String?> = _connectFromId.asStateFlow()

    private val undoStack = ArrayDeque<Snapshot>()
    private val redoStack = ArrayDeque<Snapshot>()

    init {
        viewModelScope.launch {
            // Seed a welcome board if it is empty so new users see the canvas immediately.
            if (boardFlow.firstOrNull() != null && repository.countBlocks(boardId) == 0) {
                seedWelcomeBoard()
            }
        }
    }

    // ---------------------------------------------------------------- selection

    fun setSelection(ids: Set<String>) {
        _selectedIds.value = ids
    }

    fun selectOnly(id: String) = setSelection(setOf(id))

    fun clearSelection() = setSelection(emptySet())

    fun toggleInSelection(id: String) {
        val current = _selectedIds.value
        setSelection(if (id in current) current - id else current + id)
    }

    fun startEditing(id: String) {
        _editingBlockId.value = id
    }

    fun stopEditing() {
        _editingBlockId.value = null
    }

    // ---------------------------------------------------------------- blocks

    fun createBlock(type: BlockType, worldDp: Offset) {
        recordSnapshot()
        val board = uiState.value.board ?: return
        val size = when (type) {
            BlockType.STICKY -> BlockContent.STICKY_SIZE
            BlockType.CHECKLIST, BlockType.CODE, BlockType.JSON -> 260f
            BlockType.IMAGE, BlockType.PALETTE -> 240f
            else -> BlockContent.DEFAULT_WIDTH
        }
        val height = when (type) {
            BlockType.STICKY -> BlockContent.STICKY_SIZE
            BlockType.CHECKLIST, BlockType.CODE, BlockType.JSON -> 200f
            BlockType.IMAGE, BlockType.PALETTE -> 180f
            else -> BlockContent.DEFAULT_HEIGHT
        }
        val block = Block(
            id = UUID.randomUUID().toString(),
            boardId = boardId,
            type = type.name,
            x = worldDp.x,
            y = worldDp.y,
            width = size,
            height = height,
            zIndex = (uiState.value.blocks.maxOfOrNull { it.zIndex } ?: 0) + 1,
            data = BlockContent.defaultData(type.name),
        )
        viewModelScope.launch {
            repository.saveBlock(block)
            setSelection(setOf(block.id))
            _editingBlockId.value = if (type == BlockType.TEXT || type == BlockType.STICKY) block.id else null
        }
    }

    fun moveBlocks(positions: Map<String, Offset>) {
        recordSnapshot()
        viewModelScope.launch {
            val ids = positions.keys
            val current = repositoryBlocks(ids)
            val updated = current.map { b ->
                val p = positions[b.id] ?: return@map b
                b.copy(x = p.x, y = p.y, updatedAt = System.currentTimeMillis())
            }
            repository.updateBlocks(updated)
        }
    }

    fun resizeBlock(blockId: String, x: Float, y: Float, width: Float, height: Float) {
        recordSnapshot()
        viewModelScope.launch {
            val b = repositoryBlocks(setOf(blockId)).firstOrNull() ?: return@launch
            repository.updateBlock(
                b.copy(x = x, y = y, width = width.coerceAtLeast(60f), height = height.coerceAtLeast(40f)),
            )
        }
    }

    fun updateBlockData(blockId: String, data: String) {
        viewModelScope.launch {
            val b = repositoryBlocks(setOf(blockId)).firstOrNull() ?: return@launch
            repository.updateBlock(b.copy(data = data, updatedAt = System.currentTimeMillis()))
        }
    }

    fun updateBlockTitle(blockId: String, title: String) {
        viewModelScope.launch {
            val b = repositoryBlocks(setOf(blockId)).firstOrNull() ?: return@launch
            repository.updateBlock(b.copy(title = title, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        recordSnapshot()
        _editingBlockId.value = null
        viewModelScope.launch {
            repository.deleteBlocks(ids.toList())
            setSelection(emptySet())
        }
    }

    fun duplicateSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        recordSnapshot()
        viewModelScope.launch {
            val blocks = repositoryBlocks(ids)
            val copies = blocks.map { b ->
                b.copy(
                    id = UUID.randomUUID().toString(),
                    x = b.x + 24f,
                    y = b.y + 24f,
                    zIndex = b.zIndex + 1,
                )
            }
            repository.saveBlocks(copies)
            setSelection(copies.map { it.id }.toSet())
        }
    }

    // ---------------------------------------------------------------- connections

    fun beginConnect(fromId: String) {
        _connectFromId.value = fromId
    }

    fun cancelConnect() {
        _connectFromId.value = null
    }

    fun completeConnect(toId: String) {
        val fromId = _connectFromId.value ?: return
        if (fromId == toId) {
            _connectFromId.value = null
            return
        }
        _connectFromId.value = null
        recordSnapshot()
        viewModelScope.launch {
            val existing = uiState.value.connections.firstOrNull {
                it.fromBlockId == fromId && it.toBlockId == toId
            }
            if (existing != null) {
                repository.deleteConnection(existing)
            } else {
                repository.saveConnection(
                    Connection(
                        id = UUID.randomUUID().toString(),
                        boardId = boardId,
                        fromBlockId = fromId,
                        toBlockId = toId,
                    ),
                )
            }
        }
    }

    // ---------------------------------------------------------------- viewport

    fun updateViewport(pan: Offset, zoom: Float) {
        val b = uiState.value.board ?: return
        val clamped = zoom.coerceIn(0.15f, 4f)
        _viewport = Viewport(pan, clamped)
        viewModelScope.launch {
            repository.saveBoard(
                b.copy(panX = pan.x, panY = pan.y, zoom = clamped, updatedAt = System.currentTimeMillis()),
            )
        }
    }

    // ---------------------------------------------------------------- undo / redo

    fun undo() {
        val snapshot = undoStack.removeLastOrNull() ?: return
        val current = Snapshot(
            blocks = uiState.value.blocks,
            connections = uiState.value.connections,
        )
        redoStack.addLast(current)
        restore(snapshot)
    }

    fun redo() {
        val snapshot = redoStack.removeLastOrNull() ?: return
        val current = Snapshot(
            blocks = uiState.value.blocks,
            connections = uiState.value.connections,
        )
        undoStack.addLast(current)
        restore(snapshot)
    }

    private fun recordSnapshot() {
        undoStack.addLast(Snapshot(uiState.value.blocks, uiState.value.connections))
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
    }

    private fun restore(snapshot: Snapshot) {
        _editingBlockId.value = null
        viewModelScope.launch {
            val currentIds = uiState.value.blocks.map { it.id }
            val targetIds = snapshot.blocks.map { it.id }
            val removed = currentIds - targetIds
            if (removed.isNotEmpty()) repository.deleteBlocks(removed)
            repository.saveBlocks(snapshot.blocks)
            // Connections: naive restore by deleting board connections and re-adding surviving ones.
            val currentConns = uiState.value.connections
            currentConns.forEach { repository.deleteConnection(it) }
            snapshot.connections.forEach { repository.saveConnection(it) }
            setSelection(emptySet())
        }
    }

    // ---------------------------------------------------------------- helpers

    private var _viewport = Viewport(Offset.Zero, 1f)

    private suspend fun repositoryBlocks(ids: Set<String>): List<Block> {
        val fresh = uiState.value.blocks.filter { it.id in ids }
        return if (fresh.isNotEmpty()) fresh else emptyList()
    }

    private suspend fun seedWelcomeBoard() {
        val block = Block(
            id = UUID.randomUUID().toString(),
            boardId = boardId,
            type = BlockType.TEXT.name,
            x = 0f,
            y = 0f,
            width = 320f,
            height = 120f,
            zIndex = 1,
            title = "Welcome to Nodus",
            data = "Drag blocks around the infinite canvas.\nPinch to zoom, drag on empty space to select.",
        )
        repository.saveBlock(block)
    }

    class Factory(
        private val boardId: String,
        private val repository: NodusRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CanvasViewModel(boardId, repository) as T
        }
    }
}