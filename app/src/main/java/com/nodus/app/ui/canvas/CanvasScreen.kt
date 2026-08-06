package com.nodus.app.ui.canvas

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CallMade
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Undo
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nodus.app.di.AppContainer
import com.nodus.app.domain.model.Block
import com.nodus.app.domain.model.BlockType
import com.nodus.app.domain.model.Connection
import com.nodus.app.domain.model.safeName
import com.nodus.app.ui.components.IconContainer
import com.nodus.app.ui.theme.ConnectionColor
import com.nodus.app.ui.theme.SelectionTint
import com.nodus.app.ui.theme.SnapGuideColor
import kotlin.math.roundToInt

private enum class GestureMode { PAN_ZOOM, MOVE, RESIZE }

private const val RESIZE_THRESHOLD_DP = 18f
private const val MIN_BLOCK_DP = 60f
private const val DOUBLE_TAP_TIMEOUT_MS = 300L

@Composable
fun CanvasScreen(
    boardId: String,
    container: AppContainer,
    onBack: () -> Unit,
) {
    val viewModel: CanvasViewModel = viewModel(
        key = "canvas_$boardId",
        factory = CanvasViewModel.Factory(boardId, container.repository),
    )
    val state by viewModel.uiState.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val editingBlockId by viewModel.editingBlockId.collectAsState()
    val connectFromId by viewModel.connectFromId.collectAsState()

    val density = LocalDensity.current.density

    var viewport by remember { mutableStateOf(Viewport(Offset.Zero, 1f)) }
    val boardZoom = state.board?.zoom
    val boardPanX = state.board?.panX
    val boardPanY = state.board?.panY
    var viewportRestored by remember { mutableStateOf(false) }
    LaunchedEffect(boardZoom, boardPanX, boardPanY) {
        if (boardZoom != null && !viewportRestored) {
            viewport = Viewport(Offset(boardPanX ?: 0f, boardPanY ?: 0f), boardZoom)
            viewportRestored = true
        }
    }
    val camera = remember(viewport) { Camera(viewport.pan, viewport.zoom) }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var dragOverrides by remember { mutableStateOf<Map<String, Block>>(emptyMap()) }
    var guides by remember { mutableStateOf<List<Float>>(emptyList()) }
    var addMenuOpen by remember { mutableStateOf(false) }

    val effectiveBlocks = remember(state.blocks, dragOverrides) {
        state.blocks.map { dragOverrides[it.id] ?: it }
    }

    Scaffold(
        topBar = {
            CanvasTopBar(
                title = state.board?.title ?: "Board",
                connectActive = connectFromId != null,
                selectedCount = selectedIds.size,
                onBack = onBack,
                onConnect = {
                    val sel = selectedIds.firstOrNull()
                    if (sel != null) viewModel.beginConnect(sel)
                },
                onDelete = { viewModel.deleteSelected() },
                onUndo = { viewModel.undo() },
                onRedo = { viewModel.redo() },
            )
        },
        floatingActionButton = {
            CanvasFab(
                open = addMenuOpen,
                onToggle = { addMenuOpen = !addMenuOpen },
                onPick = { type ->
                    val world = camera.toWorldDp(
                        Offset(canvasSize.width / 2f, canvasSize.height / 2f),
                        density,
                    )
                    viewModel.createBlock(type, world)
                    addMenuOpen = false
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .onSizeChanged { canvasSize = it }
                    .canvasGestures(
                        camera = camera,
                        blocks = effectiveBlocks,
                        selectedIds = selectedIds,
                        editingBlockId = editingBlockId,
                        connectFromId = connectFromId,
                        density = density,
                        resizeThresholdDp = RESIZE_THRESHOLD_DP,
                        onCameraChange = { v ->
                            viewport = v
                            viewModel.updateViewport(v.pan, v.zoom)
                        },
                        onDragPreview = { positions ->
                            dragOverrides = state.blocks
                                .filter { it.id in positions }
                                .associate { b -> b.id to b.copy(x = positions[b.id]!!.x, y = positions[b.id]!!.y) }
                        },
                        onDragCommit = { positions ->
                            dragOverrides = emptyMap()
                            viewModel.moveBlocks(positions)
                        },
                        onResizePreview = { id, x, y, w, h ->
                            val base = dragOverrides[id] ?: state.blocks.first { it.id == id }
                            dragOverrides = dragOverrides + (id to base.copy(x = x, y = y, width = w, height = h))
                        },
                        onResizeCommit = { id ->
                            val b = dragOverrides[id]
                            dragOverrides = emptyMap()
                            if (b != null) viewModel.resizeBlock(id, b.x, b.y, b.width, b.height)
                        },
                        onGuides = { guides = it },
                        onTapEmpty = {
                            viewModel.clearSelection()
                            viewModel.stopEditing()
                        },
                        onTapBlock = { id ->
                            if (connectFromId != null) {
                                viewModel.completeConnect(id)
                            } else {
                                viewModel.selectOnly(id)
                            }
                        },
                        onDoubleTapBlock = viewModel::startEditing,
                    ),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCanvasGrid(camera)
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawConnections(
                        connections = state.connections,
                        blocks = effectiveBlocks,
                        camera = camera,
                        density = density,
                    )
                }

                effectiveBlocks.forEach { block ->
                    val screenPos = camera.toScreenDp(Offset(block.x, block.y), density)
                    val selected = block.id in selectedIds
                    val isEditing = editingBlockId == block.id
                    val showResizers = selected && !isEditing
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(screenPos.x.roundToInt(), screenPos.y.roundToInt()) }
                            .size(block.width.dp, block.height.dp)
                            .zIndex(if (isEditing) Float.MAX_VALUE else block.zIndex.toFloat())
                            .border(
                                width = if (selected) 2.dp else 0.dp,
                                color = if (selected) SelectionTint else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                            ),
                    ) {
                        BlockContent(
                            block = block,
                            editing = isEditing,
                            onUpdateData = { viewModel.updateBlockData(block.id, it) },
                            onUpdateTitle = { viewModel.updateBlockTitle(block.id, it) },
                            onDone = { viewModel.stopEditing() },
                        )
                        if (showResizers) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp)),
                            ) {
                                // Top-left resize handle
                                ResizeHandle(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset(x = -8.dp, y = -8.dp),
                                )
                                // Top-right resize handle
                                ResizeHandle(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = -8.dp),
                                )
                                // Bottom-left resize handle
                                ResizeHandle(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .offset(x = -8.dp, y = 8.dp),
                                )
                                // Bottom-right resize handle
                                ResizeHandle(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 8.dp, y = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (guides.isNotEmpty()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        guides.forEach { pos ->
                            drawLine(
                                color = SnapGuideColor,
                                start = Offset(pos, 0f),
                                end = Offset(pos, size.height),
                                strokeWidth = 1f,
                            )
                        }
                    }
                }

                val connectFromBlock = effectiveBlocks.firstOrNull { it.id == connectFromId }
                if (connectFromBlock != null && connectFromId != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val from = camera.toScreenDp(
                            Offset(
                                connectFromBlock.x + connectFromBlock.width / 2f,
                                connectFromBlock.y + connectFromBlock.height / 2f,
                            ),
                            density,
                        )
                        val to = Offset(size.width / 2f, size.height / 2f)
                        drawArrow(from, to, SnapGuideColor, strokeWidth = 2f, densityScale = camera.zoom)
                    }
                }

                if (connectFromId != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 8.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Link, contentDescription = null, tint = SnapGuideColor)
                            Text("Tap a block to connect", style = MaterialTheme.typography.labelMedium)
                            IconButton(onClick = { viewModel.cancelConnect() }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Cancel")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResizeHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(16.dp)
            .background(SnapGuideColor, CircleShape),
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CanvasTopBar(
    title: String,
    connectActive: Boolean,
    selectedCount: Int,
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onDelete: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                title,
                maxLines = 1,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            )
        },
        navigationIcon = {
            IconContainer(modifier = Modifier.size(40.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = {
            IconContainer(modifier = Modifier.size(40.dp)) {
                IconButton(
                    onClick = onConnect,
                    enabled = selectedCount > 0 && !connectActive,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        Icons.Outlined.CallMade,
                        contentDescription = "Connect",
                        tint = if (connectActive) SnapGuideColor else Color.Unspecified,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            IconContainer(modifier = Modifier.size(40.dp)) {
                IconButton(
                    onClick = onDelete,
                    enabled = selectedCount > 0,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                }
            }
            Spacer(Modifier.width(8.dp))
            IconContainer(modifier = Modifier.size(40.dp)) {
                IconButton(onClick = onUndo, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Undo, contentDescription = "Undo")
                }
            }
            Spacer(Modifier.width(8.dp))
            IconContainer(modifier = Modifier.size(40.dp)) {
                IconButton(onClick = onRedo, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Redo, contentDescription = "Redo")
                }
            }
            Spacer(Modifier.width(8.dp))
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun CanvasFab(
    open: Boolean,
    onToggle: () -> Unit,
    onPick: (BlockType) -> Unit,
) {
    if (!open) {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onToggle),
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(999.dp),
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = null,
                    tint = Color(0xFF050505),
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    "Add Block",
                    color = Color(0xFF050505),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = "Add block",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = Color(0xFF050505),
                )
            }
        }
        return
    }

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onToggle),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BlockType.entries.forEach { type ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPick(type) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(type.accent),
                    )
                    Text(
                        text = type.safeName(),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.canvasGestures(
    camera: Camera,
    blocks: List<Block>,
    selectedIds: Set<String>,
    editingBlockId: String?,
    connectFromId: String?,
    density: Float,
    resizeThresholdDp: Float,
    onCameraChange: (Viewport) -> Unit,
    onDragPreview: (Map<String, Offset>) -> Unit,
    onDragCommit: (Map<String, Offset>) -> Unit,
    onResizePreview: (String, Float, Float, Float, Float) -> Unit,
    onResizeCommit: (String) -> Unit,
    onGuides: (List<Float>) -> Unit,
    onTapEmpty: () -> Unit,
    onTapBlock: (String) -> Unit,
    onDoubleTapBlock: (String) -> Unit,
): Modifier {
    val currentCamera = rememberUpdatedState(camera)
    val currentBlocks = rememberUpdatedState(blocks)
    val currentSelected = rememberUpdatedState(selectedIds)
    val currentEditing = rememberUpdatedState(editingBlockId)
    val currentConnecting = rememberUpdatedState(connectFromId)

    val cbCameraChange = rememberUpdatedState(onCameraChange)
    val cbDragPreview = rememberUpdatedState(onDragPreview)
    val cbDragCommit = rememberUpdatedState(onDragCommit)
    val cbResizePreview = rememberUpdatedState(onResizePreview)
    val cbResizeCommit = rememberUpdatedState(onResizeCommit)
    val cbGuides = rememberUpdatedState(onGuides)
    val cbTapEmpty = rememberUpdatedState(onTapEmpty)
    val cbTapBlock = rememberUpdatedState(onTapBlock)
    val cbDoubleTap = rememberUpdatedState(onDoubleTapBlock)

    return this.pointerInput(Unit) {
        val touchSlop = viewConfiguration.touchSlop
        var lastTapTime = 0L
        var lastTapWorld: Offset? = null

        awaitEachGesture {
            val down = awaitFirstDown()
            val cam = currentCamera.value
            val worldDown = cam.toWorldDp(down.position, density)
            val blocksNow = currentBlocks.value
            val selectedNow = currentSelected.value
            val editingNow = currentEditing.value

            // While a block is being edited, let taps inside it reach its text fields.
            // Without this the canvas consumes every touch and the fields never get focus.
            if (editingNow != null) {
                val editingBlock = blocksNow.firstOrNull { it.id == editingNow }
                if (editingBlock != null &&
                    worldDown.x >= editingBlock.x && worldDown.x <= editingBlock.x + editingBlock.width &&
                    worldDown.y >= editingBlock.y && worldDown.y <= editingBlock.y + editingBlock.height
                ) {
                    return@awaitEachGesture
                }
            }

            val selectedBlocks = blocksNow.filter { it.id in selectedNow }
            val topSelected = selectedBlocks.maxByOrNull { it.zIndex }

            var mode = GestureMode.PAN_ZOOM
            var corner = if (editingNow == null && topSelected != null) {
                cornerAt(topSelected, worldDown, resizeThresholdDp)
            } else null
            val hit = if (corner == null && editingNow == null) {
                hitTestBlocks(blocksNow, worldDown)
            } else null
            mode = when {
                corner != null -> GestureMode.RESIZE
                hit != null -> GestureMode.MOVE
                else -> GestureMode.PAN_ZOOM
            }

            val moveIds = if (mode == GestureMode.MOVE) {
                if (hit != null && hit.id in selectedNow) selectedNow else setOf(hit?.id ?: "")
            } else emptySet()
            val startPositions = blocksNow
                .filter { it.id in moveIds }
                .associate { it.id to Offset(it.x, it.y) }

            val startScreen = down.position
            var lastCentroid = startScreen
            var lastSpan = 0f
            var lastPositions = startPositions
            var gestureMoved = false

            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }

                    if (pressed.isEmpty()) {
                        val upWorld = currentCamera.value.toWorldDp(down.position, density)
                        val travel = (upWorld - worldDown).getDistance()
                        if (!gestureMoved && travel < touchSlop / density) {
                            val now = SystemClock.uptimeMillis()
                            val prevTap = lastTapWorld
                            val isDouble = now - lastTapTime < DOUBLE_TAP_TIMEOUT_MS &&
                                prevTap != null &&
                                (prevTap - worldDown).getDistance() * density < touchSlop * 2f
                            if (isDouble && hit != null && currentConnecting.value == null) {
                                cbDoubleTap.value(hit.id)
                            } else if (hit != null) {
                                cbTapBlock.value(hit.id)
                            } else {
                                cbTapEmpty.value()
                            }
                            lastTapTime = now
                            lastTapWorld = worldDown
                        }
                        break
                    }

                    event.changes.forEach { it.consume() }

                    val camNow = currentCamera.value

                    if (pressed.size >= 2) {
                        if (mode == GestureMode.MOVE && gestureMoved && moveIds.isNotEmpty()) {
                            cbDragCommit.value(lastPositions)
                        }
                        mode = GestureMode.PAN_ZOOM
                        gestureMoved = true
                        val centroid = pressed
                            .fold(Offset.Zero) { acc, c -> acc + c.position }
                            .div(pressed.size.toFloat())
                        val span = if (pressed.size >= 2) {
                            (pressed[0].position - pressed[1].position).getDistance()
                        } else 0f
                        if (lastSpan > 0f && span > 0f && pressed.size >= 2) {
                            val zoomFactor = span / lastSpan
                            val worldPx = (lastCentroid - camNow.pan) / camNow.zoom
                            val newZoom = (camNow.zoom * zoomFactor).coerceIn(0.15f, 4f)
                            val newPan = centroid - worldPx * newZoom
                            cbCameraChange.value(Viewport(newPan, newZoom))
                        } else {
                            cbCameraChange.value(
                                Viewport(camNow.pan + (centroid - lastCentroid), camNow.zoom),
                            )
                        }
                        lastCentroid = centroid
                        lastSpan = span
                        continue
                    }

                    val position = pressed.first().position

                    when (mode) {
                        GestureMode.PAN_ZOOM -> {
                            gestureMoved = true
                            // Use the gesture-start camera as baseline: camNow.pan is already
                            // updated by recomposition each event, so adding (position - startScreen)
                            // to it double-counts the delta and makes the canvas jitter/glitch.
                            cbCameraChange.value(
                                Viewport(cam.pan + (position - startScreen), cam.zoom),
                            )
                        }

                        GestureMode.MOVE -> {
                            gestureMoved = true
                            val worldNow = camNow.toWorldDp(position, density)
                            val rawDelta = worldNow - worldDown
                            val movedBlocks = moveIds.mapNotNull { id ->
                                val start = startPositions[id] ?: return@mapNotNull null
                                val b = blocksNow.firstOrNull { it.id == id } ?: return@mapNotNull null
                                b.copy(x = start.x + rawDelta.x, y = start.y + rawDelta.y)
                            }
                            val others = blocksNow.filterNot { it.id in moveIds }
                            val snap = SnapEngine.compute(movedBlocks, others, rawDelta, density)
                            val delta = rawDelta + snap.delta
                            val positions = startPositions.mapValues { (id, start) ->
                                Offset(start.x + delta.x, start.y + delta.y)
                            }
                            lastPositions = positions
                            cbDragPreview.value(positions)
                            cbGuides.value(snap.guides)
                        }

                        GestureMode.RESIZE -> {
                            gestureMoved = true
                            val block = topSelected ?: continue
                            val worldNow = camNow.toWorldDp(position, density)
                            var left = block.x
                            var top = block.y
                            var right = block.x + block.width
                            var bottom = block.y + block.height
                            when (corner) {
                                ResizeCorner.TOP_LEFT -> { left = worldNow.x; top = worldNow.y }
                                ResizeCorner.TOP_RIGHT -> { right = worldNow.x; top = worldNow.y }
                                ResizeCorner.BOTTOM_LEFT -> { left = worldNow.x; bottom = worldNow.y }
                                ResizeCorner.BOTTOM_RIGHT -> { right = worldNow.x; bottom = worldNow.y }
                                null -> Unit
                            }
                            val width = (right - left).coerceAtLeast(MIN_BLOCK_DP)
                            val height = (bottom - top).coerceAtLeast(MIN_BLOCK_DP)
                            val finalLeft = when (corner) {
                                ResizeCorner.TOP_LEFT, ResizeCorner.BOTTOM_LEFT -> right - width
                                ResizeCorner.TOP_RIGHT, ResizeCorner.BOTTOM_RIGHT -> left
                                null -> left
                            }
                            val finalTop = when (corner) {
                                ResizeCorner.TOP_LEFT, ResizeCorner.TOP_RIGHT -> bottom - height
                                ResizeCorner.BOTTOM_LEFT, ResizeCorner.BOTTOM_RIGHT -> top
                                null -> top
                            }
                            cbResizePreview.value(block.id, finalLeft, finalTop, width, height)
                        }
                    }
                }
            } finally {
                when (mode) {
                    GestureMode.MOVE -> if (gestureMoved) cbDragCommit.value(lastPositions)
                    GestureMode.RESIZE -> topSelected?.let { cbResizeCommit.value(it.id) }
                    GestureMode.PAN_ZOOM -> Unit
                }
                cbGuides.value(emptyList())
            }
        }
    }
}

