package com.nxd1frnt.clockdesk2.weathergetter

import android.content.Context
import com.nxd1frnt.clockdesk2.BuildConfig
import com.nxd1frnt.clockdesk2.daytimegetter.DayTimeGetter
import com.nxd1frnt.clockdesk2.daytimegetter.QWeatherSunAPI
import com.nxd1frnt.clockdesk2.daytimegetter.SunriseAPI
import com.nxd1frnt.clockdesk2.utils.LocationManager

/**
 * Chooses the weather / solar-time backend at build time.
 *
 * The switch comes from `local.properties` (`qweather.enabled`), which is
 * git-ignored, so the API host, credential ids and the Ed25519 private key
 * never enter the repository. Flip it to `false` to fall back to Open-Meteo.
 */
object WeatherSource {

    val isQWeather: Boolean get() = BuildConfig.QWEATHER_ENABLED

    fun weatherGetter(
        context: Context,
        locationManager: LocationManager,
        isDay: () -> Boolean,
        onUpdated: () -> Unit
    ): WeatherGetter =
        if (BuildConfig.QWEATHER_ENABLED) {
            QWeatherAPI(context, locationManager, onUpdated, isDay)
        } else {
            OpenMeteoAPI(context, locationManager, onUpdated)
        }

    fun dayTimeGetter(context: Context, locationManager: LocationManager): DayTimeGetter =
        if (BuildConfig.QWEATHER_ENABLED) {
            QWeatherSunAPI(context, locationManager)
        } else {
            SunriseAPI(context, locationManager)
        }
}
