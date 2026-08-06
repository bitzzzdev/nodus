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
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import com.nodus.app.domain.model.Folder
import com.nodus.app.ui.components.DeleteDialog
import com.nodus.app.ui.components.IconContainer
import com.nodus.app.ui.components.RenameDialog
import com.nodus.app.ui.theme.HeroCardSurface

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenBoard: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(container.repository) { boardId -> onOpenBoard(boardId) },
    )
    val state by viewModel.uiState.collectAsState()

    var renameTarget by remember { mutableStateOf<Any?>(null) }
    var deleteTarget by remember { mutableStateOf<Any?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
            DecorativeLines(modifier = Modifier.fillMaxSize())
            Column(modifier = Modifier.fillMaxSize()) {
                HomeHeader(
                    boardCount = state.boards.size,
                    folderCount = state.folders.size,
                    onOpenSettings = onOpenSettings,
                    onCreateFolder = viewModel::createFolder,
                )

                SearchField(value = state.query, onValueChange = viewModel::onQueryChange)

                when {
                    state.isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Loading…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    state.boards.isEmpty() && state.folders.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("No boards yet", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    "Tap “New board” to start your first infinite canvas",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    else -> {
                        BoardList(
                            boards = state.boards,
                            folders = state.folders,
                            onOpen = onOpenBoard,
                            onOpenFolder = onOpenFolder,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onRenameBoard = { board ->
                                renameTarget = BoardTarget(board)
                            },
                            onDeleteBoard = { board ->
                                deleteTarget = BoardTarget(board)
                            },
                            onRenameFolder = { folder ->
                                renameTarget = FolderTarget(folder)
                            },
                            onDeleteFolder = { folder ->
                                deleteTarget = FolderTarget(folder)
                            },
                        )
                    }
                }
            }
        }
    }

    when (val target = renameTarget) {
        is BoardTarget -> RenameDialog(
            title = "Rename board",
            initial = target.board.title.ifBlank { "Untitled board" },
            onConfirm = { viewModel.renameBoard(target.board, it); renameTarget = null },
            onDismiss = { renameTarget = null },
        )

        is FolderTarget -> RenameDialog(
            title = "Rename folder",
            initial = target.folder.name,
            onConfirm = { viewModel.renameFolder(target.folder, it); renameTarget = null },
            onDismiss = { renameTarget = null },
        )

        else -> Unit
    }

    when (val target = deleteTarget) {
        is BoardTarget -> DeleteDialog(
            title = "Delete board?",
            message = "\"${target.board.title.ifBlank { "Untitled board" }}\" and everything on its canvas will be removed.",
            onConfirm = { viewModel.deleteBoard(target.board); deleteTarget = null },
            onDismiss = { deleteTarget = null },
        )

        is FolderTarget -> DeleteDialog(
            title = "Delete folder?",
            message = "Boards inside \"${target.folder.name}\" will move back to the home list.",
            onConfirm = { viewModel.deleteFolder(target.folder); deleteTarget = null },
            onDismiss = { deleteTarget = null },
        )

        else -> Unit
    }
}

private sealed interface HomeTarget
private data class BoardTarget(val board: Board) : HomeTarget
private data class FolderTarget(val folder: Folder) : HomeTarget

@Composable
private fun HomeHeader(
    boardCount: Int,
    folderCount: Int,
    onOpenSettings: () -> Unit,
    onCreateFolder: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Nodus",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF2F2F2),
                )
                Text(
                    "Visual workspace",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconContainer(modifier = Modifier.size(44.dp)) {
                IconButton(onClick = onCreateFolder, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Outlined.CreateNewFolder,
                        contentDescription = "New folder",
                        tint = Color(0xFFF2F2F2),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            IconContainer(modifier = Modifier.size(44.dp)) {
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = Color(0xFFF2F2F2),
                    )
                }
            }
        }

        Spacer(Modifier.size(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = HeroCardSurface,
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                StatBlock(value = boardCount, label = "Boards")
                StatBlock(value = folderCount, label = "Folders")
                StatBlock(value = boardCount, label = "Total")
            }
        }

        Spacer(Modifier.size(24.dp))
    }
}

