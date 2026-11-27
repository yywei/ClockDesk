package com.nxd1frnt.clockdesk2.weathergetter

/**
 * Maps QWeather condition codes (strings such as "100", "305", "501") onto the
 * WMO weather interpretation codes that the rest of ClockDesk already renders
 * (icons in [getWeatherIconRes], labels in [getWeatherConditionDescription],
 * alert thresholds and background effects).
 *
 * Keeping the internal representation as WMO codes means every weather consumer
 * keeps working unchanged when the data source is switched.
 */
object QWeatherCodes {

    /** Returned for codes we do not know; every consumer treats it as "unknown". */
    const val UNKNOWN = 999

    fun toWmo(qWeatherCode: String?): Int = toWmo(qWeatherCode?.trim()?.toIntOrNull())

    fun toWmo(code: Int?): Int {
        if (code == null) return UNKNOWN
        return when (code) {
            // Clear / partly cloudy
            100, 150 -> 0                     // 晴
            102, 152 -> 1                     // 少云
            101, 103, 151, 153 -> 2           // 多云 / 晴间多云
            104 -> 3                          // 阴

            // Showers
            300, 301 -> 80                    // 阵雨 / 强阵雨
            302, 303 -> 95                    // 雷阵雨 / 强雷阵雨
            304 -> 96                         // 雷阵雨伴有冰雹

            // Rain
            309 -> 51                         // 毛毛雨
            305, 314, 399 -> 61               // 小到中雨
            306, 315, 316 -> 63               // 中到大雨
            307, 308, 310, 311, 312, 317, 318 -> 65 // 大到暴雨
            313 -> 66                         // 冻雨

            // Snow / sleet
            400, 408, 404, 405, 499 -> 71     // 雪 / 雨夹雪
            401, 409 -> 73
            402, 403, 410 -> 75
            406, 407, 456, 457 -> 85          // 阵雪 / 阵雨夹雪

            // Haze, fog, dust
            500, 501, 509, 510, 514, 515 -> 45
            502, 511, 512, 513 -> 45          // 霾（沿用雾图标）
            503, 504, 507, 508 -> 45          // 沙尘

            // Special
            900, 901 -> 0                     // 热 / 冷
            999 -> UNKNOWN
            else -> 3
        }
    }
}
