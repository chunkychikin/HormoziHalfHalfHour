package app.halfhalfhour.tracker.calc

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
        }
        assertTrue(CategoryColors.CHOICES.map { it.hex }.toSet().size == CategoryColors.CHOICES.size)
    }
}