private fun DrawScope.drawCanvasGrid(camera: Camera) {
    val step = 20f * camera.zoom
    if (step < 6f) return
    var x = camera.pan.x % step
    if (x < 0) x += step
    while (x < size.width) {
        drawLine(
            color = Color.White.copy(alpha = 0.03f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 1f,
        )
        x += step
    }
    var y = camera.pan.y % step
    if (y < 0) y += step
    while (y < size.height) {
        drawLine(
            color = Color.White.copy(alpha = 0.03f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f,
        )
        y += step
    }
}

private fun DrawScope.drawConnections(
    connections: List<Connection>,
    blocks: List<Block>,
    camera: Camera,
    density: Float,
) {
    val byId = blocks.associateBy { it.id }
    connections.forEach { connection ->
        val from = byId[connection.fromBlockId] ?: return@forEach
        val to = byId[connection.toBlockId] ?: return@forEach
        val fromCenter = camera.toScreenDp(
            Offset(from.x + from.width / 2f, from.y + from.height / 2f),
            density,
        )
        val toCenter = camera.toScreenDp(
            Offset(to.x + to.width / 2f, to.y + to.height / 2f),
            density,
        )
        val dir = (toCenter - fromCenter).normalized()
        val radius = minOf(from.width, from.height) / 2f * camera.zoom
        val start = fromCenter + dir * radius
        val end = toCenter - dir * radius
        drawArrow(
            from = start,
            to = end,
            color = ConnectionColor.copy(alpha = 0.75f),
            strokeWidth = 2f * camera.zoom,
            densityScale = camera.zoom,
        )
        drawCircle(
            color = ConnectionColor,
            radius = 3.5f * camera.zoom,
            center = start,
        )
    }
}

/** Draws a line with a filled arrowhead at [to]. */
private fun DrawScope.drawArrow(
    from: Offset,
    to: Offset,
    color: Color,
    strokeWidth: Float,
    densityScale: Float,
) {
    drawLine(color = color, start = from, end = to, strokeWidth = strokeWidth)
    val dir = (to - from).normalized()
    val headLen = 12f * densityScale
    val headWidth = 7f * densityScale
    val tip = to
    val base = to - dir * headLen
    val perp = Offset(-dir.y, dir.x) * headWidth
    val head = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(base.x + perp.x, base.y + perp.y)
        lineTo(base.x - perp.x, base.y - perp.y)
        close()
    }
    drawPath(head, color)
}

private fun Offset.normalized(): Offset {
    val length = getDistance()
    return if (length == 0f) Offset.Zero else Offset(x / length, y / length)
}