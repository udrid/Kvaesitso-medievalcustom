package de.mm20.launcher2.ui.medieval

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/*
 * Buttons that take their shape from the Corner style setting (T20). Same parameters as Material's, so files
 * only change their import (as with AlertDialog). Passing [shape] explicitly still wins.
 */

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = LocalCornerStyle.current.buttonShape(),
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    // without colours of its own the button is a piece of red hide with a sewn edge (T26)
    val hide = rememberLeather()
    val look = if (colors != null) modifier else modifier
        .defaultMinSize(minHeight = 44.dp)
        .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
        .clip(shape)
        .drawBehind { drawButtonHide(hide) }
    // the hide is drawn on the button itself, so the button must not be smaller than its touch area
    val touch = if (colors != null) LocalMinimumInteractiveComponentSize.current else Dp.Unspecified
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides touch) { androidx.compose.material3.Button(
        onClick, look, enabled, shape,
        colors ?: ButtonDefaults.buttonColors(
            containerColor = Color.Transparent, contentColor = Book.Ink,
            disabledContainerColor = Color.Transparent, disabledContentColor = Book.Sub,
        ),
        elevation, border, contentPadding, interactionSource, content,
    ) }
}

private fun DrawScope.drawButtonHide(hide: HideBrush) {
    val px = 1.dp.toPx()
    hide.cut(300.dp.toPx(), 97f)
    drawRect(hide.brush, colorFilter = ColorFilter.tint(lerp(Book.Wax, Color.Black, 0.12f), BlendMode.Modulate))
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f), Color.Black.copy(alpha = 0.25f))))
    val round = if (Corners.style == CornerStyle.Round) CornerRadius(size.height / 2f) else CornerRadius.Zero
    drawRoundRect(
        Book.thread.copy(alpha = 0.7f), Offset(3.5f * px, 3.5f * px), Size(size.width - 7f * px, size.height - 7f * px), round,
        Stroke(1.3f * px, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * px, 4f * px))),
    )
}

@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = LocalCornerStyle.current.buttonShape(),
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    elevation: ButtonElevation? = ButtonDefaults.filledTonalButtonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = androidx.compose.material3.FilledTonalButton(
    onClick, modifier, enabled, shape, colors, elevation, border, contentPadding, interactionSource, content,
)

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = LocalCornerStyle.current.buttonShape(),
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = BorderStroke(1.5.dp, Medieval.GoldDeep.copy(alpha = if (enabled) 1f else 0.4f)),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = androidx.compose.material3.OutlinedButton(
    onClick, modifier, enabled, shape, colors, elevation, border, contentPadding, interactionSource, content,
)

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = LocalCornerStyle.current.buttonShape(),
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = androidx.compose.material3.TextButton(
    onClick, modifier, enabled, shape, colors, elevation, border, contentPadding, interactionSource, content,
)
