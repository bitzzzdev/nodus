package com.nodus.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nodus.app.data.NodusRepository
import com.nodus.app.domain.model.Board
import com.nodus.app.domain.model.Folder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class FolderUiState(
    val isLoading: Boolean = true,
    val folder: Folder? = null,
    val boards: List<Board> = emptyList(),
)

class FolderViewModel(
    private val folderId: String,
    private val repository: NodusRepository,
    private val onBoardCreated: (String) -> Unit = {},
) : ViewModel() {

    val uiState: StateFlow<FolderUiState> =
        combine(repository.observeFolder(folderId), repository.observeBoardsInFolder(folderId)) {
                folder, boards ->
            FolderUiState(
                isLoading = folder == null,
                folder = folder,
                boards = boards,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, FolderUiState())

    fun createBoard() {
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            val board = Board(
                id = id,
                title = "Untitled board",
                folderId = folderId,
            )
            repository.saveBoard(board)
            onBoardCreated(id)
        }
    }

    fun toggleFavorite(board: Board) {
        viewModelScope.launch {
            repository.saveBoard(board.copy(isFavorite = !board.isFavorite))
        }
    }

    fun renameBoard(board: Board, title: String) {
        val clean = title.trim()
        if (clean.isBlank() || clean == board.title) return
        viewModelScope.launch {
            repository.saveBoard(board.copy(title = clean, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteBoard(board: Board) {
        viewModelScope.launch {
            repository.deleteBoard(board.id)
        }
    }

    fun renameFolder(name: String) {
        val clean = name.trim()
        val folder = uiState.value.folder ?: return
        if (clean.isBlank() || clean == folder.name) return
        viewModelScope.launch {
            repository.saveFolder(folder.copy(name = clean, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteFolder(onDeleted: () -> Unit) {
        val folder = uiState.value.folder ?: return
        viewModelScope.launch {
            repository.deleteFolderAndContents(folder)
            onDeleted()
        }
    }

    class Factory(
        private val folderId: String,
        private val repository: NodusRepository,
        private val onBoardCreated: (String) -> Unit,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FolderViewModel(folderId, repository, onBoardCreated) as T
        }
    }
}
