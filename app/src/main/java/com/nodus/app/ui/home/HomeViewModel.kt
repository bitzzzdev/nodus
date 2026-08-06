package com.nodus.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nodus.app.data.NodusRepository
import com.nodus.app.domain.model.Board
import com.nodus.app.domain.model.Folder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class HomeUiState(
    val isLoading: Boolean = true,
    val boards: List<Board> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val query: String = "",
)

class HomeViewModel(
    private val repository: NodusRepository,
    private val onBoardCreated: (String) -> Unit = {},
) : ViewModel() {

    val uiState: MutableStateFlow<HomeUiState> = MutableStateFlow(HomeUiState())

    init {
        viewModelScope.launch {
            repository.observeFolders().collect { folders ->
                update { it.copy(folders = folders) }
            }
        }
        viewModelScope.launch {
            repository.observeBoards().collect { boards ->
                update { it.copy(boards = boards, isLoading = false) }
            }
        }
    }

    fun onQueryChange(query: String) = update { it.copy(query = query) }

    fun createBoard() {
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            val board = Board(id = id, title = "Untitled board")
            repository.saveBoard(board)
            onBoardCreated(id)
        }
    }

    fun createFolder() {
        viewModelScope.launch {
            val folder = Folder(
                id = UUID.randomUUID().toString(),
                name = "New folder",
                updatedAt = System.currentTimeMillis(),
            )
            repository.saveFolder(folder)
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
            repository.saveBoard(
                board.copy(title = clean, updatedAt = System.currentTimeMillis()),
            )
        }
    }

    fun deleteBoard(board: Board) {
        viewModelScope.launch {
            repository.deleteBoard(board.id)
        }
    }

    fun renameFolder(folder: Folder, name: String) {
        val clean = name.trim()
        if (clean.isBlank() || clean == folder.name) return
        viewModelScope.launch {
            repository.saveFolder(folder.copy(name = clean, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch {
            repository.deleteFolderAndContents(folder)
        }
    }

    private fun update(transform: (HomeUiState) -> HomeUiState) {
        uiState.value = transform(uiState.value)
    }

    class Factory(
        private val repository: NodusRepository,
        private val onBoardClosed: (String) -> Unit,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, onBoardClosed) as T
        }
    }
}