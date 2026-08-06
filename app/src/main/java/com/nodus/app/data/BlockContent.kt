package com.nodus.app.data

import org.json.JSONArray
import org.json.JSONObject

data class ChecklistItem(val text: String, val checked: Boolean)

data class ChecklistPayload(val items: List<ChecklistItem>)

data class CodePayload(val language: String, val code: String)

/** Lightweight helpers for (de)serializing block content without a serialization dependency. */
object BlockContent {

    const val DEFAULT_WIDTH = 260f
    const val DEFAULT_HEIGHT = 96f
    const val STICKY_SIZE = 200f

    fun defaultData(type: String): String = when (type) {
        "CHECKLIST" -> ChecklistPayload(listOf(ChecklistItem("", false))).encode()
        "CODE" -> CodePayload("kotlin", "").encode()
        "JSON" -> """{"json":"{\"\":\"\"}"}"""
        "PALETTE" -> PalettePayload(
            listOf("#7C4DFF", "#18FFFF", "#64FFDA", "#FFD54F", "#FF8A65"),
        ).encode()
        else -> ""
    }

    fun encodeChecklist(items: List<ChecklistItem>): String = ChecklistPayload(items).encode()

    fun decodeChecklist(data: String): List<ChecklistItem> {
        val items = mutableListOf<ChecklistItem>()
        try {
            val arr = JSONObject(data).optJSONArray("items") ?: return items
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                items.add(ChecklistItem(o.optString("text"), o.optBoolean("checked")))
            }
        } catch (_: Exception) {
        }
        return items
    }

    fun decodeCode(data: String): CodePayload {
        return try {
            val o = JSONObject(data)
            CodePayload(o.optString("language", "kotlin"), o.optString("code", ""))
        } catch (_: Exception) {
            CodePayload("kotlin", "")
        }
    }

    fun encodeCode(language: String, code: String): String = CodePayload(language, code).encode()

    fun decodePalette(data: String): List<String> {
        val colors = mutableListOf<String>()
        try {
            val arr = JSONObject(data).optJSONArray("colors") ?: return colors
            for (i in 0 until arr.length()) {
                val hex = arr.optString(i)
                if (hex.isNotBlank()) colors.add(hex)
            }
        } catch (_: Exception) {
        }
        return colors
    }

    fun encodePalette(colors: List<String>): String = PalettePayload(colors).encode()

    fun decodeJson(data: String): String {
        var raw = ""
        try {
            raw = JSONObject(data).optString("json", "{}")
            return JSONObject(raw).toString(2)
        } catch (e: Exception) {
            return try {
                JSONArray(raw).toString(2)
            } catch (_: Exception) {
                data
            }
        }
    }

    fun jsonIsValid(data: String): Boolean {
        val raw = try {
            JSONObject(data).optString("json", "")
        } catch (_: Exception) {
            return false
        }
        if (raw.isBlank()) return false
        return try {
            JSONObject(raw)
            true
        } catch (_: Exception) {
            try {
                JSONArray(raw)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun encodeJson(raw: String): String = """{"json":$raw}"""

    fun formatRawJson(raw: String): String {
        return try {
            JSONObject(raw).toString(2)
        } catch (e: Exception) {
            try {
                JSONArray(raw).toString(2)
            } catch (_: Exception) {
                raw
            }
        }
    }
}

data class PalettePayload(val colors: List<String>) {
    fun encode(): String = JSONObject().apply {
        put("colors", JSONArray(colors))
    }.toString()
}

private fun ChecklistPayload.encode(): String = JSONObject().apply {
    put("items", JSONArray(items.map { i ->
        JSONObject().put("text", i.text).put("checked", i.checked)
    }))
}.toString()

private fun CodePayload.encode(): String = JSONObject().apply {
    put("language", language)
    put("code", code)
}.toString()