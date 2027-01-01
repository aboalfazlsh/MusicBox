package com.musicbox.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** بالای هر لیست آهنگ: PlayButtons(viewModel, songs) */
@Composable
fun PlayButtons(viewModel: PlayerViewModel, songs: List<SongItem>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { viewModel.playQueue(songs) }) { Text("پخش همه") }
        OutlinedButton(onClick = { viewModel.playShuffled(songs) }) { Text("پخش تصادفی") }
    }
}
