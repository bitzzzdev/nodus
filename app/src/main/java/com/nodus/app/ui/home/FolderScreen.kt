package com.nodus.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nodus.app.di.AppContainer
import com.nodus.app.domain.model.Board
import com.nodus.app.ui.components.DeleteDialog
import com.nodus.app.ui.components.RenameDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderScreen(
    folderId: String,
    container: AppContainer,
    onOpenBoard: (String) -> Unit,
    onBack: () -> Unit,
) {
    val viewModel: FolderViewModel = viewModel(
        key = "folder_$folderId",
        factory = FolderViewModel.Factory(folderId, container.repository) { boardId ->
            onOpenBoard(boardId)
        },
    )
    val state by viewModel.uiState.collectAsState()

    var renameBoardTarget by remember { mutableStateOf<Board?>(null) }
    var deleteBoardTarget by remember { mutableStateOf<Board?>(null) }
    var renameFolderOpen by remember { mutableStateOf(false) }
    var deleteFolderOpen by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.folder?.name ?: "Folder",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "${state.boards.size} boards",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    var folderMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { folderMenu = true }) {
                            Icon(
                                Icons.Outlined.MoreVert,
                                contentDescription = "Folder options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = folderMenu,
                            onDismissRequest = { folderMenu = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            DropdownMenuItem(
                                text = { Text("Rename folder") },
                                onClick = {
                                    folderMenu = false
                                    renameFolderOpen = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete folder", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    folderMenu = false
                                    deleteFolderOpen = true
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = viewModel::createBoard),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 12.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = null,
                        tint = Color(0xFF050505),
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        "New board",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF050505),
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            val accent = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val subtle = accent.copy(alpha = 0.05f)
                val path = Path().apply {
                    moveTo(-20f, size.height * 0.2f)
                    cubicTo(
                        size.width * 0.3f, size.height * 0.1f,
                        size.width * 0.6f, size.height * 0.32f,
                        size.width * 1.1f, size.height * 0.14f,
                    )
                }
                drawPath(path, color = subtle, style = Stroke(width = 2f))
                drawCircle(
                    color = subtle,
                    radius = size.height * 0.16f,
                    center = Offset(size.width * 0.9f, size.height * 0.05f),
                    style = Stroke(width = 2f),
                )
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Loading…", style = MaterialTheme.typography.bodyMedium)
                }
            } else if (state.boards.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No boards here", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            "Tap “New board” to add one to this folder",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(state.boards, key = { it.id }) { board ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .clickable { onOpenBoard(board.id) }
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    board.title.ifBlank { "Untitled board" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                                Spacer(Modifier.size(2.dp))
                                Text(
                                    formatFolderUpdated(board.updatedAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { viewModel.toggleFavorite(board) }) {
                                Icon(
                                    if (board.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Toggle favorite",
                                    tint = if (board.isFavorite) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            var menuOpen by remember(board.id) { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(
                                        Icons.Outlined.MoreVert,
                                        contentDescription = "More options",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(20.dp),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        onClick = {
                                            menuOpen = false
                                            renameBoardTarget = board
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            menuOpen = false
                                            deleteBoardTarget = board
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameBoardTarget?.let { board ->
        RenameDialog(
            title = "Rename board",
            initial = board.title.ifBlank { "Untitled board" },
            onConfirm = {
                viewModel.renameBoard(board, it)
                renameBoardTarget = null
            },
            onDismiss = { renameBoardTarget = null },
        )
    }

    deleteBoardTarget?.let { board ->
        DeleteDialog(
            title = "Delete board?",
            message = "\"${board.title.ifBlank { "Untitled board" }}\" and its canvas will be removed.",
            onConfirm = {
                viewModel.deleteBoard(board)
                deleteBoardTarget = null
            },
            onDismiss = { deleteBoardTarget = null },
        )
    }

    if (renameFolderOpen) {
        RenameDialog(
            title = "Rename folder",
            initial = state.folder?.name ?: "",
            onConfirm = {
                viewModel.renameFolder(it)
                renameFolderOpen = false
            },
            onDismiss = { renameFolderOpen = false },
        )
    }

    if (deleteFolderOpen) {
        DeleteDialog(
            title = "Delete folder?",
            message = "Boards inside this folder will move back to the home list.",
            onConfirm = {
                deleteFolderOpen = false
                viewModel.deleteFolder(onBack)
            },
            onDismiss = { deleteFolderOpen = false },
        )
    }
}

private fun formatFolderUpdated(epochMillis: Long): String {
    val now = System.currentTimeMillis()
    val diffMs = now - epochMillis
    return when {
        diffMs < 60_000L -> "just now"
        diffMs < 3_600_000L -> "${diffMs / 60_000L} min ago"
        diffMs < 86_400_000L -> "${diffMs / 3_600_000L} h ago"
        else -> "${diffMs / 86_400_000L} d ago"
    }
}
