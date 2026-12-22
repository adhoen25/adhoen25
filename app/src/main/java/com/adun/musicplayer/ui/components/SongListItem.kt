package com.adun.musicplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adun.musicplayer.data.model.Song
import com.adun.musicplayer.ui.theme.AquaCyan
import com.adun.musicplayer.ui.theme.ElectricViolet
import com.adun.musicplayer.ui.theme.ObsidianSurface
import com.adun.musicplayer.ui.theme.ObsidianSurfaceVariant
import com.adun.musicplayer.ui.theme.TextMuted
import com.adun.musicplayer.ui.theme.TextPrimary
import com.adun.musicplayer.ui.theme.TextSecondary

@Composable
fun SongListItem(
    song: Song,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trackPrefix: String? = null
) {
    val containerColor = if (isCurrentTrack) {
        ElectricViolet.copy(alpha = 0.14f)
    } else {
        ObsidianSurface.copy(alpha = 0.72f)
    }
    val borderColor = if (isCurrentTrack) {
        ElectricViolet.copy(alpha = 0.45f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (trackPrefix != null) {
            Text(
                text = trackPrefix,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isCurrentTrack) AquaCyan else TextMuted,
                modifier = Modifier.width(28.dp)
            )
        }

        Box(modifier = Modifier.size(52.dp)) {
            AlbumArtImage(
                contentUri = song.contentUri,
                albumArtUri = song.albumArtUri,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 10.dp,
                iconSize = 22.dp,
                targetSizePx = 192
            )
            if (isCurrentTrack) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    PlayingEqualizerBars(isPlaying = isPlaying)
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrentTrack) AquaCyan else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${song.artist} • ${song.album}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FormatBadge(format = song.format)
            Text(
                text = song.formattedDuration,
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrentTrack) TextPrimary else ObsidianSurfaceVariant.let { TextMuted }
            )
        }
    }
}
