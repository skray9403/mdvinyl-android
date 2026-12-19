package com.skray9403.mdvinyl.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.skray9403.mdvinyl.data.VinylPreset
import kotlin.math.abs

@Composable
fun CrateScreen(
    presets: List<VinylPreset>,
    activeIndex: Int,
    coverLoader: (String) -> ImageBitmap?,
    fontFamily: FontFamily,
    onSelectAndSpin: (Int) -> Unit
) {
    var focusedIndex by remember(activeIndex) { mutableIntStateOf(activeIndex.coerceIn(0, (presets.size - 1).coerceAtLeast(0))) }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var isSleeveOpen by remember { mutableStateOf(false) }
    val density = LocalDensity.current.density

    val current = presets.getOrNull(focusedIndex) ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 14.dp, bottom = 104.dp, start = 20.dp, end = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Record Crate",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
                Text(
                    text = "Flick vertically · Tap sleeve to peek & spin",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }
            Text(
                text = "${focusedIndex + 1} / ${presets.size}",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // 3D Vertical Record-Store Crate Stack (real MD Vinyl phone crate flip!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(presets.size) {
                    detectVerticalDragGestures(
                        onDragEnd = { dragAccum = 0f },
                        onDragCancel = { dragAccum = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            dragAccum += dragAmount
                            val threshold = 78f
                            if (dragAccum > threshold && focusedIndex > 0) {
                                focusedIndex -= 1
                                isSleeveOpen = false
                                dragAccum = 0f
                            } else if (dragAccum < -threshold && focusedIndex < presets.lastIndex) {
                                focusedIndex += 1
                                isSleeveOpen = false
                                dragAccum = 0f
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val start = (focusedIndex - 3).coerceAtLeast(0)
            val end = (focusedIndex + 3).coerceAtMost(presets.lastIndex)

            for (idx in start..end) {
                val diff = idx - focusedIndex
                val absDiff = abs(diff)
                val item = presets[idx]
                val cover = remember(item.coverAsset) { coverLoader(item.coverAsset) }

                val targetTransY = diff * 124f
                val targetScale = (1f - absDiff * 0.10f).coerceAtLeast(0.65f)
                val targetRotX = when {
                    diff < 0 -> -24f - absDiff * 4f
                    diff > 0 -> 18f + absDiff * 3f
                    else -> 0f
                }
                val targetAlpha = (1f - absDiff * 0.24f).coerceAtLeast(0.18f)

                val animY by animateFloatAsState(
                    targetValue = targetTransY,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "crateY_$idx"
                )
                val animScale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "crateS_$idx"
                )
                val animRotX by animateFloatAsState(
                    targetValue = targetRotX,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                    label = "crateR_$idx"
                )
                val peekOffset by animateFloatAsState(
                    targetValue = if (diff == 0 && isSleeveOpen) -52f else if (diff == 0) -22f else 0f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                    label = "peek_$idx"
                )

                Box(
                    modifier = Modifier
                        .zIndex(10f - absDiff)
                        .graphicsLayer {
                            translationY = animY
                            scaleX = animScale
                            scaleY = animScale
                            rotationX = animRotX
                            alpha = targetAlpha
                            cameraDistance = 16f * density
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Peeking Vinyl Disc behind cardboard jacket
                    if (diff == 0) {
                        Box(
                            modifier = Modifier
                                .size(226.dp)
                                .offset(y = peekOffset.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(item.accentColor, item.bgColor, Color(0xFF101116))
                                    )
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(item.labelBgColor)
                            )
                        }
                    }

                    // Physical Cardboard Record Sleeve
                    Box(
                        modifier = Modifier
                            .size(246.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(item.accentColor, item.bgColor, Color(0xFF121318))
                                )
                            )
                            .border(1.2.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(18.dp))
                            .clickable {
                                if (diff == 0) {
                                    isSleeveOpen = !isSleeveOpen
                                } else {
                                    focusedIndex = idx
                                    isSleeveOpen = false
                                }
                            }
                    ) {
                        if (cover != null) {
                            Image(
                                bitmap = cover,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        // Bottom scrim + sleeve spine title
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Column {
                                Text(
                                    text = item.style.uppercase(),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.4.sp
                                )
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = fontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls: Step Up/Down + Spin on Turntable
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            AnimatedVisibility(visible = isSleeveOpen) {
                Text(
                    text = "Side A · ${current.style} pressing (${current.bgHex}) · Ready to drop needle",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { if (focusedIndex > 0) { focusedIndex -= 1; isSleeveOpen = false } },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous Sleeve", tint = Color.White)
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onSelectAndSpin(focusedIndex) }
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = Color(0xFF0D0D0F), modifier = Modifier.size(18.dp))
                    Text("Spin on Turntable", color = Color(0xFF0D0D0F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { if (focusedIndex < presets.lastIndex) { focusedIndex += 1; isSleeveOpen = false } },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next Sleeve", tint = Color.White)
                }
            }
        }
    }
}