@Composable
private fun StatBlock(value: Int, label: String) {
    Column {
        Text(
            value.toString(),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFF2F2F2),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search boards") },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            leadingIcon = {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun BoardList(
    boards: List<Board>,
    folders: List<Folder>,
    onOpen: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onToggleFavorite: (Board) -> Unit,
    onRenameBoard: (Board) -> Unit,
    onDeleteBoard: (Board) -> Unit,
    onRenameFolder: (Folder) -> Unit,
    onDeleteFolder: (Folder) -> Unit,
) {
    val counts = remember(boards) {
        boards.groupingBy { it.folderId }.eachCount()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (folders.isNotEmpty()) {
            item {
                SectionLabel("Folders")
            }
            items(folders, key = { it.id }) { folder ->
                FolderCard(
                    folder = folder,
                    boardCount = counts[folder.id] ?: 0,
                    onClick = { onOpenFolder(folder.id) },
                    onRename = { onRenameFolder(folder) },
                    onDelete = { onDeleteFolder(folder) },
                )
            }
            item {
                Spacer(Modifier.size(8.dp))
                SectionLabel("Boards")
            }
        }
        items(boards, key = { it.id }) { board ->
            BoardCard(
                board = board,
                onClick = { onOpen(board.id) },
                onToggleFavorite = { onToggleFavorite(board) },
                onRename = { onRenameBoard(board) },
                onDelete = { onDeleteBoard(board) },
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

@Composable
private fun FolderCard(
    folder: Folder,
    boardCount: Int,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconContainer(modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Outlined.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                folder.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                if (boardCount == 1) "1 board" else "$boardCount boards",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OverflowMenu(
            menuOpen = menuOpen,
            onMenuChange = { menuOpen = it },
            onRename = onRename,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun BoardCard(
    board: Board,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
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
                formatUpdated(board.updatedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                if (board.isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Toggle favorite",
                tint = if (board.isFavorite) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OverflowMenu(
            menuOpen = menuOpen,
            onMenuChange = { menuOpen = it },
            onRename = onRename,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun OverflowMenu(
    menuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Box {
        IconButton(onClick = { onMenuChange(true) }) {
            Icon(
                Icons.Outlined.MoreVert,
                contentDescription = "More options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { onMenuChange(false) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(20.dp),
        ) {
            DropdownMenuItem(
                text = { Text("Rename") },
                onClick = {
                    onMenuChange(false)
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                onClick = {
                    onMenuChange(false)
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun DecorativeLines(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val subtle = accent.copy(alpha = 0.05f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        var path = Path().apply {
            moveTo(-20f, h * 0.18f)
            cubicTo(w * 0.3f, h * 0.08f, w * 0.6f, h * 0.3f, w * 1.1f, h * 0.12f)
        }
        drawPath(path, color = subtle, style = Stroke(width = 2f))

        path = Path().apply {
            moveTo(-20f, h * 0.7f)
            cubicTo(w * 0.25f, h * 0.85f, w * 0.7f, h * 0.6f, w * 1.1f, h * 0.78f)
        }
        drawPath(path, color = subtle, style = Stroke(width = 2f))

        drawCircle(
            color = subtle,
            radius = h * 0.18f,
            center = Offset(w * 0.92f, h * 0.06f),
            style = Stroke(width = 2f),
        )
    }
}

private fun formatUpdated(epochMillis: Long): String {
    val now = System.currentTimeMillis()
    val diffMs = now - epochMillis
    return when {
        diffMs < 60_000L -> "just now"
        diffMs < 3_600_000L -> "${diffMs / 60_000L} min ago"
        diffMs < 86_400_000L -> "${diffMs / 3_600_000L} h ago"
        else -> "${diffMs / 86_400_000L} d ago"
    }
}
