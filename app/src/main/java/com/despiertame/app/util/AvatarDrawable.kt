package com.despiertame.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

object AvatarDrawable {

    private const val AVATAR_SIZE_DP = 48
    private const val BORDER_WIDTH_DP = 3
    private const val DEFAULT_ICON_SIZE_DP = 24

    fun createMarkerBitmap(
        context: Context,
        avatarPath: String?,
        tintColor: Color,
        nickname: String?
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (AVATAR_SIZE_DP * density).toInt()
        val border = (BORDER_WIDTH_DP * density).toInt()

        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val innerSize = size - border * 2
        val innerRadius = innerSize / 2f
        val cx = size / 2f
        val cy = size / 2f

        if (avatarPath != null) {
            val avatarBitmap = loadAvatarBitmap(context, avatarPath, innerSize)
            if (avatarBitmap != null) {
                drawCirclePhoto(canvas, avatarBitmap, cx, cy, innerRadius, border)
                return bitmap
            }
        }

        drawDefaultMarker(canvas, cx, cy, innerRadius, size, tintColor, density)
        return bitmap
    }

    private fun loadAvatarBitmap(context: Context, path: String, size: Int): Bitmap? {
        return try {
            val original = BitmapFactory.decodeFile(path) ?: return null
            Bitmap.createScaledBitmap(original, size, size, true)
        } catch (e: Exception) {
            null
        }
    }

    private fun drawCirclePhoto(
        canvas: Canvas,
        bitmap: Bitmap,
        cx: Float,
        cy: Float,
        radius: Float,
        borderWidth: Int
    ) {
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = borderWidth.toFloat()
        }

        canvas.drawCircle(cx, cy, radius, borderPaint)

        val clipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }

        val src = Bitmap.createBitmap(canvas.width, canvas.height, Bitmap.Config.ARGB_8888)
        val srcCanvas = Canvas(src)
        srcCanvas.drawCircle(cx, cy, radius - borderWidth / 2f, Paint(Paint.ANTI_ALIAS_FLAG))

        val result = Bitmap.createBitmap(canvas.width, canvas.height, Bitmap.Config.ARGB_8888)
        val resultCanvas = Canvas(result)
        resultCanvas.drawCircle(cx, cy, radius - borderWidth / 2f, Paint(Paint.ANTI_ALIAS_FLAG))
        resultCanvas.drawBitmap(bitmap, cx - radius, cy - radius, clipPaint)

        canvas.drawBitmap(result, 0f, 0f, null)
        src.recycle()
        result.recycle()
    }

    private fun drawDefaultMarker(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        size: Int,
        tintColor: Color,
        density: Float
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintColor.toArgb()
            style = Paint.Style.FILL
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = (BORDER_WIDTH_DP * density) / 2f
        }

        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, borderPaint)

        val iconSize = (DEFAULT_ICON_SIZE_DP * density) / 2f
        val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
            strokeWidth = (2 * density).toFloat()
            strokeCap = Paint.Cap.ROUND
        }

        val bottom = cy + iconSize * 0.35f
        val tipX = cx
        val tipY = cy + iconSize * 0.6f

        canvas.drawCircle(cx, cy - iconSize * 0.15f, iconSize * 0.4f, pinPaint)

        val path = android.graphics.Path().apply {
            moveTo(cx - iconSize * 0.35f, cy - iconSize * 0.4f)
            lineTo(cx, tipY)
            lineTo(cx + iconSize * 0.35f, cy - iconSize * 0.4f)
            close()
        }
        canvas.drawPath(path, pinPaint)

        canvas.drawCircle(cx, cy - iconSize * 0.15f, iconSize * 0.15f, bgPaint)
    }
}
