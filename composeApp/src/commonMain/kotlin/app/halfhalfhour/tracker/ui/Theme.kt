package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.halfhalfhour.tracker.calc.CategoryColors
import app.halfhalfhour.tracker.model.Category

/** Fill and text colour for a category cell in the current theme. */
data class CellColors(val fill: Color, val text: Color)

@Composable
fun categoryColors(category: Category): CellColors = categoryColors(category.colorHex)

@Composable
fun categoryColors(baseHex: String): CellColors {
    val palette = CategoryColors.palette(baseHex)
    val pair = if (isSystemInDarkTheme()) palette.dark else palette.light
    return CellColors(hexColor(pair.fillHex), hexColor(pair.textHex))
}

fun hexColor(hex: String): Color = Color(0xFF000000 or hex.removePrefix("#").toLong(16))
