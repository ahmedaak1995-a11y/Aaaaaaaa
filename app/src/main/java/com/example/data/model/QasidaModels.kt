package com.example.data.model

enum class QasidaFilterMode(val arabicLabel: String) {
    ALL_UPLOADS("جميع القصائد"),
    PLAYLISTS("قوائم التشغيل"),
    FAVORITES("المفضلة")
}

enum class QasidaCatalogSource(val arabicBadge: String) {
    OFFICIAL_CHANNEL_LIVE("متصل بالقناة الرسمية"),
    OFFICIAL_RSS_LIVE("محدث من موجز القناة"),
    PLAYLIST_LIVE("قائمة تشغيل رسمية"),
    CHANNEL_SEARCH_LIVE("نتائج البحث في القناة"),
    OFFLINE_VERIFIED_FALLBACK("وضع عدم الاتصال (مختارات موثقة)")
}

data class QasidaVideo(
    val videoId: String,
    val title: String,
    val subtitle: String = "الرادود الحاج باسم الكربلائي",
    val durationText: String = "",
    val viewCountText: String = "",
    val publishedText: String = "",
    val thumbnailUrl: String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
    val playlistTitle: String? = null
)

data class QasidaPlaylist(
    val playlistId: String,
    val title: String,
    val videoCountText: String = "",
    val thumbnailUrl: String = ""
)

data class QasidaFeedPage(
    val videos: List<QasidaVideo>,
    val continuationToken: String? = null,
    val innertubeApiKey: String? = null,
    val clientVersion: String? = null,
    val source: QasidaCatalogSource
)

object OfficialBasimChannel {
    const val HANDLE = "@BasimKarbalaei"
    const val CHANNEL_ID = "UCLlMiPx_v5jFahvImDu_EFQ"
    const val UPLOADS_PLAYLIST_ID = "UULlMiPx_v5jFahvImDu_EFQ"
    const val CHANNEL_URL = "https://www.youtube.com/channel/$CHANNEL_ID"
    const val RSS_FEED_URL = "https://www.youtube.com/feeds/videos.xml?channel_id=$CHANNEL_ID"
    const val CHANNEL_TITLE = "الرادود الحاج باسم الكربلائي"

    /**
     * Verified video IDs from @BasimKarbalaei used only as offline fallback when network is unavailable.
     * Online sessions fetch the full live catalog and playlists directly from YouTube.
     */
    val verifiedFallbackCatalog: List<QasidaVideo> = listOf(
        QasidaVideo(
            videoId = "v2zomTtbKYg",
            title = "لِمَ لا يُجيبُ",
            subtitle = "ليالي استشهاد السيدة فاطمة الزهراء (عليها السلام) • القناة الرسمية",
            publishedText = "من القناة الرسمية"
        ),
        QasidaVideo(
            videoId = "GDsdpmzeLqw",
            title = "ما سامحك",
            subtitle = "إصدار الليالي الفاطمية • الرادود باسم الكربلائي",
            publishedText = "من القناة الرسمية"
        ),
        QasidaVideo(
            videoId = "fRnH3btfXVA",
            title = "شهود عيان",
            subtitle = "ليالي استشهاد السيدة فاطمة الزهراء (عليها السلام) • القناة الرسمية",
            publishedText = "من القناة الرسمية"
        )
    )
}
