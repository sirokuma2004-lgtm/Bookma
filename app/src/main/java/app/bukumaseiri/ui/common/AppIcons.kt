package app.bukumaseiri.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** 標準アイコンにない線画アイコン。 */
object AppIcons {
    val Folder = stroke("M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    val FolderManage = stroke("M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z", "M9 13h6")
    val OpenInX = stroke("M14 4h6v6", "M20 4l-9 9", "M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5")
    val Inbox = stroke("M3 13l3-8h12l3 8v6H3z", "M3 13h5l1 3h6l1-3h5")
    val Trash = stroke("M4 7h16", "M10 11v6", "M14 11v6", "M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12", "M9 7V4h6v3")
    val Refresh = stroke("M20 11a8 8 0 1 0-2.3 5.7", "M20 4v7h-7")
    val Later = stroke("M5 12h14", "M13 6l6 6-6 6")
    val Select = stroke("M5 12l5 5 9-10")
    val Search = stroke("M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14z", "M20 20l-3.5-3.5")
    val Back = stroke("M15 6l-6 6 6 6")
    val Down = stroke("M6 9l6 6 6-6")
    val Edit = stroke("M4 20h4L19 9l-4-4L4 16z")
    val Rotate = stroke("M4 12a8 8 0 0 1 14-5.3", "M18 3v4h-4", "M20 12a8 8 0 0 1-14 5.3", "M6 21v-4h4")
    val Grid = stroke("M4 4h7v7H4z", "M13 4h7v7h-7z", "M4 13h7v7H4z", "M13 13h7v7h-7z")
    val Grip = stroke("M8 6h.01", "M16 6h.01", "M8 12h.01", "M16 12h.01", "M8 18h.01", "M16 18h.01", width = 3.2f)

    private fun stroke(vararg d: String, width: Float = 2f): ImageVector =
        ImageVector.Builder(
            defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
        ).apply {
            d.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
