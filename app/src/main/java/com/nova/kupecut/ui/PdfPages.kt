package com.nova.kupecut.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/** رسم صفحات الـPDF للمعاينة + مشاركتها + حفظها — مشترك بين كل شاشات التصدير. */
object PdfPages {

    /** بترسم صفحات الملف جوه `parent`. بترجع false لو الملف مش موجود أو مش مقروء. */
    fun renderInto(ctx: Context, file: File, parent: LinearLayout): Boolean {
        if (!file.exists() || file.length() == 0L) return false
        return try {
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fd)
            for (i in 0 until renderer.pageCount) {
                val page = renderer.openPage(i)
                val scale = 2
                val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(
                    bmp, null,
                    Matrix().apply { setScale(scale.toFloat(), scale.toFloat()) },
                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                )
                page.close()
                parent.addView(ImageView(ctx).apply {
                    setImageBitmap(bmp)
                    adjustViewBounds = true
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = ctx.dp(12) }
                    background = Ui.rounded(ctx, Color.WHITE, 12)
                })
            }
            renderer.close()
            fd.close()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun share(ctx: Context, file: File): Boolean = try {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(intent, "مشاركة الملف"))
        true
    } catch (e: Exception) {
        false
    }

    /** بيحفظ الملف في التنزيلات، وبيرجّع سطر يتحط في الشاشة. */
    fun save(ctx: Context, file: File): String = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri == null) {
                "مش قدر يحفظ الملف."
            } else {
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                }
                "اتحفظ في التنزيلات: " + file.name
            }
        } else {
            val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
            val out = File(dir, file.name)
            file.inputStream().use { input -> FileOutputStream(out).use { input.copyTo(it) } }
            "اتحفظ في مجلد التطبيق: " + out.absolutePath
        }
    } catch (e: Exception) {
        "مش قدر يحفظ الملف."
    }
}
