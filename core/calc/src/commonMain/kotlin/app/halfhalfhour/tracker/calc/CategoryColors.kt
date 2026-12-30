package app.halfhalfhour.tracker.calc

import kotlin.math.pow
import kotlin.math.roundToInt

/** Fill and text colours for a category in one theme. */
data class ColorPair(val fillHex: String, val textHex: String) {
    val contrast: Double get() = CategoryColors.contrastRatio(fillHex, textHex)
}

data class CategoryPalette(val light: ColorPair, val dark: ColorPair)

/** Chart mark colours for a category: at least 3:1 against the chart background (WCAG SC 1.4.11). */
data class ChartPalette(val light: String, val dark: String)

/**
 * A colour offered when making or recolouring a category. [hex] is the pale fill behind block
 * labels and what is stored; [chart] is the strong version for dots, swatches and charts.
 * [name] is read out by screen readers.
 */
data class ColorChoice(val name: String, val hex: String, val chart: ChartPalette)

/** Derives accessible fills from a category's base colour (WCAG 2 contrast). */
object CategoryColors {
    /**
     * The first five are the seeded category colours. The chart colours were chosen together so
     * every pair can be told apart, the first five also with red-green colour blindness (CAT-19).
     */
    val CHOICES: List<ColorChoice> = listOf(
        ColorChoice("Green", "#D1FAE5", ChartPalette("#2CA470", "#53B678")),
        ColorChoice("Blue", "#DBEAFE", ChartPalette("#2B44DC", "#2896F5")),
        ColorChoice("Red", "#FEE2E2", ChartPalette("#940111", "#E31124")),
        ColorChoice("Gold", "#FEF3C7", ChartPalette("#906606", "#EEDF99")),
        ColorChoice("Teal", "#CFFAFE", ChartPalette("#246075", "#42D9FA")),
        ColorChoice("Purple", "#E9D5FF", ChartPalette("#B95EFB", "#7E51C2")),
        ColorChoice("Plum", "#FBCFE8", ChartPalette("#5B1B49", "#EB66BD")),
        ColorChoice("Orange", "#FED7AA", ChartPalette("#DA7134", "#E78B30")),
        ColorChoice("Olive", "#D9F99D", ChartPalette("#38491D", "#A3D93A")),
        ColorChoice("Grey", "#E5E7EB", ChartPalette("#757A87", "#6F7481")),
    )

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

    const val MIN_GRAPHIC_CONTRAST: Double = 3.0
    const val LIGHT_BACKGROUND: String = "#FFFBFE"
    const val DARK_BACKGROUND: String = "#1C1B1F"

    /**
     * Dot, bar and line colours. A colour outside [CHOICES] keeps its hue, darkened (light theme)
     * or lightened (dark theme) until it stands out.
     */
    fun chart(baseHex: String): ChartPalette {
        CHOICES.firstOrNull { it.hex.equals(baseHex, ignoreCase = true) }?.let { return it.chart }
        val base = parse(baseHex)
        return ChartPalette(
            light = towards(base, Rgb(0.0, 0.0, 0.0), LIGHT_BACKGROUND),
            dark = towards(base, Rgb(1.0, 1.0, 1.0), DARK_BACKGROUND),
        )
    }

    private fun towards(start: Rgb, target: Rgb, backgroundHex: String): String {
        var c = start
        repeat((1 / STEP).toInt() + 1) {
            val hex = format(c)
            if (contrastRatio(hex, backgroundHex) >= MIN_GRAPHIC_CONTRAST) return hex
            c = mix(c, target, STEP * 2)
        }
        return format(c)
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
