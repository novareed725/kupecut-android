package com.nova.kupecut.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/** معاينة الـPDF قبل التصدير: صفحات مرسومة + مشاركة + حفظ في التنزيلات. */
class PdfPreviewFragment : BaseFragment() {

    companion object {
        private const val ARG_PATH = "path"
        private const val ARG_TITLE = "title"
        fun newInstance(path: String, title: String): PdfPreviewFragment = PdfPreviewFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_PATH, path)
                putString(ARG_TITLE, title)
            }
        }
    }

    override fun build() {
        val ctx: Context = requireContext()
        val path = requireArguments().getString(ARG_PATH) ?: ""
        val title = requireArguments().getString(ARG_TITLE) ?: "ملف"
        val file = File(path)

        content.addView(Ui.heading(ctx, "معاينة: $title"))
        content.addView(Ui.sub(ctx, "راجع الأرقام قبل المشاركة أو الحفظ."))

        if (!file.exists() || file.length() == 0L) {
            content.addView(Ui.card(ctx) { addView(Ui.sub(ctx, "الملف مش موجود.")) })
            return
        }

        try {
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fd)
            for (i in 0 until renderer.pageCount) {
                val page = renderer.openPage(i)
                val scale = 2
                val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, Matrix().apply { setScale(scale.toFloat(), scale.toFloat()) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                val iv = ImageView(ctx).apply {
                    setImageBitmap(bmp)
                    adjustViewBounds = true
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = ctx.dp(12) }
                    background = Ui.rounded(ctx, Color.WHITE, 12)
                }
                content.addView(iv)
            }
            renderer.close()
            fd.close()
        } catch (e: Exception) {
            content.addView(Ui.card(ctx) { addView(Ui.sub(ctx, "مش قدر يعرض المعاينة.")) })
        }

        content.addView(Ui.button(ctx, "مشاركة الملف", primary = true) { share(ctx, file) })
        content.addView(Ui.button(ctx, "حفظ في التنزيلات", primary = false) { saveToDownloads(ctx, file) })
    }

    private fun share(ctx: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, "مشاركة الملف"))
        } catch (e: Exception) {
            content.addView(Ui.warn(ctx, "مش قدر يشارك الملف."))
        }
    }

    private fun saveToDownloads(ctx: Context, file: File) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri == null) {
                    content.addView(Ui.warn(ctx, "مش قدر يحفظ الملف."))
                    return
                }
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                }
                content.addView(Ui.kv(ctx, "اتحفظ في التنزيلات", file.name))
            } else {
                val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
                val out = File(dir, file.name)
                file.inputStream().use { input -> FileOutputStream(out).use { input.copyTo(it) } }
                content.addView(Ui.kv(ctx, "اتحفظ في مجلد التطبيق", out.absolutePath))
            }
        } catch (e: Exception) {
            content.addView(Ui.warn(ctx, "مش قدر يحفظ الملف."))
        }
    }
}
