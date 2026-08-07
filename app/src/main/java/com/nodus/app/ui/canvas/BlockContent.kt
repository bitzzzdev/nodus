package com.nodus.app.ui.canvas

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image as FoundationImage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nodus.app.NodusApplication
import com.nodus.app.data.BlockContent as BlockContentData
import com.nodus.app.data.ChecklistItem
import com.nodus.app.domain.model.Block
import com.nodus.app.domain.model.BlockType
import com.nodus.app.ui.theme.BlockChecklist
import com.nodus.app.ui.theme.BlockImage
import com.nodus.app.ui.theme.BlockJson
import com.nodus.app.ui.theme.BlockPalette
import com.nodus.app.ui.theme.BlockSticky
import com.nodus.app.ui.theme.MonoFont
import java.io.File

private val StickyTextColor = Color(0xFFF6EDC9)
private val ValidGreen = Color(0xFF6FE3A0)
private val InvalidRed = Color(0xFFFF6B6B)

/**
 * Renders the content of a single [Block]. Every node type behaves differently:
 * stickies look like paper notes, checklists are directly toggleable, code gets
 * line numbers, JSON shows a validity badge, palettes are copyable swatches.
 */
@Composable
fun BlockContent(
    block: Block,
    editing: Boolean,
    onUpdateData: (String) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onDone: () -> Unit,
) {
    val type = remember(block.type) {
        runCatching { BlockType.valueOf(block.type) }.getOrDefault(BlockType.TEXT)
    }
    val shape = type.shape
    val isSticky = type == BlockType.STICKY
    val isCode = type == BlockType.CODE
    val surfaceColor = type.surface

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, if (editing) type.accent.copy(alpha = 0.9f) else type.accent.copy(alpha = 0.12f), shape),
        shape = shape,
        color = surfaceColor,
        tonalElevation = 0.dp,
        shadowElevation = if (editing) 8.dp else 2.dp,
    ) {
        Column(modifier = Modifier.padding(if (isCode) 10.dp else 12.dp)) {
            if (isCode) {
                TerminalHeader(type.accent)
            }
            BlockHeader(
                block = block,
                type = type,
                sticky = isSticky,
                editing = editing,
                onUpdateTitle = onUpdateTitle,
                onDone = onDone,
            )
            Spacer(Modifier.size(if (isCode) 4.dp else 8.dp))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (type) {
                    BlockType.TEXT -> TextBlock(block, editing, onUpdateData)
                    BlockType.STICKY -> StickyBlock(block, editing, onUpdateData)
                    BlockType.CODE -> CodeBlock(block, editing, onUpdateData)
                    BlockType.JSON -> JsonBlock(block, editing, onUpdateData)
                    BlockType.CHECKLIST -> ChecklistBlock(block, editing, onUpdateData)
                    BlockType.IMAGE -> ImageBlock(block, editing, onUpdateData)
                    BlockType.PALETTE -> PaletteBlock(block, editing, onUpdateData)
                }
            }
        }
    }
}

@Composable
private fun TerminalHeader(accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(accent.copy(alpha = 0.9f), accent.copy(alpha = 0.55f), accent.copy(alpha = 0.3f))
                .forEach { dot ->
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dot),
                    )
                }
        }
        Spacer(Modifier.weight(1f))
        Icon(
            imageVector = Icons.Outlined.Code,
            contentDescription = null,
            tint = accent.copy(alpha = 0.5f),
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun BlockHeader(
    block: Block,
    type: BlockType,
    sticky: Boolean,
    editing: Boolean,
    onUpdateTitle: (String) -> Unit,
    onDone: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(26.dp)
                .clip(type.shape)
                .background(type.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = type.icon,
                contentDescription = null,
                tint = type.accent,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        var title by remember(block.id) { mutableStateOf(block.title) }
        LaunchedEffect(block.id, block.title) { title = block.title }
        TextField(
            value = title,
            onValueChange = {
                title = it
                onUpdateTitle(it)
            },
            modifier = Modifier.weight(1f),
            textStyle = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = if (sticky) StickyTextColor else Color.Unspecified,
            ),
            singleLine = true,
            placeholder = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) },
            colors = transparentFieldColors(),
        )
        if (editing) {
            IconButton(onClick = onDone, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Done",
                    tint = type.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else if (type == BlockType.CODE || type == BlockType.JSON) {
            CopyButton(block.data)
        }
    }
}

@Composable
private fun CopyButton(data: String) {
    val clipboard = LocalClipboardManager.current
    IconButton(onClick = { clipboard.setText(AnnotatedString(data)) }, modifier = Modifier.size(28.dp)) {
        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
    }
}

// ---------------------------------------------------------------- text

@Composable
private fun TextBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    if (editing) {
        var text by remember(block.data) { mutableStateOf(block.data) }
        LaunchedEffect(block.data) { if (block.data != text) text = block.data }
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxSize(),
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        LaunchedEffect(editing) { if (!editing) onUpdateData(text) }
    } else {
        Text(
            text = block.data.ifBlank { " " },
            style = MaterialTheme.typography.bodyMedium,
            color = LocalContentColor.current.copy(alpha = 0.85f),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}

// ---------------------------------------------------------------- sticky

@Composable
private fun StickyBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    if (editing) {
        var text by remember(block.data) { mutableStateOf(block.data) }
        LaunchedEffect(block.data) { if (block.data != text) text = block.data }
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxSize(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                color = StickyTextColor,
            ),
            colors = transparentFieldColors(),
        )
        LaunchedEffect(editing) { if (!editing) onUpdateData(text) }
    } else {
        Text(
            text = block.data.ifBlank { " " },
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                color = StickyTextColor,
            ),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}

