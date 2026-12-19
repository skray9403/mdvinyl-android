package com.skray9403.mdvinyl.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.util.concurrent.ConcurrentHashMap

enum class MlecSurfaceTexture(
    val key: String,
    val label: String,
    val assetPath: String?
) {
    AUTO("auto", "Auto MLEC", null),
    VINYL_BASE("vinyl_base", "Vinyl Base", "mlec/vinyl_base.png"),
    MARBLE("marble", "Marble", "mlec/pattern_marble.png"),
    SPLATTER("splatter", "Splatter", "mlec/pattern_splatter.png"),
    YOLK("yolk", "Yolk", "mlec/pattern_yolk.png"),
    BRUSH_1("brush_1", "Brush 1", "mlec/pattern_brush_1.png"),
    BRUSH_2("brush_2", "Brush 2", "mlec/pattern_brush_2.png"),
    NOISE("noise", "Grain", "mlec/pattern_noise.png"),
    SPLIT_1("split_1", "Split A", "mlec/pattern_split_1.png"),
    SPLIT_2("split_2", "Split B", "mlec/pattern_split_2.png"),
    NONE("none", "Shader Only", null)
}

object MdVinylMlecAssets {
    const val VINYL_BASE = "mlec/vinyl_base.png"
    const val VINYL_LABEL = "mlec/vinyl_label.png"
    const val PAPER_TEXTURE = "mlec/paper_texture.png"
    const val TONEARM_BASE = "mlec/tonearm_base.png"
    const val TONEARM_SILVER = "mlec/tonearm_silver.png"
    const val TONEARM_DARK = "mlec/tonearm_dark.png"

    private val bitmapCache = ConcurrentHashMap<String, ImageBitmap>()

    fun loadBitmap(context: Context, assetPath: String?): ImageBitmap? {
        if (assetPath.isNullOrBlank()) return null
        bitmapCache[assetPath]?.let { return it }
        return try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            val bmp = context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }?.asImageBitmap()
            if (bmp != null) {
                bitmapCache[assetPath] = bmp
            }
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun resolveSurfacePath(texture: MlecSurfaceTexture, style: String): String? {
        if (texture == MlecSurfaceTexture.NONE) return null
        if (texture != MlecSurfaceTexture.AUTO) return texture.assetPath
        val s = style.lowercase()
        return when {
            s.contains("splatter") -> "mlec/pattern_splatter.png"
            s.contains("yolk") -> "mlec/pattern_yolk.png"
            s.contains("split") -> "mlec/pattern_split_1.png"
            s.contains("marble") || s.contains("fluid") || s.contains("liquid") -> "mlec/pattern_marble.png"
            s.contains("glitter") || s.contains("sparkle") -> "mlec/pattern_noise.png"
            s.contains("brush") -> "mlec/pattern_brush_2.png"
            else -> VINYL_BASE
        }
    }
}

@Composable
fun rememberMlecBitmap(assetPath: String?): ImageBitmap? {
    val context = LocalContext.current
    return remember(assetPath) {
        MdVinylMlecAssets.loadBitmap(context, assetPath)
    }
}
