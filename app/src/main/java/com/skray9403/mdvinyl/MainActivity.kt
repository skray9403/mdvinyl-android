package com.skray9403.mdvinyl

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.skray9403.mdvinyl.audio.NeedleFeedbackEngine
import com.skray9403.mdvinyl.data.MlecSurfaceTexture
import com.skray9403.mdvinyl.data.VinylAssetRepository
import com.skray9403.mdvinyl.media.MediaSyncRepository
import com.skray9403.mdvinyl.shader.AmbientMeshBackdrop
import com.skray9403.mdvinyl.shader.rememberDeviceMotion
import com.skray9403.mdvinyl.theme.MdDeckThemes
import com.skray9403.mdvinyl.theme.MdVinylTokens
import com.skray9403.mdvinyl.ui.AlbumSleeveModal
import com.skray9403.mdvinyl.ui.AppearanceBottomSheet
import com.skray9403.mdvinyl.ui.ArtistPageModal
import com.skray9403.mdvinyl.ui.CrateScreen
import com.skray9403.mdvinyl.ui.FlipCounterDrawer
import com.skray9403.mdvinyl.ui.MdVinylSplashOverlay
import com.skray9403.mdvinyl.ui.QueueOverlay
import com.skray9403.mdvinyl.ui.ShareStudioModal
import com.skray9403.mdvinyl.ui.TurntableScreen
import kotlinx.coroutines.delay

private enum class VinylZTab(val label: String, val icon: ImageVector) {
    LIBRARY("Library", Icons.Rounded.Layers),
    TURNTABLE("Now Playing", Icons.Rounded.Album),
    QUEUE("Queue", Icons.Rounded.QueueMusic)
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
                    primary = MdVinylTokens.AccentColor,
                    background = MdVinylTokens.LaunchScreenColor,
                    surface = MdVinylTokens.AppIconColor5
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
    var selectedMlecTexture by remember { mutableStateOf(MlecSurfaceTexture.AUTO) }
    var useMlecTonearm by remember { mutableStateOf(true) }
    var showSplash by remember { mutableStateOf(true) }
    var showGestureCoach by remember { mutableStateOf(true) }
    var isTrackTransitioning by remember { mutableStateOf(false) }
    var showNavChrome by remember { mutableStateOf(true) }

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

    var activeTab by remember { mutableStateOf(VinylZTab.TURNTABLE) }
    var activePresetIndex by remember { mutableIntStateOf(1.coerceAtMost(presets.lastIndex.coerceAtLeast(0))) }
    LaunchedEffect(activePresetIndex) {
        isTrackTransitioning = true
        delay(420)
        isTrackTransitioning = false
    }
    var overrideStyle by remember { mutableStateOf<String?>(null) }
    var activeTheme by remember { mutableStateOf(MdDeckThemes.first()) }
    var demoPlaying by remember { mutableStateOf(false) }
    var demoProgress by remember { mutableFloatStateOf(0.18f) }
    var is45Rpm by remember { mutableStateOf(false) }
    var isIdleMode by remember { mutableStateOf(false) }
    var likedIds by remember { mutableStateOf(setOf(1)) }
    var selectedFontIdx by remember { mutableIntStateOf(0) }
    var songsPlayed by remember { mutableIntStateOf(128) }
    var shuffleOn by remember { mutableStateOf(false) }
    var repeatOn by remember { mutableStateOf(false) }

    // Overlays & Sheets
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showFlipCounter by remember { mutableStateOf(false) }
    var showAlbumSleeve by remember { mutableStateOf(false) }
    var showArtistPage by remember { mutableStateOf(false) }
    var showShareStudio by remember { mutableStateOf(false) }

    val fontFamilies = remember {
        listOf(
            FontFamily(Font(R.font.oswald_semibold, FontWeight.SemiBold)),
            FontFamily(Font(R.font.gentiumplus_bold, FontWeight.Bold)),
            FontFamily(Font(R.font.homemadeapple_regular, FontWeight.Normal)),
            FontFamily.SansSerif
        )
    }
    val signatureFont = fontFamilies[2]
    val activeFont = fontFamilies.getOrElse(selectedFontIdx) { FontFamily.SansSerif }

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

