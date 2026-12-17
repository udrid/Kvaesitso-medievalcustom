package de.mm20.launcher2.ui.medieval

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * S2-screens: the Deliverance look for every launcher screen that is not Home.
 * Colours, sharp shapes and fonts are handed to MaterialTheme in LauncherTheme, so every
 * screen follows. Frames, ribbons, the pennant and the wax-seal switch are drawn here.
 * All static drawing: nothing in this file animates by itself (motion rules, DESIGN-SYSTEM.md).
 */
internal object Deliverance {
    /**
     * Material colours of the active palette (S4). Reading it reads `Medieval.palette`, so LauncherTheme
     * recomposes and every launcher screen recolours when the colour scheme changes.
     */
    val colorScheme: ColorScheme
        get() {
            val p = Medieval.palette
            return schemeCache?.takeIf { it.first === p }?.second
                ?: schemeOf().also { schemeCache = p to it }
        }

    private var schemeCache: Pair<Palette, ColorScheme>? = null

    /** Flat surfaces (menus, top bars) are the dark of the hide, so they sit with the leather pages. */
    private fun hide(amount: Float) = lerp(Medieval.Ink, Book.Leather, amount)

    private fun schemeOf(): ColorScheme = darkColorScheme(
        primary = Medieval.Gold,
        onPrimary = Medieval.Ink,
        primaryContainer = Medieval.Oxblood,
        onPrimaryContainer = Medieval.TextBright,
        inversePrimary = Medieval.GoldDeep,
        secondary = Medieval.Cap,
        onSecondary = Medieval.Ink,
        secondaryContainer = Medieval.GoldLine,
        onSecondaryContainer = Medieval.Text,
        tertiary = Medieval.RubricSoft,
        onTertiary = Medieval.Ink,
        tertiaryContainer = Medieval.OxbloodDark,
        onTertiaryContainer = Medieval.Text,
        background = Medieval.Ink,
        onBackground = Medieval.Text,
        surface = hide(0.12f),
        onSurface = Medieval.Text,
        surfaceVariant = hide(0.2f),
        onSurfaceVariant = Medieval.TextDim,
        surfaceTint = Medieval.Gold,
        inverseSurface = hide(0.3f),
        inverseOnSurface = Medieval.Text,
        error = Medieval.RubricSoft,
        onError = Medieval.Ink,
        errorContainer = Medieval.Oxblood,
        onErrorContainer = Medieval.TextBright,
        outline = Medieval.GoldDark,
        outlineVariant = Medieval.GoldLine,
        scrim = Color.Black,
        surfaceBright = hide(0.2f),
        surfaceDim = Medieval.Ink,
        surfaceContainerLowest = Medieval.Ink,
        surfaceContainerLow = hide(0.09f),
        surfaceContainer = hide(0.14f),
        surfaceContainerHigh = hide(0.2f),
        surfaceContainerHighest = hide(0.26f),
    )

    /** Owner pick 2026-10-27: sharp corners everywhere (no cut corners, no rounding). */
    val shapes: Shapes = RoundedCornerShape(0.dp).let {
        Shapes(
            extraSmall = it, small = it, medium = it, large = it,
            largeIncreased = it, extraLarge = it, extraLargeIncreased = it, extraExtraLarge = it,
        )
    }

    /** Titles: old book type (T26: the blackletter was hard to read). */
    private fun TextStyle.title() = copy(
        fontFamily = Medieval.FellEnglish,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
    )

    private fun TextStyle.body(size: Int) = copy(
        fontFamily = Medieval.FellEnglish,
        fontWeight = FontWeight.Normal,
        fontSize = size.sp,
        lineHeight = (size * 1.35f).sp,
        letterSpacing = 0.2.sp,
    )

    private fun TextStyle.caps(size: Int, spacing: Float) = copy(
        fontFamily = Medieval.Cinzel,
        fontWeight = FontWeight.Bold,
        fontSize = size.sp,
        lineHeight = (size * 1.5f).sp,
        letterSpacing = spacing.sp,
    )

    val typography: Typography = Typography().let { t ->
        t.copy(
            displayLarge = t.displayLarge.title(),
            displayMedium = t.displayMedium.title(),
            displaySmall = t.displaySmall.title(),
            headlineLarge = t.headlineLarge.title(),
            headlineMedium = t.headlineMedium.title(),
            headlineSmall = t.headlineSmall.title(),
            titleLarge = t.titleLarge.title(),
            titleMedium = t.titleMedium.body(16),
            titleSmall = t.titleSmall.caps(12, 1.6f),
            bodyLarge = t.bodyLarge.body(16),
            bodyMedium = t.bodyMedium.body(15),
            bodySmall = t.bodySmall.body(13),
            labelLarge = t.labelLarge.caps(12, 1.4f),
            labelMedium = t.labelMedium.caps(11, 1.4f),
            labelSmall = t.labelSmall.caps(10, 1.2f),
            displayLargeEmphasized = t.displayLargeEmphasized.title(),
            displayMediumEmphasized = t.displayMediumEmphasized.title(),
            displaySmallEmphasized = t.displaySmallEmphasized.title(),
            headlineLargeEmphasized = t.headlineLargeEmphasized.title(),
            headlineMediumEmphasized = t.headlineMediumEmphasized.title(),
            headlineSmallEmphasized = t.headlineSmallEmphasized.title(),
            titleLargeEmphasized = t.titleLargeEmphasized.title(),
            titleMediumEmphasized = t.titleMediumEmphasized.body(16),
            titleSmallEmphasized = t.titleSmallEmphasized.caps(12, 1.6f),
            bodyLargeEmphasized = t.bodyLargeEmphasized.body(16),
            bodyMediumEmphasized = t.bodyMediumEmphasized.body(15),
            bodySmallEmphasized = t.bodySmallEmphasized.body(13),
            labelLargeEmphasized = t.labelLargeEmphasized.caps(12, 1.4f),
            labelMediumEmphasized = t.labelMediumEmphasized.caps(11, 1.4f),
            labelSmallEmphasized = t.labelSmallEmphasized.caps(10, 1.2f),
        )
    }
}

