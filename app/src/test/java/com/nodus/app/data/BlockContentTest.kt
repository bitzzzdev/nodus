package com.nodus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockContentTest {

    @Test
    fun encodeDecodeChecklist_roundTrips() {
        val items = listOf(ChecklistItem("Buy milk", true), ChecklistItem("", false))
        val encoded = BlockContent.encodeChecklist(items)
        assertEquals(items, BlockContent.decodeChecklist(encoded))
    }

    @Test
    fun decodeChecklist_garbage_returnsEmpty() {
        assertTrue(BlockContent.decodeChecklist("not json").isEmpty())
    }

    @Test
    fun encodeDecodeCode_roundTrips() {
        val payload = CodePayload("kotlin", "val x = 1")
        val encoded = BlockContent.encodeCode(payload.language, payload.code)
        assertEquals(payload, BlockContent.decodeCode(encoded))
    }

    @Test
    fun decodeCode_garbage_fallsBackToKotlin() {
        val payload = BlockContent.decodeCode("garbage")
        assertEquals("kotlin", payload.language)
        assertEquals("", payload.code)
    }

    @Test
    fun encodeDecodePalette_roundTrips() {
        val colors = listOf("#7C4DFF", "#18FFFF")
        val data = PalettePayload(colors).encode()
        assertEquals(colors, BlockContent.decodePalette(data))
    }

    @Test
    fun defaultData_createsValidJsonBlock() {
        val data = BlockContent.defaultData("JSON")
        assertTrue(data.startsWith("{\"json\":"))
        assertTrue(BlockContent.decodeJson(data).isNotBlank())
    }
}