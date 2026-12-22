// Derived from design/prototypes/brand/icons.svg (symbols "i-*"). Path data is copied from
// the sprite; <circle> and <rect> become the helpers below. Edit the SVG first, then this file.
package fr.chatondearu.nmcc.ui.brand

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

internal fun vector(name: String, width: Float, height: Float, block: ImageVector.Builder.() -> Unit) =
    ImageVector.Builder(
        name = name,
        defaultWidth = width.dp,
        defaultHeight = height.dp,
        viewportWidth = width,
        viewportHeight = height,
    ).apply(block).build()

/** Round caps and joins: the one stroke style of the brand. */
internal fun ImageVector.Builder.stroke(nodes: List<PathNode>, width: Float = 2f, color: Color = Color.Black) =
    addPath(
        pathData = nodes,
        stroke = SolidColor(color),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )

internal fun ImageVector.Builder.stroke(path: String, width: Float = 2f, color: Color = Color.Black) =
    stroke(addPathNodes(path), width, color)

internal fun ImageVector.Builder.fill(nodes: List<PathNode>, color: Color = Color.Black) =
    addPath(pathData = nodes, fill = SolidColor(color))

internal fun circle(cx: Float, cy: Float, r: Float): List<PathNode> = PathBuilder().apply {
    moveTo(cx - r, cy)
    arcToRelative(r, r, 0f, true, false, 2 * r, 0f)
    arcToRelative(r, r, 0f, true, false, -2 * r, 0f)
    close()
}.nodes

internal fun roundRect(x: Float, y: Float, width: Float, height: Float, r: Float): List<PathNode> =
    PathBuilder().apply {
        moveTo(x + r, y)
        horizontalLineToRelative(width - 2 * r)
        arcToRelative(r, r, 0f, false, true, r, r)
        verticalLineToRelative(height - 2 * r)
        arcToRelative(r, r, 0f, false, true, -r, r)
        horizontalLineToRelative(2 * r - width)
        arcToRelative(r, r, 0f, false, true, -r, -r)
        verticalLineToRelative(2 * r - height)
        arcToRelative(r, r, 0f, false, true, r, -r)
        close()
    }.nodes

// 24 grid, 2 px stroke, a filled dot as the only solid shape. The colour is a placeholder:
// `Icon` tints the vector with the content colour.
private fun icon(name: String, block: ImageVector.Builder.() -> Unit) = vector("Nmcc.$name", 24f, 24f, block)

/**
 * The stroke icon set of the product (ADR-012), same names as the web `NmccIcon`.
 * Next to a visible label, pass `contentDescription = null` (AND-24).
 */