/** Every panel is a piece of dark hide (T26), lit a little from above and worn darker at its edges. */
@Composable
internal fun Modifier.medievalPanelBackground(alpha: Float = 1f): Modifier {
    val hide = rememberLeather()
    return drawBehind {
        if (alpha <= 0f) return@drawBehind
        hide.cut(390.dp.toPx(), (size.height * 0.37f) % 211f)
        drawRect(hide.brush, alpha = alpha, colorFilter = ColorFilter.tint(Book.pageHide, BlendMode.Modulate))
        drawRect(Brush.verticalGradient(listOf(Medieval.Ember.copy(alpha = 0.05f * alpha), Color.Black.copy(alpha = 0.16f * alpha))))
    }
}

/**
 * The edge of a panel (T26): the cut of the hide, and a line of waxed thread 4 dp inside it. `top` / `bottom` switch
 * the horizontal lines off so a stack of list items reads as ONE sewn panel; the side lines then
 * run through the padding between items. [topInset] / [bottomInset] are padding the item
 * adds above / below its drawn body, so the lines meet the visible card.
 * Draw this AFTER the content, and draw a Ribbon after it, so lines never run over the ribbon.
 */
internal fun Modifier.medievalFrame(
    top: Boolean = true,
    bottom: Boolean = true,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
): Modifier = drawWithContent {
    drawContent()
    drawFrameLines(top, bottom, topInset.toPx(), bottomInset.toPx())
}

private fun DrawScope.drawFrameLines(top: Boolean, bottom: Boolean, topInset: Float, bottomInset: Float) {
    val px = 1.dp.toPx()
    fun lines(inset: Float, color: Color, width: Float, down: Float = 0f, dash: PathEffect? = null) {
        val x0 = inset + width / 2
        val x1 = size.width - inset - width / 2
        val y0 = (if (top) topInset + inset + width / 2 else 0f) + down
        val y1 = (if (bottom) size.height - bottomInset - inset - width / 2 else size.height) + down
        val cap = if (dash == null) StrokeCap.Butt else StrokeCap.Round
        drawLine(color, Offset(x0, y0), Offset(x0, y1), width, cap, dash)
        drawLine(color, Offset(x1, y0), Offset(x1, y1), width, cap, dash)
        if (top) drawLine(color, Offset(x0, y0), Offset(x1, y0), width, cap, dash)
        if (bottom) drawLine(color, Offset(x0, y1), Offset(x1, y1), width, cap, dash)
    }
    // the cut edge, then each stitch with its shadow under it
    lines(0f, Color.Black.copy(alpha = 0.55f), 1.5f * px)
    val stitch = PathEffect.dashPathEffect(floatArrayOf(5f * px, 5f * px), 0f)
    lines(4f * px, Color.Black.copy(alpha = 0.6f), 2.4f * px, px, stitch)
    lines(4f * px, Book.thread.copy(alpha = 0.6f), 1.4f * px, 0f, stitch)
}

/** Swallow-tailed ribbon end. */
private val DeliveranceRibbonShape = object : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): androidx.compose.ui.graphics.Outline {
        val tail = with(density) { 7.dp.toPx() }
        return androidx.compose.ui.graphics.Outline.Generic(Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width - tail, size.height / 2f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        })
    }
}

/** Heading of a panel: a strip of red hide sewn over its top edge, placed on top of (after) the panel frame. */
@Composable
internal fun Ribbon(text: String, modifier: Modifier = Modifier) {
    val hide = rememberLeather()
    Box(
        modifier = modifier
            .height(21.dp)
            .widthIn(max = 300.dp)
            .clip(DeliveranceRibbonShape)
            .drawBehind {
                hide.cut(300.dp.toPx(), 60f)
                drawRect(hide.brush, colorFilter = ColorFilter.tint(lerp(Medieval.Rubric, Medieval.Oxblood, 0.25f), BlendMode.Modulate))
                drawRect(Medieval.Oxblood.copy(alpha = 0.35f))
                val px = 1.dp.toPx()
                val stitch = PathEffect.dashPathEffect(floatArrayOf(3f * px, 3f * px), 0f)
                for (y in listOf(2.5f * px, size.height - 2.5f * px)) {
                    drawLine(Book.thread.copy(alpha = 0.55f), Offset(4f * px, y), Offset(size.width - 8f * px, y), px, StrokeCap.Round, stitch)
                }
            }
            .padding(start = 12.dp, end = 19.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text.uppercase(),
            style = TextStyle(
                fontFamily = Medieval.Cinzel,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                color = Medieval.RibbonText,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Pennant that replaces the bottom sheet grab bar. */
@Composable
internal fun PennantHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .semantics { contentDescription = "Drag handle" }
            .width(60.dp)
            .height(12.dp)
            .drawBehind {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height * 0.4f)
                    lineTo(size.width / 2f, size.height)
                    lineTo(0f, size.height * 0.4f)
                    close()
                }
                drawPath(path, Brush.verticalGradient(listOf(Medieval.Oxblood, Medieval.OxbloodDark)))
                drawLine(Medieval.Gold, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx())
            }
    )
}

/** Thin rule under screen titles: gold fading to nothing (as on Home). */
internal fun Modifier.goldRule(): Modifier = fillMaxWidth()
    .height(1.dp)
    .background(Brush.horizontalGradient(listOf(Medieval.GoldDark, Color.Transparent)))
