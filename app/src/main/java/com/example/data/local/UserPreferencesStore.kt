package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AmbientSoundscape
import com.example.data.model.BeadMaterialStyle
import com.example.data.model.QasidaVideo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.sabhahDataStore by preferencesDataStore(name = "sabhah_visual_prefs")

data class VisualPreferences(
    val isGuestMode: Boolean = false,
    val autoRotateBackgrounds: Boolean = true,
    val selectedBackgroundIndex: Int = 0,
    val beadMaterial: BeadMaterialStyle = BeadMaterialStyle.FEROZA_TURQUOISE,
    val introVideoMuted: Boolean = false,
    val activeDhikrId: String = "preset_istighfar_100",
    val ambientSoundscape: AmbientSoundscape = AmbientSoundscape.SHRINE_HIJAZ,
    val ambientVolume: Float = 0.45f,
    val spokenCompletionEnabled: Boolean = true,
    val favoriteQasidas: List<QasidaVideo> = emptyList()
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
        val AUTO_ROTATE_BG = booleanPreferencesKey("auto_rotate_bg")
        val SELECTED_BG_INDEX = intPreferencesKey("selected_bg_index")
        val BEAD_MATERIAL = stringPreferencesKey("bead_material")
        val INTRO_VIDEO_MUTED = booleanPreferencesKey("intro_video_muted")
        val ACTIVE_DHIKR_ID = stringPreferencesKey("active_dhikr_id")
        val AMBIENT_SOUNDSCAPE = stringPreferencesKey("ambient_soundscape")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val SPOKEN_COMPLETION = booleanPreferencesKey("spoken_completion")
        val FAVORITE_QASIDAS_JSON = stringPreferencesKey("favorite_qasidas_json")
    }

    val preferencesFlow: Flow<VisualPreferences> = context.sabhahDataStore.data.map { prefs ->
        VisualPreferences(
            isGuestMode = prefs[Keys.IS_GUEST_MODE] ?: false,
            autoRotateBackgrounds = prefs[Keys.AUTO_ROTATE_BG] ?: true,
            selectedBackgroundIndex = prefs[Keys.SELECTED_BG_INDEX] ?: 0,
            beadMaterial = BeadMaterialStyle.fromKey(prefs[Keys.BEAD_MATERIAL]),
            introVideoMuted = prefs[Keys.INTRO_VIDEO_MUTED] ?: false,
            activeDhikrId = prefs[Keys.ACTIVE_DHIKR_ID] ?: "preset_istighfar_100",
            ambientSoundscape = AmbientSoundscape.fromKey(prefs[Keys.AMBIENT_SOUNDSCAPE]),
            ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: 0.45f).coerceIn(0.1f, 1.0f),
            spokenCompletionEnabled = prefs[Keys.SPOKEN_COMPLETION] ?: true,
            favoriteQasidas = decodeFavorites(prefs[Keys.FAVORITE_QASIDAS_JSON])
        )
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.sabhahDataStore.edit { it[Keys.IS_GUEST_MODE] = enabled }
    }

    suspend fun setAutoRotateBackgrounds(enabled: Boolean) {
        context.sabhahDataStore.edit { it[Keys.AUTO_ROTATE_BG] = enabled }
    }

    suspend fun setSelectedBackgroundIndex(index: Int) {
        context.sabhahDataStore.edit { it[Keys.SELECTED_BG_INDEX] = index.coerceIn(0, 3) }
    }

    suspend fun setBeadMaterial(style: BeadMaterialStyle) {
        context.sabhahDataStore.edit { it[Keys.BEAD_MATERIAL] = style.key }
    }

    suspend fun setIntroVideoMuted(muted: Boolean) {
        context.sabhahDataStore.edit { it[Keys.INTRO_VIDEO_MUTED] = muted }
    }

    suspend fun setActiveDhikrId(dhikrId: String) {
        context.sabhahDataStore.edit { it[Keys.ACTIVE_DHIKR_ID] = dhikrId }
    }

    suspend fun setAmbientSoundscape(soundscape: AmbientSoundscape) {
        context.sabhahDataStore.edit { it[Keys.AMBIENT_SOUNDSCAPE] = soundscape.key }
    }

    suspend fun setAmbientVolume(volume: Float) {
        context.sabhahDataStore.edit { it[Keys.AMBIENT_VOLUME] = volume.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setSpokenCompletionEnabled(enabled: Boolean) {
        context.sabhahDataStore.edit { it[Keys.SPOKEN_COMPLETION] = enabled }
    }

    suspend fun toggleFavoriteQasida(video: QasidaVideo): Boolean {
        var added = false
        context.sabhahDataStore.edit { prefs ->
            val current = decodeFavorites(prefs[Keys.FAVORITE_QASIDAS_JSON]).toMutableList()
            val existingIdx = current.indexOfFirst { it.videoId == video.videoId }
            if (existingIdx >= 0) {
                current.removeAt(existingIdx)
                added = false
            } else {
                current.add(0, video)
                added = true
            }
            prefs[Keys.FAVORITE_QASIDAS_JSON] = encodeFavorites(current)
        }
        return added
    }

    private fun decodeFavorites(raw: String?): List<QasidaVideo> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("videoId")
                    val title = obj.optString("title")
                    if (id.isNotBlank() && title.isNotBlank()) {
                        add(
                            QasidaVideo(
                                videoId = id,
                                title = title,
                                subtitle = obj.optString("subtitle"),
                                durationText = obj.optString("durationText"),
                                viewCountText = obj.optString("viewCountText"),
                                publishedText = obj.optString("publishedText"),
                                thumbnailUrl = obj.optString("thumbnailUrl")
                                    .ifBlank { "https://i.ytimg.com/vi/$id/hqdefault.jpg" }
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeFavorites(items: List<QasidaVideo>): String {
        val arr = JSONArray()
        items.forEach { v ->
            arr.put(
                JSONObject().apply {
                    put("videoId", v.videoId)
                    put("title", v.title)
                    put("subtitle", v.subtitle)
                    put("durationText", v.durationText)
                    put("viewCountText", v.viewCountText)
                    put("publishedText", v.publishedText)
                    put("thumbnailUrl", v.thumbnailUrl)
                }
            )
        }
        return arr.toString()
    }
}
