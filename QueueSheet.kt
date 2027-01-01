package com.musicbox.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * لیست صف پخش: کلیک روی آهنگ یعنی پرش به همان آهنگ،
 * دکمه‌های بالا/پایین ترتیب را عوض می‌کنند و ضربدر آهنگ را از صف حذف می‌کند.
 */
@Composable
fun QueueSheet(
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier
) {
    val queue by viewModel.queue.collectAsState()
    val currentIndex by viewModel.currentIndex.collectAsState()
    val isShuffle by viewModel.isShuffleEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "صف پخش",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { viewModel.toggleShuffle() }) {
                Text(if (isShuffle) "شافل: روشن" else "شافل: خاموش")
            }
            TextButton(onClick = { viewModel.cycleRepeatMode() }) {
                Text(
                    when (repeatMode) {
                        RepeatMode.OFF -> "تکرار: خاموش"
                        RepeatMode.ALL -> "تکرار: همه"
                        RepeatMode.ONE -> "تکرار: یکی"
                    }
                )
            }
        }

        if (queue.isEmpty()) {
            Text(
                text = "صف خالی است",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 32.dp)
            )
            return@Column
        }

        var query by remember { mutableStateOf("") }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("جست‌وجو در صف") }, singleLine = true)
        TextButton(
            onClick = { viewModel.clearUpcoming() },
            enabled = currentIndex < queue.lastIndex
        ) { Text("پاک‌کردن بعدی‌ها (${queue.lastIndex - currentIndex} آهنگ)") }

        var dragged by remember { mutableStateOf(-1) }
        var offset by remember { mutableStateOf(0f) }
        val rowHeight = with(LocalDensity.current) { 68.dp.toPx() }
        val listState = rememberLazyListState(currentIndex.coerceAtLeast(0))
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
            itemsIndexed(queue, key = { index, item -> "${index}_${item.id}" }) { index, item ->
                if (!item.title.contains(query, true) && !item.artist.contains(query, true)) return@itemsIndexed
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(68.dp)
                        .zIndex(if (dragged == index) 1f else 0f)
                        .graphicsLayer { translationY = if (dragged == index) offset else 0f }
                        .background(
                            if (index == currentIndex) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .clickable { viewModel.jumpTo(index) }
                        .padding(horizontal = 8.dp)
                ) {
                    SongArtwork(item, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Filled.DragHandle, contentDescription = "جابه‌جایی",
                        modifier = Modifier.size(40.dp).padding(8.dp).pointerInput(index, queue) {
                            detectDragGestures(
                                onDragStart = { dragged = index; offset = 0f },
                                onDrag = { change, d -> change.consume(); offset += d.y },
                                onDragEnd = {
                                    val to = (index + (offset / rowHeight).roundToInt())
                                        .coerceIn(0, queue.lastIndex)
                                    dragged = -1
                                    viewModel.moveInQueue(index, to)
                                },
                                onDragCancel = { dragged = -1 }
                            )
                        })
                    IconButton(onClick = { viewModel.removeFromQueue(index) }) {
                        Icon(Icons.Filled.Close, contentDescription = "حذف از صف")
                    }
                }
            }
        }
    }
}
