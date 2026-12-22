// Derived from design/prototypes/brand/icons.svg (symbols "ill-*", 200 x 160). Coordinates
// are the ones of the SVG. Edit the SVG first, then this file.
package fr.chatondearu.nmcc.ui.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.ui.theme.LocalNmccExtendedColors
import fr.chatondearu.nmcc.ui.theme.NmccExtendedColors

/** The four scenes of the brand sheet: first run and empty states. */
enum class NmccIllustration {
    /** First run: the phone inside the arch, the rings outside. */
    Calm,

    /** Empty journal and statistics: the handset at rest. */
    Repos,

    /** Empty lists: the first rule. */
    Regles,

    /** Administration: the instance and its members. */
    Membres,
}

/**
 * A flat scene in an arch, painted with the theme roles so it follows light and dark.
 * Always decorative: the title and the sentence of the empty state carry the meaning.
 */
@Composable
fun Illustration(scene: NmccIllustration, modifier: Modifier = Modifier, width: Dp = 200.dp) {
    val scheme = MaterialTheme.colorScheme
    val brand = LocalNmccExtendedColors.current
    Canvas(modifier.width(width).aspectRatio(200f / 160f)) {
        scale(size.width / 200f, pivot = Offset.Zero) {
            fill("M52 148V78a48 48 0 0 1 96 0v70z", scheme.secondaryContainer)
            when (scene) {
                NmccIllustration.Calm -> calm(scheme, brand)
                NmccIllustration.Repos -> repos(scheme, brand)
                NmccIllustration.Regles -> regles(scheme, brand)
                NmccIllustration.Membres -> membres(scheme, brand)
            }
            line("M20 148h160", scheme.outlineVariant, 2.5f)
        }
    }
}

private fun DrawScope.calm(scheme: ColorScheme, brand: NmccExtendedColors) {
    // What comes from outside stays grey and out of the arch.
    line(
        "M26 92a14 14 0 0 1 0 20M35 85a24 24 0 0 1 0 34M174 92a14 14 0 0 0 0 20M165 85a24 24 0 0 0 0 34",
        scheme.outline,
        2.5f,
    )
    drawCircle(scheme.outline, 3.5f, Offset(15f, 102f))
    drawCircle(scheme.outline, 3.5f, Offset(185f, 102f))
    box(78f, 62f, 44f, 80f, 10f, scheme.primary)
    line("M92 71h16", scheme.onPrimary.copy(alpha = 0.5f), 2.5f)
    mark(100f, 106f, scheme, brand)
}

private fun DrawScope.repos(scheme: ColorScheme, brand: NmccExtendedColors) {
    fill("M52 148v-20c16-9 31-9 47-2s32 7 49-3v25z", scheme.primaryContainer)
    drawCircle(brand.brandTilleul, 9f, Offset(124f, 68f))
    line("M80 124a20 20 0 0 1 40 0", scheme.primary, 8f)
    line("M75 126h11M114 126h11", scheme.primary, 10f)
}

private fun DrawScope.regles(scheme: ColorScheme, brand: NmccExtendedColors) {
    box(66f, 62f, 68f, 22f, 8f, scheme.surfaceContainerLowest)
    drawCircle(scheme.primary, 3.5f, Offset(78f, 73f))
    line("M88 73h34", scheme.primary, 3f)
    val dashed = Stroke(2f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 6f)))
    box(66f, 90f, 68f, 22f, 8f, scheme.outline, dashed)
    box(66f, 118f, 68f, 22f, 8f, scheme.outline, dashed)
    drawCircle(brand.brandTilleul, 11f, Offset(136f, 60f))
    line("M136 55v10M131 60h10", brand.brandPine, 2.5f)
}

private fun DrawScope.membres(scheme: ColorScheme, brand: NmccExtendedColors) {
    line("M38 118h124", scheme.outline, 2.5f, PathEffect.dashPathEffect(floatArrayOf(1f, 7f)))
    for (x in listOf(38f, 162f)) {
        drawCircle(scheme.primaryContainer, 11f, Offset(x, 118f))
        drawCircle(scheme.onPrimaryContainer, 3.5f, Offset(x, 118f))
    }
    box(78f, 88f, 44f, 44f, 12f, scheme.primary)
    mark(100f, 110f, scheme, brand)
}

/** The mark on `primary`: its dot is ringed with on-primary so it stays a light in dark. */
private fun DrawScope.mark(cx: Float, cy: Float, scheme: ColorScheme, brand: NmccExtendedColors) {
    withTransform({
        translate(cx, cy)
        scale(0.72f, 0.72f, pivot = Offset.Zero)
        translate(-24.2f, -23.6f)
    }) {
        line(TILE_ARCH, scheme.onPrimary, TILE_STROKE)
        drawCircle(brand.brandTilleul, 3.9f, Offset(34.5f, 13.7f))
        drawCircle(scheme.onPrimary, 3.9f, Offset(34.5f, 13.7f), style = Stroke(1.3f))
    }
}

private fun DrawScope.fill(path: String, color: Color) =
    drawPath(PathParser().parsePathString(path).toPath(), color)

private fun DrawScope.line(path: String, color: Color, width: Float, effect: PathEffect? = null) =
    drawPath(
        PathParser().parsePathString(path).toPath(),
        color,
        style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect),
    )

private fun DrawScope.box(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    radius: Float,
    color: Color,
    style: DrawStyle = Fill,
) = drawRoundRect(color, Offset(x, y), Size(width, height), CornerRadius(radius), style)
