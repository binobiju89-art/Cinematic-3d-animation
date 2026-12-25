package com.example.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.AspectRatioOption
import com.example.data.TimelineClip
import com.example.ui.components.buildFilterAndroidColorMatrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object FrameExporter {
    suspend fun exportStillFramePng(
        context: Context,
        projectTitle: String,
        aspectRatio: AspectRatioOption,
        activeClip: TimelineClip?,
        overlayText: String,
        fallbackResId: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val width = when (aspectRatio) {
                AspectRatioOption.LANDSCAPE -> 1280
                AspectRatioOption.PORTRAIT -> 720
                AspectRatioOption.SQUARE -> 1080
            }
            val height = when (aspectRatio) {
                AspectRatioOption.LANDSCAPE -> 720
                AspectRatioOption.PORTRAIT -> 1280
                AspectRatioOption.SQUARE -> 1080
            }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.parseColor("#07090F"))

            val sourceBitmap: Bitmap? = activeClip?.mediaUri?.let { uriStr ->
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            } ?: BitmapFactory.decodeResource(
                context.resources,
                activeClip?.fallbackDrawable ?: fallbackResId
            )

            if (sourceBitmap != null) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                if (activeClip != null) {
                    paint.colorFilter = ColorMatrixColorFilter(
                        buildFilterAndroidColorMatrix(
                            filter = activeClip.filter,
                            brightness = activeClip.brightness,
                            contrast = activeClip.contrast,
                            saturation = activeClip.saturation
                        )
                    )
                }
                canvas.save()
                val scale = (activeClip?.scale ?: 1f).coerceIn(0.6f, 2.2f)
                val rot = activeClip?.rotationDeg ?: 0f
                canvas.rotate(rot, width / 2f, height / 2f)
                canvas.scale(scale, scale, width / 2f, height / 2f)

                val srcRatio = sourceBitmap.width.toFloat() / sourceBitmap.height.coerceAtLeast(1)
                val dstRatio = width.toFloat() / height
                val srcRect = if (srcRatio > dstRatio) {
                    val targetW = (sourceBitmap.height * dstRatio).toInt()
                    val left = (sourceBitmap.width - targetW) / 2
                    Rect(left, 0, left + targetW, sourceBitmap.height)
                } else {
                    val targetH = (sourceBitmap.width / dstRatio).toInt()
                    val top = (sourceBitmap.height - targetH) / 2
                    Rect(0, top, sourceBitmap.width, top + targetH)
                }
                canvas.drawBitmap(sourceBitmap, srcRect, Rect(0, 0, width, height), paint)
                canvas.restore()
            }

            if (overlayText.isNotBlank()) {
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(170, 7, 9, 15)
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = (width * 0.055f).coerceIn(28f, 68f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val baseline = height * 0.85f
                val metrics = textPaint.fontMetrics
                canvas.drawRect(
                    width * 0.08f,
                    baseline + metrics.ascent - 18f,
                    width * 0.92f,
                    baseline + metrics.descent + 18f,
                    shadowPaint
                )
                canvas.drawText(overlayText, width / 2f, baseline, textPaint)
            }

            val safeName = projectTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "studio_frame" }
            val filename = "${safeName}_${System.currentTimeMillis()}.png"

            val savedPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CinematicAIStudio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create MediaStore entry")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Pictures/CinematicAIStudio/$filename"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CinematicAIStudio").apply { mkdirs() }
                val file = File(dir, filename)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                file.absolutePath
            }
            bitmap.recycle()
            savedPath
        }
    }
}
