package com.librebuds.libredial

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.provider.ContactsContract.Contacts as C

/** Round photo or initial with a coloured call method badge. */
object TileImage {
    private const val SIZE = 168

    fun draw(context: Context, tile: Tile): Bitmap {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val r = SIZE / 2f
        val photo = photo(context, tile)
        if (photo != null) {
            val scale = SIZE / minOf(photo.width, photo.height).toFloat()
            paint.shader = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply {
                    setScale(scale, scale)
                    postTranslate((SIZE - photo.width * scale) / 2, (SIZE - photo.height * scale) / 2)
                })
            }
            canvas.drawCircle(r, r, r, paint)
            paint.shader = null
        } else {
            paint.color = PALETTE[Math.floorMod(tile.name.hashCode(), PALETTE.size)]
            canvas.drawCircle(r, r, r, paint)
            text(canvas, paint, tile.name.trim().take(1).uppercase().ifEmpty { "?" }, r, r, 76f)
        }
        val b = SIZE * 0.19f
        val c = SIZE - b
        paint.color = 0xFFFFFFFF.toInt(); canvas.drawCircle(c, c, b, paint)
        paint.color = color(tile.method); canvas.drawCircle(c, c, b * 0.88f, paint)
        text(canvas, paint, badge(tile.method), c, c, if (badge(tile.method).length > 1) 28f else 38f)
        return out
    }

    fun color(method: Method): Int = when (method) {
        Method.PHONE -> 0xFF5F6368.toInt()
        Method.SIGNAL, Method.SIGNAL_VIDEO -> 0xFF3A76F0.toInt()
        Method.WHATSAPP, Method.WHATSAPP_VIDEO -> 0xFF1FA855.toInt()
    }

    private fun badge(method: Method) = when (method) {
        Method.PHONE -> "T"
        Method.SIGNAL -> "S"
        Method.SIGNAL_VIDEO -> "S▸"
        Method.WHATSAPP -> "W"
        Method.WHATSAPP_VIDEO -> "W▸"
    }

    private fun text(canvas: Canvas, paint: Paint, value: String, x: Float, y: Float, size: Float) {
        paint.color = 0xFFFFFFFF.toInt(); paint.textAlign = Paint.Align.CENTER; paint.textSize = size
        paint.isFakeBoldText = true
        canvas.drawText(value, x, y - (paint.ascent() + paint.descent()) / 2, paint)
    }

    private fun photo(context: Context, tile: Tile): Bitmap? = runCatching {
        val contact = C.lookupContact(context.contentResolver, Uri.parse(tile.lookup)) ?: return null
        C.openContactPhotoInputStream(context.contentResolver, contact, false)?.use(BitmapFactory::decodeStream)
    }.getOrNull()

    private val PALETTE = intArrayOf(
        0xFF8E5BB5.toInt(), 0xFFB5533C.toInt(), 0xFF2F7F86.toInt(), 0xFF7A6A2B.toInt(), 0xFF4C6FA5.toInt(), 0xFFA6476B.toInt(),
    )
}
