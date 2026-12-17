package de.mm20.launcher2.ui.medieval

import android.os.Environment
import android.os.Build
import android.app.WallpaperManager
import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileInputStream

/*
 * T22: set the bundled orb picture as the LOCK SCREEN wallpaper only (never the home wallpaper), and put the old
 * one back. Needs only the normal permission SET_WALLPAPER. Before the first change the old lock wallpaper is copied
 * into the app's private files; if Android will not hand it over, Restore falls back to clearing our lock wallpaper.
 * UNVERIFIED on One UI 5: Samsung's handling of FLAG_LOCK. Every failure is logged with the tag medieval.
 */

private const val Tag = "medieval"
private const val BackupFile = "lock-backup.bin"
private const val BackupNone = "lock-backup.none"

internal data class LockResult(val ok: Boolean, val message: String, val needsSecondTap: Boolean = false)

private fun backupFile(context: Context) = File(context.filesDir, BackupFile)
private fun noneMarker(context: Context) = File(context.filesDir, BackupNone)

/** True when there is something to put back: a saved copy of the old picture, or a note that there was none. */
internal fun hasLockBackup(context: Context): Boolean = backupFile(context).exists() || noneMarker(context).exists()

private fun prefs(context: Context) = context.getSharedPreferences("medieval_lock_wallpaper", Context.MODE_PRIVATE)
private const val KeyOrbId = "orb_id"

/**
 * Copies the current lock wallpaper. True when it is safe to replace it: the copy worked, there is none, or it still is the
 * orb we set ourselves. From Android 13 on, Android hands the real picture only to apps with all-files access.
 */
private fun keepOldLockWallpaper(context: Context, wm: WallpaperManager): Boolean {
    val current = wm.getWallpaperId(WallpaperManager.FLAG_LOCK)
    val orb = prefs(context).getInt(KeyOrbId, 0)
    if (orb != 0 && current == orb) return true
    if (current < 0) {
        // No separate lock wallpaper: the lock screen follows the home wallpaper. Restore will clear ours.
        backupFile(context).delete()
        noneMarker(context).writeText("none")
        return true
    }
    if (Build.VERSION.SDK_INT >= 33 && !Environment.isExternalStorageManager()) return false
    val copy = File(context.filesDir, "lock-backup.tmp")
    return try {
        val fd = wm.getWallpaperFile(WallpaperManager.FLAG_LOCK) ?: return false
        fd.use { p -> FileInputStream(p.fileDescriptor).use { input -> copy.outputStream().use { input.copyTo(it) } } }
        (copy.length() > 0 && copy.renameTo(backupFile(context))).also { if (it) noneMarker(context).delete() }
    } catch (e: Exception) {
        Log.e(Tag, "Lock wallpaper: cannot read the old lock wallpaper", e)
        copy.delete()
        false
    }
}

/** Set and restore never overlap. */
private val LockWork = Any()

internal fun setOrbAsLockWallpaper(context: Context, evenWithoutCopy: Boolean): LockResult = synchronized(LockWork) {
    val wm = WallpaperManager.getInstance(context)
    if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) {
        Log.e(Tag, "Lock wallpaper: supported=${wm.isWallpaperSupported} allowed=${wm.isSetWallpaperAllowed}")
        return LockResult(false, "This phone does not allow apps to change the wallpaper.")
    }
    val savedOld = keepOldLockWallpaper(context, wm)
    if (!savedOld && !evenWithoutCopy) {
        return LockResult(
            false, "Android won't let the app keep a copy of the lock screen picture you have now. If you still have it in Gallery, or don't want it, tap again.",
            needsSecondTap = true,
        )
    }
    try {
        val m = context.resources.displayMetrics
        val bitmap = lockPicture(context, minOf(m.widthPixels, m.heightPixels), maxOf(m.widthPixels, m.heightPixels))
        val id = wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
        bitmap.recycle()
        if (id == 0) {
            Log.e(Tag, "Lock wallpaper: setBitmap returned 0 (failure)")
            return LockResult(false, "Android refused to change the lock screen. Nothing was changed.")
        }
        prefs(context).edit().putInt(KeyOrbId, id).apply()
        Log.i(Tag, "Lock wallpaper: set, id=$id, oldSaved=$savedOld")
        return LockResult(true, "Done. Lock the phone to see it.")
    } catch (e: SecurityException) {
        Log.e(Tag, "Lock wallpaper: permission refused", e)
        return LockResult(false, "Android did not give this app the right to change the wallpaper.")
    } catch (e: Exception) {
        Log.e(Tag, "Lock wallpaper: set failed", e)
        return LockResult(false, "Could not set it: ${e.javaClass.simpleName}. Nothing was changed.")
    }
}

internal fun restoreLockWallpaper(context: Context): LockResult = synchronized(LockWork) {
    val wm = WallpaperManager.getInstance(context)
    try {
        val file = backupFile(context)
        if (file.exists()) {
            val id = file.inputStream().use { wm.setStream(it, null, true, WallpaperManager.FLAG_LOCK) }
            if (id == 0) {
                Log.e(Tag, "Lock wallpaper: restore refused")
                return LockResult(false, "Android refused. Your saved picture is still kept.")
            }
        } else if (noneMarker(context).exists()) {
            wm.clear(WallpaperManager.FLAG_LOCK)
        } else {
            return LockResult(false, "There is no saved old picture.")
        }
        file.delete()
        noneMarker(context).delete()
        prefs(context).edit().remove(KeyOrbId).apply()
        Log.i(Tag, "Lock wallpaper: old one put back")
        return LockResult(true, "Your old lock screen picture is back.")
    } catch (e: Exception) {
        Log.e(Tag, "Lock wallpaper: restore failed", e)
        return LockResult(false, "Could not put it back: ${e.javaClass.simpleName}. Choose a picture in Samsung's Wallpaper settings.")
    }
}
