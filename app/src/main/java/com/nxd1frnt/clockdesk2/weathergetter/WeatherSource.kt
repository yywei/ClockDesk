package com.nxd1frnt.clockdesk2.weathergetter

import android.content.Context
import com.nxd1frnt.clockdesk2.daytimegetter.DayTimeGetter
import com.nxd1frnt.clockdesk2.daytimegetter.QWeatherSunAPI
import com.nxd1frnt.clockdesk2.daytimegetter.SunriseAPI
import com.nxd1frnt.clockdesk2.utils.LocationManager

/**
 * Chooses the weather / solar-time backend from the user's settings.
 *
 * QWeather is opt-in and needs credentials the user enters in
 * "位置与天气 → 天气数据源"; the APK itself carries no keys, so the app can be
 * distributed. A provider change takes effect after the app restarts, because
 * the getters are created once while MainActivity starts.
 */
object WeatherSource {

    fun isQWeather(context: Context): Boolean {
        val prefs = context.getSharedPreferences("ClockDeskPrefs", Context.MODE_PRIVATE)
        return QWeatherCredentials.isQWeatherSelected(prefs)
    }

    fun weatherGetter(
        context: Context,
        locationManager: LocationManager,
        isDay: () -> Boolean,
        onUpdated: () -> Unit
    ): WeatherGetter =
        if (isQWeather(context)) {
            QWeatherAPI(context, locationManager, onUpdated, isDay)
        } else {
            OpenMeteoAPI(context, locationManager, onUpdated)
        }

    fun dayTimeGetter(context: Context, locationManager: LocationManager): DayTimeGetter =
        if (isQWeather(context)) {
            QWeatherSunAPI(context, locationManager)
        } else {
            SunriseAPI(context, locationManager)
        }
}
