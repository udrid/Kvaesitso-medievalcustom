package de.mm20.launcher2.ui.medieval

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** An app's own mark, without its colours: [line] is a one-colour drawing, otherwise it is a grey picture. */
internal class AppGlyph(val picture: ImageBitmap, val line: Boolean)

/**
 * T26: apps without a hand-drawn emblem show their own mark worked in the palette's metal, so a page full of shields
 * can be told apart at a glance. Apps that ship a one-colour icon (Android 13 themed icons) give a clean line drawing;
 * the others are turned grey and tinted.
 */
internal object AppGlyphs {
    private const val Px = 96
    private val cache = LruCache<String, AppGlyph>(250)
    private val missing = java.util.Collections.synchronizedSet(HashSet<String>())

    /** Null when the app's icon cannot be read. Quick once loaded; the swipe-up page loads them all ahead of time. */
    fun get(context: Context, packageName: String): AppGlyph? {
        cache.get(packageName)?.let { return it }
        if (packageName in missing) return null
        return try {
            make(context.packageManager.getApplicationIcon(packageName)).also { cache.put(packageName, it) }
        } catch (e: Exception) {
            Log.e("medieval", "No mark for $packageName", e)
            missing += packageName
            null
        }
    }

    /** An app whose icon could not be read gets another try (it may have been updating). */
    fun retryMissing() = missing.clear()

    internal fun make(icon: Drawable): AppGlyph {
        val bitmap = Bitmap.createBitmap(Px, Px, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val mono = if (Build.VERSION.SDK_INT >= 33) (icon as? AdaptiveIconDrawable)?.monochrome else null
        if (mono != null) {
            // the layer is 108 units with the middle 72 in view; its drawing sits in the middle 66, so go in closer
            val out = (Px * 0.42f).toInt()
            mono.mutate().setBounds(-out, -out, Px + out, Px + out)
            mono.draw(canvas)
            return AppGlyph(bitmap.asImageBitmap(), line = true)
        }
        val flat = drawableToBitmap(icon, Px)
        val grey = ColorMatrix().apply { setSaturation(0f) }
        // lift and spread the greys: brand colours are often mid tones that would all look the same in metal
        grey.postConcat(ColorMatrix(floatArrayOf(1.35f, 0f, 0f, 0f, 18f, 0f, 1.35f, 0f, 0f, 18f, 0f, 0f, 1.35f, 0f, 18f, 0f, 0f, 0f, 1f, 0f)))
        canvas.clipPath(android.graphics.Path().apply { addCircle(Px / 2f, Px / 2f, Px / 2f, android.graphics.Path.Direction.CW) })
        canvas.drawBitmap(flat, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(grey) })
        flat.recycle()
        return AppGlyph(bitmap.asImageBitmap(), line = false)
    }
}

/** [glyph] in the palette's metal, [size] units wide. */
@Composable
internal fun GlyphIcon(glyph: AppGlyph, size: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size.dp)) {
        val filter = if (glyph.line) ColorFilter.tint(Medieval.Gold) else ColorFilter.tint(lerp(Medieval.GoldLight, Color.White, 0.1f), BlendMode.Modulate)
        drawImage(
            glyph.picture, IntOffset.Zero, IntSize(glyph.picture.width, glyph.picture.height), IntOffset.Zero,
            IntSize(this.size.width.toInt(), this.size.height.toInt()), colorFilter = filter,
        )
    }
}
