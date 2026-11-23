package com.nxd1frnt.clockdesk2.background.provider

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

interface IBackgroundProvider {
    val id: String
    val displayName: String
    val description: String

    /**
     * Optional string resources for [displayName] / [description].
     * Internal providers translate their labels through resources; 0 means the raw value is used.
     */
    @get:StringRes val displayNameRes: Int get() = 0
    @get:StringRes val descriptionRes: Int get() = 0

    val iconResId: Int
    val capabilities: ProviderCapabilities
    val settingsFragmentClass: Class<out Fragment>? get() = null

    fun getIconDrawable(context: Context): Drawable? {
        return if (iconResId != 0) {
            try {
                ContextCompat.getDrawable(context, iconResId)
            } catch (_: Exception) {
                null
            }
        } else null
    }

    fun getPreviewDrawable(context: Context): Drawable?
    fun getCurrentPayload(context: Context): BackgroundPayload
    fun onSelected(context: Context) {}
    fun onDeselected(context: Context) {}
}

/** Returns the provider name in the current locale. */
fun IBackgroundProvider.localizedDisplayName(context: Context): String =
    if (displayNameRes != 0) context.getString(displayNameRes) else displayName

/** Returns the provider description in the current locale. */
fun IBackgroundProvider.localizedDescription(context: Context): String =
    if (descriptionRes != 0) context.getString(descriptionRes) else description
