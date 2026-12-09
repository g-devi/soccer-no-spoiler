package com.example.nospoiler

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Settings hub: links to each settings screen. */
class SettingsActivity : Activity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(ThemeStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeStore.apply(this)
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 36, 36, 56)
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
            addView(Button(this@SettingsActivity).apply {
                text = "←"; textSize = 22f; minWidth = 0; minHeight = 0
                background = null
                setTextColor(getColor(R.color.accent))
                setPadding(0, 0, 12, 0)
                setOnClickListener { finish() }
            })
            addView(TextView(this@SettingsActivity).apply {
                text = "設定"; textSize = 17f
                setTextColor(getColor(R.color.text_primary))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(24, 0, 0, 0)
            })
        })
        fun item(label: String, target: Class<*>) {
            root.addView(Button(this).apply {
                text = label
                textSize = 15f
                gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 28 }
                setOnClickListener {
                    startActivity(Intent(this@SettingsActivity, target))
                }
            })
        }
        item("フィルタ設定", FilterSettingsActivity::class.java)
        item("表示テーマ", ThemeSettingsActivity::class.java)
        // Pin the home-screen widget: shows the launcher's
        // add-widget sheet (half modal) when supported.
        root.addView(Button(this).apply {
            text = "ウィジェットをホーム画面に追加"
            textSize = 15f
            gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 28 }
            setOnClickListener { requestPinWidget() }
        })
    }

    private fun requestPinWidget() {
        val manager = android.appwidget.AppWidgetManager.getInstance(this)
        val provider = android.content.ComponentName(this, MatchWidgetProvider::class.java)
        val ok = manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(provider, null, null)
        if (!ok) {
            Toast.makeText(
                this,
                "このランチャーでは自動追加に対応していません。ホーム画面の長押しからウィジェットを追加してください",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