object NmccIcons {
    val Home by lazy {
        icon("Home") {
            stroke("M4 10.8 12 4l8 6.8V19a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1z")
            stroke("M9.75 20v-4.25a2.25 2.25 0 0 1 4.5 0V20")
        }
    }
    val List by lazy {
        icon("List") {
            stroke("M9.5 6.5H20M9.5 12H20M9.5 17.5H20")
            fill(circle(4.75f, 6.5f, 1.5f))
            fill(circle(4.75f, 12f, 1.5f))
            fill(circle(4.75f, 17.5f, 1.5f))
        }
    }
    val Chart by lazy {
        icon("Chart") {
            stroke(roundRect(4f, 12f, 4f, 8f, 1f))
            stroke(roundRect(10f, 4f, 4f, 16f, 1f))
            stroke(roundRect(16f, 9f, 4f, 11f, 1f))
        }
    }
    val Settings by lazy {
        icon("Settings") {
            stroke("M4 7.5h8M18 7.5h2M4 16.5h2M12 16.5h8")
            stroke(circle(15f, 7.5f, 2.75f))
            stroke(circle(9f, 16.5f, 2.75f))
        }
    }
    val Shield by lazy {
        icon("Shield") {
            stroke("M12 3.25 5 6v5.25c0 4.4 2.9 7.9 7 9.5 4.1-1.6 7-5.1 7-9.5V6z")
            stroke("m8.75 12 2.25 2.25 4.25-4.5")
        }
    }
    val Block by lazy {
        icon("Block") {
            stroke(circle(12f, 12f, 8.5f))
            stroke("m6.1 6.1 11.8 11.8")
        }
    }
    val CheckCircle by lazy {
        icon("CheckCircle") {
            stroke(circle(12f, 12f, 8.5f))
            stroke("m8 12.25 2.75 2.75 5.25-5.5")
        }
    }
    val Call by lazy {
        icon("Call") {
            stroke("M5.5 4h3l1.5 4-2 1.75a11 11 0 0 0 6.25 6.25l1.75-2 4 1.5v3a1.5 1.5 0 0 1-1.6 1.5A15.5 15.5 0 0 1 4 5.6 1.5 1.5 0 0 1 5.5 4z")
        }
    }
    val Group by lazy {
        icon("Group") {
            stroke(circle(9f, 8.25f, 3.25f))
            stroke("M3 19.5c0-3 2.6-5 6-5s6 2 6 5M15.75 5.25a3.25 3.25 0 0 1 0 6M17.5 14.8c2.1.6 3.5 2.3 3.5 4.7")
        }
    }
    val Inbox by lazy {
        icon("Inbox") {
            stroke("M4 13.5 6.3 6a1.5 1.5 0 0 1 1.4-1h8.6a1.5 1.5 0 0 1 1.4 1L20 13.5V18a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 18z")
            stroke("M4 13.5h4.5a3.5 3.5 0 0 0 7 0H20")
        }
    }
    val Clock by lazy {
        icon("Clock") {
            stroke(circle(12f, 12f, 8.5f))
            stroke("M12 7.5V12l3 2")
        }
    }
    val Eye by lazy {
        icon("Eye") {
            stroke("M2.75 12C4.75 8 8 5.5 12 5.5S19.25 8 21.25 12C19.25 16 16 18.5 12 18.5S4.75 16 2.75 12z")
            stroke(circle(12f, 12f, 2.75f))
        }
    }
    val Dashboard by lazy {
        icon("Dashboard") {
            stroke(roundRect(4f, 4f, 6.5f, 9f, 1.5f))
            stroke(roundRect(13.5f, 4f, 6.5f, 5f, 1.5f))
            stroke(roundRect(13.5f, 12f, 6.5f, 8f, 1.5f))
            stroke(roundRect(4f, 16f, 6.5f, 4f, 1.5f))
        }
    }
    val Check by lazy { icon("Check") { stroke("m5 12.5 4.75 4.75L19 7.25") } }
    val Close by lazy { icon("Close") { stroke("m6 6 12 12M18 6 6 18") } }
    val Add by lazy { icon("Add") { stroke("M12 5v14M5 12h14") } }
    val More by lazy {
        icon("More") {
            fill(circle(12f, 5.5f, 1.75f))
            fill(circle(12f, 12f, 1.75f))
            fill(circle(12f, 18.5f, 1.75f))
        }
    }
    val Copy by lazy {
        icon("Copy") {
            stroke(roundRect(8.5f, 8.5f, 11.5f, 11.5f, 2f))
            stroke("M15.5 8.5V5.5A1.5 1.5 0 0 0 14 4H5.5A1.5 1.5 0 0 0 4 5.5V14a1.5 1.5 0 0 0 1.5 1.5h3")
        }
    }
    val Back by lazy { icon("Back") { stroke("M19.5 12h-15M10.5 6l-6 6 6 6") } }
    val Chevron by lazy { icon("Chevron") { stroke("m9.5 6 6 6-6 6") } }
    val Open by lazy {
        icon("Open") {
            stroke("M14 4.5h5.5V10M19.5 4.5 11 13M18 14.5V18a1.5 1.5 0 0 1-1.5 1.5H6A1.5 1.5 0 0 1 4.5 18V7.5A1.5 1.5 0 0 1 6 6h3.5")
        }
    }
    val Error by lazy {
        icon("Error") {
            stroke(circle(12f, 12f, 8.5f))
            stroke("M12 7.5v5")
            fill(circle(12f, 16.25f, 1.25f))
        }
    }
    val Info by lazy {
        icon("Info") {
            stroke(circle(12f, 12f, 8.5f))
            stroke("M12 11.5v5")
            fill(circle(12f, 7.75f, 1.25f))
        }
    }

    /** Every icon, in the order of the brand sheet. */
    val All: kotlin.collections.List<ImageVector> by lazy {
        listOf(
            Home, List, Chart, Settings, Shield, Block, CheckCircle, Call, Group, Inbox, Clock, Eye,
            Dashboard, Check, Close, Add, More, Copy, Back, Chevron, Open, Error, Info,
        )
    }
}
