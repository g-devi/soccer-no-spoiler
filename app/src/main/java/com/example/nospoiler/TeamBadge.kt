package com.example.nospoiler

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ImageSpan
import android.text.style.StyleSpan
import android.graphics.drawable.GradientDrawable
import android.widget.TextView

/**
 * Team-color badges instead of club logos (trademark / upkeep).
 * Known teams get their club color and a short label; unknown
 * teams get a stable color derived from the name.
 */
object TeamBadge {

    // name -> (color, label)
    private val KNOWN = mapOf(
        "リヴァプール" to ("#C8102E" to "LIV"),
        "ブライトン" to ("#0057B8" to "BHA"),
        "アストン・ヴィラ" to ("#670E36" to "AVL"),
        "クリスタル・パレス" to ("#1B458F" to "CRY"),
        "リーズ" to ("#1D428A" to "LEE"),
        "ハル・シティ" to ("#F5A12D" to "HUL"),
        "イプスウィッチ" to ("#0033A0" to "IPS"),
        "コヴェントリー" to ("#59CBE8" to "COV"),
        "エヴァートン" to ("#003399" to "EVE"),
        "マンチェスター・ユナイテッド" to ("#DA291C" to "MUN"),
        "マンチェスター・シティ" to ("#6CABDD" to "MCI"),
        "アーセナル" to ("#EF0107" to "ARS"),
        "チェルシー" to ("#034694" to "CHE"),
        "トッテナム" to ("#132257" to "TOT"),
        "ニューカッスル" to ("#241F20" to "NEW"),
        "バイエルン" to ("#DC052D" to "FCB"),
        "ホッフェンハイム" to ("#1C63B7" to "TSG"),
        "フライブルク" to ("#000000" to "SCF"),
        "フランクフルト" to ("#E1000F" to "SGE"),
        "マインツ" to ("#C3141E" to "M05"),
        "ボルシアMG" to ("#000000" to "BMG"),
        "シャルケ" to ("#004D9D" to "S04"),
        "レアル・ソシエダ" to ("#0067B1" to "RSO"),
        "バレンシア" to ("#F5A300" to "VAL"),
        "カリアリ" to ("#002A5E" to "CAG"),
        "モナコ" to ("#E63312" to "ASM"),
        "リール" to ("#E01E13" to "LIL"),
        "リヨン" to ("#DA0012" to "OL"),
        "ル・アーヴル" to ("#5B7FA6" to "HAC"),
        "PSV" to ("#ED1C24" to "PSV"),
        "フェイエノールト" to ("#E2001A" to "FEY"),
        "AZ" to ("#E2001A" to "AZ"),
        "シント＝トロイデン" to ("#F2C500" to "STV"),
        "KRCヘンク" to ("#005CA9" to "GEN"),
        "ガンバ大阪" to ("#004B9B" to "G"),
        "浦和レッズ" to ("#E60012" to "浦"),
        "柏レイソル" to ("#FFE600" to "柏"),
        "FC町田ゼルビア" to ("#005BAC" to "町"),
        "東京ヴェルディ" to ("#009944" to "東V"),
        "日本代表" to ("#001E60" to "JPN"),
        "レンジャーズ" to ("#1B458F" to "RAN"),
        "アロウカ" to ("#F2C500" to "ARO"),
        "ブラックバーン" to ("#005BAC" to "BLA"),
        "QPR" to ("#1D5BA4" to "QPR"),
        "バーミンガム" to ("#004B9B" to "BIR"),
        "ブリストル・シティ" to ("#E21C23" to "BRI"),
        "サウサンプトン" to ("#D71920" to "SOU"),
        "バーンリー" to ("#6C1D45" to "BUR"),
        "ボルトン" to ("#001E60" to "BOL")
    )

    private val COMPETITION_COLORS = mapOf(
        "CL" to "#0E1E5B", "EL" to "#F26522", "ECL" to "#00A651",
        "プレミア" to "#3D195B", "ラ・リーガ" to "#EE8707",
        "ブンデス" to "#D20515", "セリエA" to "#024494",
        "リーグ・アン" to "#091C3E", "エールディヴィジ" to "#E2001A",
        "ベルギー" to "#000000", "チャンピオンシップ" to "#1D428A",
        "スコットランド" to "#005EB8", "ポルトガル" to "#046A38",
        "ドイツ2部" to "#8A1538", "J1" to "#E60012", "天皇杯" to "#7B1FA2"
    )

