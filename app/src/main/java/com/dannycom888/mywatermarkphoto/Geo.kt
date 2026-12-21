package com.dannycom888.mywatermarkphoto

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A place the user has named: an address text anchored to a GPS position. */
data class SavedPlace(
    val lat: Double,
    val lon: Double,
    val address: String,
    val updatedAtMs: Long,
)

object Geo {
    /** Two positions closer than this count as "the same place" (indoor GPS drift is large). */
    const val MATCH_RADIUS_M = 200.0

    private const val EARTH_RADIUS_M = 6_371_000.0

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_M * atan2(sqrt(a), sqrt(1 - a))
    }

    /** A cached (last-known) fix older than this must not drive the address line or EXIF GPS. */
    const val MAX_CACHED_FIX_AGE_MS = 120_000L

    /** True when a fix timestamp is recent enough to trust as "where I am now". */
    fun isFreshFix(fixTimeMs: Long, nowMs: Long, maxAgeMs: Long = MAX_CACHED_FIX_AGE_MS): Boolean =
        fixTimeMs > 0 && nowMs - fixTimeMs in 0..maxAgeMs

    /** Nearest saved place within [radiusM], or null. */
    fun nearestPlace(
        places: List<SavedPlace>,
        lat: Double,
        lon: Double,
        radiusM: Double = MATCH_RADIUS_M,
    ): SavedPlace? =
        places
            .map { it to haversineMeters(lat, lon, it.lat, it.lon) }
            .filter { it.second <= radiusM }
            .minByOrNull { it.second }
            ?.first

    /**
     * Insert or update a saved place: if one exists within the match radius,
     * its address (and anchor) is updated; otherwise a new place is added.
     */
    fun upsertPlace(
        places: List<SavedPlace>,
        lat: Double,
        lon: Double,
        address: String,
        nowMs: Long,
        radiusM: Double = MATCH_RADIUS_M,
    ): List<SavedPlace> {
        val trimmed = address.trim()
        if (trimmed.isEmpty()) return places
        val existing = nearestPlace(places, lat, lon, radiusM)
        return if (existing == null) {
            places + SavedPlace(lat, lon, trimmed, nowMs)
        } else {
            places.map {
                if (it === existing) it.copy(lat = lat, lon = lon, address = trimmed, updatedAtMs = nowMs)
                else it
            }
        }
    }

    /** "39.8503° N, 75.0696° W" */
    fun formatCoords(lat: Double, lon: Double): String {
        val latHemi = if (lat >= 0) "N" else "S"
        val lonHemi = if (lon >= 0) "E" else "W"
        return String.format(java.util.Locale.US, "%.4f° %s, %.4f° %s", kotlin.math.abs(lat), latHemi, kotlin.math.abs(lon), lonHemi)
    }

    /** True when [text] looks like an auto-generated coords string for this fix. */
    fun isCoordsText(text: String, lat: Double, lon: Double): Boolean =
        text.trim() == formatCoords(lat, lon)

    private val COORDS_LIKE = Regex("""^\d{1,3}\.\d{4}° [NS], \d{1,3}\.\d{4}° [EW]$""")

    /** True when [text] is an auto-generated coords string (any fix). */
    fun isCoordsLike(text: String): Boolean = COORDS_LIKE.matches(text.trim())
}

enum class LocationMode { AUTO, FIXED }

/**
 * Decide the address line text. Time/date/location never clear: in FIXED
 * mode the fixed text always wins; in AUTO mode a user-edited text wins,
 * then the nearest saved place, then coords, then the last address.
 */
fun resolveAddressText(
    mode: LocationMode,
    fixedAddress: String,
    editedText: String?,
    fixLat: Double?,
    fixLon: Double?,
    places: List<SavedPlace>,
    lastAddress: String,
): String {
    if (mode == LocationMode.FIXED && fixedAddress.isNotBlank()) return fixedAddress
    if (editedText != null) return editedText
    if (fixLat != null && fixLon != null) {
        return Geo.nearestPlace(places, fixLat, fixLon)?.address
            ?: Geo.formatCoords(fixLat, fixLon)
    }
    // A coords string saved as "last address" is a stale position, not an
    // address: showing it before GPS locks would burn yesterday's place
    // into today's photo. Treat it as no address yet.
    return if (Geo.isCoordsLike(lastAddress)) "" else lastAddress
}
