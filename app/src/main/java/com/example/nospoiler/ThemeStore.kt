package com.example.nospoiler

import android.app.Activity
import android.content.Context
import android.content.res.Configuration

/** Theme choice: system / light / dark, stored on-device. */
object ThemeStore {
    private const val PREFS = "filters"
    private const val KEY = "theme_mode"

    fun mode(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "system") ?: "system"

    fun setMode(context: Context, mode: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, mode).apply()
    }

    fun isDark(context: Context): Boolean = when (mode(context)) {
        "dark" -> true
        "light" -> false
        else -> (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    /** Force light/dark resources regardless of the system setting. */
    fun wrap(base: Context): Context {
        val mode = mode(base)
        if (mode == "system") return base
        val config = Configuration(base.resources.configuration)
        val nightBits = if (mode == "dark") Configuration.UI_MODE_NIGHT_YES
            else Configuration.UI_MODE_NIGHT_NO
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightBits
        return base.createConfigurationContext(config)
    }

    /** Call before setContentView. */
    fun apply(activity: Activity) {
        val night = when (mode(activity)) {
            "dark" -> true
            "light" -> false
            else -> (activity.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        activity.setTheme(
            if (night) android.R.style.Theme_Material_NoActionBar
            else android.R.style.Theme_Material_Light_NoActionBar
        )
    }
}
