package fr.chatondearu.nmcc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.ui.brand.Illustration
import fr.chatondearu.nmcc.ui.brand.NmccIcons
import fr.chatondearu.nmcc.ui.brand.NmccIllustration
import fr.chatondearu.nmcc.ui.theme.LocalNmccExtendedColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The one snackbar host of the scaffold, with a scope that outlives the screen that asks. */
class Snackbars(val host: SnackbarHostState, private val scope: CoroutineScope) {
    /** For work whose answer is a snackbar: it survives leaving the screen. */
    fun launch(block: suspend () -> Unit) {
        scope.launch { block() }
    }

    fun show(message: String, action: String? = null, onAction: suspend () -> Unit = {}) {
        scope.launch {
            host.currentSnackbarData?.dismiss()
            val duration = if (action == null) SnackbarDuration.Short else SnackbarDuration.Long
            if (host.showSnackbar(message, action, duration = duration) == SnackbarResult.ActionPerformed) {
                onAction()
            }
        }
    }
}

@Composable
fun JournalRow(entry: JournalEntry, trailing: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalNmccExtendedColors.current
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        leadingContent = {
            Icon(
                if (entry.blocked) NmccIcons.Block else NmccIcons.Check,
                contentDescription = null,
                tint = if (entry.blocked) colors.onStatusBlockedContainer else colors.onStatusAllowedContainer,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (entry.blocked) colors.statusBlockedContainer else colors.statusAllowedContainer)
                    .padding(8.dp),
            )
        },
        headlineContent = {
            Text(
                formatPhone(entry.number),
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TABULAR_FIGURES),
            )
        },
        supportingContent = { Text(entry.summary) },
        trailingContent = { Text(trailing) },
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { heading() },
    )
}

@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        SectionTitle(title)
        content()
    }
}

/** The whole row toggles, and TalkBack reads label, state and role once (AND-11). */
@Composable
fun SwitchRow(title: String, support: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        headlineContent = { Text(title) },
        supportingContent = { Text(support) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    )
}

/** One choice of a group; wrap the group in `Modifier.selectableGroup()`. */
@Composable
fun RadioRow(title: String, support: String, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        headlineContent = { Text(title) },
        supportingContent = { Text(support) },
    )
}

/** A row that opens something. */
@Composable
fun NavRow(title: String, support: String?, onClick: () -> Unit, icon: ImageVector = NmccIcons.Chevron) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(title) },
        supportingContent = support?.let { { Text(it) } },
        trailingContent = { Icon(icon, contentDescription = null) },
    )
}

@Composable
fun EmptyState(
    illustration: NmccIllustration,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Illustration(illustration)
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            action()
        }
    }
}

@Composable
fun StatusPill(word: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(word, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}
