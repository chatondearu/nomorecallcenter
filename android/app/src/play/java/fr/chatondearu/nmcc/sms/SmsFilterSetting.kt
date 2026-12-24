package fr.chatondearu.nmcc.sms

import androidx.compose.runtime.Composable

/** The SMS switch of the settings; the `play` variant has none (ADR-017). */
data class SmsFilterSetting(val on: Boolean, val onChange: (Boolean) -> Unit)

@Composable
fun rememberSmsFilterSetting(@Suppress("UNUSED_PARAMETER") onRefused: (String) -> Unit): SmsFilterSetting? = null