    /** Short fixture name vs formal player-team name (e.g. PSV vs
     *  PSVアイントホーフェン): match by containment either way. */
    fun isTracked(team: String, playerTeams: List<String>): Boolean =
        playerTeams.any { it == team || it.contains(team) || team.contains(it) }

    fun colorFor(team: String): Int =
        Color.parseColor(KNOWN[team]?.first ?: fallbackColor(team))

    fun labelFor(team: String): String = KNOWN[team]?.second ?: team.take(1)

    fun competitionColorFor(competitionShort: String): Int =
        Color.parseColor(COMPETITION_COLORS[competitionShort] ?: "#455A64")

    fun applyBadge(view: TextView, team: String) {
        val known = KNOWN[team]
        val color = known?.first ?: fallbackColor(team)
        view.text = known?.second ?: team.take(1)
        view.setTextColor(Color.WHITE)
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(color))
        }
    }

    fun applyCompetition(view: TextView, competitionShort: String) {
        val color = COMPETITION_COLORS[competitionShort] ?: "#455A64"
        view.setTextColor(Color.WHITE)
        view.background = GradientDrawable().apply {
            cornerRadius = 12f
            setColor(Color.parseColor(color))
        }
    }

    /**
     * "badge Home vs badge Away" as one text so long names wrap
     * together naturally instead of squeezing each other.
     */
    fun fixtureText(context: Context, home: String, away: String,
                    playerTeams: List<String> = emptyList()): CharSequence {
        val sb = SpannableStringBuilder()
        fun badge(team: String) {
            val start = sb.length
            sb.append("○")
            val size = (22 * context.resources.displayMetrics.density).toInt()
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = colorFor(team)
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.DEFAULT_BOLD
            val label = labelFor(team)
            paint.textSize = size * if (label.length >= 3) 0.34f else 0.44f
            val y = size / 2f - (paint.descent() + paint.ascent()) / 2f
            canvas.drawText(label, size / 2f, y, paint)
            val drawable = BitmapDrawable(context.resources, bmp)
            drawable.setBounds(0, 0, size, size)
            sb.setSpan(ImageSpan(drawable, ImageSpan.ALIGN_CENTER),
                start, start + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append(" ")
        }
        fun name(team: String) {
            val start = sb.length
            sb.append(team)
            if (isTracked(team, playerTeams)) {
                sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        badge(home); name(home); sb.append(" vs ")
        badge(away); name(away)
        return sb
    }

    /** Circular badge bitmap (for widget RemoteViews). */
    fun badgeBitmap(context: Context, team: String): Bitmap {
        val size = (20 * context.resources.displayMetrics.density).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = colorFor(team)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        val label = labelFor(team)
        paint.textSize = size * if (label.length >= 3) 0.34f else 0.44f
        val y = size / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(label, size / 2f, y, paint)
        return bmp
    }

    /** Rounded competition label bitmap (for widget RemoteViews). */
    fun competitionBitmap(context: Context, competitionShort: String): Bitmap {
        val density = context.resources.displayMetrics.density
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 10f * density
        val textWidth = paint.measureText(competitionShort)
        val padX = 6f * density
        val width = (textWidth + padX * 2).toInt().coerceAtLeast(1)
        val height = (18f * density).toInt()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        paint.color = competitionColorFor(competitionShort)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(),
            6f * density, 6f * density, paint)
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        val y = height / 2f - (paint.descent() + paint.ascent()) / 2f
        canvas.drawText(competitionShort, width / 2f, y, paint)
        return bmp
    }

    private fun fallbackColor(name: String): String {
        val palette = listOf(
            "#37474F", "#5D4037", "#00695C", "#283593", "#6A1B9A",
            "#AD1457", "#00838F", "#558B2F", "#EF6C00", "#4527A0"
        )
        return palette[(name.hashCode() and 0x7fffffff) % palette.size]
    }
}
