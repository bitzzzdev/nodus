package com.nodus.app.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * Snap-guide computation. Given a set of dragged blocks and the rest of the canvas,
 * returns the smallest alignment adjustment so edges/centers line up.
 */
object SnapEngine {

    const val SNAP_THRESHOLD_DP = 8f
    private const val GRID_STEP_DP = 20f

    data class SnapResult(
        val delta: Offset,
        val guides: List<Float>, // screen-space guide positions
    ) {
        companion object {
            val None = SnapResult(Offset.Zero, emptyList())
        }
    }

    fun compute(
        dragged: List<com.nodus.app.domain.model.Block>,
        others: List<com.nodus.app.domain.model.Block>,
        dragDelta: Offset,
        density: Float,
    ): SnapResult {
        var bestX = 0f
        var bestY = 0f
        var bestDist = SNAP_THRESHOLD_DP
        var guideXs = emptyList<Float>()
        var guideYs = emptyList<Float>()

        for (block in dragged) {
            val movedLeft = block.x + dragDelta.x
            val movedTop = block.y + dragDelta.y
            val movedCenterX = movedLeft + block.width / 2f
            val movedCenterY = movedTop + block.height / 2f
            val movedRight = movedLeft + block.width
            val movedBottom = movedTop + block.height

            for (other in others) {
                if (other.id in dragged.map { it.id }) continue
                // vertical guides (x alignment)
                checkPair(movedLeft, other.x, bestDist)?.let {
                    bestDist = it.second; bestX = it.first; guideXs = listOf(screenX(other.x, density))
                }
                checkPair(movedLeft, other.x + other.width, bestDist)?.let {
                    bestDist = it.second; bestX = it.first; guideXs = listOf(screenX(other.x + other.width, density))
                }
                checkPair(movedCenterX, other.x + other.width / 2f, bestDist)?.let {
                    bestDist = it.second; bestX = it.first; guideXs = listOf(screenX(other.x + other.width / 2f, density))
                }
                checkPair(movedRight, other.x, bestDist)?.let {
                    bestDist = it.second; bestX = it.first; guideXs = listOf(screenX(other.x, density))
                }
                checkPair(movedRight, other.x + other.width, bestDist)?.let {
                    bestDist = it.second; bestX = it.first; guideXs = listOf(screenX(other.x + other.width, density))
                }
                // horizontal guides (y alignment)
                checkPair(movedTop, other.y, bestDist)?.let {
                    bestDist = it.second; bestY = it.first; guideYs = listOf(screenY(other.y, density))
                }
                checkPair(movedTop, other.y + other.height, bestDist)?.let {
                    bestDist = it.second; bestY = it.first; guideYs = listOf(screenY(other.y + other.height, density))
                }
                checkPair(movedCenterY, other.y + other.height / 2f, bestDist)?.let {
                    bestDist = it.second; bestY = it.first; guideYs = listOf(screenY(other.y + other.height / 2f, density))
                }
                checkPair(movedBottom, other.y, bestDist)?.let {
                    bestDist = it.second; bestY = it.first; guideYs = listOf(screenY(other.y, density))
                }
                checkPair(movedBottom, other.y + other.height, bestDist)?.let {
                    bestDist = it.second; bestY = it.first; guideYs = listOf(screenY(other.y + other.height, density))
                }
            }

            // grid snapping (fallback when no block-to-block alignment is nearer)
            gridSnap(movedLeft, GRID_STEP_DP, bestDist)?.let {
                bestDist = it.second; bestX = it.first; guideXs = listOf(screenX(movedLeft - it.first, density))
            }
            gridSnap(movedTop, GRID_STEP_DP, bestDist)?.let {
                bestDist = it.second; bestY = it.first; guideYs = listOf(screenY(movedTop - it.first, density))
            }
        }

        if (bestDist >= SNAP_THRESHOLD_DP) return SnapResult.None
        return SnapResult(Offset(bestX, bestY), guideXs + guideYs)
    }

    private fun checkPair(moved: Float, target: Float, bestDist: Float): Pair<Float, Float>? {
        val diff = target - moved
        return if (kotlin.math.abs(diff) < bestDist && diff != 0f) diff to kotlin.math.abs(diff) else null
    }

    private fun gridSnap(moved: Float, step: Float, bestDist: Float): Pair<Float, Float>? {
        val nearest = kotlin.math.round(moved / step) * step
        val diff = nearest - moved
        return if (kotlin.math.abs(diff) < bestDist && diff != 0f) diff to kotlin.math.abs(diff) else null
    }

    private fun screenX(worldDp: Float, density: Float) = worldDp * density

    private fun screenY(worldDp: Float, density: Float) = worldDp * density
}

/** Simple camera mapping between screen pixels and world dp coordinates. */
data class Camera(val pan: Offset, val zoom: Float) {
    fun toWorld(screen: Offset): Offset = (screen - pan) / zoom
    fun toWorldDp(screen: Offset, density: Float): Offset = toWorld(screen) / density
    fun toScreenDp(worldDp: Offset, density: Float): Offset = worldDp * density * zoom + pan
    fun rectToScreen(rect: Rect, density: Float): Rect {
        val topLeft = toScreenDp(Offset(rect.left, rect.top), density)
        val bottomRight = toScreenDp(Offset(rect.right, rect.bottom), density)
        return Rect(topLeft, bottomRight)
    }
}

/** Hit test on blocks, top-most first. */
fun hitTestBlocks(blocks: List<com.nodus.app.domain.model.Block>, worldDp: Offset): com.nodus.app.domain.model.Block? {
    return blocks.sortedByDescending { it.zIndex }.firstOrNull { b ->
        worldDp.x >= b.x && worldDp.x <= b.x + b.width && worldDp.y >= b.y && worldDp.y <= b.y + b.height
    }
}

enum class ResizeCorner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

fun cornerAt(block: com.nodus.app.domain.model.Block, worldDp: Offset, threshold: Float): ResizeCorner? {
    val hitsLeft = worldDp.x <= block.x + threshold
    val hitsRight = worldDp.x >= block.x + block.width - threshold
    val hitsTop = worldDp.y <= block.y + threshold
    val hitsBottom = worldDp.y >= block.y + block.height - threshold
    return when {
        hitsLeft && hitsTop -> ResizeCorner.TOP_LEFT
        hitsRight && hitsTop -> ResizeCorner.TOP_RIGHT
        hitsLeft && hitsBottom -> ResizeCorner.BOTTOM_LEFT
        hitsRight && hitsBottom -> ResizeCorner.BOTTOM_RIGHT
        else -> null
    }
}