package com.musicbox.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

/**
 * محتوای پخش‌کنندهٔ کامل؛ داخل ModalBottomSheet در MusicNavigation قرار می‌گیرد.
 * سوایپ به چپ روی کاور یعنی آهنگ بعدی و سوایپ به راست یعنی آهنگ قبلی.
 * دانلود عمداً این‌جا پیاده‌سازی نشده و فقط جای اتصال (onDownloadClick) گذاشته شده است.
 */
@Composable
fun FullPlayer(
    viewModel: PlayerViewModel,
    onOpenQueue: () -> Unit,
    onClose: () -> Unit = {},
    onDownloadClick: ((SongItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val song by viewModel.currentSong.collectAsState()
    val current = song
    val isPlaying by viewModel.isPlaying.collectAsState()
    val positionMs by viewModel.positionMs.collectAsState()
    val durationFromPlayer by viewModel.durationMs.collectAsState()
    val isShuffle by viewModel.isShuffleEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()

    val favorites by viewModel.favorites.collectAsState()
    val isLiked = current?.id in favorites
    var seeking by remember(current?.id) { mutableStateOf<Float?>(null) }
    var dragX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface)))
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "بستن")
            }
            Text(
                text = "در حال پخش",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = onOpenQueue) {
                Icon(Icons.Filled.PlaylistPlay, contentDescription = "صف پخش")
            }
        }

        if (current == null) {
            Text(
                text = "آهنگی در حال پخش نیست",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 48.dp)
            )
            return@Column
        }

        Spacer(modifier = Modifier.height(16.dp))

        SongArtwork(
            song = current,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(16.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .pointerInput(current.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                dragX < -80f -> viewModel.next()
                                dragX > 80f -> viewModel.previous()
                            }
                            dragX = 0f
                        },
                        onHorizontalDrag = { change, amount ->
                            dragX += amount
                            change.consume()
                        }
                    )
                }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = current.title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        val subtitle = current.subtitle
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val effectiveDuration = if (durationFromPlayer > 0) durationFromPlayer else current.durationMs
        val progress = if (effectiveDuration > 0) {
            (positionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        Slider(
            value = seeking ?: progress,
            onValueChange = { seeking = it },
            onValueChangeFinished = {
                seeking?.let { viewModel.seekTo((it * effectiveDuration).toLong()) }
                seeking = null
            },
            enabled = effectiveDuration > 0,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = formatTime(positionMs),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = formatTime(effectiveDuration),
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            val activeColor = MaterialTheme.colorScheme.primary
            val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

            IconButton(onClick = { viewModel.toggleShuffle() }) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = "پخش تصادفی",
                    tint = if (isShuffle) activeColor else inactiveColor
                )
            }
            IconButton(onClick = { viewModel.previous() }) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "قبلی", modifier = Modifier.size(38.dp))
            }
            FilledIconButton(
                onClick = { viewModel.togglePlayPause() },
                modifier = Modifier.size(76.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "توقف" else "پخش",
                    modifier = Modifier.size(40.dp)
                )
            }
            IconButton(onClick = { viewModel.next() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = "بعدی", modifier = Modifier.size(38.dp))
            }
            IconButton(onClick = { viewModel.cycleRepeatMode() }) {
                Icon(
                    imageVector = if (repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = "تکرار",
                    tint = if (repeatMode != RepeatMode.OFF) activeColor else inactiveColor
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = { viewModel.toggleFavorite(current.id) }) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "پسندیدن",
                    tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onDownloadClick != null) {
                IconButton(onClick = { onDownloadClick(current) }) {
                    Icon(Icons.Filled.Download, contentDescription = "دانلود")
                }
            }
            IconButton(onClick = onOpenQueue) {
                Icon(Icons.Filled.PlaylistPlay, contentDescription = "صف پخش")
            }
        }

        val sleep by viewModel.sleepMinutes.collectAsState()
        androidx.compose.material3.TextButton(onClick = { viewModel.cycleSleepTimer() }) {
            Text(if (sleep == 0) "تایمر خواب: خاموش" else "تایمر خواب: $sleep دقیقه")
        }
        Text("نسخه $APP_VERSION", style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.height(24.dp))
    }
}