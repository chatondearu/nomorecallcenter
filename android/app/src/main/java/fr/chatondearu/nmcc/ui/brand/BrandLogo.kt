// Derived from design/prototypes/brand/ (mark.svg, mark-small.svg, mark-mono.svg, wordmark.svg).
// Edit the SVG first, then this file.
package fr.chatondearu.nmcc.ui.brand

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.ui.theme.NmccBrand

/** The "n" of the one-colour mark, on a 48 grid. Also the watermark of the protection light. */
internal const val GLYPH_ARCH = "M10.63 37V15.12M10.63 27.63a10.63 10.63 0 0 1 21.25 0V37"
internal const val GLYPH_STROKE = 8.13f

/** The "n" of the tile mark, on a 48 grid. Also drawn inside two illustrations. */
internal const val TILE_ARCH = "M13.3 34.4V16.9M13.3 26.9a8.5 8.5 0 0 1 17 0V34.4"
internal const val TILE_STROKE = 6.5f

private const val WORDMARK_WIDTH = 324.31f
private const val WORDMARK_HEIGHT = 34f
private const val PRODUCT_NAME = "nomorecallcenter"

// The tile keeps its three fixed colours in light and dark.
private val MarkTile by lazy {
    vector("BrandMark", 48f, 48f) {
        fill(roundRect(0f, 0f, 48f, 48f, 13f), NmccBrand.pine)
        stroke(TILE_ARCH, TILE_STROKE, NmccBrand.paper)
        fill(circle(34.5f, 13.7f, 3.6f), NmccBrand.tilleul)
    }
}

// 24 dp and below: larger glyph, heavier stroke.
private val MarkTileSmall by lazy {
    vector("BrandMarkSmall", 24f, 24f) {
        fill(roundRect(0f, 0f, 24f, 24f, 6f), NmccBrand.pine)
        stroke("M5.69 18.14V7.81M5.69 13.71a5.01 5.01 0 0 1 10.03 0V18.14", 4.13f, NmccBrand.paper)
        fill(circle(18.2f, 5.92f, 2.3f), NmccBrand.tilleul)
    }
}

private val MarkGlyph by lazy {
    vector("BrandGlyph", 48f, 48f) {
        stroke(GLYPH_ARCH, GLYPH_STROKE)
        fill(circle(37.13f, 11.13f, 4.5f))
    }
}

// "nomore" heavy, "callcenter" light. The source viewBox starts at y = 3.
private val Wordmark by lazy {
    vector("BrandWordmark", WORDMARK_WIDTH, WORDMARK_HEIGHT) {
        addGroup(translationY = -3f)
        stroke(
            "M2.15 32.5V15.5M2.15 22.75a7.25 7.25 0 0 1 14.5 0V32.5M25.15 24a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M50.65 32.5V15.5M50.65 21.75a6.25 6.25 0 0 1 12.5 0V32.5M63.15 21.75a6.25 6.25 0 0 1 12.5 0V32.5M84.15 24a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M109.65 32.5V15.5M109.65 22.5a7 7 0 0 1 9.39 -6.58M125.94 24H142.94A8.5 8.5 0 1 0 140.96 29.46",
            4.3f,
        )
        stroke(
            "M164.86 18.54A8.5 8.5 0 1 0 164.86 29.46M170.16 24a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M187.16 15.5V32.5M195.06 7V32.5M202.96 7V32.5M224.87 18.54A8.5 8.5 0 1 0 224.87 29.46M230.17 24H247.17A8.5 8.5 0 1 0 245.18 29.46M254.07 32.5V15.5M254.07 22.75a7.25 7.25 0 0 1 14.5 0V32.5M278.37 10V27.5a5 5 0 0 0 5 5h.5M273.87 15.5H284.37M289.67 24H306.67A8.5 8.5 0 1 0 304.68 29.46M313.57 32.5V15.5M313.57 22.5a7 7 0 0 1 9.39 -6.58",
            2.7f,
        )
        clearGroup()
    }
}

/** The mark on its pine tile. Decorative unless [contentDescription] is given. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Dp = 32.dp, contentDescription: String? = null) {
    Image(
        imageVector = if (size <= 24.dp) MarkTileSmall else MarkTile,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
    )
}

/** The mark without its tile, in one colour. */
@Composable
fun BrandGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
) {
    Image(
        imageVector = MarkGlyph,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

/** The name alone, in one colour. Decorative: the lockup or the screen carries the name. */
@Composable
fun BrandWordmark(modifier: Modifier = Modifier, height: Dp = 20.dp, tint: Color = LocalContentColor.current) {
    Image(
        imageVector = Wordmark,
        contentDescription = null,
        modifier = modifier.height(height).aspectRatio(WORDMARK_WIDTH / WORDMARK_HEIGHT),
        colorFilter = ColorFilter.tint(tint),
    )
}

/**
 * Lockup: mark, then name, read as one image. [markSize] is the height of the mark
 * (20 dp at least for the full logo). [mono] draws the mark without its tile, in [tint].
 */
@Composable
fun BrandLogo(
    modifier: Modifier = Modifier,
    markSize: Dp = 28.dp,
    mono: Boolean = false,
    tint: Color = LocalContentColor.current,
) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = PRODUCT_NAME },
        horizontalArrangement = Arrangement.spacedBy(markSize * 0.3f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (mono) BrandGlyph(size = markSize, tint = tint) else BrandMark(size = markSize)
        BrandWordmark(height = markSize * 0.7f, tint = tint)
    }
}
