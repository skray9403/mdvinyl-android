package com.skray9403.mdvinyl.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.skray9403.mdvinyl.MainActivity
import com.skray9403.mdvinyl.media.MediaSyncRepository

class VinylGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val track = MediaSyncRepository.liveTrack.value
        val title = track.title.ifBlank { "MAYHEM" }
        val artist = track.artist.ifBlank { "MD Vinyl · Tap to Spin" }

        provideContent {
            FrostedVinylWidgetContent(title = title, artist = artist, isPlaying = track.isPlaying)
        }
    }
}

@Composable
private fun FrostedVinylWidgetContent(title: String, artist: String, isPlaying: Boolean) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(ColorProvider(Color(0xD820222A)))
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = title,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = artist,
                style = TextStyle(
                    color = ColorProvider(Color(0xB8FFFFFF)),
                    fontSize = 13.sp
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(14.dp))
            Text(
                text = if (isPlaying) "◀◀   ❚❚   ▶▶" else "◀◀   ▶   ▶▶",
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
        Spacer(modifier = GlanceModifier.width(12.dp))
        Box(
            modifier = GlanceModifier
                .size(84.dp)
                .cornerRadius(42.dp)
                .background(ColorProvider(Color(0xFF0E0F12))),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .cornerRadius(17.dp)
                    .background(ColorProvider(Color(0xFF916AFF))),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(7.dp)
                        .cornerRadius(4.dp)
                        .background(ColorProvider(Color(0xFF0E0F12)))
                ) {}
            }
        }
    }
}

class VinylGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VinylGlanceWidget()
}
