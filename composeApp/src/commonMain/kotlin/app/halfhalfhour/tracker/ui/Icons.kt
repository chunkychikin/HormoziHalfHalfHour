package app.halfhalfhour.tracker.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The app's icon set: 24 dp, 2 dp rounded strokes. Tint with Icon(). */
object Icons {
    private const val STAR = "M12 3.5 L14.6 8.9 L20.5 9.7 L16.2 13.8 L17.3 19.7 L12 16.9 L6.7 19.7 L7.8 13.8 L3.5 9.7 L9.4 8.9 Z"

    val Clock: ImageVector = icon("clock", "M12 3 a9 9 0 1 0 0 18 a9 9 0 1 0 0 -18 Z M12 7.5 V12 L15 14")
    val Grid: ImageVector = icon("grid", "M4 4 H20 V20 H4 Z M4 9.33 H20 M4 14.67 H20 M9.33 4 V20 M14.67 4 V20")
    val Chart: ImageVector = icon("chart", "M4 20 H20 M7 16 V11 M12 16 V5 M17 16 V8")
    val Settings: ImageVector = icon(
        "settings",
        "M4 7 H11 M17 7 H20 M14 4.5 a2.5 2.5 0 1 0 0 5 a2.5 2.5 0 1 0 0 -5 Z " +
            "M4 17 H7 M13 17 H20 M10 14.5 a2.5 2.5 0 1 0 0 5 a2.5 2.5 0 1 0 0 -5 Z",
    )
    val Star: ImageVector = icon("star", STAR)
    val StarFilled: ImageVector = icon("star-filled", STAR, filled = true)
    val Check: ImageVector = icon("check", "M5 12.5 L10 17.5 L19 7")
    val Close: ImageVector = icon("close", "M6 6 L18 18 M18 6 L6 18")
    val Search: ImageVector = icon("search", "M10.5 4 a6.5 6.5 0 1 0 0 13 a6.5 6.5 0 1 0 0 -13 Z M15.3 15.3 L20 20")
    val Edit: ImageVector = icon("edit", "M4 20 L5 15.5 L15.5 5 L19 8.5 L8.5 19 Z M13 7.5 L16.5 11")
    val DragHandle: ImageVector = icon("drag-handle", "M5 9 H19 M5 15 H19")
    val Swap: ImageVector = icon("swap", "M8 19 V5 M4.5 8.5 L8 5 L11.5 8.5 M16 5 V19 M12.5 15.5 L16 19 L19.5 15.5")
    val Plus: ImageVector = icon("plus", "M12 5 V19 M5 12 H19")
    val Minus: ImageVector = icon("minus", "M5 12 H19")
    val Repeat: ImageVector = icon("repeat", "M5 11 V10 a3 3 0 0 1 3 -3 H19 M16 4 L19 7 L16 10 M19 13 V14 a3 3 0 0 1 -3 3 H5 M8 20 L5 17 L8 14")
    val Down: ImageVector = icon("down", "M6 9.5 L12 15.5 L18 9.5")
    val Previous: ImageVector = icon("previous", "M14.5 6 L8.5 12 L14.5 18")
    val Next: ImageVector = icon("next", "M9.5 6 L15.5 12 L9.5 18")

    private fun icon(name: String, path: String, filled: Boolean = false): ImageVector =
        ImageVector.Builder(name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = addPathNodes(path),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
}
