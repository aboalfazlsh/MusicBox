package com.musicbox.player

enum class RepeatMode { OFF, ALL, ONE }

data class RemoveResult(
    val removedCurrent: Boolean,
    val currentSong: SongItem?
)

/**
 * منطق خالص صف پخش، بدون هیچ وابستگی به اندروید.
 * صف نمایش و ترتیب اصلی جدا نگه داشته می‌شوند تا با خاموش‌کردن
 * شافل، ترتیب قبلی و آهنگ جاری درست برگردند.
 */
class QueueManager {

    private val _originalQueue = mutableListOf<SongItem>()
    private val _queue = mutableListOf<SongItem>()

    val queue: List<SongItem> get() = _queue.toList()
    val originalQueue: List<SongItem> get() = _originalQueue.toList()

    var currentIndex: Int = 0
        private set

    var isShuffleEnabled: Boolean = false
        private set

    var repeatMode: RepeatMode = RepeatMode.OFF
        private set

    val currentSong: SongItem? get() = _queue.getOrNull(currentIndex)
    val isEmpty: Boolean get() = _queue.isEmpty()

    fun setQueue(songs: List<SongItem>, startIndex: Int = 0) {
        _originalQueue.clear()
        _originalQueue.addAll(songs)
        _queue.clear()
        _queue.addAll(songs)
        currentIndex = if (songs.isEmpty()) 0 else startIndex.coerceIn(0, songs.lastIndex)
        isShuffleEnabled = false
    }

    fun cycleRepeatMode(): RepeatMode {
        repeatMode = when (repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        return repeatMode
    }

    fun toggleShuffle(): Boolean {
        if (isShuffleEnabled) disableShuffle() else enableShuffle()
        return isShuffleEnabled
    }

    fun enableShuffle() {
        if (_queue.size <= 1) {
            isShuffleEnabled = true
            return
        }
        val current = currentSong
        val rest = _queue.filterIndexed { index, _ -> index != currentIndex }.shuffled()
        _queue.clear()
        if (current != null) _queue.add(current)
        _queue.addAll(rest)
        currentIndex = 0
        isShuffleEnabled = true
    }

    fun disableShuffle() {
        val current = currentSong
        _queue.clear()
        _queue.addAll(_originalQueue)
        currentIndex = if (current == null) 0 else _queue.indexOfFirst { it.id == current.id }
            .let { if (it >= 0) it else 0 }
        isShuffleEnabled = false
    }

    /**
     * آهنگ بعدی را انتخاب و ایندکس را جلو می‌برد.
     * manual=false یعنی آهنگ تمام شده است (در این حالت تکرار یک آهنگ اعمال می‌شود).
     * manual=true یعنی کاربر دکمهٔ بعدی را زده و تکرار یک آهنگ باید نادیده گرفته شود.
     */
    fun playNext(manual: Boolean = true): SongItem? {
        if (_queue.isEmpty()) return null
        if (repeatMode == RepeatMode.ONE && !manual) return currentSong
        return if (currentIndex < _queue.lastIndex) {
            currentIndex++
            currentSong
        } else if (repeatMode == RepeatMode.ALL) {
            currentIndex = 0
            currentSong
        } else {
            null
        }
    }

    fun playPrevious(): SongItem? {
        if (_queue.isEmpty()) return null
        if (currentIndex > 0) currentIndex--
        return currentSong
    }

    fun jumpTo(index: Int): SongItem? {
        if (index !in _queue.indices) return null
        currentIndex = index
        return currentSong
    }

    fun addToQueue(song: SongItem) {
        _originalQueue.add(song)
        _queue.add(song)
        if (_queue.size == 1) currentIndex = 0
    }

    /** «پخش بعدی»: درست بعد از آهنگ جاری، در هر دو ترتیب اصلی و فعلی. */
    fun addNext(song: SongItem) {
        if (_queue.isEmpty()) {
            addToQueue(song)
            return
        }
        _queue.add(currentIndex + 1, song)
        val originalCurrentIndex = _originalQueue.indexOfFirst { it.id == currentSong?.id }
        val insertAt = if (originalCurrentIndex >= 0) originalCurrentIndex + 1 else _originalQueue.size
        _originalQueue.add(insertAt.coerceAtMost(_originalQueue.size), song)
    }

    fun removeAt(index: Int): RemoveResult {
        if (index !in _queue.indices) return RemoveResult(false, currentSong)
        val removed = _queue.removeAt(index)
        val originalIndex = _originalQueue.indexOfFirst { it.id == removed.id }
        if (originalIndex >= 0) _originalQueue.removeAt(originalIndex)

        if (_queue.isEmpty()) {
            currentIndex = 0
            return RemoveResult(true, null)
        }
        val removedCurrent = index == currentIndex
        when {
            index < currentIndex -> currentIndex--
            removedCurrent && currentIndex >= _queue.size -> currentIndex = _queue.lastIndex
        }
        return RemoveResult(removedCurrent, currentSong)
    }

    fun clearUpcoming() {
        while (_queue.size > currentIndex + 1) removeAt(_queue.lastIndex)
    }

    fun move(from: Int, to: Int) {
        if (from !in _queue.indices || to !in _queue.indices || from == to) return
        val item = _queue.removeAt(from)
        _queue.add(to, item)
        currentIndex = when {
            from == currentIndex -> to
            from < currentIndex && to >= currentIndex -> currentIndex - 1
            from > currentIndex && to <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        if (!isShuffleEnabled) {
            _originalQueue.clear()
            _originalQueue.addAll(_queue)
        }
    }
}