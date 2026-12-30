package app.halfhalfhour.tracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

/** Name of the button and screen for changing actions and their categories. */
const val EDIT_ACTIONS: String = "Edit actions"

/** From this text size, side-by-side and overlaid text no longer fits and layouts stack instead. */
const val STACK_FONT_SCALE: Float = 1.5f

/** Section headings inside a list: a step above the rows under them. */
@Composable
fun sectionStyle(): TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)

/** A category's colour beside its name. Same colour as its bars in the charts. */
@Composable
fun CategoryDot(category: Category, modifier: Modifier = Modifier) {
    Box(modifier.size(14.dp).background(chartColor(category), CircleShape))
}

/** Two items at opposite ends of a line. With large text the second drops below instead of squeezing the first. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EndsRow(modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
