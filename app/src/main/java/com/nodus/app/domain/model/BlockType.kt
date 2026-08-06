package com.nodus.app.domain.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.nodus.app.R
import com.nodus.app.ui.theme.BlockChecklist
import com.nodus.app.ui.theme.BlockCode
import com.nodus.app.ui.theme.BlockImage
import com.nodus.app.ui.theme.BlockJson
import com.nodus.app.ui.theme.BlockPalette
import com.nodus.app.ui.theme.BlockSticky
import com.nodus.app.ui.theme.BlockText

/** Kinds of blocks the canvas knows how to render. Extend to add new block types. */
enum class BlockType(
    @StringRes val labelRes: Int,
    val accent: Color,
) {
    TEXT(R.string.text, BlockText),
    STICKY(R.string.sticky, BlockSticky),
    CHECKLIST(R.string.checklist, BlockChecklist),
    CODE(R.string.code, BlockCode),
    JSON(R.string.json, BlockJson),
    IMAGE(R.string.image, BlockImage),
    PALETTE(R.string.color_palette, BlockPalette),
}

fun BlockType.safeName(): String = name