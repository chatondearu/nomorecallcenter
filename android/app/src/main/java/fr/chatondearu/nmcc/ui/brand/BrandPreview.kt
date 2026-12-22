package fr.chatondearu.nmcc.ui.brand

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.ui.theme.NmccTheme

// Visual check against design/prototypes/brand/brand.html: logo, 23 icons in the order
// of the sheet, both lights, four illustrations.
@Preview(name = "Brand, light", widthDp = 412)
@Preview(name = "Brand, dark", widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BrandSheetPreview() {
    NmccTheme {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BrandLogo()
                BrandLogo(mono = true)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    BrandMark(size = 48.dp)
                    BrandMark(size = 32.dp)
                    BrandMark(size = 24.dp)
                    BrandMark(size = 16.dp)
                    BrandGlyph(tint = MaterialTheme.colorScheme.primary)
                }
                for (row in NmccIcons.All.chunked(8)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        for (icon in row) Icon(icon, contentDescription = null)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) { ProtectionLight(lit = true) }
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) { ProtectionLight(lit = false) }
                }
                for (row in NmccIllustration.entries.chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        for (scene in row) Illustration(scene, width = 160.dp)
                    }
                }
            }
        }
    }
}
