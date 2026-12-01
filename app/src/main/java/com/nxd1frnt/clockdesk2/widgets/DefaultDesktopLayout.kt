package com.nxd1frnt.clockdesk2.widgets

/**
 * The desktop that ships with this fork, captured from the reference device.
 *
 * Layout: weather in the top-left corner, the clock filling the left/centre and
 * the date in the bottom-right corner. Media and smart-chips widgets are not
 * part of it.
 *
 * The positions are absolute pixels measured on the 1080x2340 screen this fork
 * was built for (MIX 3), so they are only used to seed a brand new layout; a
 * user moving widgets afterwards keeps their own coordinates.
 */
object DefaultDesktopLayout {

    /** Instance ids are stable so a reset reproduces the same widgets. */
    const val INSTANCES_JSON: String =
        "[" +
            "{\"instanceId\":\"widget_time_main\",\"typeId\":\"widget_time\"," +
            "\"orderIndex\":2,\"isFreeMode\":true,\"posX\":346.5,\"posY\":49.5," +
            "\"alignH\":0,\"alignV\":2,\"internalGravity\":1,\"isVisible\":true}," +
            "{\"instanceId\":\"widget_weather_main\",\"typeId\":\"widget_weather\"," +
            "\"orderIndex\":3,\"isFreeMode\":false,\"posX\":0.0,\"posY\":0.0," +
            "\"alignH\":1,\"alignV\":2,\"internalGravity\":1,\"isVisible\":true}," +
            "{\"instanceId\":\"widget_date_main\",\"typeId\":\"widget_date\"," +
            "\"orderIndex\":4,\"isFreeMode\":false,\"posX\":0.0,\"posY\":0.0," +
            "\"alignH\":0,\"alignV\":2,\"internalGravity\":1,\"isVisible\":true}" +
            "]"

    /**
     * WidgetPositions entries. Values keep their concrete Kotlin type so they can
     * be written with the matching SharedPreferences putter (a float must stay a
     * float: WidgetMover reads these with getFloat).
     */
    val POSITIONS: Map<String, Any> = mapOf(
        // clock
        "time_text_x" to 247.5f,
        "time_text_y" to 49.5f,
        "time_text_align_h" to 0,
        "time_text_align_v" to 2,
        "time_text_internal_gravity" to 1,
        "time_text_order_index" to 2,
        "time_text_individual_free_mode" to true,
        "time_text_has_user_saved_pos" to true,
        // date
        "date_text_x" to 1226.5f,
        "date_text_y" to 832f,
        "date_text_align_h" to 0,
        "date_text_align_v" to 2,
        "date_text_internal_gravity" to 1,
        "date_text_order_index" to 1,
        "date_text_individual_free_mode" to true,
        "date_text_has_user_saved_pos" to true,
        // weather
        "weather_layout_x" to 0f,
        "weather_layout_y" to 0f,
        "weather_layout_align_h" to 1,
        "weather_layout_align_v" to 2,
        "weather_layout_internal_gravity" to 1,
        "weather_layout_order_index" to 3,
        "weather_layout_individual_free_mode" to true,
        "weather_layout_has_user_saved_pos" to true,
        // media (not instantiated, kept so the legacy keys stay consistent)
        "lastfm_layout_x" to 0f,
        "lastfm_layout_y" to 0f,
        "lastfm_layout_align_h" to 0,
        "lastfm_layout_align_v" to 2,
        "lastfm_layout_internal_gravity" to 1,
        "lastfm_layout_order_index" to 0,
        "lastfm_layout_individual_free_mode" to false,
        // shared layout state
        "is_layout_initialized" to true,
        "is_vertical_stack_mode" to true,
        "grid_snap_enabled" to true,
        "collision_check_enabled" to false,
        "widget_mover_layout_version" to 2
    )
}
