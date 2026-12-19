package com.skray9403.mdvinyl.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewCarousel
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.skray9403.mdvinyl.data.VinylPreset
import com.skray9403.mdvinyl.shader.DeviceMotion
import com.skray9403.mdvinyl.theme.MdVinylTokens
import kotlin.math.abs

@Composable
fun CrateScreen(
    presets: List<VinylPreset>,
    activeIndex: Int,
    coverLoader: (String) -> ImageBitmap?,
    fontFamily: FontFamily,
    motion: DeviceMotion = DeviceMotion(),
    onGrooveTick: () -> Unit = {},
    onOpenAlbum: (Int) -> Unit = {},
    onSelectAndSpin: (Int) -> Unit
) {
    var is3DShelf by remember { mutableStateOf(true) }
    var isPlaylistsTab by remember { mutableStateOf(false) }
    var sortAscending by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Build deduplicated / filtered index list preserving original preset index
    val displayEntries = remember(presets, isPlaylistsTab, sortAscending, searchQuery) {
        val indexed = presets.mapIndexed { idx, p -> idx to p }
            .distinctBy { it.second.title.lowercase() }
        val tabFiltered = if (isPlaylistsTab) {
            indexed.filterIndexed { i, _ -> i % 2 == 0 }
        } else {
            indexed
        }
        val queryFiltered = if (searchQuery.isBlank()) {
            tabFiltered
        } else {
            val q = searchQuery.trim().lowercase()
            tabFiltered.filter {
                it.second.title.lowercase().contains(q) || it.second.style.lowercase().contains(q)
            }
        }
        if (sortAscending) queryFiltered.sortedBy { it.second.title.lowercase() } else queryFiltered
    }

    var focusedPos by remember(displayEntries.size) {
        val initial = displayEntries.indexOfFirst { it.first == activeIndex }.coerceAtLeast(0)
        mutableIntStateOf(initial.coerceIn(0, (displayEntries.size - 1).coerceAtLeast(0)))
    }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current.density

    val focusedPreset = displayEntries.getOrNull(focusedPos)?.second ?: presets.firstOrNull() ?: return

    // Full-screen touch-blocking container so Turntable beneath never receives stray taps
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        focusedPreset.bgColor.copy(alpha = 0.94f),
                        Color(0xFF0E0E12).copy(alpha = 0.96f)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp, bottom = 88.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Authentic MD Vinyl Top Bar: [Sort] — [Albums | Playlists] — [Grid <-> 3D Shelf]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (sortAscending) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable {
                            sortAscending = !sortAscending
                            onGrooveTick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = "Sort Library",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // Segmented Albums | Playlists Pill
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "Albums", true to "Playlists").forEach { (isPl, label) ->
                        val sel = isPlaylistsTab == isPl
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (sel) Color.White else Color.Transparent)
                                .clickable {
                                    isPlaylistsTab = isPl
                                    onGrooveTick()
                                }
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (sel) Color(0xFF141418) else Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Grid <-> 3D Vinyl Crate Toggle
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable {
                            is3DShelf = !is3DShelf
                            onGrooveTick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (is3DShelf) Icons.Rounded.GridView else Icons.Rounded.ViewCarousel,
                        contentDescription = if (is3DShelf) "Switch to Grid View" else "Switch to 3D Crate",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Clean Pill Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.24f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(17.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (isPlaylistsTab) "Search playlists..." else "Search records...",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 13.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        cursorBrush = SolidColor(MdVinylTokens.AccentColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear Search",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }

            // Main Content: 3D Record Crate (Vertical Portrait / Horizontal Landscape Cover-Flow) or 3-Column Grid
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val availHeight = maxHeight
                val isLandscape = maxWidth > availHeight
                if (!is3DShelf) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (isLandscape) 5 else 3),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(displayEntries) { _, (origIdx, preset) ->
                            val bmp = remember(preset.coverAsset) { coverLoader(preset.coverAsset) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenAlbum(origIdx) },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(preset.bgColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = preset.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Text(
                                    text = preset.title,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else if (isLandscape) {
                    // Horizontal 3D Record-Store Cover-Flow Shelf (iPad / Landscape)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(displayEntries.size) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragAccum += dragAmount
                                        if (dragAccum < -60f && focusedPos < displayEntries.lastIndex) {
                                            focusedPos++
                                            dragAccum = 0f
                                            onGrooveTick()
                                        } else if (dragAccum > 60f && focusedPos > 0) {
                                            focusedPos--
                                            dragAccum = 0f
                                            onGrooveTick()
                                        }
                                    },
                                    onDragEnd = { dragAccum = 0f }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val range = (focusedPos - 4).coerceAtLeast(0)..(focusedPos + 4).coerceAtMost(displayEntries.lastIndex)
                        for (pos in range) {
                            val rel = pos - focusedPos
                            val (origIdx, item) = displayEntries[pos]
                            val bmp = remember(item.coverAsset) { coverLoader(item.coverAsset) }
                            val tx by animateFloatAsState(
                                targetValue = rel * 110f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                                label = "cfX$pos"
                            )
                            val rotY by animateFloatAsState(
                                targetValue = (rel * -28f + motion.tiltX * 10f).coerceIn(-68f, 68f),
                                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                                label = "cfRot$pos"
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (rel == 0) 1.0f else (0.86f - abs(rel) * 0.05f).coerceAtLeast(0.65f),
                                label = "cfScale$pos"
                            )
                            val cardSide = (availHeight * 0.82f).coerceAtMost(240.dp)
                            Box(
                                modifier = Modifier
                                    .zIndex(20f - abs(rel).toFloat())
                                    .size(cardSide)
                                    .graphicsLayer {
                                        translationX = tx * density
                                        rotationY = rotY
                                        scaleX = scale
                                        scaleY = scale
                                        cameraDistance = 14f * density
                                        alpha = (1f - abs(rel) * 0.14f).coerceAtLeast(0.35f)
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(item.bgColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (rel == 0) onOpenAlbum(origIdx)
                                        else {
                                            focusedPos = pos
                                            onGrooveTick()
                                        }
                                    }
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Portrait Vertical 3D Record Crate with Gyroscope Pitch Tilt + Front 3D Spine + Haptic Click-Wheel
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(displayEntries.size) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { _, dragAmount ->
                                        dragAccum += dragAmount
                                        if (dragAccum < -58f && focusedPos < displayEntries.lastIndex) {
                                            focusedPos++
                                            dragAccum = 0f
                                            onGrooveTick()
                                        } else if (dragAccum > 58f && focusedPos > 0) {
                                            focusedPos--
                                            dragAccum = 0f
                                            onGrooveTick()
                                        }
                                    },
                                    onDragEnd = { dragAccum = 0f }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val range = (focusedPos - 3).coerceAtLeast(0)..(focusedPos + 3).coerceAtMost(displayEntries.lastIndex)
                        for (pos in range) {
                            val rel = pos - focusedPos
                            val (origIdx, item) = displayEntries[pos]
                            val bmp = remember(item.coverAsset) { coverLoader(item.coverAsset) }

                            val offsetY by animateFloatAsState(
                                targetValue = rel * 78f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                                label = "crateY$pos"
                            )
                            val pitchX by animateFloatAsState(
                                targetValue = ((-44f - rel * 4f) + motion.tiltY * 14f).coerceIn(-68f, -12f),
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
                                label = "cratePitch$pos"
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (rel == 0) 1.0f else (0.92f - abs(rel) * 0.04f).coerceAtLeast(0.76f),
                                label = "crateScale$pos"
                            )

                            Column(
                                modifier = Modifier
                                    .zIndex(20f - abs(rel).toFloat())
                                    .width(284.dp)
                                    .graphicsLayer {
                                        translationY = offsetY * density
                                        rotationX = pitchX
                                        rotationY = (motion.tiltX * 8f).coerceIn(-10f, 10f)
                                        scaleX = scale
                                        scaleY = scale
                                        cameraDistance = 14f * density
                                        alpha = (1f - abs(rel) * 0.14f).coerceAtLeast(0.45f)
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(item.bgColor)
                                    .border(
                                        width = if (rel == 0) 1.5.dp else 1.dp,
                                        color = Color.White.copy(alpha = if (rel == 0) 0.42f else 0.16f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        if (rel == 0) onOpenAlbum(origIdx)
                                        else {
                                            focusedPos = pos
                                            onGrooveTick()
                                        }
                                    }
                            ) {
                                // Front cover artwork
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(216.dp)
                                        .background(item.bgColor)
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                // Authentic 3D Record Spine along bottom edge (single title + pressing style, no duplicates)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.62f))
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontFamily = fontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.style.uppercase(),
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
