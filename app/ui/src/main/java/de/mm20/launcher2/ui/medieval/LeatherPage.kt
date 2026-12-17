package de.mm20.launcher2.ui.medieval

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/** The hide behind every full page of the launcher (T26), lit from above. [dim] darkens it under lists and small text. */
@Composable
internal fun Modifier.leatherPage(dim: Float = 0.25f): Modifier {
    val leather = rememberLeather()
    return drawBehind {
        drawLeather(leather, Offset(size.width / 2f, size.height * 0.2f), size.maxDimension * 0.85f)
        drawRect(Color.Black.copy(alpha = dim))
    }
}

/** The same page as a layer of its own (settings pages put it behind their list). Does not take touches. */
@Composable
internal fun LeatherPage(modifier: Modifier = Modifier, dim: Float = 0.25f) = Canvas(modifier.fillMaxSize().leatherPage(dim)) {}
