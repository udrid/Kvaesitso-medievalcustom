package de.mm20.launcher2.ui.medieval

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.Environment
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import de.mm20.launcher2.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

/*
 * T26: the phone's own (system) wallpaper in the same leather as Home. Android and Samsung's Recents show it for a
 * moment, which is where the old picture kept turning up. Never touches the lock screen. The old picture is copied
 * first; Android may refuse to hand it over, and then the owner is told and must tap a second time.
 */

private const val Tag = "medieval"

private fun backup(context: Context) = File(context.filesDir, "home-wallpaper-backup.bin")

private fun prefs(context: Context) = context.getSharedPreferences("medieval_home_wallpaper", Context.MODE_PRIVATE)
private const val KeyLeatherId = "leather_id"

/**
 * Copies the current system wallpaper. True when it is safe to replace it: either the copy worked, or the wallpaper
 * still is the leather we set ourselves. A picture the owner picked since then is copied again. From Android 13 on,
 * Android hands the real picture only to apps with all-files access (otherwise possibly its own default picture).
 */
private fun keepOldWallpaper(context: Context, wm: WallpaperManager): Boolean {
    val leatherId = prefs(context).getInt(KeyLeatherId, 0)
    if (leatherId != 0 && wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) == leatherId) return true
    if (Build.VERSION.SDK_INT >= 33 && !Environment.isExternalStorageManager()) return false
    val copy = File(context.filesDir, "home-wallpaper-backup.tmp")
    return try {
        val fd = wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM) ?: return false
        fd.use { p ->
            FileInputStream(p.fileDescriptor).use { input -> copy.outputStream().use { input.copyTo(it) } }
        }
        copy.length() > 0 && copy.renameTo(backup(context))
    } catch (e: Exception) {
        Log.e(Tag, "Home wallpaper: the old picture cannot be read", e)
        copy.delete()
        false
    }
}

/** The leather of Home as a picture: same hide, same tint, darker at the edges; the light falls [light] of the way down. */
internal fun leatherPicture(context: Context, w: Int, h: Int, light: Float = 0.39f): Bitmap {
    val tile = BitmapFactory.decodeResource(
        context.resources, R.drawable.rustic_cover, BitmapFactory.Options().apply { inScaled = false },
    )
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint().apply {
        shader = BitmapShader(tile, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR).apply {
            val k = hideScale(tile.width, w.toFloat(), h.toFloat())
            setLocalMatrix(android.graphics.Matrix().apply { setScale(k, k) })
        }
        colorFilter = PorterDuffColorFilter(Book.hide.toArgb(), PorterDuff.Mode.MULTIPLY)
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    fun black(a: Float) = (a * 255).toInt() shl 24
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
        isDither = true
        shader = RadialGradient(
            w / 2f, h * light, h * 0.52f,
            intArrayOf(black(0.2f), black(0.32f), black(0.56f), black(0.78f)), floatArrayOf(0f, 0.3f, 0.6f, 1f),
            Shader.TileMode.CLAMP,
        )
    })
    return out
}

internal class WallpaperResult(val message: String, val needsSecondTap: Boolean = false)

internal fun setLeatherWallpaper(context: Context, evenWithoutCopy: Boolean): WallpaperResult {
    val wm = WallpaperManager.getInstance(context)
    if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) {
        Log.e(Tag, "Home wallpaper: supported=${wm.isWallpaperSupported} allowed=${wm.isSetWallpaperAllowed}")
        return WallpaperResult("This phone does not allow apps to change the wallpaper.")
    }
    val kept = keepOldWallpaper(context, wm)
    if (!kept && !evenWithoutCopy) {
        return WallpaperResult(
            "Android won't let the app keep a copy of your old picture. If you still have it in Gallery, or don't want it, tap again.",
            needsSecondTap = true,
        )
    }
    return try {
        val m = context.resources.displayMetrics
        val picture = leatherPicture(context, minOf(m.widthPixels, m.heightPixels), maxOf(m.widthPixels, m.heightPixels))
        val id = wm.setBitmap(picture, null, true, WallpaperManager.FLAG_SYSTEM)
        picture.recycle()
        if (id != 0) prefs(context).edit().putInt(KeyLeatherId, id).apply()
        Log.i(Tag, "Home wallpaper: setBitmap id=$id, oldKept=$kept")
        WallpaperResult(if (id == 0) "Android refused. Nothing was changed." else "Done. Your phone is leather underneath now too.")
    } catch (e: Exception) {
        Log.e(Tag, "Home wallpaper: set failed", e)
        WallpaperResult("Could not set it: ${e.javaClass.simpleName}. Nothing was changed.")
    }
}

internal fun restoreHomeWallpaper(context: Context): WallpaperResult = try {
    val id = backup(context).inputStream().use {
        WallpaperManager.getInstance(context).setStream(it, null, true, WallpaperManager.FLAG_SYSTEM)
    }
    Log.i(Tag, "Home wallpaper: put back, id=$id")
    if (id == 0) {
        WallpaperResult("Android refused. Your saved picture is still kept.")
    } else {
        backup(context).delete()
        prefs(context).edit().remove(KeyLeatherId).apply()
        WallpaperResult("Your old picture is back.")
    }
} catch (e: Exception) {
    Log.e(Tag, "Home wallpaper: restore failed", e)
    WallpaperResult("Could not put it back: ${e.javaClass.simpleName}. Choose a picture in Samsung's Wallpaper settings.")
}

@Composable
internal fun BookWallpaperButtons() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<WallpaperResult?>(null) }
    var busy by remember { mutableStateOf(false) }
    var canRestore by remember { mutableStateOf(backup(context).exists()) }
    fun run(work: (Context) -> WallpaperResult) {
        busy = true
        scope.launch {
            result = withContext(Dispatchers.IO) { work(context.applicationContext) }
            canRestore = backup(context).exists()
            busy = false
        }
    }
    val again = result?.needsSecondTap == true
    Button(enabled = !busy, onClick = { run { setLeatherWallpaper(it, again) } }, modifier = Modifier.fillMaxWidth()) {
        Text(if (again) "Yes, change it anyway" else "Make it leather")
    }
    if (canRestore) {
        OutlinedButton(enabled = !busy, onClick = { run { restoreHomeWallpaper(it) } }, modifier = Modifier.fillMaxWidth()) {
            Text("Put the saved picture back")
        }
    }
    Text(
        result?.message ?: "Nothing has been changed yet.",
        style = MaterialTheme.typography.bodySmall,
        color = if (result != null) Medieval.Gold else Medieval.TextDim,
    )
}
