package com.nxd1frnt.clockdesk2.weathergetter

import android.content.Context
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.nxd1frnt.clockdesk2.BuildConfig
import com.nxd1frnt.clockdesk2.utils.LocationManager
import com.nxd1frnt.clockdesk2.utils.Logger
import org.json.JSONObject
import java.util.Locale

/**
 * QWeather (和风天气) data source.
 *
 * Uses the new RESTful v1 endpoints on the account-specific API host:
 *   GET /weather/v1/current/{lat}/{lon}
 *   GET /weather/v1/hourly/{lat}/{lon}?hours=24
 *
 * Auth is a short-lived Ed25519 JWT in the Authorization header (see [QWeatherJwt]).
 * QWeather reports cloud cover as 0..1, wind in m/s and has no `is_day` field, so
 * values are normalised here into what the rest of the app expects (WMO codes,
 * 0..100 cloud cover, user selected units, day/night from solar times).
 */
class QWeatherAPI(
    context: Context,
    locationManager: LocationManager,
    private val onWeatherUpdated: () -> Unit,
    private val isDayProvider: () -> Boolean
) : WeatherGetter(context, locationManager, onWeatherUpdated) {

    private val prefs = context.getSharedPreferences("ClockDeskPrefs", Context.MODE_PRIVATE)

    override fun fetch(latitude: Double, longitude: Double) {
        val token = QWeatherJwt.tokenOrNull()
        if (token == null) {
            Logger.e("QWeatherAPI") { "No JWT available, skipping weather fetch" }
            return
        }
        // The API accepts at most two decimals for coordinates.
        val lat = String.format(Locale.US, "%.2f", latitude)
        val lon = String.format(Locale.US, "%.2f", longitude)
        val lang = if (Locale.getDefault().language == "zh") "zh" else "en"
        val host = BuildConfig.QWEATHER_HOST

        requestQueue.add(
            jsonRequest(
                "https://$host/weather/v1/current/$lat/$lon?lang=$lang",
                token.toBearer()
            ) { body -> parseCurrent(body) }
        )
        requestQueue.add(
            jsonRequest(
                "https://$host/weather/v1/hourly/$lat/$lon?hours=24&lang=$lang",
                token.toBearer()
            ) { body -> parseHourly(body) }
        )
    }

    private fun String.toBearer() = "Bearer $this"

    private fun jsonRequest(
        url: String,
        authorization: String,
        onBody: (JSONObject) -> Unit
    ): JsonObjectRequest = object : JsonObjectRequest(
        Request.Method.GET, url, null,
        { response ->
            try {
                onBody(response)
                publish()
            } catch (e: Exception) {
                Logger.e("QWeatherAPI") { "Parse error for $url: ${e.message}" }
            }
        },
        { error ->
            Logger.e("QWeatherAPI") { "Request failed ($url): ${error.message}" }
        }
    ) {
        override fun getHeaders(): MutableMap<String, String> =
            mutableMapOf("Authorization" to authorization)
    }

    private fun parseCurrent(body: JSONObject) {
        temperature = body.optJSONObject("temperature")?.let {
            convertTemperature(it.optDouble("value", Double.NaN))
        }?.takeUnless { it.isNaN() }

        val rawCode = body.optJSONObject("condition")?.optString("code")
        weatherCode = QWeatherCodes.toWmo(rawCode)
        isDay = isDayProvider()

        windSpeed = body.optJSONObject("wind")?.optJSONObject("speed")?.let {
            msToPreferred(it.optDouble("value", 0.0))
        } ?: 0.0

        precipitation = body.optJSONObject("precipitation")?.optJSONObject("amount")?.let {
            mmToPreferred(it.optDouble("value", 0.0))
        }

        cloudCover = body.optDouble("cloudCover", Double.NaN).let {
            if (it.isNaN()) null else (it.coerceIn(0.0, 1.0) * 100).toInt()
        }

        visibility = body.optJSONObject("visibility")?.optDouble("value")?.takeUnless { it.isNaN() }
        uvIndex = body.optDouble("uvIndex", Double.NaN).takeUnless { it.isNaN() }

        Logger.d("QWeatherAPI") {
            "QWeather current: code=$rawCode wmo=$weatherCode temp=$temperature " +
                    "wind=$windSpeed cloud=$cloudCover uv=$uvIndex"
        }
    }

    private fun parseHourly(body: JSONObject) {
        val hours = body.optJSONArray("hours") ?: return
        val codes = ArrayList<Int>(hours.length())
        val temps = ArrayList<Double>(hours.length())
        for (i in 0 until hours.length()) {
            val hour = hours.optJSONObject(i) ?: continue
            val code = hour.optJSONObject("condition")?.optString("code")
            codes.add(QWeatherCodes.toWmo(code))
            val t = hour.optJSONObject("temperature")?.optDouble("value", Double.NaN) ?: Double.NaN
            temps.add(if (t.isNaN()) 0.0 else convertTemperature(t) ?: 0.0)
        }
        hourlyCodes = codes
        hourlyTemps = temps
        Logger.d("QWeatherAPI") { "QWeather hourly: ${codes.size} entries" }
    }

    private var hourlyCodes: List<Int> = emptyList()
    private var hourlyTemps: List<Double> = emptyList()

    private fun publish() {
        WeatherGetter.updateCache(
            temp = temperature,
            code = weatherCode,
            isDay = isDay,
            wind = windSpeed,
            hourlyCodes = hourlyCodes,
            hourlyTemps = hourlyTemps,
            uvIndex = uvIndex,
            precipitation = precipitation,
            cloudCover = cloudCover,
            visibility = visibility
        )
        onWeatherUpdated()
    }

    // ---- unit conversion (QWeather always answers in °C / m·s⁻¹ / mm) ----

    private fun convertTemperature(celsius: Double): Double? {
        if (celsius.isNaN()) return null
        return when (prefs.getString("temperature_unit", "celsius")) {
            "fahrenheit" -> celsiusToFahrenheit(celsius)
            else -> celsius
        }
    }

    private fun msToPreferred(metersPerSecond: Double): Double =
        when (prefs.getString("wind_speed_unit", "kmh")) {
            "ms" -> metersPerSecond
            "mph" -> metersPerSecond * 2.2369362920544
            else -> metersPerSecond * 3.6          // kmh
        }

    private fun mmToPreferred(millimetres: Double): Double =
        when (prefs.getString("precipitation_unit", "mm")) {
            "inch" -> millimetres / 25.4
            else -> millimetres
        }
}
