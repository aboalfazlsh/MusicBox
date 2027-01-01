package com.musicbox.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * پخش‌کنندهٔ مرکزی برنامه. وضعیت پخش این‌جا نگه داشته می‌شود تا
 * Mini Player، صفحهٔ کامل و صف همیشه یک منبع مشترک داشته باشند.
 * نیازمند وابستگی Media3 است (داخل README.md نوشته شده).
 */
class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(application).setHandleAudioBecomingNoisy(true)
        .setAudioAttributes(androidx.media3.common.AudioAttributes.Builder()
            .setUsage(androidx.media3.common.C.USAGE_MEDIA)
            .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
        .build().also { player ->
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                _error.value = "پخش این آهنگ ممکن نشد (${error.errorCodeName})"
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val duration = player.duration
                if (duration > 0) _durationMs.value = duration
                if (playbackState == Player.STATE_ENDED) handleTrackEnded()
            }
        })
    }

    private val queueManager = QueueManager()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    fun clearError() { _error.value = null }

    private val prefs = application.getSharedPreferences("player", 0)
    private val _favorites = MutableStateFlow(prefs.getStringSet("fav", emptySet()).orEmpty().toSet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()
    fun toggleFavorite(id: String) {
        _favorites.value = if (id in _favorites.value) _favorites.value - id else _favorites.value + id
        prefs.edit().putStringSet("fav", _favorites.value).apply()
    }

    /** دکمهٔ «پخش تصادفی» برای یک لیست. */
    fun playShuffled(songs: List<SongItem>) {
        if (songs.isEmpty()) return
        queueManager.setQueue(songs, songs.indices.random())
        queueManager.enableShuffle()
        publishQueueState()
        playCurrentSong()
    }

    fun clearUpcoming() {
        queueManager.clearUpcoming()
        publishQueueState()
    }

    private val _currentSong = MutableStateFlow<SongItem?>(null)
    val currentSong: StateFlow<SongItem?> = _currentSong.asStateFlow()

    private val _queue = MutableStateFlow<List<SongItem>>(emptyList())
    val queue: StateFlow<List<SongItem>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _sleepMinutes = MutableStateFlow(0)
    val sleepMinutes: StateFlow<Int> = _sleepMinutes.asStateFlow()
    private var sleepJob: kotlinx.coroutines.Job? = null

    /** خاموش ← ۱۵ ← ۳۰ ← ۶۰ دقیقه */
    fun cycleSleepTimer() {
        val next = when (_sleepMinutes.value) { 0 -> 15; 15 -> 30; 30 -> 60; else -> 0 }
        _sleepMinutes.value = next
        sleepJob?.cancel()
        if (next > 0) sleepJob = viewModelScope.launch {
            delay(next * 60_000L)
            exoPlayer.pause()
            _sleepMinutes.value = 0
        }
    }

    private fun saveQueue() {
        val array = org.json.JSONArray()
        queueManager.queue.forEach { s ->
            array.put(org.json.JSONObject()
                .put("id", s.id).put("title", s.title).put("artist", s.artist)
                .put("album", s.album).put("art", s.artworkUrl).put("url", s.streamUrl)
                .put("path", s.localPath).put("duration", s.durationMs))
        }
        prefs.edit().putString("queue", array.toString())
            .putInt("index", queueManager.currentIndex).apply()
    }

    private fun restoreQueue() {
        val array = org.json.JSONArray(prefs.getString("queue", "[]"))
        if (array.length() == 0) return
        val songs = List(array.length()) { i ->
            val o = array.getJSONObject(i)
            fun text(k: String) = if (o.has(k)) o.getString(k) else null
            SongItem(o.getString("id"), o.getString("title"), o.getString("artist"),
                o.getString("album"), text("art"), text("url"), text("path"), o.getLong("duration"))
        }
        val position = prefs.getLong("position", 0L)
        queueManager.setQueue(songs, prefs.getInt("index", 0))
        publishQueueState()
        playCurrentSong(autoPlay = false)
        seekTo(position)
    }

    init {
        restoreQueue()
        viewModelScope.launch {
            while (true) {
                if (exoPlayer.isPlaying) {
                    _positionMs.value = exoPlayer.currentPosition.toLong()
                    val duration = exoPlayer.duration
                    if (duration > 0) _durationMs.value = duration
                    prefs.edit().putLong("position", _positionMs.value).apply()
                }
                delay(500)
            }
        }
    }

    /** پخش یک لیست از آهنگ مشخص؛ همین لیست تبدیل به صف می‌شود. */
    fun playQueue(songs: List<SongItem>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        queueManager.setQueue(songs, startIndex)
        publishQueueState()
        playCurrentSong()
    }

    fun addToQueue(song: SongItem, playNext: Boolean = false) {
        val wasEmpty = queueManager.isEmpty
        if (playNext) queueManager.addNext(song) else queueManager.addToQueue(song)
        publishQueueState()
        if (wasEmpty) playCurrentSong()
    }

    fun togglePlayPause() {
        if (queueManager.currentSong == null) return
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
        _isPlaying.value = exoPlayer.isPlaying
    }

    /** بعدی دستی؛ حتی در حالت تکرار یک آهنگ هم به آهنگ بعد می‌رود. */
    fun next() {
        val nextSong = queueManager.playNext(manual = true) ?: queueManager.jumpTo(0)
        if (nextSong == null) {
            exoPlayer.pause()
            exoPlayer.seekTo(0)
            _isPlaying.value = false
            _positionMs.value = 0L
        } else {
            publishQueueState()
            playCurrentSong()
        }
    }

    fun previous() {
        if (exoPlayer.currentPosition > 3000L) {
            exoPlayer.seekTo(0)
            _positionMs.value = 0L
            return
        }
        val before = queueManager.currentIndex
        queueManager.playPrevious()
        if (queueManager.currentIndex == before) {
            exoPlayer.seekTo(0)
            _positionMs.value = 0L
        } else {
            publishQueueState()
            playCurrentSong()
        }
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs.coerceAtLeast(0L))
        _positionMs.value = positionMs
    }

    fun toggleShuffle() {
        queueManager.toggleShuffle()
        publishQueueState()
    }

    fun cycleRepeatMode() {
        queueManager.cycleRepeatMode()
        _repeatMode.value = queueManager.repeatMode
    }

    fun jumpTo(index: Int) {
        if (queueManager.jumpTo(index) != null) {
            publishQueueState()
            playCurrentSong()
        }
    }

    fun removeFromQueue(index: Int) {
        val wasPlaying = exoPlayer.playWhenReady
        val result = queueManager.removeAt(index)
        publishQueueState()
        when {
            result.currentSong == null -> {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                _isPlaying.value = false
                _positionMs.value = 0L
                _durationMs.value = 0L
            }
            result.removedCurrent -> playCurrentSong(wasPlaying)
        }
    }

    fun moveInQueue(from: Int, to: Int) {
        queueManager.move(from, to)
        publishQueueState()
    }

    private fun handleTrackEnded() {
        if (queueManager.repeatMode == RepeatMode.ONE) {
            exoPlayer.seekTo(0)
            exoPlayer.play()
            publishQueueState()
            return
        }
        val nextSong = queueManager.playNext(manual = false)
        if (nextSong == null) {
            exoPlayer.pause()
            exoPlayer.seekTo(0)
            _isPlaying.value = false
            _positionMs.value = 0L
        } else {
            publishQueueState()
            playCurrentSong()
        }
    }

    private fun playCurrentSong(autoPlay: Boolean = true) {
        val song = queueManager.currentSong ?: return
        _error.value = null
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _positionMs.value = 0L
        _durationMs.value = song.durationMs
        val uri = song.playableUri
        if (uri.isNullOrBlank()) {
            _error.value = "این آهنگ لینک پخش ندارد"
            return
        }
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay
    }

    private fun publishQueueState() {
        _queue.value = queueManager.queue
        _currentIndex.value = queueManager.currentIndex
        _currentSong.value = queueManager.currentSong
        _isShuffleEnabled.value = queueManager.isShuffleEnabled
        _repeatMode.value = queueManager.repeatMode
        saveQueue()
    }

    override fun onCleared() {
        exoPlayer.release()
        super.onCleared()
    }
}