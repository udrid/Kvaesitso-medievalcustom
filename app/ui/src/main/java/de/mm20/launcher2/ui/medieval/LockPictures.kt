package de.mm20.launcher2.ui.medieval

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.res.ResourcesCompat
import de.mm20.launcher2.ui.R

/*
 * T26: the lock screen and always-on pictures, drawn on the phone by the same code as Home's orb and leather, in the
 * palette that is chosen now. (They used to be finished picture files that no longer looked like Home.)
 */

/** Runs [draw] on [bitmap], one unit per pixel. */
private fun paint(bitmap: Bitmap, draw: DrawScope.() -> Unit): Bitmap {
    CanvasDrawScope().draw(
        Density(1f), LayoutDirection.Ltr, Canvas(bitmap.asImageBitmap()), Size(bitmap.width.toFloat(), bitmap.height.toFloat()), draw,
    )
    return bitmap
}

private fun ringFace(context: Context): Typeface? = try {
    ResourcesCompat.getFont(context, R.font.cinzel_variable)
} catch (e: Exception) {
    Log.e("medieval", "Could not load Cinzel for the lock pictures", e)
    null
}

private fun DrawScope.ringAt(context: Context, center: Offset, radius: Float, halo: Boolean) {
    val res = context.resources
    // the ring's own square is 176 units wide, its outer edge at 86
    val side = radius * 176f / 86f
    inset(center.x - side / 2f, center.y - side / 2f, size.width - center.x - side / 2f, size.height - center.y - side / 2f) {
        orbRing(ImageBitmap.imageResource(res, R.drawable.rustic_band), ImageBitmap.imageResource(res, R.drawable.rustic_ring), ringFace(context), halo)
    }
}

private fun DrawScope.glassAt(context: Context, center: Offset, radius: Float) {
    val res = context.resources
    val side = radius * 124f / 86f
    inset(center.x - side / 2f, center.y - side / 2f, size.width - center.x - side / 2f, size.height - center.y - side / 2f) {
        // the orb's pictures are square, so it is cut round, as on Home
        clipPath(Path().apply { addOval(Rect(Offset.Zero, size)) }) {
            orbStill(
                ImageBitmap.imageResource(res, Medieval.palette.orbSmoke),
                ImageBitmap.imageResource(res, Medieval.palette.orbGlass),
                ImageBitmap.imageResource(res, Medieval.palette.orbSetting),
            )
        }
    }
}

/** The lock screen: Home's leather, darker at the top where the clock and the notices sit, with the orb low on it. */
internal fun lockPicture(context: Context, w: Int, h: Int): Bitmap = paint(leatherPicture(context, w, h, light = 0.7f)) {
    drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.35f), 0.5f to Color.Transparent))
    val center = Offset(w / 2f, h * 0.704f)
    val radius = w * 0.27f
    drawCircle(
        Brush.radialGradient(0.6f to Color.Black.copy(alpha = 0.55f), 1f to Color.Transparent, center = center, radius = radius * 1.3f),
        radius * 1.3f, center,
    )
    ringAt(context, center, radius, halo = true)
    glassAt(context, center, radius)
}

/**
 * An always-on picture, 1200 x 900 on pure black (black pixels are off): the beaten ring with the orb, or with the sign of
 * the weekday's planet. All of it is dimmed, for the battery and so nothing burns into the screen.
 */
internal fun aodPicture(context: Context, name: String): Bitmap =
    paint(Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)) {
        drawRect(Color.Black)
        val center = Offset(600f, 450f)
        val radius = 380f
        ringAt(context, center, radius, halo = false)
        val planet = Planet.entries.firstOrNull { it.label.equals(name, ignoreCase = true) }
        if (planet == null) {
            glassAt(context, center, radius)
        } else {
            withTransform({ translate(center.x, center.y); scale(13f, 13f, Offset.Zero) }) { drawParts(listOf(still(sign(planet))), 0L) }
        }
        drawRect(Color.Black.copy(alpha = 0.3f))
    }
