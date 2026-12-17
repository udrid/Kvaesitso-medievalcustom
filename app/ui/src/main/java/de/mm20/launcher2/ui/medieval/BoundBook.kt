package de.mm20.launcher2.ui.medieval

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.ui.R

/*
 * T26 "Bound Book, calmer" (owner pick 2026-12-16, tasks/T26-home-redesign/mock/home.png): Home in portrait is the
 * cover of a book. Leather lit by the orb, one thin gold line with four small brass corners, and one dark inlaid
 * page that holds the ledger, the command line and the dispatches. Every colour is mixed from the chosen palette.
 * All measures are stage units (390 x 842).
 */
internal object Book {
    val Ink get() = lerp(Medieval.TextBright, Color.White, 0.2f)
    val Sub get() = lerp(Medieval.TextSoft, Medieval.Gold, 0.2f)
    val Gold get() = lerp(Medieval.Gold, Medieval.GoldLight, 0.7f)
    /** Dye of the leather and the wax. Verdigris has an orange rubric, which would turn its green leather brown. */
    private val dye get() = if (Medieval.palette.id == "verdigris") lerp(Medieval.Oxblood, Medieval.GoldDeep, 0.6f) else Medieval.Rubric
    val Leather get() = lerp(Medieval.Oxblood, dye, 0.7f)
    val Wax get() = lerp(dye, Color.White, 0.06f)

    /** Brass: bright at the top left, as if lit from there. */
    fun brass(from: Offset, to: Offset): Brush = Brush.linearGradient(
        0f to lerp(Medieval.GoldLight, Color.White, 0.25f),
        0.3f to Medieval.Gold,
        0.62f to lerp(Medieval.GoldDeep, Color.Black, 0.2f),
        1f to lerp(Medieval.Gold, Medieval.GoldLight, 0.3f),
        start = from, end = to,
    )
}

/** Dark soft shadow that keeps words readable on the lit leather. */
internal val BookShadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 2f), 7f)

/** Draws the leather over the whole area, lit from [light] (the orb) and darkening toward the edges. */
internal fun DrawScope.drawLeather(tile: ShaderBrush, light: Offset, reach: Float) {
    drawRect(tile, colorFilter = ColorFilter.tint(Book.Leather, BlendMode.Modulate))
    // the orb's warm glow, then the dark that gathers away from it
    drawRect(
        Brush.radialGradient(
            0.2f to Medieval.Ember.copy(alpha = 0.2f), 0.5f to Medieval.Ember.copy(alpha = 0.06f), 1f to Color.Transparent,
            center = light, radius = reach * 0.62f,
        ),
    )
    drawRect(
        Brush.radialGradient(
            0f to Color.Transparent,
            0.3f to Color.Black.copy(alpha = 0.2f),
            0.62f to Color.Black.copy(alpha = 0.66f),
            1f to Color.Black.copy(alpha = 0.87f),
            center = light, radius = reach,
        )
    )
}

internal fun leatherBrush(tile: ImageBitmap) = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))

@Composable
internal fun rememberLeather(): ShaderBrush {
    val tile = ImageBitmap.imageResource(R.drawable.medieval_leather)
    return remember(tile) { leatherBrush(tile) }
}

private const val CornerPath = "M0 0H62C59 8 52 9 47 8C49 15 43 20 36 18C37 25 31 31 24 29C26 35 22 41 17 41C19 47 15 55 0 62Z"
private const val CornerScroll = "M9 9C20 8 29 11 31 17C32 22 26 24 23 21M9 9C8 20 11 29 17 31C22 32 24 26 21 23"

internal const val InlayTop = 500f
internal const val InlayHeight = 232f

/** The gold line, the brass corners and the dark inlaid page. Never moves and takes no touches. */
@Composable
internal fun BookCover() {
    val corner = remember { PathParser().parsePathString(CornerPath).toPath() }
    val scroll = remember { PathParser().parsePathString(CornerScroll).toPath() }
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / StageWidth
        val line = Medieval.Gold
        fun frame(color: Color, w: Float) =
            drawRect(color, Offset(9f * u, 31f * u), Size(372f * u, 804f * u), style = Stroke(w * u))
        frame(Color.Black.copy(alpha = 0.6f), 3f)
        frame(line.copy(alpha = 0.8f), 1.1f)

        val at = Offset(20f * u, InlayTop * u)
        val page = Size(350f * u, InlayHeight * u)
        drawRect(lerp(Medieval.Ink, Color.Black, 0.3f).copy(alpha = 0.78f), at, page)
        // a shade under the top edge makes the page look sunk into the leather
        drawRect(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent), startY = at.y, endY = at.y + 9f * u),
            at, Size(page.width, 9f * u),
        )
        drawRect(line.copy(alpha = 0.6f), at, page, style = Stroke(u))
        for (y in listOf(592f, 633f)) {
            drawLine(line.copy(alpha = 0.35f), Offset(36f * u, y * u), Offset(354f * u, y * u), u)
        }

        val s = 0.55f * u
        for ((x, y, flip) in listOf(
            Triple(6f, 28f, 1f to 1f), Triple(384f, 28f, -1f to 1f),
            Triple(6f, 838f, 1f to -1f), Triple(384f, 838f, -1f to -1f),
        )) {
            withTransform({
                translate(x * u, y * u)
                scale(flip.first * s, flip.second * s, Offset.Zero)
            }) {
                withTransform({ translate(1.5f, 3f) }) { drawPath(corner, Color.Black.copy(alpha = 0.55f)) }
                drawPath(corner, Book.brass(Offset.Zero, Offset(50f, 50f)))
                drawPath(corner, Medieval.GoldLight.copy(alpha = 0.7f), style = Stroke(1.1f))
                drawPath(scroll, Medieval.palette.coinInk, style = Stroke(1.8f, cap = StrokeCap.Round))
            }
        }
    }
}

