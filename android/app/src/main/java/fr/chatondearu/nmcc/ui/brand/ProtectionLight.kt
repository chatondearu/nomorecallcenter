// Derived from design/prototypes/brand/icons.svg (symbols "brand-light-on", "brand-light-off").
// Edit the SVG first, then this file.
package fr.chatondearu.nmcc.ui.brand

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.ui.theme.LocalNmccExtendedColors

// "Calm" motion of the brand: it settles, it does not bounce.
private const val CALM_MILLIS = 320
private val CalmEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val Dot = Offset(37.13f, 11.13f)

/**
 * The protection light: the mark as a watermark in the content colour, its dot lit
 * (tilleul, ringed with on-primary) or hollow. Decorative: the word next to it carries
 * the state. Meant to sit behind the protection card, on `primary` when lit.
 *
 * It settles once when it appears or when [lit] changes, and is static when the system
 * animations are off.
 */
@Composable
fun ProtectionLight(lit: Boolean, modifier: Modifier = Modifier, size: Dp = 112.dp) {
    val content = LocalContentColor.current
    val tilleul = LocalNmccExtendedColors.current.brandTilleul
    val ring = MaterialTheme.colorScheme.onPrimary
    val arch = remember { PathParser().parsePathString(GLYPH_ARCH).toPath() }

    val resolver = LocalContext.current.contentResolver
    // A static preview draws the first frame only: it must be the settled one.
    val inspected = LocalInspectionMode.current
    val animated = remember {
        !inspected && Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
    val settle = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(lit) {
        if (animated) {
            settle.snapTo(0f)
            settle.animateTo(1f, tween(CALM_MILLIS, easing = CalmEasing))
        }
    }

    Canvas(
        modifier.size(size).graphicsLayer {
            alpha = settle.value
            translationY = (settle.value - 1f) * 8.dp.toPx()
        },
    ) {
        scale(this.size.minDimension / 48f, pivot = Offset.Zero) {
            drawPath(
                path = arch,
                color = content.copy(alpha = if (lit) 0.16f else 0.12f),
                style = Stroke(GLYPH_STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            if (lit) {
                drawCircle(tilleul, radius = 4.5f, center = Dot)
                drawCircle(ring, radius = 4.5f, center = Dot, style = Stroke(1.3f))
            } else {
                drawCircle(content.copy(alpha = 0.6f), radius = 3.6f, center = Dot, style = Stroke(1.8f))
            }
        }
    }
}
