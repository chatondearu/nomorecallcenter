package fr.chatondearu.nmcc.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject
import java.io.File

/** Repository root, set by `testOptions` in app/build.gradle.kts. */
val repoRoot: File get() = File(System.getProperty("nmcc.root")!!)

fun tokensJson() = JSONObject(File(repoRoot, "design/tokens/md3-colors.json").readText())

fun hex(color: Color) = "#%06x".format(color.toArgb() and 0xFFFFFF)
