package com.nodus.app.ui.canvas

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.unit.dp
import com.nodus.app.NodusApplication
import com.nodus.app.data.BlockContent as BlockContentData
import com.nodus.app.data.ChecklistItem
import com.nodus.app.domain.model.Block
import com.nodus.app.domain.model.BlockType
import com.nodus.app.ui.theme.AmoledSurfaceVariant
import com.nodus.app.ui.theme.BlockChecklist
import com.nodus.app.ui.theme.BlockCode
import com.nodus.app.ui.theme.BlockImage
import com.nodus.app.ui.theme.BlockJson
import com.nodus.app.ui.theme.BlockPalette
import com.nodus.app.ui.theme.MonoFont
import java.io.File

/**
 * Renders the content of a single [Block] inside its pinned rectangular frame.
 * When [editing] is true interactive editors (text fields, checklist toggles, image
 * picker) are shown; otherwise a read-only preview is drawn.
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
    val shape = RoundedCornerShape(12.dp)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, if (editing) type.accent else Color.Transparent, shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        shadowElevation = if (editing) 8.dp else 2.dp,
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            BlockHeader(
                block = block,
                type = type,
                editing = editing,
                onUpdateTitle = onUpdateTitle,
                onDone = onDone,
            )
            Spacer(Modifier.size(4.dp))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (type) {
                    BlockType.TEXT, BlockType.STICKY -> TextBlock(block, editing, onUpdateData)
                    BlockType.CODE -> CodeBlock(block, editing, onUpdateData)
                    BlockType.JSON -> JsonBlock(block, editing, onUpdateData)
                    BlockType.CHECKLIST -> ChecklistBlock(block, editing, onUpdateData)
                    BlockType.IMAGE -> ImageBlock(block, editing, onUpdateData)
                    BlockType.PALETTE -> PaletteBlock(block)
                }
            }
        }
    }
}

@Composable
private fun BlockHeader(
    block: Block,
    type: BlockType,
    editing: Boolean,
    onUpdateTitle: (String) -> Unit,
    onDone: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 4.dp, height = 18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(type.accent),
        )
        Spacer(Modifier.width(8.dp))
        var title by remember(block.id) { mutableStateOf(block.title) }
        LaunchedEffect(block.id, block.title) { title = block.title }
        TextField(
            value = title,
            onValueChange = {
                title = it
                onUpdateTitle(it)
            },
            modifier = Modifier.weight(1f),
            textStyle = MaterialTheme.typography.labelLarge,
            singleLine = true,
            placeholder = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) },
            colors = transparentFieldColors(),
        )
        if (editing) {
            IconButton(onClick = onDone, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Done",
                    tint = type.accent,
                    modifier = Modifier.size(18.dp),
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

@Composable
private fun CodeBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    val payload = remember(block.data) { BlockContentData.decodeCode(block.data) }
    if (editing) {
        var code by remember(block.data) { mutableStateOf(payload.code) }
        var lang by remember(block.data) { mutableStateOf(payload.language) }
        TextField(
            value = lang,
            onValueChange = { lang = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.labelSmall,
            colors = transparentFieldColors(),
            singleLine = true,
        )
        TextField(
            value = code,
            onValueChange = { code = it },
            modifier = Modifier.fillMaxSize(),
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFont),
        )
        LaunchedEffect(editing) {
            if (!editing) onUpdateData(BlockContentData.encodeCode(lang, code))
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Text(
                payload.language,
                style = MaterialTheme.typography.labelSmall,
                color = BlockCode,
            )
            Text(
                text = payload.code.ifBlank { " " },
                style = MaterialTheme.typography.bodySmall,
                fontFamily = MonoFont,
                color = LocalContentColor.current.copy(alpha = 0.9f),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        }
    }
}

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
        Text(
            text = formatted.ifBlank { " " },
            style = MaterialTheme.typography.bodySmall,
            fontFamily = MonoFont,
            color = BlockJson,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}

@Composable
private fun ChecklistBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    var items by remember(block.data) { mutableStateOf(BlockContentData.decodeChecklist(block.data)) }
    val done = items.count { it.checked }

    val persist = { newItems: List<ChecklistItem> ->
        items = newItems
        if (editing) onUpdateData(BlockContentData.encodeChecklist(newItems))
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            "Done $done / ${items.size}",
            style = MaterialTheme.typography.labelSmall,
            color = BlockChecklist,
        )
        items.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = item.checked,
                    onCheckedChange = { value ->
                        val updated = items.toMutableList()
                        updated[index] = updated[index].copy(checked = value)
                        persist(updated)
                    },
                )
                Text(item.text.ifBlank { " " }, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (editing) {
            IconButton(onClick = { persist(items + ChecklistItem("", false)) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "Add item", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ImageBlock(block: Block, editing: Boolean, onUpdateData: (String) -> Unit) {
    val context = LocalContext.current
    val bitmap = remember(block.data) { decode(block.data) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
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
                    launcher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmoledSurfaceVariant),
            ) {
                Icon(Icons.Outlined.Image, contentDescription = "Pick image", tint = BlockImage)
            }
        }
    }
}

@Composable
private fun PaletteBlock(block: Block) {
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
                    .clip(RoundedCornerShape(8.dp))
                    .background(parsed)
                    .clickable { clipboard.setText(AnnotatedString(hex)) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hex,
                        style = MaterialTheme.typography.labelMedium,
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
    }
}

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