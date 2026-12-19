package com.skray9403.mdvinyl.ui

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skray9403.mdvinyl.data.MlecSurfaceTexture
import com.skray9403.mdvinyl.data.VinylPreset
import com.skray9403.mdvinyl.shader.DeviceMotion
import com.skray9403.mdvinyl.shader.VinylDiscCanvas
import com.skray9403.mdvinyl.theme.DeckTheme
import com.skray9403.mdvinyl.theme.MdDeckThemes
import com.skray9403.mdvinyl.theme.MdVinylTokens

private val ALL_VINYL_STYLES = listOf(
    "fluid" to "Liquid",
    "glitter" to "Sparkle",
    "fixedGlitter" to "Glitter",
    "splash" to "Splatter",
    "marble" to "Marble",
    "split" to "Split",
    "yolk" to "Yolk",
    "colorLighter" to "Translucent"
)

@Composable
fun QueueOverlay(
    presets: List<VinylPreset>,
    activeIndex: Int,
    shuffleOn: Boolean,
    repeatOn: Boolean,
    deckTheme: DeckTheme,
    coverLoader: (String) -> ImageBitmap?,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSelectTrack: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 18.dp, bottom = 96.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Queue",
                    color = deckTheme.contentColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap any sleeve to spin immediately",
                    color = deckTheme.mutedContentColor,
                    fontSize = 12.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (shuffleOn) MdVinylTokens.AccentColor else deckTheme.glassBg)
                        .border(1.dp, deckTheme.glassBorder, CircleShape)
                        .clickable { onToggleShuffle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleOn) Color.White else deckTheme.contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (repeatOn) MdVinylTokens.AccentColor else deckTheme.glassBg)
                        .border(1.dp, deckTheme.glassBorder, CircleShape)
                        .clickable { onToggleRepeat() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatOn) Color.White else deckTheme.contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(presets.take(40)) { idx, item ->
                val isCurrent = idx == activeIndex
                val art = remember(item.coverAsset) { coverLoader(item.coverAsset) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 18.dp)
                        .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                        .background(
                            if (isCurrent) MdVinylTokens.AccentColor.copy(alpha = 0.22f)
                            else deckTheme.glassBg.copy(alpha = 0.5f)
                        )
                        .clickable { onSelectTrack(idx) }
                        .padding(vertical = 6.dp, horizontal = 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Authentic left-peeking large album cover
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .offset(x = (-10).dp)
                            .clip(RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
                            .background(item.bgColor)
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
                    ) {
                        if (art != null) {
                            Image(
                                bitmap = art,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp, end = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MdVinylTokens.AccentColor)
                                )
                            }
                            Text(
                                text = item.title,
                                color = deckTheme.contentColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${item.style.replaceFirstChar { it.uppercase() }} Pressing · 33⅓ RPM",
                            color = deckTheme.mutedContentColor,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceBottomSheet(
    presets: List<VinylPreset>,
    activePresetIndex: Int,
    overrideStyle: String?,
    activeTheme: DeckTheme,
    is45Rpm: Boolean,
    selectedFontIndex: Int,
    onSelectStyle: (String?) -> Unit,
    onSelectTheme: (DeckTheme) -> Unit,
    onSelectPresetIndex: (Int) -> Unit,
    onToggleRpm: () -> Unit,
    onSelectFont: (Int) -> Unit,
    onDismiss: () -> Unit,
    selectedMlecTexture: MlecSurfaceTexture = MlecSurfaceTexture.AUTO,
    useMlecTonearm: Boolean = true,
    onSelectMlecTexture: (MlecSurfaceTexture) -> Unit = {},
    onToggleMlecTonearm: () -> Unit = {},
    onReplayCoach: () -> Unit = {}
) {
    val activePreset = presets.getOrNull(activePresetIndex)
    val currentStyle = overrideStyle ?: activePreset?.style ?: "fluid"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(Color(0xF5141418))
            .border(1.dp, MdVinylTokens.IconBorderDark, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Appearance & Vinyl", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Live preview directly on turntable", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable { onDismiss() }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("Done", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Row 1: Vinyl Styles
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(ALL_VINYL_STYLES) { _, (id, label) ->
                val selected = currentStyle == id
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.08f))
                        .clickable { onSelectStyle(id) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Row 2: Deck Plinth Theme Swatches + RPM + Font
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                MdDeckThemes.forEach { th ->
                    val sel = activeTheme.id == th.id
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (th.isDynamic) {
                                    Brush.sweepGradient(
                                        listOf(MdVinylTokens.AccentColor, Color(0xFFF7B500), Color(0xFF00A790), MdVinylTokens.AccentColor)
                                    )
                                } else {
                                    Brush.linearGradient(listOf(th.bg, th.bg))
                                }
                            )
                            .border(
                                width = if (sel) 2.5.dp else 1.dp,
                                color = if (sel) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .clickable { onSelectTheme(th) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable { onToggleRpm() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (is45Rpm) "45 RPM" else "33⅓ RPM", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable { onSelectFont((selectedFontIndex + 1) % 4) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Font ${selectedFontIndex + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Row 2b: Authentic MLEC PNG Surface Textures + Tonearm Toggle + Lottie Coach Replay
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MLEC TEXTURE",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (useMlecTonearm) MdVinylTokens.AccentColor.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (useMlecTonearm) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.12f), CircleShape)
                        .clickable { onToggleMlecTonearm() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (useMlecTonearm) "MLEC Arm" else "Vector Arm",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onReplayCoach() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Coach", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(MlecSurfaceTexture.entries) { _, tex ->
                val sel = tex == selectedMlecTexture
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (sel) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.08f))
                        .clickable { onSelectMlecTexture(tex) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tex.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Row 3: CustomVinylPresetData.plist Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(presets.take(36)) { idx, p ->
                val sel = idx == activePresetIndex
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) MdVinylTokens.AccentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
                        .border(
                            1.dp,
                            if (sel) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.1f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectPresetIndex(idx) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(p.accentColor)
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                    )
                    Text(
                        text = p.title,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(86.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FlipCounterDrawer(
    songsPlayed: Int,
    coverArt: ImageBitmap?,
    signatureFont: FontFamily,
    onPlayCuratedMix: () -> Unit,
    onDismiss: () -> Unit
) {
    val digits = songsPlayed.toString().padStart(7, '0').toCharArray()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(MdVinylTokens.AppIconColor5)
            .border(1.dp, MdVinylTokens.IconBorderDark, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("LISTENING COUNTER", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(22.dp)
                    .clickable { onDismiss() }
            )
        }

        // Curated Playlist For You Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFE6D5F7))
                .clickable { onPlayCuratedMix() }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MdVinylTokens.AppIconColor3)
            ) {
                if (coverArt != null) {
                    Image(bitmap = coverArt, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("MD STUDIO · CURATED", color = MdVinylTokens.AppIconColor3, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Curated Playlist For You", color = MdVinylTokens.AppIconColor5, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("MD Vinyl", color = MdVinylTokens.AppIconColor4, fontFamily = signatureFont, fontSize = 13.sp)
            }
        }

        // Mechanical Split-Flap Counter Digits
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            digits.forEach { ch ->
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF2B2B30), Color(0xFF1C1C20), Color(0xFF111114), Color(0xFF1E1E22))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ch.toString(),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.Black.copy(alpha = 0.65f))
                    )
                }
            }
        }
        Text("Songs played since 2026.12.19", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
    }
}

@Composable
fun AlbumSleeveModal(
    preset: VinylPreset,
    coverArt: ImageBitmap?,
    fontFamily: FontFamily,
    onPlayNow: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val tracks = remember(preset.id) {
        listOf(
            "A1" to preset.title,
            "A2" to "${preset.title} (Vinyl Dub)",
            "B1" to "Groove Interlude (33⅓ RPM)",
            "B2" to "Late Night Pressing"
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(preset.bgColor, MdVinylTokens.LaunchScreenColor)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { onDismiss() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Back", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { onOpenShare() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("Share Card", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .size(210.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(preset.accentColor)
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
        ) {
            if (coverArt != null) {
                Image(bitmap = coverArt, contentDescription = preset.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(preset.title, color = Color.White, fontFamily = fontFamily, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "${preset.style.replaceFirstChar { it.uppercase() }} Edition · Explore Artist →",
            color = MdVinylTokens.AppIconColor6,
            fontSize = 13.sp,
            modifier = Modifier
                .clickable { onOpenArtist() }
                .padding(vertical = 4.dp)
        )

        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White)
                .clickable { onPlayNow() }
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            Text("Play Record", color = MdVinylTokens.LaunchScreenColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(18.dp))
        tracks.forEach { (side, name) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .clickable { onPlayNow() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(side, color = MdVinylTokens.AccentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(80.dp))
    }
}

@Composable
fun ArtistPageModal(
    artistName: String,
    presets: List<VinylPreset>,
    coverArt: ImageBitmap?,
    fontFamily: FontFamily,
    onSelectPreset: (Int) -> Unit,
    onOpenShare: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MdVinylTokens.LaunchScreenColor)
            .verticalScroll(rememberScrollState())
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
            if (coverArt != null) {
                Image(bitmap = coverArt, contentDescription = artistName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), MdVinylTokens.LaunchScreenColor)))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { onDismiss() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("← Back", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { onOpenShare() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Artist Card", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Text("IMMERSIVE ARTIST PAGE", color = MdVinylTokens.AccentColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(artistName, color = Color.White, fontFamily = fontFamily, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MdVinylTokens.AccentColor)
                    .clickable { onSelectPreset(0) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Play Artist Radio", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Text("TOP PRESSINGS", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            presets.take(5).forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .clickable { onSelectPreset(idx) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${item.style} pressing", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MdVinylTokens.AccentColor)
                }
            }
            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
fun ShareStudioModal(
    preset: VinylPreset,
    overrideStyle: String?,
    coverArt: ImageBitmap?,
    title: String,
    subtitle: String,
    signatureFont: FontFamily,
    motion: DeviceMotion,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var ratioMode by remember { mutableStateOf("9:16") }
    var signature by remember { mutableStateOf("MD Vinyl") }
    var showQr by remember { mutableStateOf(true) }

    val cardAspect = when (ratioMode) {
        "4:5" -> 0.8f
        "1:1" -> 1.0f
        else -> 0.58f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MdVinylTokens.LaunchScreenColor)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text("Share Studio", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Now spinning \"$title\" ($subtitle) on MD Vinyl — $signature")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share MD Vinyl Card"))
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                    Text("Share", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Animated Ratio Share Card Preview
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight(0.88f)
                    .aspectRatio(cardAspect)
                    .animateContentSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(preset.bgColor, MdVinylTokens.AppIconColor5)))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("MD VINYL", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text(ratioMode, color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    VinylDiscCanvas(
                        preset = preset,
                        overrideStyle = overrideStyle,
                        coverArt = coverArt,
                        rotationDegrees = { 28f },
                        motion = motion,
                        modifier = Modifier
                            .size(112.dp)
                            .offset(x = 34.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .offset(x = (-20).dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(preset.accentColor)
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    ) {
                        if (coverArt != null) {
                            Image(bitmap = coverArt, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (signature.isNotBlank()) {
                            Text(signature, color = MdVinylTokens.AppIconColor6, fontFamily = signatureFont, fontSize = 13.sp)
                        }
                    }
                    if (showQr) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = "QR", tint = Color.Black, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }

        // Share Studio Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, MdVinylTokens.IconBorderDark, RoundedCornerShape(20.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("9:16" to "Stories", "4:5" to "Post", "1:1" to "Square").forEach { (r, lbl) ->
                    val sel = ratioMode == r
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (sel) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.08f))
                            .clickable { ratioMode = r }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$lbl $r", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = signature,
                    onValueChange = { if (it.length <= 24) signature = it },
                    singleLine = true,
                    placeholder = { Text("Signature...", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = MdVinylTokens.AccentColor,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (showQr) MdVinylTokens.AccentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (showQr) MdVinylTokens.AccentColor else Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .clickable { showQr = !showQr }
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Text(if (showQr) "QR On" else "QR Off", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
