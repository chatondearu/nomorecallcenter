package fr.chatondearu.nmcc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** Preset id (ADR-007) to chip label. */
private val ttlChipOptions = listOf(
    "1h" to "1 h",
    "24h" to "24 h",
    "7d" to "7 j",
    "30d" to "30 j",
    "permanent" to "Permanente",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TtlChipRow(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ttlChipOptions.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}
