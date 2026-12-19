package com.skray9403.mdvinyl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skray9403.mdvinyl.audio.NeedleFeedbackEngine
import com.skray9403.mdvinyl.data.VinylAssetRepository
import com.skray9403.mdvinyl.media.MediaSyncRepository
import com.skray9403.mdvinyl.shader.AmbientMeshBackdrop
import com.skray9403.mdvinyl.shader.rememberDeviceMotion
import com.skray9403.mdvinyl.ui.CrateScreen
import com.skray9403.mdvinyl.ui.TurntableScreen
import com.skray9403.mdvinyl.ui.VinylStudioScreen
import kotlinx.coroutines.delay

private enum class VinylTab(val label: String, val icon: ImageVector) {
    TURNTABLE("Turntable", Icons.Rounded.Album),
    CRATE("Crate", Icons.Rounded.Layers),
    STUDIO("Studio", Icons.Rounded.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF916AFF),
                    background = Color(0xFF0D0D0F),
                    surface = Color(0xFF16161C)
                )
            ) {
                MDVinylApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        MediaSyncRepository.refreshFromSystem(this)
    }
}

@Composable
private fun MDVinylApp() {
    val context = LocalContext.current
    val presets = remember { VinylAssetRepository.loadPresets(context) }
    val feedback = remember { NeedleFeedbackEngine(context) }
    DisposableEffect(Unit) { onDispose { feedback.release() } }

    val coverCache = remember { HashMap<String, ImageBitmap>() }
    val loadCover: (String) -> ImageBitmap? = remember {
        { name ->
            coverCache[name] ?: VinylAssetRepository.loadCoverBitmap(context, name)?.asImageBitmap()?.also {
                coverCache[name] = it
            }
        }
    }

    val liveTrack by MediaSyncRepository.liveTrack.collectAsState()
    val motion by rememberDeviceMotion()

    var activeTab by remember { mutableStateOf(VinylTab.TURNTABLE) }
    var activePresetIndex by remember { mutableIntStateOf(1.coerceAtMost(presets.lastIndex.coerceAtLeast(0))) }
    var overrideStyle by remember { mutableStateOf<String?>(null) }
    var demoPlaying by remember { mutableStateOf(false) }
    var demoProgress by remember { mutableFloatStateOf(0.22f) }
    var is45Rpm by remember { mutableStateOf(false) }
    var likedIds by remember { mutableStateOf(setOf(1)) }
    var selectedFontIdx by remember { mutableIntStateOf(0) }

    val fontFamilies = remember {
        listOf(
            FontFamily(Font(R.font.oswald_semibold, FontWeight.SemiBold)),
            FontFamily(Font(R.font.gentiumplus_bold, FontWeight.Bold)),
            FontFamily(Font(R.font.homemadeapple_regular, FontWeight.Normal)),
            FontFamily.SansSerif
        )
    }
    val activeFont = fontFamilies.getOrElse(selectedFontIdx) { FontFamily.SansSerif }

    // Demo progress ticker when not synced to an active external player
    LaunchedEffect(demoPlaying, liveTrack.isLiveConnected) {
        while (demoPlaying && !liveTrack.isLiveConnected) {
            delay(250L)
            demoProgress = (demoProgress + 0.0012f) % 1f
        }
    }

    val preset = presets.getOrNull(activePresetIndex) ?: return
    val isPlaying = if (liveTrack.isLiveConnected) liveTrack.isPlaying else demoPlaying
    val progress = if (liveTrack.isLiveConnected) {
        (liveTrack.positionMs.toFloat() / liveTrack.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    } else demoProgress

    val displayTitle = if (liveTrack.isLiveConnected) liveTrack.title else preset.title
    val displaySubtitle = if (liveTrack.isLiveConnected) {
        liveTrack.artist.ifBlank { liveTrack.album.ifBlank { "Now Playing" } }
    } else {
        "${(overrideStyle ?: preset.style).replaceFirstChar { it.uppercase() }} Pressing · Side A"
    }
    val displayCover: ImageBitmap? = remember(liveTrack.art, preset.coverAsset) {
        liveTrack.art?.asImageBitmap() ?: loadCover(preset.coverAsset)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real AGSL GPU Ambient Mesh Backdrop
        AmbientMeshBackdrop(
            primaryColor = preset.accentColor,
            secondaryColor = preset.bgColor,
            motion = motion
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith fadeOut(tween(180))
                },
                label = "mainTabTransition"
            ) { tab ->
                when (tab) {
                    VinylTab.TURNTABLE -> TurntableScreen(
                        preset = preset,
                        overrideStyle = overrideStyle,
                        coverArt = displayCover,
                        title = displayTitle,
                        subtitle = displaySubtitle,
                        isPlaying = isPlaying,
                        progressFraction = progress,
                        is45Rpm = is45Rpm,
                        isLiked = preset.id in likedIds,
                        isLiveSynced = liveTrack.isLiveConnected,
                        fontFamily = activeFont,
                        motion = motion,
                        onTogglePlay = {
                            if (liveTrack.isLiveConnected) {
                                if (!liveTrack.isPlaying) feedback.playNeedleDrop()
                                MediaSyncRepository.togglePlayPause()
                            } else {
                                demoPlaying = !demoPlaying
                                if (demoPlaying) feedback.playNeedleDrop()
                            }
                        },
                        onPrevious = {
                            if (!MediaSyncRepository.skipPrevious()) {
                                activePresetIndex = (activePresetIndex - 1 + presets.size) % presets.size
                                demoProgress = 0f
                            }
                        },
                        onNext = {
                            if (!MediaSyncRepository.skipNext()) {
                                activePresetIndex = (activePresetIndex + 1) % presets.size
                                demoProgress = 0f
                            }
                        },
                        onSeekFraction = { frac ->
                            if (!MediaSyncRepository.seekToFraction(frac)) {
                                demoProgress = frac
                            }
                        },
                        onGrooveTick = { feedback.playGrooveTick() },
                        onToggleLike = {
                            likedIds = if (preset.id in likedIds) likedIds - preset.id else likedIds + preset.id
                        },
                        onOpenSyncSettings = {
                            MediaSyncRepository.openNotificationAccessSettings(context)
                        },
                        onOpenStudio = { activeTab = VinylTab.STUDIO }
                    )

                    VinylTab.CRATE -> CrateScreen(
                        presets = presets,
                        activeIndex = activePresetIndex,
                        coverLoader = loadCover,
                        fontFamily = activeFont,
                        onSelectAndSpin = { idx ->
                            activePresetIndex = idx
                            demoPlaying = true
                            demoProgress = 0f
                            activeTab = VinylTab.TURNTABLE
                            feedback.playNeedleDrop()
                        }
                    )

                    VinylTab.STUDIO -> VinylStudioScreen(
                        presets = presets,
                        activePresetId = preset.id,
                        overrideStyle = overrideStyle,
                        selectedFontIndex = selectedFontIdx,
                        is45Rpm = is45Rpm,
                        fontFamily = activeFont,
                        onSelectPreset = { id ->
                            val idx = presets.indexOfFirst { it.id == id }
                            if (idx >= 0) {
                                activePresetIndex = idx
                                overrideStyle = null
                            }
                        },
                        onSelectStyleOverride = { overrideStyle = it },
                        onSelectFont = { selectedFontIdx = it },
                        onToggleRpm = { is45Rpm = !is45Rpm },
                        onTestNeedle = { feedback.playNeedleDrop() }
                    )
                }
            }

            // Single Persistent Floating Frosted Pill Bottom Dock
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xCC181920))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(32.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VinylTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) Color.White else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) Color(0xFF0D0D0F) else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tab.label,
                            color = if (selected) Color(0xFF0D0D0F) else Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
