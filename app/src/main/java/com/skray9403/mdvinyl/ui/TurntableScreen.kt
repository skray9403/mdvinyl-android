package com.skray9403.mdvinyl.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skray9403.mdvinyl.data.VinylPreset
import com.skray9403.mdvinyl.shader.DeviceMotion
import com.skray9403.mdvinyl.shader.VinylDiscCanvas
import kotlin.math.PI
import kotlin.math.atan2

@Composable
fun TurntableScreen(
    preset: VinylPreset,
    overrideStyle: String?,
    coverArt: ImageBitmap?,
    title: String,
    subtitle: String,
    isPlaying: Boolean,
    progressFraction: Float,
    is45Rpm: Boolean,
    isLiked: Boolean,
    isLiveSynced: Boolean,
    fontFamily: FontFamily,
    motion: DeviceMotion,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onGrooveTick: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenSyncSettings: () -> Unit,
    onOpenStudio: () -> Unit
) {
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var angularVelocity by remember { mutableFloatStateOf(0f) }
    var isScratching by remember { mutableStateOf(false) }

    // Tonearm drag-to-seek state
    var isDraggingArm by remember { mutableStateOf(false) }
    var draggedFraction by remember { mutableFloatStateOf(progressFraction) }
    var lastTickStep by remember { mutableStateOf(-1) }

    // Frame-locked inertial platter spin (Draw-phase read via lambda -> zero recomposition!)
    LaunchedEffect(isPlaying, is45Rpm) {
        var lastNs = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = now
                val targetVel = if (isPlaying) {
                    if (is45Rpm) 115f else 84f
                } else 0f
                angularVelocity += (targetVel - angularVelocity) * (dt * 4.2f).coerceAtMost(1f)
                if (!isScratching) {
                    rotationDeg = (rotationDeg + angularVelocity * dt) % 360f
                }
            }
        }
    }

    // Tonearm angle: -24° parked, +8° outer lead-in groove -> +30° inner run-out groove
    val activeFrac = if (isDraggingArm) draggedFraction else progressFraction.coerceIn(0f, 1f)
    val targetArmDeg = when {
        isDraggingArm -> 8f + activeFrac * 22f
        isPlaying -> 8f + activeFrac * 22f
        else -> -24f
    }
    val armDeg by animateFloatAsState(
        targetValue = targetArmDeg,
        animationSpec = spring(
            dampingRatio = if (isDraggingArm) Spring.DampingRatioNoBouncy else 0.62f,
            stiffness = if (isDraggingArm) Spring.StiffnessHigh else Spring.StiffnessLow
        ),
        label = "tonearmDeg"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal top row (real MD Vinyl sparse top chrome)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                    .clickable(onClick = onOpenSyncSettings)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Media Sync",
                    tint = if (isLiveSynced) Color(0xFF7CFFB2) else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isLiveSynced) "Live Sync" else "Connect Music",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.09f))
                        .clickable(onClick = onOpenStudio),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = "Vinyl Style",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.09f))
                        .clickable(onClick = onToggleLike),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isLiked) Color(0xFFFF4D6D) else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Real MD Vinyl Hero Stage: Oversized Left-Bleeding Vinyl + Right-Mounted Draggable Tonearm
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            val discSize = (maxWidth * 1.06f).coerceAtMost(maxHeight * 0.92f)
            val leftBleed = -(discSize * 0.27f)

            VinylDiscCanvas(
                preset = preset,
                overrideStyle = overrideStyle,
                coverArt = coverArt,
                rotationDegrees = { rotationDeg },
                motion = motion,
                modifier = Modifier
                    .size(discSize)
                    .offset(x = leftBleed)
                    .pointerInput(Unit) {
                        var lastAngle = 0f
                        detectDragGestures(
                            onDragStart = { pos ->
                                isScratching = true
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                lastAngle = atan2(pos.y - cy, pos.x - cx)
                            },
                            onDragEnd = { isScratching = false },
                            onDragCancel = { isScratching = false },
                            onDrag = { change, _ ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val a = atan2(change.position.y - cy, change.position.x - cx)
                                var delta = a - lastAngle
                                if (delta > PI) delta -= (2 * PI).toFloat()
                                if (delta < -PI) delta += (2 * PI).toFloat()
                                rotationDeg = (rotationDeg + delta * (180f / PI.toFloat())) % 360f
                                lastAngle = a
                            }
                        )
                    }
            )

            // Photorealistic Machined Tonearm (Tap to Drop/Lift, Drag to Seek!)
            MachinedTonearm(
                armAngleDeg = armDeg,
                isDragging = isDraggingArm,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .width(126.dp)
                    .height(discSize * 0.84f)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onTogglePlay() })
                    }
                    .pointerInput(progressFraction) {
                        detectDragGestures(
                            onDragStart = {
                                isDraggingArm = true
                                draggedFraction = progressFraction
                                lastTickStep = (draggedFraction * 16).toInt()
                            },
                            onDragEnd = {
                                isDraggingArm = false
                                onSeekFraction(draggedFraction)
                            },
                            onDragCancel = { isDraggingArm = false },
                            onDrag = { _, dragAmount ->
                                // Dragging left moves stylus inward toward center grooves (forward in track)
                                val deltaFrac = (-dragAmount.x / (size.width * 1.25f))
                                draggedFraction = (draggedFraction + deltaFrac).coerceIn(0f, 1f)
                                val step = (draggedFraction * 16).toInt()
                                if (step != lastTickStep) {
                                    lastTickStep = step
                                    onGrooveTick()
                                }
                            }
                        )
                    }
            )
        }

        // Real MD Vinyl Minimalist Left-Aligned Metadata + Clean Transport Row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isDraggingArm) {
                    Text(
                        text = "Seek ${(draggedFraction * 100).toInt()}%",
                        color = Color(0xFFD6C4FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Frosted Minimal Transport Pill (real MD Vinyl style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPrevious),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color(0xFF0D0D0F),
                        modifier = Modifier.size(30.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MachinedTonearm(
    armAngleDeg: Float,
    isDragging: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val pivot = Offset(size.width * 0.72f, size.height * 0.14f)

        // Machined square/rounded gimbal housing (like real MD Vinyl)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF31343D), Color(0xFF181A20)),
                start = pivot - Offset(34f, 34f),
                end = pivot + Offset(34f, 34f)
            ),
            topLeft = pivot - Offset(32f, 32f),
            size = Size(64f, 64f),
            cornerRadius = CornerRadius(18f, 18f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = pivot - Offset(32f, 32f),
            size = Size(64f, 64f),
            cornerRadius = CornerRadius(18f, 18f),
            style = Stroke(width = 1.8f)
        )

        rotate(degrees = armAngleDeg, pivot = pivot) {
            // Counterweight behind gimbal
            drawRoundRect(
                color = Color(0xFF454A56),
                topLeft = pivot + Offset(-11f, -54f),
                size = Size(22f, 24f),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // Brushed aluminum tonearm tube
            val elbow = pivot + Offset(-6f, size.height * 0.56f)
            val headTip = pivot + Offset(-48f, size.height * 0.73f)

            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF8C92A0), Color(0xFFF4F6FA), Color(0xFF6B7180))
                ),
                start = pivot,
                end = elbow,
                strokeWidth = 10.5f,
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF8C92A0), Color(0xFFF4F6FA), Color(0xFF6B7180))
                ),
                start = elbow,
                end = headTip,
                strokeWidth = 9.5f,
                cap = StrokeCap.Round
            )

            // Headshell + stylus cartridge
            rotate(degrees = 28f, pivot = headTip) {
                drawRoundRect(
                    color = if (isDragging) Color(0xFF282B36) else Color(0xFF171920),
                    topLeft = headTip - Offset(14f, 12f),
                    size = Size(28f, 48f),
                    cornerRadius = CornerRadius(7f, 7f)
                )
                drawRoundRect(
                    color = if (isDragging) Color(0xFF916AFF) else Color.White.copy(alpha = 0.30f),
                    topLeft = headTip - Offset(14f, 12f),
                    size = Size(28f, 48f),
                    cornerRadius = CornerRadius(7f, 7f),
                    style = Stroke(width = 2f)
                )
                // Stylus accent bar
                drawRoundRect(
                    color = Color(0xFF916AFF),
                    topLeft = headTip + Offset(-7f, 22f),
                    size = Size(14f, 7f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }

            // Pivot center screw
            drawCircle(color = Color(0xFF2A2E38), radius = 17f, center = pivot)
            drawCircle(color = Color(0xFFE2E6F0), radius = 6.5f, center = pivot)
        }
    }
}
