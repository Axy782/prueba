package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.CoverQuality
import com.example.model.PlaybackMode
import com.example.model.VisualEffect
import org.json.JSONArray
import org.json.JSONObject

class RadioPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("radio_jfv_prefs", Context.MODE_PRIVATE)

    fun loadPlaylists(): Map<String, List<String>> {
        val raw = prefs.getString("playlists", null) ?: return mapOf("Favoritas" to emptyList())
        return try {
            val obj = JSONObject(raw)
            val map = linkedMapOf<String, List<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val arr = obj.optJSONArray(key) ?: JSONArray()
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    list.add(arr.optString(i))
                }
                map[key] = list
            }
            if (!map.containsKey("Favoritas")) {
                map["Favoritas"] = emptyList()
            }
            map
        } catch (_: Exception) {
            mapOf("Favoritas" to emptyList())
        }
    }

    fun savePlaylists(playlists: Map<String, List<String>>) {
        val obj = JSONObject()
        playlists.forEach { (name, items) ->
            val arr = JSONArray()
            items.forEach { arr.put(it) }
            obj.put(name, arr)
        }
        prefs.edit().putString("playlists", obj.toString()).apply()
    }

    fun loadRenamedTitles(): Map<String, String> {
        val raw = prefs.getString("renamed_titles", null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = obj.optString(key)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveRenamedTitle(originalTitle: String, folder: String, newTitle: String) {
        val current = loadRenamedTitles().toMutableMap()
        current["$originalTitle|$folder"] = newTitle
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("renamed_titles", obj.toString()).apply()
    }

    fun loadDeletedKeys(): Set<String> {
        return prefs.getStringSet("deleted_keys", emptySet()) ?: emptySet()
    }

    fun addDeletedKey(key: String) {
        val current = loadDeletedKeys().toMutableSet()
        current.add(key)
        prefs.edit().putStringSet("deleted_keys", current).apply()
    }

    fun loadEqGains(): List<Int> {
        val raw = prefs.getString("eq_gains", null) ?: return listOf(0, 0, 0, 0, 0)
        return try {
            val arr = JSONArray(raw)
            List(5) { idx -> arr.optInt(idx, 0).coerceIn(-12, 12) }
        } catch (_: Exception) {
            listOf(0, 0, 0, 0, 0)
        }
    }

    fun saveEqGains(gains: List<Int>) {
        val arr = JSONArray()
        gains.forEach { arr.put(it) }
        prefs.edit().putString("eq_gains", arr.toString()).apply()
    }

    fun getPlaybackMode(): PlaybackMode {
        val ordinal = prefs.getInt("playback_mode", 0)
        return PlaybackMode.entries.getOrElse(ordinal) { PlaybackMode.EN_ORDEN }
    }

    fun setPlaybackMode(mode: PlaybackMode) {
        prefs.edit().putInt("playback_mode", mode.ordinal).apply()
    }

    fun isRepeatOne(): Boolean = prefs.getBoolean("repeat_one", false)
    fun setRepeatOne(repeat: Boolean) = prefs.edit().putBoolean("repeat_one", repeat).apply()

    fun getVisualEffect(): VisualEffect {
        val code = prefs.getInt("visual_effect", VisualEffect.BARRAS_CARATULA.code)
        return VisualEffect.entries.find { it.code == code } ?: VisualEffect.BARRAS_CARATULA
    }

    fun setVisualEffect(effect: VisualEffect) {
        prefs.edit().putInt("visual_effect", effect.code).apply()
    }

    fun getAccentColorIndex(): Int = prefs.getInt("accent_color_idx", 0)
    fun setAccentColorIndex(index: Int) = prefs.edit().putInt("accent_color_idx", index).apply()

    fun isAutoplay(): Boolean = prefs.getBoolean("autoplay", true)
    fun setAutoplay(value: Boolean) = prefs.edit().putBoolean("autoplay", value).apply()

    fun isWifiAuto(): Boolean = prefs.getBoolean("wifi_auto", false)
    fun setWifiAuto(value: Boolean) = prefs.edit().putBoolean("wifi_auto", value).apply()

    fun isFineEq(): Boolean = prefs.getBoolean("fine_eq", true)
    fun setFineEq(value: Boolean) = prefs.edit().putBoolean("fine_eq", value).apply()

    fun isAutoCoverSearch(): Boolean = prefs.getBoolean("auto_cover_search", true)
    fun setAutoCoverSearch(value: Boolean) = prefs.edit().putBoolean("auto_cover_search", value).apply()

    fun isUseEmbeddedCover(): Boolean = prefs.getBoolean("use_embedded_cover", true)
    fun setUseEmbeddedCover(value: Boolean) = prefs.edit().putBoolean("use_embedded_cover", value).apply()

    fun getCoverQuality(): CoverQuality {
        val ordinal = prefs.getInt("cover_quality", CoverQuality.ALTA.ordinal)
        return CoverQuality.entries.getOrElse(ordinal) { CoverQuality.ALTA }
    }

    fun setCoverQuality(quality: CoverQuality) {
        prefs.edit().putInt("cover_quality", quality.ordinal).apply()
    }

    fun isGuideSeen(): Boolean = prefs.getBoolean("guide_seen", false)
    fun setGuideSeen(seen: Boolean) = prefs.edit().putBoolean("guide_seen", seen).apply()

    fun getLastTrackKey(): String? = prefs.getString("last_track_key", null)
    fun setLastTrackKey(key: String) = prefs.edit().putString("last_track_key", key).apply()

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
