package com.musicbox.player

/**
 * مدلی سبک و مستقل از پروژهٔ اصلی برای نمایش و پخش آهنگ.
 * اگر در پروژه‌ات مدل مشابه داری، لازم نیست آن را حذف کنی؛
 * فقط هنگام صدازدن playQueue یک SongItem از روی مدل خودت بساز.
 */
data class SongItem(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String? = null,
    /** لینک آنلاین یا content uri */
    val streamUrl: String? = null,
    /** مسیر فایل دانلودشده روی گوشی، اگر وجود دارد */
    val localPath: String? = null,
    /** مدت آهنگ بر حسب میلی‌ثانیه */
    val durationMs: Long = 0L
) {
    val playableUri: String?
        get() = localPath?.let { path ->
            when {
                path.startsWith("file://") || path.startsWith("content://") ||
                    path.startsWith("http://") || path.startsWith("https://") -> path
                else -> "file://$path"
            }
        } ?: streamUrl

    val subtitle: String
        get() = listOf(artist, album).filter { it.isNotBlank() }.joinToString(" • ")
}