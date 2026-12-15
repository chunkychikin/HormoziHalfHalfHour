package app.halfhalfhour.tracker.calc

import kotlin.math.pow
import kotlin.math.roundToInt

/** Fill and text colours for a category in one theme. */
data class ColorPair(val fillHex: String, val textHex: String) {
    val contrast: Double get() = CategoryColors.contrastRatio(fillHex, textHex)
}

data class CategoryPalette(val light: ColorPair, val dark: ColorPair)

/** Derives accessible fills from a category's base colour (WCAG 2 contrast). */
object CategoryColors {
    const val MIN_TEXT_CONTRAST: Double = 4.5
    private const val BLACK = "#000000"
    private const val WHITE = "#FFFFFF"
    private const val DARK_MIX = 0.65
    private const val STEP = 0.05

    fun palette(baseHex: String): CategoryPalette {
        val base = parse(baseHex)
        val light = accessible(base)
        val dark = accessible(mix(base, Rgb(0.0, 0.0, 0.0), DARK_MIX))
        return CategoryPalette(light, dark)
    }

    fun contrastRatio(aHex: String, bHex: String): Double {
        val la = luminance(parse(aHex))
        val lb = luminance(parse(bHex))
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun accessible(start: Rgb): ColorPair {
        var fill = start
        repeat((1 / STEP).toInt() + 1) {
            val hex = format(fill)
            val text = if (contrastRatio(hex, BLACK) >= contrastRatio(hex, WHITE)) BLACK else WHITE
            if (contrastRatio(hex, text) >= MIN_TEXT_CONTRAST) return ColorPair(hex, text)
            // Push the fill away from the text colour until it passes.
            fill = mix(fill, if (text == BLACK) Rgb(1.0, 1.0, 1.0) else Rgb(0.0, 0.0, 0.0), STEP * 2)
        }
        val hex = format(fill)
        return ColorPair(hex, if (contrastRatio(hex, BLACK) >= contrastRatio(hex, WHITE)) BLACK else WHITE)
    }

    private data class Rgb(val r: Double, val g: Double, val b: Double)

    private fun parse(hex: String): Rgb {
        val h = hex.removePrefix("#")
        require(h.length == 6 && h.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) { "Bad colour: $hex" }
        fun ch(i: Int) = h.substring(i, i + 2).toInt(16) / 255.0
        return Rgb(ch(0), ch(2), ch(4))
    }

    private fun format(c: Rgb): String {
        fun ch(v: Double) = (v.coerceIn(0.0, 1.0) * 255).roundToInt().toString(16).padStart(2, '0').uppercase()
        return "#" + ch(c.r) + ch(c.g) + ch(c.b)
    }

    private fun mix(a: Rgb, b: Rgb, t: Double) =
        Rgb(a.r + (b.r - a.r) * t, a.g + (b.g - a.g) * t, a.b + (b.b - a.b) * t)

    private fun luminance(c: Rgb): Double {
        fun lin(v: Double) = if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * lin(c.r) + 0.7152 * lin(c.g) + 0.0722 * lin(c.b)
    }
}
