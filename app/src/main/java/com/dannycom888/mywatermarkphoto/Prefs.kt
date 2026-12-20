package com.dannycom888.mywatermarkphoto

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("watermark_prefs", Context.MODE_PRIVATE)

    var lang: Lang
        get() = if (sp.getString(KEY_LANG, "zh") == "en") Lang.EN else Lang.ZH
        set(value) = sp.edit().putString(KEY_LANG, if (value == Lang.EN) "en" else "zh").apply()

    var lastAddress: String
        get() = sp.getString(KEY_LAST_ADDRESS, "") ?: ""
        set(value) = sp.edit().putString(KEY_LAST_ADDRESS, value).apply()

    var locationMode: LocationMode
        get() = if (sp.getString(KEY_LOCATION_MODE, "auto") == "fixed") LocationMode.FIXED else LocationMode.AUTO
        set(value) = sp.edit().putString(KEY_LOCATION_MODE, if (value == LocationMode.FIXED) "fixed" else "auto").apply()

    var fixedAddress: String
        get() = sp.getString(KEY_FIXED_ADDRESS, "") ?: ""
        set(value) = sp.edit().putString(KEY_FIXED_ADDRESS, value).apply()

    fun tags(): List<String> {
        val raw = sp.getString(KEY_TAGS, null) ?: return DEFAULT_TAGS
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (e: Exception) {
            DEFAULT_TAGS
        }
    }

    fun addTag(tag: String): List<String> {
        val t = tag.trim()
        if (t.isEmpty()) return tags()
        val current = tags()
        if (current.any { it.equals(t, ignoreCase = true) }) return current
        val updated = current + t
        saveTags(updated)
        return updated
    }

    fun removeTag(tag: String): List<String> {
        val updated = tags().filterNot { it == tag }
        saveTags(updated)
        return updated
    }

    private fun saveTags(tags: List<String>) {
        val arr = JSONArray()
        tags.forEach { arr.put(it) }
        sp.edit().putString(KEY_TAGS, arr.toString()).apply()
    }

    fun places(): List<SavedPlace> {
        val raw = sp.getString(KEY_PLACES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) {
                val o = arr.getJSONObject(it)
                SavedPlace(
                    lat = o.getDouble("lat"),
                    lon = o.getDouble("lon"),
                    address = o.getString("address"),
                    updatedAtMs = o.optLong("updatedAt", 0L),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun savePlaces(places: List<SavedPlace>) {
        val arr = JSONArray()
        places.forEach {
            arr.put(
                JSONObject()
                    .put("lat", it.lat)
                    .put("lon", it.lon)
                    .put("address", it.address)
                    .put("updatedAt", it.updatedAtMs),
            )
        }
        sp.edit().putString(KEY_PLACES, arr.toString()).apply()
    }

    companion object {
        val DEFAULT_TAGS = listOf("GOFO", "UPS", "USPS")
        private const val KEY_LANG = "lang"
        private const val KEY_LAST_ADDRESS = "last_address"
        private const val KEY_LOCATION_MODE = "location_mode"
        private const val KEY_FIXED_ADDRESS = "fixed_address"
        private const val KEY_TAGS = "tags"
        private const val KEY_PLACES = "places"
    }
}
