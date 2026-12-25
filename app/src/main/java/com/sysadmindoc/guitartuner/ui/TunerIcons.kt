package com.sysadmindoc.guitartuner.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The few icons the app uses, drawn on a 24 by 24 grid. They're plain line drawings, so the app
 * doesn't need an icon library. `Icon` tints them with the content color.
 */
internal object TunerIcons {
    val Mic: ImageVector = lineIcon(
        "Mic",
        "M9 6.5a3 3 0 0 1 6 0v4.5a3 3 0 0 1 -6 0z",
        "M5.5 11a6.5 6.5 0 0 0 13 0",
        "M12 17.5V21",
        "M8.5 21h7",
    )

    val Stop: ImageVector = filledIcon(
        "Stop",
        "M8 6h8a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2z",
    )

    val Fullscreen: ImageVector = lineIcon(
        "Fullscreen",
        "M4 9V4h5",
        "M15 4h5v5",
        "M20 15v5h-5",
        "M9 20H4v-5",
    )

    val Back: ImageVector = lineIcon(
        "Back",
        "M19 12H5",
        "M11 6l-6 6l6 6",
    )

    val Check: ImageVector = lineIcon(
        "Check",
        "M5 12.5l4.5 4.5L19 7.5",
    )

    val ChevronRight: ImageVector = lineIcon(
        "ChevronRight",
        "M9.5 6l6 6l-6 6",
    )

    val Speaker: ImageVector = lineIcon(
        "Speaker",
        "M4 9.5h3.5L12 5.5v13l-4.5 -4H4z",
        "M15.5 9a4.2 4.2 0 0 1 0 6",
        "M18 6.5a7.8 7.8 0 0 1 0 11",
    )

    val Shield: ImageVector = lineIcon(
        "Shield",
        "M12 3l7 3v5.5c0 4.4 -2.9 8 -7 9.5c-4.1 -1.5 -7 -5.1 -7 -9.5V6z",
        "M9 12l2.2 2.2L15.5 10",
    )

    private fun lineIcon(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
        for (path in paths) {
            builder.addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }

    private fun filledIcon(name: String, vararg paths: String): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
        for (path in paths) {
            builder.addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
        }
        return builder.build()
    }
}
