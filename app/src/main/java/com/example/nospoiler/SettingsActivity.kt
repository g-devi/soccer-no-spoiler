package com.example.nospoiler

import android.app.Activity
import android.os.Bundle
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Filter settings.
 * - Category switches: Japan national team / youth national teams.
 * - Player switches grouped by current team. The team header is a
 *   shortcut that toggles all of that team's players at once; the
 *   stored state is per player, so transfers keep the setting.
 */
class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 48)
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)

        fun header(text: String) {
            root.addView(TextView(this).apply {
                this.text = text
                textSize = 16f
                setPadding(0, 40, 0, 8)
            })
        }
        fun check(label: String, checked: Boolean, bold: Boolean = false,
                  onChange: (Boolean) -> Unit): CheckBox {
            val cb = CheckBox(this).apply {
                text = label
                isChecked = checked
                textSize = 15f
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
            }
            root.addView(cb)
            return cb
        }

        header("代表")
        check("日本代表", FilterStore.isCategoryEnabled(this, "japan")) {
            FilterStore.setCategoryEnabled(this, "japan", it)
        }
        check("アンダー世代代表", FilterStore.isCategoryEnabled(this, "japan_u")) {
            FilterStore.setCategoryEnabled(this, "japan_u", it)
        }

        header("選手（チーム別）")
        val known = FilterStore.knownPlayers(this)
        if (known.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "試合データを読み込むと選手が表示されます。"
            })
            return
        }
        val byTeam = known.entries.groupBy { it.value.ifEmpty { "その他" } }
        for ((team, players) in byTeam.toSortedMap()) {
            val names = players.map { it.key }.sorted()
            val boxes = ArrayList<CheckBox>()
            check(team, names.all { FilterStore.isPlayerEnabled(this, it) }, bold = true) { on ->
                names.forEach { FilterStore.setPlayerEnabled(this, it, on) }
                boxes.forEach { it.isChecked = on }
            }
            for (name in names) {
                boxes.add(check("　$name", FilterStore.isPlayerEnabled(this, name)) {
                    FilterStore.setPlayerEnabled(this, name, it)
                })
            }
        }
    }
}
