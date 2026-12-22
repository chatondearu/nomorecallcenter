package fr.chatondearu.nmcc.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * The whole row is the switch (AND-11); [menu] sits outside the toggle area, so opening it
 * never flips the rule.
 */
@Composable
fun RuleRow(
    title: String,
    support: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    menu: (@Composable () -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ListItem(
            modifier = Modifier
                .weight(1f)
                .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
            headlineContent = {
                Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TABULAR_FIGURES))
            },
            supportingContent = { Text(support) },
            trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        )
        if (menu != null) Box { menu() }
    }
}
