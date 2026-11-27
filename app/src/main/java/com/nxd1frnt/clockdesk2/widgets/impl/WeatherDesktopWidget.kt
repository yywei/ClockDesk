package com.nxd1frnt.clockdesk2.widgets.impl

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.nxd1frnt.clockdesk2.R
import com.nxd1frnt.clockdesk2.weathergetter.WeatherGetter
import com.nxd1frnt.clockdesk2.weathergetter.getWeatherIconRes
import com.nxd1frnt.clockdesk2.widgets.DesktopWidgetDefinition
import com.nxd1frnt.clockdesk2.widgets.WidgetInstance
import com.nxd1frnt.clockdesk2.widgets.base.DesktopWidgetController
import com.nxd1frnt.clockdesk2.widgets.base.DesktopWidgetHost
import kotlin.math.roundToInt

class WeatherDesktopWidget(
    instance: WidgetInstance,
    definition: DesktopWidgetDefinition,
    host: DesktopWidgetHost
) : DesktopWidgetController(instance, definition, host) {

    override var rootView: View? = null
    var weatherTextView: TextView? = null
        private set
    var weatherIconView: ImageView? = null
        private set

    override fun bindView(view: View) {
        super.bindView(view)
        weatherTextView = view.findViewById(R.id.weather_text)
        weatherIconView = view.findViewById(R.id.weather_icon)
        // Paint the last known reading immediately instead of the 0°C template.
        WeatherGetter.cachedTemperature?.let {
            updateWeather(it, WeatherGetter.cachedWeatherCode ?: 0, WeatherGetter.cachedIsDay ?: true)
        }
    }

    /**
     * [temperature] arrives already converted into the user's unit by the active
     * weather source, so only the suffix has to be chosen here.
     */
    fun updateWeather(temperature: Double?, weatherCode: Int, isDay: Boolean) {
        val textView = weatherTextView ?: return
        val iconView = weatherIconView ?: return

        if (temperature != null) {
            val prefs = host.getPreferences()
            val unit = if (prefs.getString("temperature_unit", "celsius") == "fahrenheit") "F" else "C"
            textView.text = "${temperature.roundToInt()}°$unit"
        }

        iconView.setImageResource(getWeatherIconRes(weatherCode, isDay))
    }

    override fun onDestroy() {
        weatherTextView = null
        weatherIconView = null
        super.onDestroy()
    }
}
