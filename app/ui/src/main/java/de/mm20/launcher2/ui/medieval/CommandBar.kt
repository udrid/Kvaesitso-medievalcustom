package de.mm20.launcher2.ui.medieval

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The search line on Home. A tap opens the search layer (CommandOverlay.kt) with the keyboard up. Claude is the orb's. */
@Composable
internal fun CommandBar(onOpen: () -> Unit) {
    if (!LocalLandscape.current) {
        Box(Modifier.at(21f, 593f).size(348.dp, 40.dp).clickable(onClick = onOpen)) {
            SvgIcon(MedievalIcons.Lens, 21f, Book.Gold, Modifier.at(16f, 9f), strokeWidth = 1.8f)
            MText(SearchHint, 19f, Book.Sub, Modifier.at(49f, 7f), italic = true)
        }
        return
    }
    Panel(top = 404f, height = 44f, onClick = onOpen) {
        SvgIcon(MedievalIcons.Lens, 17f, Medieval.Gold, Modifier.at(12f, 13f), strokeWidth = 1.9f)
        MText(SearchHint, 14f, Book.Sub, Modifier.at(37f, 11f), italic = true)
    }
}
