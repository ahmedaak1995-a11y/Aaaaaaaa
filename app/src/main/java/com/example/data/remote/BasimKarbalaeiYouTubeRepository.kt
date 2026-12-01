package com.example.data.remote

import android.util.Log
import android.util.Xml
import com.example.data.model.OfficialBasimChannel
import com.example.data.model.QasidaCatalogSource
import com.example.data.model.QasidaFeedPage
import com.example.data.model.QasidaPlaylist
import com.example.data.model.QasidaVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class BasimKarbalaeiYouTubeRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private var cachedApiKey: String? = null
    private var cachedClientVersion: String? = null

    suspend fun fetchChannelVideos(): QasidaFeedPage = withContext(Dispatchers.IO) {
        val videosUrl = "${OfficialBasimChannel.CHANNEL_URL}/videos?hl=ar&gl=IQ"
        val htmlResult = runCatching { fetchHtmlPage(videosUrl) }.getOrNull()
        if (!htmlResult.isNullOrBlank()) {
            extractMetaTokens(htmlResult)
            val json = extractYtInitialData(htmlResult)
            if (json != null) {
                val parsedVideos = LinkedHashMap<String, QasidaVideo>()
                val tokens = mutableListOf<String>()
                collectVideosAndTokens(json, parsedVideos, tokens, playlistTitle = null)
                if (parsedVideos.isNotEmpty()) {
                    return@withContext QasidaFeedPage(
                        videos = parsedVideos.values.toList(),
                        continuationToken = tokens.firstOrNull(),
                        innertubeApiKey = cachedApiKey,
                        clientVersion = cachedClientVersion,
                        source = QasidaCatalogSource.OFFICIAL_CHANNEL_LIVE
                    )
                }
            }
        }

        // Fallback 1: Official YouTube Uploads Playlist URL (handles channels where /videos grid differs)
        val uploadsUrl = "https://www.youtube.com/playlist?list=${OfficialBasimChannel.UPLOADS_PLAYLIST_ID}&hl=ar&gl=IQ"
        val uploadsHtml = runCatching { fetchHtmlPage(uploadsUrl) }.getOrNull()
        if (!uploadsHtml.isNullOrBlank()) {
            extractMetaTokens(uploadsHtml)
            val json = extractYtInitialData(uploadsHtml)
            if (json != null) {
                val parsedVideos = LinkedHashMap<String, QasidaVideo>()
                val tokens = mutableListOf<String>()
                collectVideosAndTokens(json, parsedVideos, tokens, playlistTitle = null)
                if (parsedVideos.isNotEmpty()) {
                    return@withContext QasidaFeedPage(
                        videos = parsedVideos.values.toList(),
                        continuationToken = tokens.firstOrNull(),
                        innertubeApiKey = cachedApiKey,
                        clientVersion = cachedClientVersion,
                        source = QasidaCatalogSource.OFFICIAL_CHANNEL_LIVE
                    )
                }
            }
        }

        // Fallback 2: Official YouTube Atom RSS Feed (latest 15 official uploads)
        val rssVideos = runCatching { fetchFromOfficialRss() }.getOrNull().orEmpty()
        if (rssVideos.isNotEmpty()) {
            return@withContext QasidaFeedPage(
                videos = rssVideos,
                continuationToken = null,
                innertubeApiKey = cachedApiKey,
                clientVersion = cachedClientVersion,
                source = QasidaCatalogSource.OFFICIAL_RSS_LIVE
            )
        }

        // Offline verified fallback
        QasidaFeedPage(
            videos = OfficialBasimChannel.verifiedFallbackCatalog,
            continuationToken = null,
            source = QasidaCatalogSource.OFFLINE_VERIFIED_FALLBACK
        )
    }

    suspend fun fetchNextVideosPage(
        continuationToken: String,
        apiKey: String? = cachedApiKey,
        clientVersion: String? = cachedClientVersion,
        playlistTitle: String? = null,
        source: QasidaCatalogSource = QasidaCatalogSource.OFFICIAL_CHANNEL_LIVE
    ): Result<QasidaFeedPage> = withContext(Dispatchers.IO) {
        runCatching {
            val key = apiKey?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("تعذر متابعة التحميل من يوتيوب")
            val version = clientVersion?.takeIf { it.isNotBlank() } ?: DEFAULT_CLIENT_VERSION

            val bodyJson = JSONObject().apply {
                put(
                    "context",
                    JSONObject().put(
                        "client",
                        JSONObject().apply {
                            put("clientName", "WEB")
                            put("clientVersion", version)
                            put("hl", "ar")
                            put("gl", "IQ")
                        }
                    )
                )
                put("continuation", continuationToken)
            }

            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/browse?key=$key")
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept-Language", "ar-IQ,ar;q=0.9,en;q=0.8")
                .header("Origin", "https://www.youtube.com")
                .header("Referer", OfficialBasimChannel.CHANNEL_URL)
                .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}")
                }
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val parsedVideos = LinkedHashMap<String, QasidaVideo>()
                val nextTokens = mutableListOf<String>()
                collectVideosAndTokens(json, parsedVideos, nextTokens, playlistTitle = playlistTitle)

                QasidaFeedPage(
                    videos = parsedVideos.values.toList(),
                    continuationToken = nextTokens.firstOrNull { it != continuationToken },
                    innertubeApiKey = key,
                    clientVersion = version,
                    source = source
                )
            }
        }
    }

    suspend fun searchOfficialChannel(query: String): Result<QasidaFeedPage> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "${OfficialBasimChannel.CHANNEL_URL}/search?query=$encoded&hl=ar&gl=IQ"
            val html = fetchHtmlPage(url)
            extractMetaTokens(html)
            val json = extractYtInitialData(html)
                ?: throw IllegalStateException("تعذر قراءة نتائج البحث")

            val parsedVideos = LinkedHashMap<String, QasidaVideo>()
            val tokens = mutableListOf<String>()
            collectVideosAndTokens(json, parsedVideos, tokens, playlistTitle = null)

            QasidaFeedPage(
                videos = parsedVideos.values.toList(),
                continuationToken = tokens.firstOrNull(),
                innertubeApiKey = cachedApiKey,
                clientVersion = cachedClientVersion,
                source = QasidaCatalogSource.CHANNEL_SEARCH_LIVE
            )
        }
    }

    suspend fun fetchChannelPlaylists(): Result<List<QasidaPlaylist>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OfficialBasimChannel.CHANNEL_URL}/playlists?hl=ar&gl=IQ"
            val html = fetchHtmlPage(url)
            extractMetaTokens(html)
            val json = extractYtInitialData(html)
                ?: throw IllegalStateException("تعذر تحميل قوائم التشغيل")

            val playlists = LinkedHashMap<String, QasidaPlaylist>()
            collectPlaylists(json, playlists)

            // Always ensure the full "All Channel Uploads" virtual playlist is accessible first
            val allUploads = QasidaPlaylist(
                playlistId = OfficialBasimChannel.UPLOADS_PLAYLIST_ID,
                title = "جميع إصدارات القناة الرسمية (الأحدث فالأقدم)",
                videoCountText = "الأرشيف الكامل",
                thumbnailUrl = playlists.values.firstOrNull()?.thumbnailUrl.orEmpty()
            )
            listOf(allUploads) + playlists.values.filterNot { it.playlistId == OfficialBasimChannel.UPLOADS_PLAYLIST_ID }
        }
    }

    suspend fun fetchPlaylistVideos(playlist: QasidaPlaylist): Result<QasidaFeedPage> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://www.youtube.com/playlist?list=${playlist.playlistId}&hl=ar&gl=IQ"
            val html = fetchHtmlPage(url)
            extractMetaTokens(html)
            val json = extractYtInitialData(html)
                ?: throw IllegalStateException("تعذر تحميل قصائد القائمة")

            val parsedVideos = LinkedHashMap<String, QasidaVideo>()
            val tokens = mutableListOf<String>()
            collectVideosAndTokens(json, parsedVideos, tokens, playlistTitle = playlist.title)

            QasidaFeedPage(
                videos = parsedVideos.values.toList(),
                continuationToken = tokens.firstOrNull(),
                innertubeApiKey = cachedApiKey,
                clientVersion = cachedClientVersion,
                source = QasidaCatalogSource.PLAYLIST_LIVE
            )
        }
    }

    private fun fetchHtmlPage(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_USER_AGENT)
            .header("Accept-Language", "ar-IQ,ar;q=0.9,en;q=0.8")
            .header("Cookie", "CONSENT=YES+cb.20210328-17-p0.en+FX+678")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            return resp.body?.string().orEmpty()
        }
    }

    private fun fetchFromOfficialRss(): List<QasidaVideo> {
        val req = Request.Builder()
            .url(OfficialBasimChannel.RSS_FEED_URL)
            .header("User-Agent", DESKTOP_USER_AGENT)
            .get()
            .build()
        val xmlBody = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            resp.body?.string().orEmpty()
        }
        if (xmlBody.isBlank()) return emptyList()

        val result = mutableListOf<QasidaVideo>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlBody))

        var inEntry = false
        var currentTag = ""
        var videoId = ""
        var title = ""
        var published = ""
        var thumbnail = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.orEmpty()
                    if (currentTag == "entry") {
                        inEntry = true
                        videoId = ""
                        title = ""
                        published = ""
                        thumbnail = ""
                    } else if (inEntry && currentTag == "media:thumbnail") {
                        thumbnail = parser.getAttributeValue(null, "url").orEmpty()
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val text = parser.text.orEmpty().trim()
                        when (currentTag) {
                            "yt:videoId" -> if (text.isNotEmpty()) videoId = text
                            "title" -> if (text.isNotEmpty()) title = text
                            "published" -> if (text.isNotEmpty()) published = text.take(10)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry" && inEntry) {
                        if (videoId.isNotBlank() && title.isNotBlank()) {
                            result.add(
                                QasidaVideo(
                                    videoId = videoId,
                                    title = title,
                                    subtitle = OfficialBasimChannel.CHANNEL_TITLE,
                                    publishedText = published,
                                    thumbnailUrl = thumbnail.ifBlank {
                                        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                                    }
                                )
                            )
                        }
                        inEntry = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return result
    }

    private fun extractMetaTokens(html: String) {
        API_KEY_REGEX.find(html)?.groupValues?.getOrNull(1)?.let { key ->
            if (key.isNotBlank()) cachedApiKey = key
        }
        CLIENT_VERSION_REGEX.find(html)?.groupValues?.getOrNull(1)?.let { ver ->
            if (ver.isNotBlank()) cachedClientVersion = ver
        }
    }

    private fun extractYtInitialData(html: String): JSONObject? {
        val marker = "var ytInitialData = "
        var start = html.indexOf(marker)
        val jsonStart: Int
        if (start >= 0) {
            jsonStart = start + marker.length
        } else {
            val altMarker = "window[\"ytInitialData\"] = "
            start = html.indexOf(altMarker)
            if (start < 0) return null
            jsonStart = start + altMarker.length
        }

        // Balance braces to slice exact JSON object
        var depth = 0
        var inString = false
        var escaped = false
        var endIndex = -1
        for (i in jsonStart until html.length) {
            val ch = html[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{') depth++
                else if (ch == '}') {
                    depth--
                    if (depth == 0) {
                        endIndex = i + 1
                        break
                    }
                }
            }
        }
        if (endIndex <= jsonStart) return null
        return runCatching { JSONObject(html.substring(jsonStart, endIndex)) }
            .onFailure { Log.w(TAG, "Failed to parse ytInitialData", it) }
            .getOrNull()
    }

    private fun collectVideosAndTokens(
        node: Any?,
        outVideos: LinkedHashMap<String, QasidaVideo>,
        outTokens: MutableList<String>,
        playlistTitle: String?
    ) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("videoRenderer")?.let { vr ->
                    parseClassicVideoRenderer(vr, playlistTitle)?.let { v ->
                        outVideos.putIfAbsent(v.videoId, v)
                    }
                }
                node.optJSONObject("gridVideoRenderer")?.let { vr ->
                    parseClassicVideoRenderer(vr, playlistTitle)?.let { v ->
                        outVideos.putIfAbsent(v.videoId, v)
                    }
                }
                node.optJSONObject("playlistVideoRenderer")?.let { vr ->
                    parseClassicVideoRenderer(vr, playlistTitle)?.let { v ->
                        outVideos.putIfAbsent(v.videoId, v)
                    }
                }
                node.optJSONObject("lockupViewModel")?.let { lockup ->
                    parseLockupVideo(lockup, playlistTitle)?.let { v ->
                        outVideos.putIfAbsent(v.videoId, v)
                    }
                }
                node.optJSONObject("continuationCommand")?.let { cmd ->
                    val token = cmd.optString("token")
                    if (token.isNotBlank() && token !in outTokens) {
                        outTokens.add(token)
                    }
                }

                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key == "videoRenderer" || key == "gridVideoRenderer" ||
                        key == "playlistVideoRenderer" || key == "lockupViewModel" ||
                        key == "continuationCommand"
                    ) {
                        continue
                    }
                    collectVideosAndTokens(node.opt(key), outVideos, outTokens, playlistTitle)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectVideosAndTokens(node.opt(i), outVideos, outTokens, playlistTitle)
                }
            }
        }
    }

    private fun collectPlaylists(
        node: Any?,
        outPlaylists: LinkedHashMap<String, QasidaPlaylist>
    ) {
        when (node) {
            is JSONObject -> {
                node.optJSONObject("playlistRenderer")?.let { pr ->
                    val id = pr.optString("playlistId")
                    val title = extractText(pr.optJSONObject("title"))
                    val count = extractText(pr.optJSONObject("videoCountText"))
                        .ifBlank { pr.optString("videoCount") }
                    val thumb = pr.optJSONArray("thumbnails")
                        ?.optJSONObject(0)?.optJSONArray("thumbnails")
                        ?.let { bestThumbUrl(it) }
                        ?: pr.optJSONObject("thumbnail")?.optJSONArray("thumbnails")?.let { bestThumbUrl(it) }
                        .orEmpty()
                    if (id.isNotBlank() && title.isNotBlank()) {
                        outPlaylists.putIfAbsent(
                            id,
                            QasidaPlaylist(
                                playlistId = id,
                                title = title,
                                videoCountText = count,
                                thumbnailUrl = thumb
                            )
                        )
                    }
                }
                node.optJSONObject("gridPlaylistRenderer")?.let { pr ->
                    val id = pr.optString("playlistId")
                    val title = extractText(pr.optJSONObject("title"))
                    val count = extractText(pr.optJSONObject("videoCountText"))
                    val thumb = pr.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                        ?.let { bestThumbUrl(it) }.orEmpty()
                    if (id.isNotBlank() && title.isNotBlank()) {
                        outPlaylists.putIfAbsent(
                            id,
                            QasidaPlaylist(
                                playlistId = id,
                                title = title,
                                videoCountText = count,
                                thumbnailUrl = thumb
                            )
                        )
                    }
                }
                node.optJSONObject("lockupViewModel")?.let { lockup ->
                    if (lockup.optString("contentType") == "LOCKUP_CONTENT_TYPE_PLAYLIST") {
                        val id = lockup.optString("contentId")
                        val title = lockup.optJSONObject("metadata")
                            ?.optJSONObject("lockupMetadataViewModel")
                            ?.optJSONObject("title")
                            ?.optString("content").orEmpty()
                        val thumb = lockup.optJSONObject("contentImage")
                            ?.optJSONObject("collectionThumbnailViewModel")
                            ?.optJSONObject("primaryThumbnail")
                            ?.optJSONObject("thumbnailViewModel")
                            ?.optJSONObject("image")
                            ?.optJSONArray("sources")
                            ?.let { bestThumbUrl(it) }.orEmpty()
                        val count = findLockupBadgeText(lockup).orEmpty()
                        if (id.isNotBlank() && title.isNotBlank()) {
                            outPlaylists.putIfAbsent(
                                id,
                                QasidaPlaylist(
                                    playlistId = id,
                                    title = title,
                                    videoCountText = count,
                                    thumbnailUrl = thumb
                                )
                            )
                        }
                    }
                }

                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    collectPlaylists(node.opt(key), outPlaylists)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectPlaylists(node.opt(i), outPlaylists)
                }
            }
        }
    }

    private fun parseClassicVideoRenderer(vr: JSONObject, playlistTitle: String?): QasidaVideo? {
        val videoId = vr.optString("videoId")
        val title = extractText(vr.optJSONObject("title"))
        if (videoId.isBlank() || title.isBlank()) return null

        val duration = extractText(vr.optJSONObject("lengthText"))
        val published = extractText(vr.optJSONObject("publishedTimeText"))
        val views = extractText(vr.optJSONObject("shortViewCountText"))
            .ifBlank { extractText(vr.optJSONObject("viewCountText")) }
        val thumb = vr.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            ?.let { bestThumbUrl(it) }
            ?.takeIf { it.isNotBlank() }
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        return QasidaVideo(
            videoId = videoId,
            title = title,
            subtitle = playlistTitle ?: OfficialBasimChannel.CHANNEL_TITLE,
            durationText = duration,
            viewCountText = views,
            publishedText = published,
            thumbnailUrl = thumb,
            playlistTitle = playlistTitle
        )
    }

    private fun parseLockupVideo(lockup: JSONObject, playlistTitle: String?): QasidaVideo? {
        val contentType = lockup.optString("contentType")
        if (contentType != "LOCKUP_CONTENT_TYPE_VIDEO" && contentType.isNotBlank()) return null
        val videoId = lockup.optString("contentId")
        val title = lockup.optJSONObject("metadata")
            ?.optJSONObject("lockupMetadataViewModel")
            ?.optJSONObject("title")
            ?.optString("content").orEmpty()
        if (videoId.isBlank() || title.isBlank()) return null

        val duration = findLockupBadgeText(lockup).orEmpty()
        val thumb = lockup.optJSONObject("contentImage")
            ?.optJSONObject("thumbnailViewModel")
            ?.optJSONObject("image")
            ?.optJSONArray("sources")
            ?.let { bestThumbUrl(it) }
            ?.takeIf { it.isNotBlank() }
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        return QasidaVideo(
            videoId = videoId,
            title = title,
            subtitle = playlistTitle ?: OfficialBasimChannel.CHANNEL_TITLE,
            durationText = duration,
            thumbnailUrl = thumb,
            playlistTitle = playlistTitle
        )
    }

    private fun findLockupBadgeText(obj: JSONObject): String? {
        val badge = obj.optJSONObject("thumbnailOverlayBadgeViewModel")
            ?.optJSONArray("thumbnailBadges")
            ?.optJSONObject(0)
            ?.optJSONObject("thumbnailBadgeViewModel")
            ?.optString("text")
        if (!badge.isNullOrBlank()) return badge
        val keys = obj.keys()
        while (keys.hasNext()) {
            val child = obj.opt(keys.next())
            if (child is JSONObject) {
                findLockupBadgeText(child)?.let { return it }
            } else if (child is JSONArray) {
                for (i in 0 until child.length()) {
                    val elem = child.opt(i)
                    if (elem is JSONObject) {
                        findLockupBadgeText(elem)?.let { return it }
                    }
                }
            }
        }
        return null
    }

    private fun extractText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim()
    }

    private fun bestThumbUrl(arr: JSONArray): String {
        if (arr.length() == 0) return ""
        val last = arr.optJSONObject(arr.length() - 1) ?: return ""
        val raw = last.optString("url")
        return if (raw.startsWith("//")) "https:$raw" else raw
    }

    private companion object {
        const val TAG = "BasimYouTubeRepo"
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        const val DEFAULT_CLIENT_VERSION = "2.20250101.00.00"
        val API_KEY_REGEX = Regex("\"INNERTUBE_API_KEY\":\"([^\"]+)\"")
        val CLIENT_VERSION_REGEX = Regex("\"INNERTUBE_CLIENT_VERSION\":\"([^\"]+)\"")
    }
}
