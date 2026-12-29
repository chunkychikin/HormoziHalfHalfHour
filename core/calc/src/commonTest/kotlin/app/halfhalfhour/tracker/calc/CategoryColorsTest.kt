package app.halfhalfhour.tracker.calc

import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertTrue

class CategoryColorsTest {
    private val samples = listOf(
        "#D1FAE5", "#DBEAFE", "#FEE2E2", "#FEF3C7", "#CFFAFE", // seed colours
        "#777777", "#FF0000", "#00FF00", "#0000FF", "#FFFF00", "#000000", "#FFFFFF", "#808080", "#7F7F00",
    )

    @Test fun CAT_10_derived_colours_meet_contrast_in_light_and_dark() {
        for (hex in samples) {
            val p = CategoryColors.palette(hex)
            assertTrue(p.light.contrast >= CategoryColors.MIN_TEXT_CONTRAST, "$hex light ${p.light}")
            assertTrue(p.dark.contrast >= CategoryColors.MIN_TEXT_CONTRAST, "$hex dark ${p.dark}")
        }
    }

    @Test fun CAT_19_colour_choices_are_accessible_and_distinct() {
        CategoryColors.CHOICES.forEach { choice ->
            val p = CategoryColors.palette(choice.hex)
            assertTrue(p.light.contrast >= CategoryColors.MIN_TEXT_CONTRAST, "${choice.name} light")
            assertTrue(p.dark.contrast >= CategoryColors.MIN_TEXT_CONTRAST, "${choice.name} dark")
            val c = CategoryColors.chart(choice.hex)
            assertTrue(CategoryColors.contrastRatio(c.light, CategoryColors.LIGHT_BACKGROUND) >= CategoryColors.MIN_GRAPHIC_CONTRAST, "${choice.name} chart light")
            assertTrue(CategoryColors.contrastRatio(c.dark, CategoryColors.DARK_BACKGROUND) >= CategoryColors.MIN_GRAPHIC_CONTRAST, "${choice.name} chart dark")
        }
        assertTrue(CategoryColors.CHOICES.map { it.hex }.toSet().size == CategoryColors.CHOICES.size)
    }

    @Test fun CAT_19_chart_colours_can_be_told_apart() {
        val themes = listOf<Pair<String, (ChartPalette) -> String>>("light" to { it.light }, "dark" to { it.dark })
        for ((theme, pick) in themes) {
            val choices = CategoryColors.CHOICES
            for (i in choices.indices) for (j in 0 until i) {
                val a = pick(choices[i].chart)
                val b = pick(choices[j].chart)
                val pair = "$theme ${choices[i].name}/${choices[j].name}"
                assertTrue(distance(a, b, null) >= 13.0, "$pair ${distance(a, b, null)}")
                if (i < SEEDED) {
                    assertTrue(distance(a, b, PROTAN) >= 10.0, "$pair protan ${distance(a, b, PROTAN)}")
                    assertTrue(distance(a, b, DEUTAN) >= 10.0, "$pair deutan ${distance(a, b, DEUTAN)}")
                }
            }
        }
    }

    /** OKLab distance times 100, optionally after simulating a colour blindness (Machado 2009). */
    private fun distance(aHex: String, bHex: String, sim: List<List<Double>>?): Double {
        val a = oklab(aHex, sim)
        val b = oklab(bHex, sim)
        return 100 * sqrt(a.indices.sumOf { (a[it] - b[it]) * (a[it] - b[it]) })
    }

    private fun oklab(hex: String, sim: List<List<Double>>?): List<Double> {
        val linear = listOf(1, 3, 5).map { hex.substring(it, it + 2).toInt(16) / 255.0 }
            .map { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
        val rgb = if (sim == null) linear else times(sim, linear).map { it.coerceIn(0.0, 1.0) }
        return times(LMS_TO_LAB, times(RGB_TO_LMS, rgb).map { cbrt(it) })
    }

    private fun times(m: List<List<Double>>, v: List<Double>) = m.map { row -> row.indices.sumOf { row[it] * v[it] } }

    private companion object {
        const val SEEDED = 5
        val PROTAN = listOf(listOf(0.152286, 1.052583, -0.204868), listOf(0.114503, 0.786281, 0.099216), listOf(-0.003882, -0.048116, 1.051998))
        val DEUTAN = listOf(listOf(0.367322, 0.860646, -0.227968), listOf(0.280085, 0.672501, 0.047413), listOf(-0.011820, 0.042940, 0.968881))
        val RGB_TO_LMS = listOf(
            listOf(0.4122214708, 0.5363325363, 0.0514459929),
            listOf(0.2119034982, 0.6806995451, 0.1073969566),
            listOf(0.0883024619, 0.2817188376, 0.6299787005),
        )
        val LMS_TO_LAB = listOf(
            listOf(0.2104542553, 0.7936177850, -0.0040720468),
            listOf(1.9779984951, -2.4285922050, 0.4505937099),
            listOf(0.0259040371, 0.7827717662, -0.8086757660),
        )
    }
}
