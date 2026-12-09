package com.example.nospoiler

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Filter settings: national-team switches, then players grouped
 * league -> team -> player. Team headers toggle all their players;
 * stored state is per player (survives transfers).
 * Long-press a team or player name to copy it to the clipboard.
 */
class FilterSettingsActivity : Activity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ThemeStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeStore.apply(this)
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 48)
            setBackgroundColor(getColor(R.color.bg))
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(getColor(R.color.bg))
            addView(root)
            setOnApplyWindowInsetsListener { v, insets ->
                val top = insets.getInsets(android.view.WindowInsets.Type.statusBars()).top
                root.setPadding(root.paddingLeft, top + 36, root.paddingRight, root.paddingBottom)
                insets
            }
        })
        root.addView(backHeader("フィルタ設定"))

        fun header(text: String) {
            root.addView(TextView(this).apply {
                this.text = text
                textSize = 15f
                setTextColor(getColor(R.color.accent))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 44, 0, 10)
            })
        }
        fun copyOnLongPress(view: CheckBox, label: String) {
            view.setOnLongClickListener {
                val clipboard = getSystemService(ClipboardManager::class.java)
                clipboard.setPrimaryClip(ClipData.newPlainText(label, label))
                Toast.makeText(this, "${label}をコピーしました", Toast.LENGTH_SHORT).show()
                true
            }
        }
        fun check(parent: LinearLayout, label: String, checked: Boolean,
                  bold: Boolean = false, indent: Boolean = false,
                  onChange: (Boolean) -> Unit): CheckBox {
            val cb = CheckBox(this).apply {
                text = label
                isChecked = checked
                textSize = 15f
                setTextColor(getColor(R.color.text_primary))
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { if (indent) leftMargin = 72 }
            }
            copyOnLongPress(cb, label)
            parent.addView(cb)
            return cb
        }

        header("代表")
        check(root, "日本代表", FilterStore.isCategoryEnabled(this, "japan")) {
            FilterStore.setCategoryEnabled(this, "japan", it)
        }
        check(root, "アンダー世代代表", FilterStore.isCategoryEnabled(this, "japan_u")) {
            FilterStore.setCategoryEnabled(this, "japan_u", it)
        }

        header("選手フィルタ（リーグ・チーム別）")
        val known = FilterStore.knownPlayers(this)
        if (known.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "試合データを読み込むと選手が表示されます。"
                setTextColor(getColor(R.color.text_secondary))
            })
            return
        }
        val leagueOrder = listOf(
            "プレミアリーグ", "ラ・リーガ", "ブンデスリーガ", "セリエA",
            "リーグ・アン", "エールディヴィジ", "ジュピラー・プロ・リーグ",
            "イングランド・チャンピオンシップ", "スコティッシュ・プレミアシップ",
            "プリメイラ・リーガ", "2.ブンデスリーガ", "J1リーグ"
        )
        val byLeague = known.entries.groupBy { it.value.league.ifEmpty { "その他" } }
        val leagues = byLeague.keys.sortedWith(
            compareBy({ leagueOrder.indexOf(it).let { i -> if (i < 0) 99 else i } }, { it })
        )
        for (league in leagues) {
            // Framed box per league.
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = getDrawable(R.drawable.card_bg)
                setPadding(36, 24, 36, 28)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 28 }
            }
            box.addView(TextView(this).apply {
                text = if (league in leagueOrder) league else "$league（UEFA大会のみ）"
                textSize = 14f
                setTextColor(getColor(R.color.accent))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, 8)
            })
            val byTeam = byLeague.getValue(league)
                .groupBy { it.value.team.ifEmpty { "その他" } }
            for ((team, players) in byTeam.toSortedMap()) {
                val names = players.map { it.key }.sorted()
                val boxes = ArrayList<CheckBox>()
                check(box, team, names.all { FilterStore.isPlayerEnabled(this, it) },
                    bold = true) { on ->
                    names.forEach { FilterStore.setPlayerEnabled(this, it, on) }
                    boxes.forEach { it.isChecked = on }
                }
                for (name in names) {
                    boxes.add(check(box, name,
                        FilterStore.isPlayerEnabled(this, name), indent = true) {
                        FilterStore.setPlayerEnabled(this, name, it)
                    })
                }
            }
            root.addView(box)
        }
    }

    private fun backHeader(title: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(android.widget.Button(this@FilterSettingsActivity).apply {
                text = "←"
                textSize = 22f
                minWidth = 0; minHeight = 0
                background = null
                setTextColor(getColor(R.color.accent))
                setPadding(8, 0, 24, 0)
                setOnClickListener { finish() }
            })
            addView(TextView(this@FilterSettingsActivity).apply {
                text = title
                textSize = 17f
                setTextColor(getColor(R.color.text_primary))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(24, 0, 0, 0)
            })
        }
    }
}
