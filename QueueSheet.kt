package com.musicbox.player

import androidx.compose.foundation.background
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

        TextButton(
            onClick = { viewModel.clearUpcoming() },
            enabled = currentIndex < queue.lastIndex
        ) { Text("پاک‌کردن بعدی‌ها (${queue.lastIndex - currentIndex} آهنگ)") }

        val listState = androidx.compose.foundation.lazy.rememberLazyListState(currentIndex)
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp)) {
            itemsIndexed(
                items = queue,
                key = { index, item -> "${index}_${item.id}" }
            ) { index, item ->
                val isCurrent = index == currentIndex
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        )
                        .clickable { viewModel.jumpTo(index) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = item.subtitle
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.moveInQueue(index, index - 1) },
                        enabled = index > 0
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "انتقال به بالا")
                    }
                    IconButton(
                        onClick = { viewModel.moveInQueue(index, index + 1) },
                        enabled = index < queue.lastIndex
                    ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "انتقال به پایین")
                    }
                    IconButton(onClick = { viewModel.removeFromQueue(index) }) {
                        Icon(Icons.Filled.Close, contentDescription = "حذف از صف")
                    }
                }
            }
        }
    }
}