/** A round brass boss with an oxblood face: what an app sits on. 66 units wide. */
@Composable
internal fun BrassBoss(modifier: Modifier = Modifier) {
    Canvas(modifier.size(66.dp)) {
        val u = size.width / 70f
        val c = center
        drawCircle(
            Brush.radialGradient(
                0.75f to Color.Black.copy(alpha = 0.6f), 1f to Color.Transparent,
                center = c.copy(y = c.y + 4f * u), radius = 36f * u,
            ),
            radius = 36f * u, center = c.copy(y = c.y + 4f * u),
        )
        drawCircle(Book.brass(Offset(8f * u, 8f * u), Offset(62f * u, 62f * u)), radius = 30f * u, center = c)
        drawCircle(
            Brush.radialGradient(
                listOf(lerp(Medieval.Oxblood, Medieval.Rubric, 0.25f), lerp(Medieval.OxbloodDark, Color.Black, 0.45f)),
                center = Offset(35f * u, 21f * u), radius = 50f * u,
            ),
            radius = 26.5f * u, center = c,
        )
        drawCircle(Medieval.palette.coinInk, radius = 26.5f * u, center = c, style = Stroke(1.6f * u))
    }
}

/** The gold coin of the Treasury, 46 units wide. */
@Composable
internal fun BookCoin(modifier: Modifier = Modifier) {
    Canvas(modifier.size(46.dp)) {
        val u = size.width / 46f
        val ink = Medieval.palette.coinInk
        drawCircle(
            Brush.radialGradient(
                0f to lerp(Medieval.GoldLight, Color.White, 0.35f), 0.5f to Medieval.Gold,
                1f to lerp(Medieval.GoldDeep, Color.Black, 0.25f),
                center = Offset(19f * u, 13f * u), radius = 42f * u,
            ),
            radius = 21.5f * u,
        )
        drawCircle(Medieval.GoldDeep, radius = 21.5f * u, style = Stroke(u))
        for (i in 0 until 36) {
            val a = Math.toRadians(i * 10.0)
            drawCircle(ink, 0.65f * u, Offset(center.x + 17f * u * Math.cos(a).toFloat(), center.y + 17f * u * Math.sin(a).toFloat()))
        }
        fun mark(color: Color, dx: Float, dy: Float) {
            fun l(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(
                color, Offset((x1 + dx) * u, (y1 + dy) * u), Offset((x2 + dx) * u, (y2 + dy) * u), 2.2f * u, StrokeCap.Round,
            )
            l(23f, 13.5f, 23f, 32.5f); l(16.5f, 18f, 29.5f, 18f); l(16.5f, 28f, 29.5f, 28f)
        }
        mark(lerp(Medieval.GoldLight, Color.White, 0.3f).copy(alpha = 0.6f), 0.6f, 0.9f)
        mark(ink, 0f, 0f)
    }
}

/** One of the four pressed wax seals (a greyscale picture tinted with the palette's wax), 66 units wide. */
@Composable
internal fun WaxPicture(index: Int, modifier: Modifier = Modifier) {
    val sheet = ImageBitmap.imageResource(R.drawable.medieval_wax)
    val tint = Book.Wax
    Canvas(modifier.size(66.dp)) {
        val w = sheet.width / 4
        drawImage(
            sheet, IntOffset(w * index, 0), IntSize(w, sheet.height), IntOffset.Zero,
            IntSize(size.width.toInt(), size.height.toInt()),
            colorFilter = ColorFilter.tint(tint, BlendMode.Modulate), filterQuality = FilterQuality.Medium,
        )
    }
}

/** Blackletter heading on the inlaid page. */
@Composable
internal fun BookHeading(text: String, modifier: Modifier = Modifier) =
    MText(text, 22f, Book.Gold, modifier, Medieval.Blackletter, bold = true)

/** The count on a boss: a plain red dot with the number. */
@Composable
internal fun BossCount(count: Int, modifier: Modifier = Modifier) {
    Box(modifier.size(if (count > 9) 26.dp else 22.dp, 22.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            drawRoundRect(lerp(Medieval.Rubric, Medieval.Oxblood, 0.15f), cornerRadius = CornerRadius(size.height / 2f))
        }
        MText(if (count > 99) "99" else count.toString(), 13f, Book.Ink, Modifier.offset(0.dp, (-0.5).dp), Medieval.Cinzel, bold = true)
    }
}
