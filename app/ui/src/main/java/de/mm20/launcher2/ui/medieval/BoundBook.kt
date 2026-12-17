package de.mm20.launcher2.ui.medieval

import androidx.compose.ui.res.imageResource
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.ui.R
import kotlin.math.roundToInt

/*
 * T26 "Bound Book", made rustic (owner 2026-12-16: no border, "too plasticy and clean"): Home in portrait is an old
 * hide lit by the orb, right to the edges of the screen. The ledger is a darker piece of hide sewn onto it, apps sit on
 * forged shields, the coin is struck by hand and the orb's ring is beaten metal. The materials are greyscale pictures
 * (tasks/T26-home-redesign/assets/rustic.html), tinted with the chosen palette. Measures are stage units (390 x 842).
 */
internal object Book {
    val Ink get() = lerp(Medieval.TextBright, Color.White, 0.2f)
    val Sub get() = lerp(Medieval.TextSoft, Medieval.Gold, 0.2f)
    val Gold get() = lerp(Medieval.Gold, Medieval.GoldLight, 0.7f)
    /** Dye of the leather and the wax. Verdigris has an orange rubric, which would turn its green leather brown. */
    private val dye get() = if (Medieval.palette.id == "verdigris") lerp(Medieval.Oxblood, Medieval.GoldDeep, 0.6f) else Medieval.Rubric
    val Leather get() = lerp(Medieval.Oxblood, dye, 0.7f)
    val Wax get() = lerp(dye, Color.White, 0.06f)

    // tints for the greyscale materials (brighter than the colour they end up as, since the pictures are mid grey)
    val hide get() = lerp(Leather, Color.White, 0.1f)
    val pageHide get() = lerp(Medieval.Ink, Leather, 0.22f)
    val thread get() = lerp(Medieval.GoldDeep, Medieval.Parchment, 0.45f)
    val Metal get() = lerp(Medieval.Gold, Medieval.GoldLight, 0.3f)
    val shieldFace get() = lerp(Medieval.OxbloodDark, Leather, 0.75f)
    val coin get() = lerp(Medieval.Gold, Medieval.GoldLight, 0.4f)
    val ringBand get() = lerp(Medieval.Ink, Medieval.OxbloodDark, 0.45f)

}

/** Dark soft shadow that keeps words readable on the lit leather. */
internal val BookShadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 2f), 7f)

/** Draws the hide over the whole area, lit from [light] (the orb) and darkening toward the edges. */
internal fun DrawScope.drawLeather(hide: HideBrush, light: Offset, reach: Float) {
    hide.fit(size)
    drawRect(hide.brush, colorFilter = ColorFilter.tint(Book.hide, BlendMode.Modulate))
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
            0.3f to Color.Black.copy(alpha = 0.14f),
            0.62f to Color.Black.copy(alpha = 0.5f),
            1f to Color.Black.copy(alpha = 0.78f),
            center = light, radius = reach,
        )
    )
}

/** The hide picture as a brush: as wide as the short side of the area, mirrored where it runs out, so no seam shows. */
internal class HideBrush(private val picture: ImageBitmap) {
    private val shader = ImageShader(picture, TileMode.Mirror, TileMode.Mirror)
    val brush = ShaderBrush(shader)
    private var fitted = Size.Unspecified

    /** Panels use the hide at one size everywhere (as wide as the screen), cut from a place of their own. */
    fun cut(width: Float, seed: Float) {
        val area = Size(width, seed)
        if (area == fitted) return
        fitted = area
        val k = width / picture.width
        shader.setLocalMatrix(android.graphics.Matrix().apply { setScale(k, k); postTranslate(-seed * 0.7f, -seed * 1.9f) })
    }

    fun fit(area: Size) {
        if (area == fitted) return
        fitted = area
        val k = hideScale(picture.width, area.width, area.height)
        shader.setLocalMatrix(android.graphics.Matrix().apply { setScale(k, k) })
    }
}

internal fun hideScale(pictureWidth: Int, w: Float, h: Float): Float = minOf(w, h) / pictureWidth

/** The material pictures, read once for the whole app: many shields and panels share one copy. */
private val pictures = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()

@Composable
internal fun rememberPicture(id: Int): ImageBitmap {
    val resources = androidx.compose.ui.platform.LocalContext.current.resources
    return remember(id) { pictures.getOrPut(id) { ImageBitmap.imageResource(resources, id) } }
}

