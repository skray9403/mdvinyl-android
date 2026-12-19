package com.skray9403.mdvinyl.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import org.json.JSONArray

@Immutable
data class VinylPreset(
    val id: Int,
    val title: String,
    val bgHex: String,
    val bgOpacity: Int,
    val matOpacity: Int,
    val labelBgHex: String,
    val labelFgHex: String,
    val style: String,
    val liquidColors: List<String>,
    val splatter1: String,
    val splatter2: String,
    val glitterColor: String,
    val sparkleColors: List<String>,
    val splitPattern: String,
    val yolkPattern: String,
    val coverAsset: String
) {
    val bgColor: Color get() = parseHex(bgHex, Color(0xFF262626))
    val labelBgColor: Color get() = parseHex(labelBgHex, Color(0xFFF5F5F5))
    val labelFgColor: Color get() = parseHex(labelFgHex, Color(0xFF141414))

    val accentColor: Color
        get() = when {
            liquidColors.isNotEmpty() -> parseHex(liquidColors.first(), bgColor)
            splatter1.isNotBlank() -> parseHex(splatter1, bgColor)
            glitterColor.isNotBlank() -> parseHex(glitterColor, bgColor)
            sparkleColors.isNotEmpty() -> parseHex(sparkleColors.first(), bgColor)
            yolkPattern.isNotBlank() -> parseHex(yolkPattern, bgColor)
            splitPattern.isNotBlank() -> parseHex(splitPattern, bgColor)
            else -> bgColor
        }

    val secondaryColor: Color
        get() = when {
            liquidColors.size > 1 -> parseHex(liquidColors[1], Color(0xFF0F0D13))
            splatter2.isNotBlank() -> parseHex(splatter2, labelBgColor)
            sparkleColors.size > 1 -> parseHex(sparkleColors[1], Color(0xFF0150C7))
            splitPattern.isNotBlank() -> parseHex(splitPattern, Color.Black)
            else -> Color(0xFF141418)
        }

    companion object {
        fun parseHex(hex: String?, fallback: Color): Color {
            if (hex.isNullOrBlank()) return fallback
            return try {
                Color(android.graphics.Color.parseColor(hex.trim()))
            } catch (_: Throwable) {
                fallback
            }
        }
    }
}

object VinylAssetRepository {
    fun loadPresets(context: Context): List<VinylPreset> {
        val covers = loadCoverNames(context)
        val raw = context.assets.open("presets.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        val out = ArrayList<VinylPreset>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val liq = o.optJSONArray("liquidColors")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList()
            val spk = o.optJSONArray("sparkleColors")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList()
            val cover = if (covers.isNotEmpty()) covers[i % covers.size] else ""
            out.add(
                VinylPreset(
                    id = o.optInt("id", i),
                    title = o.optString("title", "Pressing #${i + 1}"),
                    bgHex = o.optString("bg", "#262626"),
                    bgOpacity = o.optInt("bgOpacity", 50),
                    matOpacity = o.optInt("matOpacity", 20),
                    labelBgHex = o.optString("labelBg", "#F5F5F5"),
                    labelFgHex = o.optString("labelFg", "#141414"),
                    style = o.optString("style", "colorLighter"),
                    liquidColors = liq,
                    splatter1 = o.optString("splatter1", ""),
                    splatter2 = o.optString("splatter2", ""),
                    glitterColor = o.optString("glitterColor", ""),
                    sparkleColors = spk,
                    splitPattern = o.optString("splitPattern", ""),
                    yolkPattern = o.optString("yolkPattern", ""),
                    coverAsset = cover
                )
            )
        }
        return out
    }

    fun loadCoverNames(context: Context): List<String> {
        return try {
            val raw = context.assets.open("covers_index.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            List(arr.length()) { arr.optString(it) }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun loadCoverBitmap(context: Context, assetName: String): Bitmap? {
        if (assetName.isBlank()) return null
        return try {
            context.assets.open("covers/$assetName").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Throwable) {
            null
        }
    }
}
