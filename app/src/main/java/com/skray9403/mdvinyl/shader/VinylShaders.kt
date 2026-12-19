package com.skray9403.mdvinyl.shader

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.skray9403.mdvinyl.data.VinylPreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val AMBIENT_MESH_AGSL = """
uniform float2 uRes;
uniform float uTime;
uniform float2 uTilt;
uniform half4 uColorA;
uniform half4 uColorB;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uRes, float2(1.0));
    float2 p1 = float2(0.22 + 0.14 * sin(uTime * 0.35) + uTilt.x * 0.12,
                       0.24 + 0.12 * cos(uTime * 0.28) + uTilt.y * 0.10);
    float2 p2 = float2(0.78 + 0.14 * cos(uTime * 0.31) - uTilt.x * 0.10,
                       0.74 + 0.12 * sin(uTime * 0.24) - uTilt.y * 0.10);
    float d1 = length(uv - p1);
    float d2 = length(uv - p2);
    half3 base = half3(0.05, 0.05, 0.06);
    half3 col = base
        + uColorA.rgb * half(exp(-d1 * d1 * 3.8) * 0.44)
        + uColorB.rgb * half(exp(-d2 * d2 * 3.4) * 0.36);
    return half4(col, 1.0);
}
"""

@Composable
fun AmbientMeshBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    motion: DeviceMotion,
    modifier: Modifier = Modifier
) {
    val animA by animateColorAsState(primaryColor, tween(700), label = "meshA")
    val animB by animateColorAsState(secondaryColor, tween(700), label = "meshB")
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                timeSec = ((now - start) / 1_000_000_000f) % 1000f
            }
        }
    }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try { RuntimeShader(AMBIENT_MESH_AGSL) } catch (_: Throwable) { null }
        } else null
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null) {
            runtimeShader.setFloatUniform("uRes", size.width, size.height)
            runtimeShader.setFloatUniform("uTime", timeSec)
            runtimeShader.setFloatUniform("uTilt", motion.tiltX, motion.tiltY)
            runtimeShader.setColorUniform("uColorA", android.graphics.Color.valueOf(animA.red, animA.green, animA.blue, 1f).toArgb())
            runtimeShader.setColorUniform("uColorB", android.graphics.Color.valueOf(animB.red, animB.green, animB.blue, 1f).toArgb())
            drawRect(brush = ShaderBrush(runtimeShader))
        } else {
            drawRect(Color(0xFF0D0D0F))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(animA.copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(size.width * (0.25f + motion.tiltX * 0.1f), size.height * 0.25f),
                    radius = size.maxDimension * 0.65f
                ),
                radius = size.maxDimension * 0.65f,
                center = Offset(size.width * 0.25f, size.height * 0.25f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(animB.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.8f, size.height * 0.78f),
                    radius = size.maxDimension * 0.6f
                ),
                radius = size.maxDimension * 0.6f,
                center = Offset(size.width * 0.8f, size.height * 0.78f)
            )
        }
    }
}