// ---------------------------------------------------------------- checklist

@Composable
private fun ChecklistBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    var items by remember(block.data) { mutableStateOf(BlockContentData.decodeChecklist(block.data)) }
    val done = items.count { it.checked }

    val persist = { newItems: List<ChecklistItem> ->
        items = newItems
        if (editing) onUpdateData(BlockContentData.encodeChecklist(newItems))
    }

    val toggle = { index: Int, checked: Boolean ->
        val updated = items.toMutableList()
        updated[index] = updated[index].copy(checked = checked)
        persist(updated)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Done $done / ${items.size}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = BlockChecklist,
            )
            Spacer(Modifier.weight(1f))
            if (editing) {
                IconButton(
                    onClick = { persist(items + ChecklistItem("", false)) },
                    modifier = Modifier.size(26.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add item", modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.size(8.dp))

        val fraction = if (items.isEmpty()) 0f else done.toFloat() / items.size
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(BlockChecklist),
            )
        }

        Spacer(Modifier.size(10.dp))

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            if (items.isEmpty() && !editing) {
                Text(
                    "Nothing here yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = item.checked,
                        onCheckedChange = { toggle(index, it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = BlockChecklist,
                            checkmarkColor = Color(0xFF050505),
                        ),
                    )
                    Text(
                        item.text.ifBlank { " " },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.checked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else LocalContentColor.current,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- code

@Composable
private fun CodeBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    val payload = remember(block.data) { BlockContentData.decodeCode(block.data) }
    if (editing) {
        var code by remember(block.data) { mutableStateOf(payload.code) }
        TextField(
            value = code,
            onValueChange = { code = it },
            modifier = Modifier.fillMaxSize(),
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFont),
        )
        LaunchedEffect(editing) {
            if (!editing) onUpdateData(BlockContentData.encodeCode("", code))
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.size(4.dp))
            val lines = payload.code.lines()
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    modifier = Modifier.padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    lines.forEachIndexed { index, _ ->
                        Text(
                            (index + 1).toString(),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFont),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                    }
                }
                Text(
                    text = payload.code.ifBlank { " " },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = MonoFont,
                    color = LocalContentColor.current.copy(alpha = 0.9f),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- json

@Composable
private fun JsonBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    val formatted = remember(block.data) { BlockContentData.decodeJson(block.data) }
    if (editing) {
        var text by remember(block.data) { mutableStateOf(formatted) }
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxSize(),
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFont),
        )
        LaunchedEffect(editing) {
            if (!editing) onUpdateData(BlockContentData.encodeJson(BlockContentData.formatRawJson(text)))
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val valid = BlockContentData.jsonIsValid(block.data)
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (valid) ValidGreen else InvalidRed),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (valid) "Valid JSON" else "Invalid JSON",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (valid) ValidGreen else InvalidRed,
                )
            }
            Spacer(Modifier.size(8.dp))
            Text(
                text = formatted.ifBlank { " " },
                style = MaterialTheme.typography.bodySmall,
                fontFamily = MonoFont,
                color = BlockJson,
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        }
    }
}

// ---------------------------------------------------------------- image

@Composable
private fun ImageBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    val context = LocalContext.current
    val bitmap = remember(block.data) { decode(block.data) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            val app = context.applicationContext as NodusApplication
            val path = app.container.photoStore.importFromUri(uri)
            if (path != null) onUpdateData(path)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            FoundationImage(
                bitmap = bitmap,
                contentDescription = block.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        } else {
            Text(
                text = if (editing) "Tap to add image" else " ",
                style = MaterialTheme.typography.labelMedium,
                color = BlockImage,
            )
        }
        if (editing) {
            IconButton(
                onClick = {
                    launcher.launch("image/*")
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Icon(Icons.Outlined.Image, contentDescription = "Pick image", tint = BlockImage)
            }
        }
    }
}

// ---------------------------------------------------------------- palette

@Composable
private fun PaletteBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    val colors = remember(block.data) { BlockContentData.decodePalette(block.data) }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        colors.forEach { hex ->
            val parsed = remember(hex) {
                runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(BlockPalette)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(parsed)
                    .clickable { clipboard.setText(AnnotatedString(hex)) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hex,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (luminance(parsed) > 0.5f) Color.Black else Color.White,
                    )
                }
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = "Copy hex",
                    tint = if (luminance(parsed) > 0.5f) Color.Black else Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (editing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onUpdateData(BlockContentData.encodePalette(colors + randomHex()))
                    }
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = null,
                    tint = BlockPalette,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Add color",
                    style = MaterialTheme.typography.labelMedium,
                    color = BlockPalette,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- helpers

@Composable
private fun transparentFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    errorContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
    focusedLabelColor = LocalContentColor.current,
    unfocusedLabelColor = LocalContentColor.current.copy(alpha = 0.6f),
    cursorColor = LocalContentColor.current,
)

private fun luminance(color: Color): Float {
    val r = color.red * 255f
    val g = color.green * 255f
    val b = color.blue * 255f
    return (0.299f * r + 0.587f * g + 0.114f * b) / 255f
}

private fun decode(path: String): ImageBitmap? {
    return try {
        val file = File(path)
        if (!file.exists()) return null
        BitmapFactory.decodeFile(path)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private val paletteBase = listOf(
    "#9D6BFF", "#18FFFF", "#8BE8C2", "#FFD54F", "#FF8A65",
    "#FF80AB", "#7FD8FF", "#81C784", "#E57373", "#64B5F6",
)

private fun randomHex(): String = paletteBase.random()
