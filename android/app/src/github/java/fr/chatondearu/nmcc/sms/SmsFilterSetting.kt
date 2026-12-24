package fr.chatondearu.nmcc.sms

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import fr.chatondearu.nmcc.NmccApp
import kotlinx.coroutines.launch

private val smsPermissions = arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)

/** The SMS switch of the settings; the `play` variant has none (ADR-017). */
data class SmsFilterSetting(val on: Boolean, val onChange: (Boolean) -> Unit)

@Composable
fun rememberSmsFilterSetting(onRefused: (String) -> Unit): SmsFilterSetting? {
    val app = NmccApp.instance
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enabled by app.prefs.smsFilter.collectAsState(initial = true)

    fun granted() = smsPermissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
    var access by remember { mutableStateOf(granted()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { access = granted() }

    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        access = granted()
        scope.launch { app.prefs.setSmsFilter(access) }
        if (!access) onRefused("Accès aux SMS refusé : le filtrage des SMS reste désactivé.")
    }

    return SmsFilterSetting(enabled && access) { on ->
        if (on && !access) {
            request.launch(smsPermissions)
        } else {
            scope.launch { app.prefs.setSmsFilter(on) }
        }
    }
}
