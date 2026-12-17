package de.mm20.launcher2.ui.medieval

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Number of columns in the picker: 4 (5 columns would be ~67 dp wide on a 390 dp screen, too tight for names). */
private const val PickerColumns = 4

@Composable
private fun PickerCell(app: AppEntry, onPick: (AppEntry) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable { onPick(app) }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(62.dp, 67.dp), contentAlignment = Alignment.Center) {
            ForgedShield(width = 58f)
            ShieldEmblem(app.packageName, app.label)
        }
        MText(app.label, 14.5f, Book.Ink, Modifier.padding(horizontal = 3.dp), align = TextAlign.Center, shadow = BookShadow)
    }
}

/** The app picker on a sewn piece of hide (T26): search line on top, scrolling grid of shields. */
@Composable
internal fun AppPickerDialog(apps: List<AppEntry>, onDismiss: () -> Unit, onPick: (AppEntry) -> Unit) {
    var query by remember { mutableStateOf("") }
    val shown = remember(query, apps) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxWidth(0.94f)
                .height(560.dp)
                .medievalPanelBackground()
                .medievalFrame()
                .padding(18.dp)
        ) {
            BookHeading("Choose the app for this shield", Modifier.padding(bottom = 10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 11.dp),
            ) {
                if (query.isEmpty()) {
                    MText("Search apps", 18f, Book.Sub, italic = true)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Book.Ink,
                        fontSize = 18.sp,
                        fontFamily = Medieval.FellEnglish,
                    ),
                    cursorBrush = SolidColor(Medieval.Gold),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LazyVerticalGrid(columns = GridCells.Fixed(PickerColumns)) {
                items(shown, key = { it.packageName }) { app -> PickerCell(app, onPick) }
            }
        }
    }
}