    // Z-Axis Depth Recession for Turntable when Library or Queue is open
    val isReceded = activeTab != VinylZTab.TURNTABLE
    val turntableScale by animateFloatAsState(if (isReceded) 0.92f else 1f, tween(320), label = "zScale")
    val turntableAlpha by animateFloatAsState(if (isReceded) 0.55f else 1f, tween(320), label = "zAlpha")
    val turntableBlur by animateDpAsState(if (isReceded) 18.dp else 0.dp, tween(320), label = "zBlur")

    Box(modifier = Modifier.fillMaxSize()) {
        // Deck Plinth Background (Solid theme or Dynamic AGSL Ambient Mesh)
        if (activeTheme.isDynamic) {
            AmbientMeshBackdrop(
                primaryColor = preset.accentColor,
                secondaryColor = preset.bgColor,
                motion = motion
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(activeTheme.bg))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Z-LAYER 0: Turntable stays mounted and smoothly blurs/recedes behind overlays
            val isTurntableObscured = activeTab != VinylZTab.TURNTABLE ||
                showAppearanceSheet || showAlbumSleeve || showArtistPage || showShareStudio || showFlipCounter
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && turntableBlur > 0.dp) {
                Modifier.blur(turntableBlur)
            } else {
                Modifier
            }
            val semanticsMod = if (isTurntableObscured) Modifier.clearAndSetSemantics {} else Modifier
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = turntableScale
                        scaleY = turntableScale
                        alpha = turntableAlpha
                    }
                    .then(blurMod)
                    .then(semanticsMod)
            ) {
                TurntableScreen(
                    preset = preset,
                    overrideStyle = overrideStyle,
                    coverArt = displayCover,
                    title = displayTitle,
                    subtitle = displaySubtitle,
                    isPlaying = isPlaying,
                    progressFraction = progress,
                    is45Rpm = is45Rpm,
                    isIdleMode = isIdleMode,
                    isLiveSynced = liveTrack.isLiveConnected,
                    deckTheme = activeTheme,
                    fontFamily = activeFont,
                    motion = motion,
                    onTogglePlay = {
                        if (liveTrack.isLiveConnected) {
                            if (!liveTrack.isPlaying) {
                                feedback.playNeedleDrop()
                                songsPlayed++
                            }
                            MediaSyncRepository.togglePlayPause()
                        } else {
                            demoPlaying = !demoPlaying
                            if (demoPlaying) {
                                feedback.playNeedleDrop()
                                songsPlayed++
                            }
                        }
                    },
                    onPrevious = {
                        if (!MediaSyncRepository.skipPrevious()) {
                            activePresetIndex = (activePresetIndex - 1 + presets.size) % presets.size
                            overrideStyle = null
                            demoProgress = 0f
                            feedback.playGrooveTick()
                        }
                    },
                    onNext = {
                        if (!MediaSyncRepository.skipNext()) {
                            activePresetIndex = (activePresetIndex + 1) % presets.size
                            overrideStyle = null
                            demoProgress = 0f
                            songsPlayed++
                            feedback.playNeedleDrop()
                        }
                    },
                    onSeekFraction = { frac ->
                        if (!MediaSyncRepository.seekToFraction(frac)) {
                            demoProgress = frac
                        }
                    },
                    onGrooveTick = { feedback.playGrooveTick() },
                    onToggleIdleMode = { isIdleMode = !isIdleMode },
                    onOpenSyncSettings = { MediaSyncRepository.openNotificationAccessSettings(context) },
                    onOpenAlbumSleeve = { showAlbumSleeve = true },
                    onOpenArtistPage = { showArtistPage = true },
                    onOpenShareStudio = { showShareStudio = true },
                    onOpenFlipCounter = { showFlipCounter = true },
                    mlecTexture = selectedMlecTexture,
                    useMlecTonearm = useMlecTonearm,
                    showGestureCoach = showGestureCoach,
                    isTrackTransitioning = isTrackTransitioning,
                    showNavChrome = showNavChrome,
                    onToggleNavChrome = { showNavChrome = !showNavChrome },
                    onDismissCoach = { showGestureCoach = false }
                )
            }

            // Z-LAYER 1: Library (3D Vertical Record Crate)
            AnimatedVisibility(
                visible = activeTab == VinylZTab.LIBRARY,
                enter = fadeIn(tween(240)) + slideInVertically(tween(300)) { it / 10 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 10 }
            ) {
                CrateScreen(
                    presets = presets,
                    activeIndex = activePresetIndex,
                    coverLoader = loadCover,
                    fontFamily = activeFont,
                    motion = motion,
                    onGrooveTick = { feedback.playGrooveTick() },
                    onOpenAlbum = { idx ->
                        activePresetIndex = idx
                        showAlbumSleeve = true
                        feedback.playGrooveTick()
                    },
                    onSelectAndSpin = { idx ->
                        activePresetIndex = idx
                        overrideStyle = null
                        demoPlaying = true
                        demoProgress = 0f
                        songsPlayed++
                        activeTab = VinylZTab.TURNTABLE
                        feedback.playNeedleDrop()
                    }
                )
            }

            // Z-LAYER 2: Queue (Left-Peeking Large Album Sleeves)
            AnimatedVisibility(
                visible = activeTab == VinylZTab.QUEUE,
                enter = fadeIn(tween(240)) + slideInVertically(tween(300)) { it / 10 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 10 }
            ) {
                QueueOverlay(
                    presets = presets,
                    activeIndex = activePresetIndex,
                    shuffleOn = shuffleOn,
                    repeatOn = repeatOn,
                    deckTheme = activeTheme,
                    coverLoader = loadCover,
                    onToggleShuffle = { shuffleOn = !shuffleOn; feedback.playGrooveTick() },
                    onToggleRepeat = { repeatOn = !repeatOn; feedback.playGrooveTick() },
                    onSelectTrack = { idx ->
                        activePresetIndex = idx
                        overrideStyle = null
                        demoPlaying = true
                        demoProgress = 0f
                        songsPlayed++
                        activeTab = VinylZTab.TURNTABLE
                        feedback.playNeedleDrop()
                    }
                )
            }

            // Authentic MD Vinyl Bottom Floating Bar: [Appearance] — [Library | Disc | Queue] — [Heart]
            AnimatedVisibility(
                visible = !isIdleMode && !showAlbumSleeve && !showArtistPage && !showShareStudio && !showAppearanceSheet && (activeTab != VinylZTab.TURNTABLE || showNavChrome),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Appearance & Vinyl Style Sheet
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(activeTheme.glassBg)
                            .border(1.dp, activeTheme.glassBorder, CircleShape)
                            .clickable { showAppearanceSheet = true; feedback.playGrooveTick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Appearance & Vinyl Styles",
                            tint = activeTheme.contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Center: Floating Z-Axis Capsule
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(32.dp))
                            .background(activeTheme.glassBg)
                            .border(1.dp, activeTheme.glassBorder, RoundedCornerShape(32.dp))
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VinylZTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) activeTheme.contentColor.copy(alpha = 0.16f) else Color.Transparent)
                                    .clickable { activeTab = tab; feedback.playGrooveTick() }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) activeTheme.contentColor else activeTheme.mutedContentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Right: Heart / Like
                    val isLiked = preset.id in likedIds
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(activeTheme.glassBg)
                            .border(1.dp, activeTheme.glassBorder, CircleShape)
                            .clickable {
                                likedIds = if (isLiked) likedIds - preset.id else likedIds + preset.id
                                feedback.playGrooveTick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) MdVinylTokens.AccentColor else activeTheme.contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Compact Bottom Appearance Sheet (slides directly beneath the live turntable)
            AnimatedVisibility(
                visible = showAppearanceSheet,
                enter = slideInVertically(tween(280)) { it },
                exit = slideOutVertically(tween(240)) { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                AppearanceBottomSheet(
                    presets = presets,
                    activePresetIndex = activePresetIndex,
                    overrideStyle = overrideStyle,
                    activeTheme = activeTheme,
                    is45Rpm = is45Rpm,
                    selectedFontIndex = selectedFontIdx,
                    onSelectStyle = { overrideStyle = it; feedback.playGrooveTick() },
                    onSelectTheme = { activeTheme = it; feedback.playGrooveTick() },
                    onSelectPresetIndex = { idx ->
                        activePresetIndex = idx
                        overrideStyle = null
                        feedback.playGrooveTick()
                    },
                    onToggleRpm = { is45Rpm = !is45Rpm; feedback.playGrooveTick() },
                    onSelectFont = { selectedFontIdx = it; feedback.playGrooveTick() },
                    onDismiss = { showAppearanceSheet = false },
                    selectedMlecTexture = selectedMlecTexture,
                    useMlecTonearm = useMlecTonearm,
                    onSelectMlecTexture = { selectedMlecTexture = it; feedback.playGrooveTick() },
                    onToggleMlecTonearm = { useMlecTonearm = !useMlecTonearm; feedback.playGrooveTick() },
                    onReplayCoach = { showGestureCoach = true; showAppearanceSheet = false }
                )
            }

            // Hidden Swipe-Up Mechanical Flip-Counter Stats Drawer
            AnimatedVisibility(
                visible = showFlipCounter,
                enter = slideInVertically(tween(280)) { it },
                exit = slideOutVertically(tween(240)) { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                FlipCounterDrawer(
                    songsPlayed = songsPlayed,
                    coverArt = displayCover,
                    signatureFont = signatureFont,
                    onPlayCuratedMix = {
                        showFlipCounter = false
                        activePresetIndex = (activePresetIndex + 3) % presets.size
                        demoPlaying = true
                        songsPlayed++
                        feedback.playNeedleDrop()
                    },
                    onDismiss = { showFlipCounter = false }
                )
            }

            // Album Sleeve Detail Modal
            AnimatedVisibility(visible = showAlbumSleeve, enter = fadeIn(), exit = fadeOut()) {
                AlbumSleeveModal(
                    preset = preset,
                    coverArt = displayCover,
                    fontFamily = activeFont,
                    onPlayNow = {
                        showAlbumSleeve = false
                        demoPlaying = true
                        songsPlayed++
                        feedback.playNeedleDrop()
                    },
                    onOpenArtist = {
                        showAlbumSleeve = false
                        showArtistPage = true
                    },
                    onOpenShare = {
                        showAlbumSleeve = false
                        showShareStudio = true
                    },
                    onDismiss = { showAlbumSleeve = false }
                )
            }

            // Immersive Artist Page Modal
            AnimatedVisibility(visible = showArtistPage, enter = fadeIn(), exit = fadeOut()) {
                ArtistPageModal(
                    artistName = displaySubtitle.substringBefore("·").trim(),
                    presets = presets,
                    coverArt = displayCover,
                    fontFamily = activeFont,
                    onSelectPreset = { idx ->
                        showArtistPage = false
                        activePresetIndex = idx
                        overrideStyle = null
                        demoPlaying = true
                        songsPlayed++
                        feedback.playNeedleDrop()
                    },
                    onOpenShare = {
                        showArtistPage = false
                        showShareStudio = true
                    },
                    onDismiss = { showArtistPage = false }
                )
            }

            // Video Share Studio Modal
            AnimatedVisibility(visible = showShareStudio, enter = fadeIn(), exit = fadeOut()) {
                ShareStudioModal(
                    preset = preset,
                    overrideStyle = overrideStyle,
                    coverArt = displayCover,
                    title = displayTitle,
                    subtitle = displaySubtitle,
                    signatureFont = signatureFont,
                    motion = motion,
                    onDismiss = { showShareStudio = false }
                )
            }
        }

        // Authentic MD Vinyl Lottie Launch Splash (lottie.onboarding.logo.json)
        MdVinylSplashOverlay(
            visible = showSplash,
            onFinished = { showSplash = false }
        )
    }
}