@Composable
fun VinylDiscCanvas(
    preset: VinylPreset,
    overrideStyle: String?,
    coverArt: ImageBitmap?,
    rotationDegrees: () -> Float,
    motion: DeviceMotion,
    modifier: Modifier = Modifier
) {
    val activeStyle = overrideStyle ?: preset.style
    val particles = remember(preset.id, activeStyle) {
        val rnd = Random(preset.id * 9973 + activeStyle.hashCode())
        List(160) {
            floatArrayOf(
                rnd.nextFloat() * 2f * PI.toFloat(),
                0.38f + kotlin.math.sqrt(rnd.nextFloat()) * 0.59f,
                1.4f + rnd.nextFloat() * 3.0f,
                rnd.nextFloat()
            )
        }
    }

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val deg = rotationDegrees()

        // Drop shadow under platter
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent),
                center = center + Offset(12f, 16f),
                radius = radius * 1.07f
            ),
            radius = radius * 1.07f,
            center = center + Offset(12f, 16f)
        )

        val discClip = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(center - Offset(radius, radius), Size(radius * 2f, radius * 2f)))
        }

        clipPath(discClip) {
            rotate(degrees = deg, pivot = center) {
                // Base dark vinyl substrate
                drawCircle(color = Color(0xFF101115), radius = radius, center = center)

                // Tinted material base
                val baseAlpha = (preset.bgOpacity / 100f).coerceIn(0.24f, 0.96f)
                drawCircle(color = preset.bgColor.copy(alpha = baseAlpha), radius = radius, center = center)

                // Style-specific rendering (all 8 plist styles + holographic & pearl)
                when (activeStyle) {
                    "fluid" -> {
                        val tiltShift = Offset(motion.tiltX * radius * 0.22f, motion.tiltY * radius * 0.22f)
                        for (i in 0 until 6) {
                            val a = (i / 6f) * 2f * PI.toFloat()
                            val pCenter = center + Offset(cos(a), sin(a)) * (radius * 0.42f) + tiltShift
                            val col = if (i % 2 == 0) preset.accentColor else preset.secondaryColor
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(col.copy(alpha = 0.85f), Color.Transparent),
                                    center = pCenter,
                                    radius = radius * 0.72f
                                ),
                                radius = radius * 0.72f,
                                center = pCenter
                            )
                        }
                    }
                    "splash" -> {
                        particles.take(72).forEachIndexed { idx, p ->
                            val a = p[0]
                            val d = p[1] * radius
                            val pPos = center + Offset(cos(a) * d, sin(a) * d)
                            val col = if (idx % 2 == 0) preset.accentColor else preset.secondaryColor
                            drawLine(
                                color = col.copy(alpha = 0.55f + p[3] * 0.4f),
                                start = pPos,
                                end = pPos + Offset(cos(a), sin(a)) * (radius * (0.07f + p[3] * 0.14f)),
                                strokeWidth = p[2] * 2.4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    "marble" -> {
                        for (i in 0 until 14) {
                            val a = i * 0.45f
                            drawArc(
                                color = (if (i % 3 == 0) Color.White else preset.secondaryColor).copy(alpha = 0.16f),
                                startAngle = a * 57f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = center - Offset(radius * (0.4f + (i % 5) * 0.12f), radius * (0.4f + (i % 5) * 0.12f)),
                                size = Size(radius * 2f * (0.4f + (i % 5) * 0.12f), radius * 2f * (0.4f + (i % 5) * 0.12f)),
                                style = Stroke(width = 14f + (i % 4) * 6f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    "split" -> {
                        drawRect(
                            color = preset.secondaryColor.copy(alpha = 0.92f),
                            topLeft = center - Offset(radius, radius),
                            size = Size(radius, radius * 2f)
                        )
                    }
                    "yolk" -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0f to preset.accentColor.copy(alpha = 0.94f),
                                0.64f to preset.accentColor.copy(alpha = 0.9f),
                                0.74f to Color.Transparent,
                                center = center,
                                radius = radius
                            ),
                            radius = radius,
                            center = center
                        )
                    }
                    "glitter", "fixedGlitter" -> {
                        val cols = if (preset.sparkleColors.isNotEmpty()) {
                            preset.sparkleColors.map { VinylPreset.parseHex(it, Color.White) }
                        } else {
                            listOf(preset.accentColor, Color(0xFFFFF1C1), Color.White)
                        }
                        val shimmer = (0.65f + motion.shakeEnergy * 0.35f).coerceIn(0f, 1f)
                        particles.forEachIndexed { idx, p ->
                            val drift = motion.shakeEnergy * 0.08f * (p[3] - 0.5f)
                            val d = (p[1] + drift).coerceIn(0.38f, 0.97f) * radius
                            val pos = center + Offset(cos(p[0]) * d, sin(p[0]) * d)
                            val glint = ((cos(p[0] + motion.tiltX * 4f + motion.tiltY * 3f) + 1f) * 0.5f)
                            drawCircle(
                                color = cols[idx % cols.size].copy(alpha = (0.35f + glint * 0.65f) * shimmer),
                                radius = p[2] * (0.8f + glint * 0.7f),
                                center = pos
                            )
                        }
                    }
                    "holographic" -> {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFF4D9D), Color(0xFFFFD166), Color(0xFF06D6A0),
                                    Color(0xFF118AB2), Color(0xFF916AFF), Color(0xFFFF4D9D)
                                ),
                                center = center + Offset(motion.tiltX * 40f, motion.tiltY * 40f)
                            ),
                            radius = radius,
                            center = center,
                            alpha = 0.55f
                        )
                    }
                    "pearl" -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFDF8F5), Color(0xFFE7DCEB), Color(0xFFD2E5E3), Color(0xFF9E94A8)
                                ),
                                center = center + Offset(motion.tiltX * radius * 0.3f, motion.tiltY * radius * 0.3f),
                                radius = radius * 1.15f
                            ),
                            radius = radius,
                            center = center,
                            alpha = 0.85f
                        )
                    }
                }

                // Precision micro-grooves
                val grooveStart = radius * 0.43f
                val grooveEnd = radius * 0.96f
                var gr = grooveStart
                var ringIdx = 0
                while (gr < grooveEnd) {
                    drawCircle(
                        color = if (ringIdx % 9 == 0) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.24f),
                        radius = gr,
                        center = center,
                        style = Stroke(width = 1.1f)
                    )
                    gr += radius * 0.013f
                    ringIdx++
                }

                // Large real MD Vinyl center album-art label (41% of disc radius)
                val labelRadius = radius * 0.41f
                val labelPath = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(center - Offset(labelRadius, labelRadius), Size(labelRadius * 2f, labelRadius * 2f)))
                }
                clipPath(labelPath) {
                    if (coverArt != null) {
                        drawImage(
                            image = coverArt,
                            dstOffset = IntOffset((center.x - labelRadius).roundToInt(), (center.y - labelRadius).roundToInt()),
                            dstSize = IntSize((labelRadius * 2f).roundToInt(), (labelRadius * 2f).roundToInt())
                        )
                    } else {
                        drawCircle(color = preset.labelBgColor, radius = labelRadius, center = center)
                        drawCircle(
                            color = preset.labelFgColor.copy(alpha = 0.22f),
                            radius = labelRadius * 0.84f,
                            center = center,
                            style = Stroke(width = 2f)
                        )
                    }
                }

                // Label border + metallic spindle
                drawCircle(color = Color.Black.copy(alpha = 0.45f), radius = labelRadius, center = center, style = Stroke(width = 3f))
                drawCircle(color = Color(0xFF0A0A0D), radius = radius * 0.045f, center = center)
                drawCircle(color = Color.White.copy(alpha = 0.45f), radius = radius * 0.045f, center = center, style = Stroke(width = 2.2f))
            }

            // Fixed non-rotating conic specular vinyl sheen (shifts subtly with tilt!)
            val tiltAngle = motion.tiltX * 24f + motion.tiltY * 14f
            rotate(degrees = -38f + tiltAngle, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.00f to Color.Transparent,
                        0.07f to Color.White.copy(alpha = 0.18f),
                        0.15f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.57f to Color.White.copy(alpha = 0.14f),
                        0.65f to Color.Transparent,
                        1.00f to Color.Transparent,
                        center = center
                    ),
                    radius = radius,
                    center = center
                )
            }

            // Outer machined rim highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = radius - 1.5f,
                center = center,
                style = Stroke(width = 2.5f)
            )
        }
    }
}
