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

    val Chart: ImageVector = icon("chart", "M4 20 H20 M7 16 V11 M12 16 V5 M17 16 V8")
    val Settings: ImageVector = icon(
        "settings",
        "M12 5.5 a6.5 6.5 0 1 0 0 13 a6.5 6.5 0 1 0 0 -13 Z M12 9.5 a2.5 2.5 0 1 0 0 5 a2.5 2.5 0 1 0 0 -5 Z " +
            "M18.5 12.0 L21.0 12.0 M16.6 16.6 L18.4 18.4 M12.0 18.5 L12.0 21.0 M7.4 16.6 L5.6 18.4 M5.5 12.0 L3.0 12.0 M7.4 7.4 L5.6 5.6 M12.0 5.5 L12.0 3.0 M16.6 7.4 L18.4 5.6",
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

    val Person: ImageVector = icon("person", "M12 4 a4 4 0 1 0 0 8 a4 4 0 1 0 0 -8 Z M4.5 20 a7.5 5.5 0 0 1 15 0")
    val Info: ImageVector = icon("info", "M12 3 a9 9 0 1 0 0 18 a9 9 0 1 0 0 -18 Z M12 11 V16 M12 7.8 V8")
    val LogOut: ImageVector = icon("log-out", "M10 4 H5 V20 H10 M10 12 H20 M16 8 L20 12 L16 16")
    val Delete: ImageVector = icon("delete", "M5 7 H19 M9.5 7 V4.5 H14.5 V7 M7 7 L8 20 H16 L17 7")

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
