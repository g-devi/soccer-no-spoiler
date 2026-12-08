package com.example.nospoiler

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView

class ThemeSettingsActivity : Activity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(ThemeStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeStore.apply(this)
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 36, 56, 56)
            setBackgroundColor(getColor(R.color.bg))
        }
        setContentView(root)
        root.setOnApplyWindowInsetsListener { v, insets ->
            val top = insets.getInsets(android.view.WindowInsets.Type.statusBars()).top
            v.setPadding(v.paddingLeft, top + 36, v.paddingRight, v.paddingBottom)
            insets
        }
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(android.widget.Button(this@ThemeSettingsActivity).apply {
                text = "←"; textSize = 22f; minWidth = 0; minHeight = 0
                background = null
                setTextColor(getColor(R.color.accent))
                setPadding(8, 0, 24, 0)
                setOnClickListener { finish() }
            })
            addView(TextView(this@ThemeSettingsActivity).apply {
                text = "表示テーマ"; textSize = 17f
                setTextColor(getColor(R.color.text_primary))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(24, 0, 0, 0)
            })
        })
        val group = RadioGroup(this).apply { setPadding(0, 36, 0, 0) }
        val modes = listOf("system" to "システムに合わせる", "light" to "ライト", "dark" to "ダーク")
        for ((mode, label) in modes) {
            group.addView(RadioButton(this).apply {
                text = label; textSize = 15f
                setTextColor(getColor(R.color.text_primary))
                isChecked = ThemeStore.mode(this@ThemeSettingsActivity) == mode
                setOnCheckedChangeListener { _, checked ->
                    if (checked) {
                        ThemeStore.setMode(this@ThemeSettingsActivity, mode)
                        // Refresh widgets so they follow the chosen theme.
                        val intent = android.content.Intent(
                            this@ThemeSettingsActivity, MatchWidgetProvider::class.java
                        ).setAction(MatchWidgetProvider.ACTION_REFRESH)
                        sendBroadcast(intent)
                        recreate()
                    }
                }
            })
        }
        root.addView(group)
    }
}
