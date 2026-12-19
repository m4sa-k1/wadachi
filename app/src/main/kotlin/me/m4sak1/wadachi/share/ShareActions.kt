package me.m4sak1.wadachi.share

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/** 共有の操作（docs/spec.md §3 F6）。画像は端末の中で作り、外へは利用者が選んだときだけ渡す。 */
object ShareActions {
    /** Meta の開発者登録で得るアプリ ID。空のあいだは、Instagram へも通常の共有で渡す。 */
    const val INSTAGRAM_APP_ID = "3547878172051491"

    private fun fileUri(context: Context, bmp: Bitmap): Uri {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "wadachi-goal.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f)
    }

    private fun send(context: Context, uri: Uri, text: String?, pkg: String?) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            if (text != null) putExtra(Intent.EXTRA_TEXT, text)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (pkg != null) setPackage(pkg)
        }
        try { context.startActivity(if (pkg == null) Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) else i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { context.startActivity(Intent.createChooser(i.apply { setPackage(null) }, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun instagram(context: Context, bmp: Bitmap) {
        val uri = fileUri(context, bmp)
        if (INSTAGRAM_APP_ID.isNotEmpty()) {
            val i = Intent("com.instagram.share.ADD_TO_STORY").apply {
                putExtra("source_application", INSTAGRAM_APP_ID)
                setDataAndType(uri, "image/png")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                setPackage("com.instagram.android")
            }
            try { context.startActivity(i); return } catch (_: Exception) { }
        }
        send(context, uri, null, "com.instagram.android")
    }

    fun x(context: Context, bmp: Bitmap, text: String) = send(context, fileUri(context, bmp), text, "com.twitter.android")
    fun other(context: Context, bmp: Bitmap, text: String?) = send(context, fileUri(context, bmp), text, null)

    fun copy(context: Context, bmp: Bitmap) {
        val uri = fileUri(context, bmp)
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newUri(context.contentResolver, "wadachi", uri))
        // Android 13 以上は OS が知らせるので、12 のときだけ出す
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, context.getString(me.m4sak1.wadachi.R.string.toast_copied), Toast.LENGTH_SHORT).show()
    }

    /** 端末の写真に保存する（権限は要らない）。 */
    fun save(context: Context, bmp: Bitmap) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "wadachi-${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/wadachi")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) { Toast.makeText(context, context.getString(me.m4sak1.wadachi.R.string.toast_save_failed), Toast.LENGTH_SHORT).show(); return }
        context.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Toast.makeText(context, context.getString(me.m4sak1.wadachi.R.string.toast_saved), Toast.LENGTH_SHORT).show()
    }
}
