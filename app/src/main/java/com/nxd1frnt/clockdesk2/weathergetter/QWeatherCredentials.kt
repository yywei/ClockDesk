package com.nxd1frnt.clockdesk2.weathergetter

import android.content.SharedPreferences

/**
 * Runtime weather configuration.
 *
 * The app used to bake the QWeather account into BuildConfig, which is fine for
 * a personal build but impossible to distribute: every user would share (and
 * could extract) the same credentials. Everything now lives in the app's own
 * preferences and is entered from the settings screen.
 */
object QWeatherCredentials {

    const val PROVIDER_OPEN_METEO = "open_meteo"
    const val PROVIDER_QWEATHER = "qweather"

    const val PREF_PROVIDER = "weather_provider"
    const val PREF_HOST = "qweather_api_host"
    const val PREF_ISS = "qweather_iss"
    const val PREF_SUB = "qweather_sub"
    const val PREF_KID = "qweather_kid"
    const val PREF_PRIVATE_KEY = "qweather_private_key"

    fun provider(prefs: SharedPreferences): String =
        prefs.getString(PREF_PROVIDER, PROVIDER_OPEN_METEO) ?: PROVIDER_OPEN_METEO

    fun isQWeatherSelected(prefs: SharedPreferences): Boolean =
        provider(prefs) == PROVIDER_QWEATHER

    fun host(prefs: SharedPreferences): String =
        prefs.getString(PREF_HOST, "").orEmpty().trim()

    fun iss(prefs: SharedPreferences): String =
        prefs.getString(PREF_ISS, "").orEmpty().trim()

    fun sub(prefs: SharedPreferences): String =
        prefs.getString(PREF_SUB, "").orEmpty().trim()

    fun kid(prefs: SharedPreferences): String =
        prefs.getString(PREF_KID, "").orEmpty().trim()

    fun privateKey(prefs: SharedPreferences): String =
        prefs.getString(PREF_PRIVATE_KEY, "").orEmpty().trim()

    /** True when the account id triplet, the host and a private key are all present. */
    fun isConfigured(prefs: SharedPreferences): Boolean =
        host(prefs).isNotEmpty() && kid(prefs).isNotEmpty() &&
            iss(prefs).isNotEmpty() && sub(prefs).isNotEmpty() &&
            privateKey(prefs).isNotEmpty()

    /** Changes whenever any credential changes, used to invalidate cached JWTs. */
    fun fingerprint(prefs: SharedPreferences): String =
        listOf(host(prefs), kid(prefs), iss(prefs), sub(prefs), privateKey(prefs))
            .joinToString("\u0000")
}
