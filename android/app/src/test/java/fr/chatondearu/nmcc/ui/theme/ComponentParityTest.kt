package fr.chatondearu.nmcc.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.roundToInt

/**
 * UI parity, layer 2, Android side (ADR-013): stock components under the app theme, drawn on the
 * JVM, against design/tokens/component-roles.json.
 *
 * Container and outline are read from the pixels (most frequent colour, then top-middle edge);
 * content is the `LocalContentColor` the component hands to its slot.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-mdpi") // mdpi: a 1 dp border is one solid pixel.
class ComponentParityTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val contents = mutableMapOf<String, Color>()

    @Composable
    private fun Label(entry: String) {
        contents[entry] = LocalContentColor.current
        Text(entry, Modifier.padding(horizontal = 8.dp))
    }

    @Composable
    private fun Specimen() {
        val extended = LocalNmccExtendedColors.current
        val tag = { entry: String -> Modifier.testTag(entry) }
        Surface(color = MaterialTheme.colorScheme.surface) {
            // Without this, a node is padded to 48 dp and its edge is not the component's edge.
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Button({}, tag("button.filled")) { Label("button.filled") }
                    FilledTonalButton({}, tag("button.tonal")) { Label("button.tonal") }
                    FilterChip(true, {}, { Label("chip.selected") }, tag("chip.selected"))
                    FilterChip(false, {}, { Label("chip.unselected") }, tag("chip.unselected"))
                    Card(
                        modifier = tag("card"),
                        // Stock filled card is surfaceContainerHighest; the prototypes use surfaceContainer.
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) { Column(Modifier.padding(16.dp)) { Label("card") } }
                    // Material 3 has no banner: a Surface with the roles of the prototype.
                    Surface(tag("banner.watch"), color = extended.statusWatchContainer, contentColor = extended.onStatusWatchContainer) {
                        Column(Modifier.padding(16.dp)) { Label("banner.watch") }
                    }
                    Surface(tag("banner.error"), color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer) {
                        Column(Modifier.padding(16.dp)) { Label("banner.error") }
                    }
                }
            }
        }
    }

    /** Draws the entry, writes it as a PNG and returns it. */
    private fun capture(entry: String, theme: String): Bitmap {
        val bounds = rule.onNodeWithTag(entry).fetchSemanticsNode().boundsInRoot
        val view = rule.activity.findViewById<View>(android.R.id.content)
        val screen = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(screen)) }
        val crop = Bitmap.createBitmap(
            screen,
            bounds.left.roundToInt(),
            bounds.top.roundToInt(),
            bounds.width.roundToInt(),
            bounds.height.roundToInt(),
        )
        val dir = File(repoRoot, "design/shots/parity/android/components").apply { mkdirs() }
        File(dir, "$entry-$theme.png").outputStream().use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return crop
    }

    private fun hexAt(argb: Int) = "#%06x".format(argb and 0xFFFFFF)

    @Test
    fun componentsUseTheRolesOfTheContract() {
        val contract = JSONObject(File(repoRoot, "design/tokens/component-roles.json").readText())
        var dark by mutableStateOf(false)
        rule.setContent { NmccTheme(darkTheme = dark) { Specimen() } }

        val found = mutableListOf<String>()
        for (theme in listOf("light", "dark")) {
            dark = theme == "dark"
            rule.waitForIdle()
            val roles = tokensJson().getJSONObject(theme)
            for (entry in contract.keys()) {
                val spec = contract.getJSONObject(entry)
                val bitmap = capture(entry, theme)
                val pixels = IntArray(bitmap.width * bitmap.height)
                bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

                fun expect(part: String, role: String, got: String) {
                    val expected = roles.getString(role)
                    if (got != expected) found += "android $theme $entry $part: expected $role $expected, found $got"
                }

                // A transparent component shows the surface behind it.
                val container = if (spec.isNull("container")) "surface" else spec.getString("container")
                expect("container", container, hexAt(pixels.toList().groupingBy { it }.eachCount().maxBy { it.value }.key))
                expect("content", spec.getString("content"), hex(contents.getValue(entry)))
                val edge = hexAt(bitmap.getPixel(bitmap.width / 2, 0))
                expect("outline", if (spec.isNull("outline")) container else spec.getString("outline"), edge)
            }
        }

        assertEquals("", found.joinToString("\n"))
    }
}
