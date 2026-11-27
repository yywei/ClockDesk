package com.nxd1frnt.clockdesk2.daytimegetter

import android.content.Context
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.nxd1frnt.clockdesk2.utils.LocationManager
import com.nxd1frnt.clockdesk2.utils.Logger
import com.nxd1frnt.clockdesk2.weathergetter.QWeatherCredentials
import com.nxd1frnt.clockdesk2.weathergetter.QWeatherJwt
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Solar times from QWeather's astronomy API:
 *   GET /v7/astronomy/sun?location={lon},{lat}&date={yyyyMMdd}
 *
 * QWeather only returns sunrise/sunset, while ClockDesk's gradient also needs
 * dawn, dusk and solar noon. Civil twilight is approximated as ±30 minutes
 * around sunrise/sunset and solar noon as the midpoint of the daylight span —
 * close enough for the background transition curve.
 */
class QWeatherSunAPI(
    private val ctx: Context,
    locationManager: LocationManager
) : DayTimeGetter(ctx, locationManager) {

    private val prefs = ctx.getSharedPreferences("ClockDeskPrefs", Context.MODE_PRIVATE)

    override fun fetch(latitude: Double, longitude: Double, callback: () -> Unit) {
        val token = QWeatherJwt.tokenOrNull(ctx)
        val host = QWeatherCredentials.host(prefs)
        if (token == null || host.isEmpty()) {
            Logger.e("QWeatherSun") { "QWeather is not configured, using fallback sun times" }
            setDefault()
            callback()
            return
        }

        val today = Calendar.getInstance()
        val dateKey = String.format(Locale.US, "%04d%02d%02d",
            today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1, today.get(Calendar.DAY_OF_MONTH))
        val cacheKey = "qwsun_${latitude}_${longitude}_$dateKey"
        val cachedSunrise = prefs.getLong("${cacheKey}_sunrise", 0L)
        val cachedSunset = prefs.getLong("${cacheKey}_sunset", 0L)
        if (cachedSunrise != 0L && cachedSunset != 0L) {
            sunriseTime = Date(cachedSunrise)
            sunsetTime = Date(cachedSunset)
            derivedTimes()
            Logger.d("QWeatherSun") { "Loaded cached sun times: $sunriseTime / $sunsetTime" }
            callback()
            return
        }

        val lon = String.format(Locale.US, "%.2f", longitude)
        val lat = String.format(Locale.US, "%.2f", latitude)
        val url = "https://$host/v7/astronomy/sun" +
                "?location=$lon,$lat&date=$dateKey"

        val request = object : JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                val sunrise = parseIsoTime(response.optString("sunrise"))
                val sunset = parseIsoTime(response.optString("sunset"))
                if (sunrise != null && sunset != null && sunrise.before(sunset)) {
                    sunriseTime = sunrise
                    sunsetTime = sunset
                    derivedTimes()
                    prefs.edit()
                        .putLong("${cacheKey}_sunrise", sunrise.time)
                        .putLong("${cacheKey}_sunset", sunset.time)
                        .apply()
                    Logger.d("QWeatherSun") { "Fetched sun times: $sunrise / $sunset" }
                } else {
                    Logger.w("QWeatherSun") { "Invalid sun payload: $response" }
                    setDefault()
                }
                callback()
            },
            { error ->
                Logger.e("QWeatherSun") { "Request failed: ${error.message}" }
                setDefault()
                callback()
            }
        ) {
            override fun getHeaders(): MutableMap<String, String> =
                mutableMapOf("Authorization" to "Bearer $token")
        }
        requestQueue.add(request)
    }

    private fun derivedTimes() {
        val sunrise = sunriseTime ?: return
        val sunset = sunsetTime ?: return
        val halfDay = (sunset.time - sunrise.time) / 2
        solarNoonTime = Date(sunrise.time + halfDay)
        dawnTime = Date(sunrise.time - CIVIL_TWILIGHT_MS)
        duskTime = Date(sunset.time + CIVIL_TWILIGHT_MS)
    }

    /** Parses "2026-11-27T06:38+08:00" (colons in the offset removed for SimpleDateFormat). */
    private fun parseIsoTime(raw: String?): Date? {
        if (raw.isNullOrBlank()) return null
        val normalized = raw.trim().replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mmZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                return SimpleDateFormat(pattern, Locale.US).parse(normalized)
            } catch (_: Exception) {
                // try the next pattern
            }
        }
        Logger.w("QWeatherSun") { "Unparsable time: $raw" }
        return null
    }

    private companion object {
        const val CIVIL_TWILIGHT_MS = 30 * 60 * 1000L
    }
}
