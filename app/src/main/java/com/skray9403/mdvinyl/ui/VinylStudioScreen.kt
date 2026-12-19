package com.skray9403.mdvinyl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skray9403.mdvinyl.data.VinylPreset

@Composable
fun VinylStudioScreen(
    presets: List<VinylPreset>,
    activePresetId: Int,
    overrideStyle: String?,
    selectedFontIndex: Int,
    is45Rpm: Boolean,
    fontFamily: FontFamily,
    onSelectPreset: (Int) -> Unit,
    onSelectStyleOverride: (String?) -> Unit,
    onSelectFont: (Int) -> Unit,
    onToggleRpm: () -> Unit,
    onTestNeedle: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterStyle by remember { mutableStateOf("all") }

    val filtered = remember(presets, search, filterStyle) {
        val q = search.trim().lowercase()
        presets.filter { p ->
            val styleOk = filterStyle == "all" || p.style == filterStyle
            val qOk = q.isEmpty() || p.title.lowercase().contains(q) || p.style.lowercase().contains(q) || p.bgHex.lowercase().contains(q)
            styleOk && qOk
        }
    }

    val styleFilters = listOf("all", "fluid", "splash", "marble", "glitter", "fixedGlitter", "split", "yolk", "colorLighter")
    val specialMaterials = listOf(null to "Preset", "holographic" to "Holographic", "pearl" to "Pearl", "fluid" to "Liquid", "glitter" to "Sparkle")
    val fontLabels = listOf("Oswald", "Gentium", "Apple Hand", "System")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 14.dp, bottom = 96.dp, start = 16.dp, end = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Vinyl Studio", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily)
                Text("${presets.size} real pressings · Tilt-reactive shaders", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onToggleRpm)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(if (is45Rpm) "45 RPM" else "33⅓ RPM", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF916AFF).copy(alpha = 0.28f))
                        .border(1.dp, Color(0xFF916AFF).copy(alpha = 0.6f), CircleShape)
                        .clickable(onClick = onTestNeedle)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Needle", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Special tilt-reactive shader overrides (Liquid, Sparkle, Holographic, Pearl)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            specialMaterials.forEach { (key, label) ->
                val active = overrideStyle == key
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) Color.White else Color.White.copy(alpha = 0.08f))
                        .clickable { onSelectStyleOverride(key) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        color = if (active) Color(0xFF0D0D0F) else Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bundled Font Picker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            fontLabels.forEachIndexed { idx, name ->
                val active = selectedFontIndex == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) Color(0xFF916AFF).copy(alpha = 0.32f) else Color.White.copy(alpha = 0.06f))
                        .border(1.dp, if (active) Color(0xFF916AFF) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .clickable { onSelectFont(idx) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search 246 presets by album, style or hex...", color = Color.White.copy(alpha = 0.45f), fontSize = 13.sp) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF916AFF),
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                focusedContainerColor = Color.White.copy(alpha = 0.06f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            styleFilters.forEach { st ->
                val active = filterStyle == st
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) Color.White else Color.White.copy(alpha = 0.07f))
                        .clickable { filterStyle = st }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = st,
                        color = if (active) Color(0xFF0D0D0F) else Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.id }) { preset ->
                val selected = preset.id == activePresetId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                        .border(1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                        .clickable { onSelectPreset(preset.id) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(preset.accentColor, preset.bgColor, Color(0xFF101116))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(preset.labelBgColor)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${preset.style} · ${preset.bgHex}",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
