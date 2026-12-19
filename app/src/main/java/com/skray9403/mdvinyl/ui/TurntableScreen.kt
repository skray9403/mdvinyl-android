package com.skray9403.mdvinyl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.skray9403.mdvinyl.data.MdVinylMlecAssets
import com.skray9403.mdvinyl.data.MlecSurfaceTexture
import com.skray9403.mdvinyl.data.VinylPreset
import com.skray9403.mdvinyl.data.rememberMlecBitmap
import com.skray9403.mdvinyl.shader.DeviceMotion
import com.skray9403.mdvinyl.shader.VinylDiscCanvas
import com.skray9403.mdvinyl.theme.DeckTheme
import com.skray9403.mdvinyl.theme.MdVinylTokens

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
    isIdleMode: Boolean,
    isLiveSynced: Boolean,
    deckTheme: DeckTheme,
    fontFamily: FontFamily,
    motion: DeviceMotion,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onGrooveTick: () -> Unit,
    onToggleIdleMode: () -> Unit,
    onOpenSyncSettings: () -> Unit,
    onOpenAlbumSleeve: () -> Unit,
    onOpenArtistPage: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onOpenFlipCounter: () -> Unit,
    mlecTexture: MlecSurfaceTexture = MlecSurfaceTexture.AUTO,
    useMlecTonearm: Boolean = true,
    showGestureCoach: Boolean = false,
    isTrackTransitioning: Boolean = false,
    showNavChrome: Boolean = true,
    onToggleNavChrome: () -> Unit = {},
    onDismissCoach: () -> Unit = {}
) {
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var angularVelocity by remember { mutableFloatStateOf(0f) }
    var discSwipeOffset by remember { mutableFloatStateOf(0f) }
    val animatedSwipeX by animateFloatAsState(
        targetValue = discSwipeOffset,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "discSwipe"
    )

    // Tonearm drag-to-seek + pull-past-center-to-skip state
    var isDraggingArm by remember { mutableStateOf(false) }
    var draggedFraction by remember { mutableFloatStateOf(progressFraction) }
    var lastTickStep by remember { mutableIntStateOf(-1) }

    // Frame-locked inertial platter spin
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
                rotationDeg = (rotationDeg + angularVelocity * dt) % 360f
            }
        }
    }

    val activeFrac = if (isDraggingArm) draggedFraction else progressFraction.coerceIn(0f, 1f)
    val targetArmDeg = when {
        isDraggingArm -> 8f + activeFrac * 24f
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

    val paperBmp = rememberMlecBitmap(MdVinylMlecAssets.PAPER_TEXTURE)
    val activeStyleKey = overrideStyle ?: preset.style
    val surfacePath = MdVinylMlecAssets.resolveSurfacePath(mlecTexture, activeStyleKey)
    val surfaceBmp = rememberMlecBitmap(surfacePath)
    val labelBmp = rememberMlecBitmap(MdVinylMlecAssets.VINYL_LABEL)
    val baseBmp = rememberMlecBitmap(MdVinylMlecAssets.TONEARM_BASE)
    val armBmp = rememberMlecBitmap(
        if (deckTheme.isLight) MdVinylMlecAssets.TONEARM_DARK else MdVinylMlecAssets.TONEARM_SILVER
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onToggleNavChrome() }
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            // =================================================================
            // AUTHENTIC LANDSCAPE / iPAD SPLIT MODE:
            // Full Square Album Sleeve Left + Spinning Vinyl Emerging Right + Minimalist Typographic Center Label + Interactive Tonearm
            // =================================================================
            val sleeveSide = (maxHeight * 0.78f).coerceAtMost(maxWidth * 0.42f)
            val discSide = (maxHeight * 0.84f).coerceAtMost(maxWidth * 0.48f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Left: Full Square Album Sleeve (Z-indexed above vinyl edge)
                    Box(
                        modifier = Modifier
                            .zIndex(3f)
                            .size(sleeveSide)
                            .shadow(22.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(preset.bgColor)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                            .clickable { onOpenAlbumSleeve() }
                    ) {
                        if (coverArt != null) {
                            Image(
                                bitmap = coverArt,
                                contentDescription = "Open Album Sleeve",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (paperBmp != null) {
                            Image(
                                bitmap = paperBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = 0.14f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Right: Spinning Vinyl Disc emerging from behind the right sleeve edge + Typographic Center Label
                    Box(
                        modifier = Modifier
                            .zIndex(2f)
                            .offset(x = (-sleeveSide * 0.22f))
                            .size(discSide)
                            .graphicsLayer {
                                translationX = animatedSwipeX
                                rotationZ = animatedSwipeX * 0.04f
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = {
                                    onDismissCoach()
                                    onTogglePlay()
                                })
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { _, dragAmount ->
                                        discSwipeOffset = (discSwipeOffset + dragAmount).coerceIn(-160f, 160f)
                                    },
                                    onDragEnd = {
                                        if (discSwipeOffset < -75f) onNext()
                                        else if (discSwipeOffset > 75f) onPrevious()
                                        discSwipeOffset = 0f
                                    },
                                    onDragCancel = { discSwipeOffset = 0f }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        VinylDiscCanvas(
                            preset = preset,
                            overrideStyle = overrideStyle,
                            coverArt = null, // Landscape uses minimalist typographic label!
                            rotationDegrees = { rotationDeg },
                            motion = motion,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (surfaceBmp != null) {
                            Image(
                                bitmap = surfaceBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = if (surfacePath == MdVinylMlecAssets.VINYL_BASE) 0.24f else 0.36f,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .graphicsLayer { rotationZ = rotationDeg }
                            )
                        }
                        // Minimalist Typographic Center Label (matching Renz & Jalock landscape mode)
                        Box(
                            modifier = Modifier
                                .size(discSide * 0.36f)
                                .clip(CircleShape)
                                .background(preset.labelBgColor)
                                .border(1.dp, preset.labelFgColor.copy(alpha = 0.2f), CircleShape)
                                .graphicsLayer { rotationZ = rotationDeg },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = title,
                                    color = preset.labelFgColor,
                                    fontFamily = fontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF141418))
                                )
                                Text(
                                    text = subtitle,
                                    color = preset.labelFgColor.copy(alpha = 0.72f),
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Landscape Right-Mounted Interactive Tonearm (Tap to Pause/Resume, Drag to Scrub/Skip)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .width(72.dp)
                        .height(discSide * 0.92f)
                        .pointerInput(isPlaying) {
                            detectTapGestures(onTap = {
                                onDismissCoach()
                                onTogglePlay()
                            })
                        }
                        .pointerInput(progressFraction, isPlaying) {
                            detectDragGestures(
                                onDragStart = {
                                    onDismissCoach()
                                    isDraggingArm = true
                                    draggedFraction = progressFraction.coerceIn(0f, 1f)
                                    lastTickStep = (draggedFraction * 16f).toInt()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    draggedFraction = (draggedFraction - dragAmount.x / 220f).coerceIn(-0.15f, 1.08f)
                                    val step = (draggedFraction.coerceIn(0f, 1f) * 16f).toInt()
                                    if (step != lastTickStep) {
                                        lastTickStep = step
                                        onGrooveTick()
                                    }
                                },
                                onDragEnd = {
                                    isDraggingArm = false
                                    when {
                                        draggedFraction > 0.96f -> onNext()
                                        draggedFraction < -0.05f -> if (isPlaying) onTogglePlay()
                                        else -> {
                                            onSeekFraction(draggedFraction.coerceIn(0f, 0.98f))
                                            if (!isPlaying) onTogglePlay()
                                        }
                                    }
                                },
                                onDragCancel = { isDraggingArm = false }
                            )
                        }
                ) {
                    TonearmVisual(
                        useMlecTonearm = useMlecTonearm,
                        baseBmp = baseBmp,
                        armBmp = armBmp,
                        armDeg = armDeg,
                        isPlaying = isPlaying
                    )
                }
            }
        } else {
            // =================================================================
            // AUTHENTIC PORTRAIT TURNTABLE MODE:
            // Zero Progress Slider · Z-Indexed Peeking Sleeve · Tap-on-Tonearm Pause/Resume · 2-State Bottom Chrome
            // =================================================================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp, bottom = if (showNavChrome) 86.dp else 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top App Bar (fades away in Clean/Idle Mode)
                AnimatedVisibility(
                    visible = !isIdleMode && showNavChrome,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(deckTheme.glassBg)
                                .border(1.dp, deckTheme.glassBorder, CircleShape)
                                .clickable { onOpenSyncSettings() }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isTrackTransitioning || !isLiveSynced) {
                                MdVinylLoadingBadge(
                                    isLightTheme = deckTheme.isLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = Color(0xFF4ADE80),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (isLiveSynced) "Live Media Sync" else "Tap to Sync Player",
                                color = deckTheme.contentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(deckTheme.glassBg)
                                    .border(1.dp, deckTheme.glassBorder, CircleShape)
                                    .clickable { onToggleIdleMode() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Brightness4,
                                    contentDescription = "Minimal Idle Mode",
                                    tint = deckTheme.contentColor,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(deckTheme.glassBg)
                                    .border(1.dp, deckTheme.glassBorder, CircleShape)
                                    .clickable { onOpenShareStudio() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share Studio",
                                    tint = deckTheme.contentColor,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                // Slightly Left-of-Center Turntable + Z-Indexed Peeking Sleeve + Interactive Tonearm
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val discSize = (maxWidth * 0.82f).coerceAtMost(maxHeight * 0.88f).coerceAtMost(356.dp)

                    // Spinning Vinyl Disc (Swipe left/right directly on disc to switch tracks!)
                    Box(
                        modifier = Modifier
                            .zIndex(1f)
                            .align(Alignment.Center)
                            .offset(x = (-18).dp)
                            .graphicsLayer {
                                translationX = animatedSwipeX
                                rotationZ = animatedSwipeX * 0.04f
                            }
                            .size(discSize)
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = {
                                    onDismissCoach()
                                    if (isIdleMode) onToggleIdleMode() else onTogglePlay()
                                })
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { _, dragAmount ->
                                        discSwipeOffset = (discSwipeOffset + dragAmount).coerceIn(-160f, 160f)
                                    },
                                    onDragEnd = {
                                        if (discSwipeOffset < -75f) onNext()
                                        else if (discSwipeOffset > 75f) onPrevious()
                                        discSwipeOffset = 0f
                                    },
                                    onDragCancel = { discSwipeOffset = 0f }
                                )
                            }
                    ) {
                        VinylDiscCanvas(
                            preset = preset,
                            overrideStyle = overrideStyle,
                            coverArt = coverArt,
                            rotationDegrees = { rotationDeg },
                            motion = motion,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (surfaceBmp != null) {
                            Image(
                                bitmap = surfaceBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = if (surfacePath == MdVinylMlecAssets.VINYL_BASE) 0.24f else 0.36f,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .graphicsLayer { rotationZ = rotationDeg }
                            )
                        }
                        if (labelBmp != null) {
                            Image(
                                bitmap = labelBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = 0.22f,
                                modifier = Modifier
                                    .size(discSize * 0.35f)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .graphicsLayer { rotationZ = rotationDeg }
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showGestureCoach && !isIdleMode,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                        ) {
                            MdVinylTapCoach(modifier = Modifier.size(62.dp))
                        }
                    }

                    // FIX #1: Left-edge peeking album sleeve rendered ABOVE the disc in Z-order so taps always open Album Detail!
                    Box(
                        modifier = Modifier
                            .zIndex(3f)
                            .align(Alignment.CenterStart)
                            .offset(x = (-18).dp)
                            .width(64.dp)
                            .height(discSize * 0.62f)
                            .shadow(16.dp, RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                            .clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                            .background(preset.bgColor)
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                            .clickable { onOpenAlbumSleeve() }
                    ) {
                        if (coverArt != null) {
                            Image(
                                bitmap = coverArt,
                                contentDescription = "Open Album Sleeve",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (paperBmp != null) {
                            Image(
                                bitmap = paperBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = 0.16f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // FIX #7a: Right-mounted Interactive Tonearm (Tap directly to Pause/Resume at exact timestamp, Drag to Scrub/Skip!)
                    Box(
                        modifier = Modifier
                            .zIndex(4f)
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp)
                            .width(76.dp)
                            .height(discSize * 0.92f)
                            .pointerInput(isPlaying) {
                                detectTapGestures(onTap = {
                                    onDismissCoach()
                                    onTogglePlay()
                                })
                            }
                            .pointerInput(progressFraction, isPlaying) {
                                detectDragGestures(
                                    onDragStart = {
                                        onDismissCoach()
                                        isDraggingArm = true
                                        draggedFraction = progressFraction.coerceIn(0f, 1f)
                                        lastTickStep = (draggedFraction * 16f).toInt()
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        draggedFraction = (draggedFraction - dragAmount.x / 220f).coerceIn(-0.15f, 1.08f)
                                        val step = (draggedFraction.coerceIn(0f, 1f) * 16f).toInt()
                                        if (step != lastTickStep) {
                                            lastTickStep = step
                                            onGrooveTick()
                                        }
                                    },
                                    onDragEnd = {
                                        isDraggingArm = false
                                        when {
                                            draggedFraction > 0.96f -> onNext()
                                            draggedFraction < -0.05f -> if (isPlaying) onTogglePlay()
                                            else -> {
                                                onSeekFraction(draggedFraction.coerceIn(0f, 0.98f))
                                                if (!isPlaying) onTogglePlay()
                                            }
                                        }
                                    },
                                    onDragCancel = { isDraggingArm = false }
                                )
                            }
                    ) {
                        TonearmVisual(
                            useMlecTonearm = useMlecTonearm,
                            baseBmp = baseBmp,
                            armBmp = armBmp,
                            armDeg = armDeg,
                            isPlaying = isPlaying
                        )
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showGestureCoach && !isIdleMode,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = (-14).dp)
                        ) {
                            MdVinylDragCoach(modifier = Modifier.size(56.dp))
                        }
                    }
                }

                // Clean Bottom Section: 2-Line Track Metadata (NO Progress Slider!) + Mutually-Exclusive Hardware Pills
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = deckTheme.contentColor,
                                fontFamily = fontFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { onOpenAlbumSleeve() }
                            )
                            Text(
                                text = subtitle,
                                color = deckTheme.mutedContentColor,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { onOpenArtistPage() }
                            )
                        }
                    }

                    // FIX #2: Hardware pills appear ONLY in Clean Hardware State (!showNavChrome) — never stacked on top of the floating nav bar!
                    AnimatedVisibility(
                        visible = !showNavChrome && !isIdleMode,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val pillBg = if (deckTheme.isLight) Color(0xFF1A1A1E) else Color(0xFF232329)
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.verticalGradient(listOf(pillBg.copy(alpha = 0.96f), Color(0xFF0E0E12))))
                                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                        .clickable { onTogglePlay() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (isPlaying) "PAUSE" else "PLAY",
                                    color = deckTheme.mutedContentColor,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .width(52.dp)
                                            .height(34.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(pillBg, Color(0xFF0E0E12))))
                                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                            .clickable { onPrevious() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Text("PREV", color = deckTheme.mutedContentColor, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .width(52.dp)
                                            .height(34.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(pillBg, Color(0xFF0E0E12))))
                                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                            .clickable { onNext() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Text("NEXT", color = deckTheme.mutedContentColor, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                }
                            }
                        }
                    }

                    // Subtle Flip-Counter Grabber
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFlipCounter() }
                            .padding(top = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(deckTheme.contentColor.copy(alpha = 0.22f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TonearmVisual(
    useMlecTonearm: Boolean,
    baseBmp: ImageBitmap?,
    armBmp: ImageBitmap?,
    armDeg: Float,
    isPlaying: Boolean
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (useMlecTonearm && armBmp != null) {
            if (baseBmp != null) {
                Image(
                    bitmap = baseBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .size(width = 56.dp, height = 80.dp)
                )
            }
            Image(
                bitmap = armBmp,
                contentDescription = "Interactive Tonearm",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = armDeg
                        transformOrigin = TransformOrigin(0.56f, 0.14f)
                    }
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pivot = Offset(size.width * 0.54f, size.height * 0.14f)
                drawRoundRect(
                    color = Color(0xFF1F1F24),
                    topLeft = Offset(pivot.x - 24f, pivot.y - 26f),
                    size = Size(48f, 68f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFE4E4EA), Color(0xFF4B4B55)), center = pivot, radius = 20f),
                    radius = 18f,
                    center = pivot
                )
                rotate(degrees = armDeg, pivot = pivot) {
                    val elbow = Offset(pivot.x - 2f, size.height * 0.68f)
                    val tip = Offset(pivot.x - 20f, size.height * 0.84f)
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color(0xFFE5E5EC), Color(0xFF8C8C98))),
                        start = pivot,
                        end = elbow,
                        strokeWidth = 9f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFD4D4DC),
                        start = elbow,
                        end = tip,
                        strokeWidth = 8f,
                        cap = StrokeCap.Round
                    )
                    drawRoundRect(
                        color = Color(0xFF18181D),
                        topLeft = Offset(tip.x - 10f, tip.y - 8f),
                        size = Size(20f, 28f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawCircle(
                        color = if (isPlaying) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.5f),
                        radius = 3.5f,
                        center = Offset(tip.x, tip.y + 12f),
                        style = Stroke(width = 2f)
                    )
                }
            }
        }
    }
}
