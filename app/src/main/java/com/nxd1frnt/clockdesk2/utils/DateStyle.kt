package com.nxd1frnt.clockdesk2.utils

import androidx.annotation.StringRes
import com.nxd1frnt.clockdesk2.R

enum class DateStyle(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val previewTopRes: Int,
    @StringRes val previewBottomRes: Int = 0,
    val isTwoLine: Boolean = false,
    val isBadge: Boolean = false
) {
    STANDARD("STANDARD", R.string.date_style_standard, R.string.date_preview_single_line, 0, isTwoLine = false, isBadge = false),
    TWO_LINE("TWO_LINE", R.string.date_style_two_line, R.string.date_preview_weekday, R.string.date_preview_month_day, isTwoLine = true, isBadge = false),
    CALENDAR_BADGE("CALENDAR_BADGE", R.string.date_style_calendar_badge, R.string.date_preview_badge_month, R.string.date_preview_badge_day, isTwoLine = false, isBadge = true),
    HERO_DAY("HERO_DAY", R.string.date_style_hero_day, R.string.date_preview_hero_day, 0, isTwoLine = false, isBadge = false),
    CHIP_PILL("CHIP_PILL", R.string.date_style_chip_pill, R.string.date_preview_single_line, 0, isTwoLine = false, isBadge = false);

    val isHeroDay: Boolean get() = this == HERO_DAY
    val isChipPill: Boolean get() = this == CHIP_PILL

    companion object {
        fun fromId(id: String?): DateStyle {
            return values().find { it.id == id } ?: STANDARD
        }
    }
}
