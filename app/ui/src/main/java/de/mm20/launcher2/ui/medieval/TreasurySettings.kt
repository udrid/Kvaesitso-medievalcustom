package de.mm20.launcher2.ui.medieval

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import de.mm20.launcher2.ui.component.preferences.Preference

/**
 * "Treasury" row in the launcher settings (T2, T26): connect SimpleFIN, or see the accounts and disconnect.
 * The owner makes the token on the SimpleFIN site; bank logins never pass through the launcher.
 */
@Composable
fun TreasuryPreference() {
    val context = LocalContext.current
    remember { TreasuryData.load(context) }
    val t by TreasuryData.state.collectAsState()
    var dialog by remember { mutableStateOf(false) }

    Preference(
        title = if (t.connected) "Treasury: accounts" else "Treasury: connect SimpleFIN",
        onClick = { dialog = true },
    )
    if (dialog) {
        if (t.connected) TreasuryAccountsDialog(t) { dialog = false } else TreasuryConnectDialog { dialog = false }
    }
}
