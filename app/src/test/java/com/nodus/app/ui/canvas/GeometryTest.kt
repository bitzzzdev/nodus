package com.nodus.app.ui.canvas

import androidx.compose.ui.geometry.Offset
import com.nodus.app.domain.model.Block
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun testBlock(
    id: String,
    x: Float,
    y: Float,
    width: Float = 100f,
    height: Float = 80f,
    zIndex: Int = 0,
): Block = Block(
    id = id,
    boardId = "board",
    type = "TEXT",
    x = x,
    y = y,
    width = width,
    height = height,
    zIndex = zIndex,
)

class CameraTest {

    @Test
    fun identityCamera_roundTripsWorldAndScreen() {
        val camera = Camera(pan = Offset.Zero, zoom = 1f)
        val world = Offset(120f, 40f)
        assertEquals(world, camera.toWorldDp(camera.toScreenDp(world, 3f), 3f))
    }

    @Test
    fun zoomedCamera_pansAndScales() {
        val camera = Camera(pan = Offset(200f, 100f), zoom = 2f)
        val screen = camera.toScreenDp(Offset(50f, 25f), 2f)
        assertEquals(Offset(400f, 200f), screen)
        assertEquals(Offset(50f, 25f), camera.toWorldDp(screen, 2f))
    }

    @Test
    fun rectToScreen_preservesAspect() {
        val camera = Camera(pan = Offset.Zero, zoom = 1f)
        val rect = camera.rectToScreen(
            androidx.compose.ui.geometry.Rect(0f, 0f, 100f, 50f),
            2f,
        )
        assertEquals(0f, rect.left)
        assertEquals(0f, rect.top)
        assertEquals(200f, rect.right)
        assertEquals(100f, rect.bottom)
    }
}

class SnapEngineTest {

    @Test
    fun farApart_returnsNoSnap() {
        val dragged = listOf(testBlock("a", x = 0f, y = 0f))
        val others = listOf(testBlock("b", x = 1000f, y = 1000f))
        val result = SnapEngine.compute(dragged, others, Offset.Zero, 2f)
        assertEquals(Offset.Zero, result.delta)
        assertTrue(result.guides.isEmpty())
    }

    @Test
    fun closeEdges_snapsToAlignment() {
        val dragged = listOf(testBlock("a", x = 93f, y = 0f))
        val others = listOf(testBlock("b", x = 100f, y = 0f))
        val result = SnapEngine.compute(dragged, others, Offset.Zero, 2f)
        // dragged left edge (93) is 7dp from other left (100): snap by +7
        assertEquals(7f, result.delta.x, 0.001f)
        assertTrue(result.guides.isNotEmpty())
    }

    @Test
    fun gridSnap_alignsTo20dpGrid() {
        val dragged = listOf(testBlock("a", x = 15f, y = 19f))
        val result = SnapEngine.compute(dragged, emptyList(), Offset.Zero, 2f)
        assertEquals(5f, result.delta.x, 0.001f) // round(15/20)*20 = 20 -> +5
        assertEquals(1f, result.delta.y, 0.001f) // round(19/20)*20 = 20 -> +1
    }
}

class HitTestTest {

    @Test
    fun hitInsideBlock_returnsBlock() {
        val block = testBlock("a", x = 10f, y = 10f)
        val hit = hitTestBlocks(listOf(block), Offset(50f, 50f))
        assertEquals(block.id, hit?.id)
    }

    @Test
    fun hitOutside_returnsNull() {
        val block = testBlock("a", x = 10f, y = 10f)
        assertNull(hitTestBlocks(listOf(block), Offset(500f, 500f)))
    }

    @Test
    fun overlappingBlocks_returnsTopmost() {
        val bottom = testBlock("a", x = 0f, y = 0f, zIndex = 0)
        val top = testBlock("b", x = 0f, y = 0f, zIndex = 5)
        val hit = hitTestBlocks(listOf(bottom, top), Offset(20f, 20f))
        assertEquals(top.id, hit?.id)
    }

    @Test
    fun cornerAt_detectsCorners() {
        val block = testBlock("a", x = 0f, y = 0f)
        assertEquals(ResizeCorner.TOP_LEFT, cornerAt(block, Offset(2f, 2f), 10f))
        assertEquals(ResizeCorner.BOTTOM_RIGHT, cornerAt(block, Offset(98f, 78f), 10f))
        assertNull(cornerAt(block, Offset(50f, 40f), 10f))
    }
}