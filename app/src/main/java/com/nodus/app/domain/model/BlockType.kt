package com.nodus.app.domain.model

import androidx.annotation.StringRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nodus.app.R
import com.nodus.app.ui.theme.BlockChecklist
import com.nodus.app.ui.theme.BlockChecklistSurface
import com.nodus.app.ui.theme.BlockCode
import com.nodus.app.ui.theme.BlockCodeSurface
import com.nodus.app.ui.theme.BlockImage
import com.nodus.app.ui.theme.BlockImageSurface
import com.nodus.app.ui.theme.BlockJson
import com.nodus.app.ui.theme.BlockJsonSurface
import com.nodus.app.ui.theme.BlockPalette
import com.nodus.app.ui.theme.BlockPaletteSurface
import com.nodus.app.ui.theme.BlockSticky
import com.nodus.app.ui.theme.BlockStickySurface
import com.nodus.app.ui.theme.BlockText
import com.nodus.app.ui.theme.BlockTextSurface

/** Kinds of blocks the canvas knows how to render. Extend to add new block types. */
enum class BlockType(
    @StringRes val labelRes: Int,
    val accent: Color,
    val surface: Color,
    val shape: RoundedCornerShape,
    val icon: ImageVector,
) {
    TEXT(
        R.string.text,
        BlockText,
        BlockTextSurface,
        RoundedCornerShape(16.dp),
        Icons.Outlined.Description,
    ),
    STICKY(
        R.string.sticky,
        BlockSticky,
        BlockStickySurface,
        RoundedCornerShape(5.dp),
        Icons.Outlined.NoteAlt,
    ),
    CHECKLIST(
        R.string.checklist,
        BlockChecklist,
        BlockChecklistSurface,
        RoundedCornerShape(20.dp),
        Icons.Outlined.FactCheck,
    ),
    CODE(
        R.string.code,
        BlockCode,
        BlockCodeSurface,
        RoundedCornerShape(6.dp),
        Icons.Outlined.Code,
    ),
    JSON(
        R.string.json,
        BlockJson,
        BlockJsonSurface,
        RoundedCornerShape(10.dp),
        Icons.Outlined.DataObject,
    ),
    IMAGE(
        R.string.image,
        BlockImage,
        BlockImageSurface,
        RoundedCornerShape(12.dp),
        Icons.Outlined.Image,
    ),
    PALETTE(
        R.string.color_palette,
        BlockPalette,
        BlockPaletteSurface,
        RoundedCornerShape(22.dp),
        Icons.Outlined.Palette,
    ),
}

fun BlockType.safeName(): String = name