@Composable
internal fun rememberLeather(): HideBrush {
    val picture = rememberPicture(R.drawable.rustic_cover)
    return remember(picture) { HideBrush(picture) }
}

/** Draws one of the greyscale materials, coloured with [tint]. */
internal fun DrawScope.material(picture: ImageBitmap, tint: Color, at: Offset = Offset.Zero, area: Size = size) = drawImage(
    picture, IntOffset.Zero, IntSize(picture.width, picture.height),
    IntOffset(at.x.roundToInt(), at.y.roundToInt()), IntSize(area.width.roundToInt(), area.height.roundToInt()),
    colorFilter = ColorFilter.tint(tint, BlendMode.Modulate), filterQuality = FilterQuality.Medium,
)

/** The dark piece of hide the ledger, the command line and the dispatches are written on, sewn down with waxed thread. */
@Composable
internal fun BookCover() {
    val page = rememberPicture(R.drawable.rustic_page)
    val thread = rememberPicture(R.drawable.rustic_stitch)
    Canvas(Modifier.fillMaxSize()) {
        val u = size.width / StageWidth
        // the picture is 378 x 250 with the hide 12 in from each side; it lands 9 from the edges of the stage
        val k = 372f / 354f
        val at = Offset((9f - 12f * k) * u, 487f * u)
        val area = Size(378f * k * u, 261f * u)
        material(page, Book.pageHide, at, area)
        material(thread, Book.thread, at, area)
        // pen lines, a little uneven
        for (y in listOf(592f, 633f)) {
            for (i in 0 until 12) {
                val x = 32f + i * 27.2f
                val dy = ((i * 7 + y.toInt()) % 5 - 2) * 0.22f
                drawLine(
                    Book.Gold.copy(alpha = 0.26f + 0.05f * ((i * 5) % 4)),
                    Offset(x * u, (y + dy) * u), Offset((x + 27.6f) * u, (y - dy) * u), (0.8f + 0.15f * (i % 3)) * u,
                )
            }
        }
    }
}

/** A forged shield with a hide face: what an app sits on. 70 x 80 units, drawn 66 wide. */
@Composable
internal fun ForgedShield(modifier: Modifier = Modifier, width: Float = 66f) {
    val face = rememberPicture(R.drawable.rustic_face)
    val rim = rememberPicture(R.drawable.rustic_rim)
    Canvas(modifier.size(width.dp, (width * 75.4f / 66f).dp)) {
        val c = Offset(size.width / 2f, size.height * 0.56f)
        drawCircle(
            Brush.radialGradient(0.5f to Color.Black.copy(alpha = 0.6f), 1f to Color.Transparent, center = c, radius = size.width * 0.62f),
            radius = size.width * 0.62f, center = c,
        )
        material(face, Book.shieldFace)
        material(rim, Book.Metal)
    }
}

/** The struck coin of the Treasury, 46 units wide. */
@Composable
internal fun BookCoin(modifier: Modifier = Modifier) {
    val coin = rememberPicture(R.drawable.rustic_coin)
    Canvas(modifier.size(46.dp)) {
        val u = size.width / 46f
        val ink = Medieval.palette.coinInk
        material(coin, Book.coin)
        fun mark(color: Color, d: Float, w: Float) {
            fun l(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(
                color, Offset((x1 + d) * u, (y1 + d) * u), Offset((x2 + d) * u, (y2 + d) * u), w * u, StrokeCap.Round,
            )
            l(23f, 12.5f, 22.6f, 33.5f); l(16f, 18.2f, 30f, 17.6f); l(16.4f, 28.2f, 29.6f, 28f)
        }
        mark(lerp(Medieval.GoldLight, Color.White, 0.3f).copy(alpha = 0.75f), 0.9f, 3f)
        mark(ink, 0f, 3f)
    }
}

/** One of the four pressed wax seals (a greyscale picture tinted with the palette's wax), 66 units wide. */
@Composable
internal fun WaxPicture(index: Int, modifier: Modifier = Modifier) {
    val sheet = rememberPicture(R.drawable.medieval_wax)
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

/** Heading on the inlaid page: old book type, large (the blackletter it replaced was hard to read). */
@Composable
internal fun BookHeading(text: String, modifier: Modifier = Modifier) =
    MText(text, 24f, Book.Gold, modifier, Medieval.FellEnglish)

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
