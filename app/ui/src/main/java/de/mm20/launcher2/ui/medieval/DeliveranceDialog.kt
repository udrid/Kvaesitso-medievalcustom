package de.mm20.launcher2.ui.medieval

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * Dialog on a sewn piece of hide, the same panel as everywhere else (T26). Same parameters as Material's AlertDialog as far as the launcher uses them; files
 * only change their import.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    if (LocalDialogInline.current) return DialogPanel(confirmButton, modifier, dismissButton, icon, title, text)
    Dialog(onDismissRequest = onDismissRequest) {
        DialogPanel(confirmButton, modifier, dismissButton, icon, title, text)
    }
}

/** Screenshot tests only: draws the dialog in place, without a window of its own. */
internal val LocalDialogInline = androidx.compose.runtime.staticCompositionLocalOf { false }

/** The dialog body (split out so screenshot tests can render it without a window). */
@Composable
internal fun DialogPanel(
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    run {
        Box(modifier = modifier.widthIn(max = 420.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .medievalPanelBackground()
                    .medievalFrame()
                    .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 16.dp),
            ) {
                if (icon != null) {
                    Box(Modifier.padding(bottom = 12.dp).align(Alignment.CenterHorizontally)) { icon() }
                }
                if (title != null) {
                    CompositionLocalProvider(
                        LocalTextStyle provides MaterialTheme.typography.headlineSmall,
                        LocalContentColor provides Medieval.TextBright,
                    ) { Box(Modifier.padding(bottom = 12.dp)) { title() } }
                }
                if (text != null) {
                    CompositionLocalProvider(
                        LocalTextStyle provides MaterialTheme.typography.bodyMedium,
                        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                    ) {
                        Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { text() }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/** Body of a framed bottom sheet: pennant on top, then the content at full width. */
@Composable
internal fun SheetBody(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().medievalPanelBackground().medievalFrame(bottom = false),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PennantHandle()
        Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { content() }
    }
}
