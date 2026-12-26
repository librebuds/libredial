package com.librebuds.libredial

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.ContactsContract.Contacts as C
import android.telecom.TelecomManager

/** Round photo or initial with a coloured call method badge. */
object TileImage {
    private const val SIZE = 168

    fun draw(context: Context, tile: Tile): Bitmap {
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val r = SIZE / 2f
        val photo = TilePhotos.load(context, tile.photo) ?: photo(context, tile)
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
        val badge = badge(tile.method)
        if (badge == null) {
            dialer(context, canvas, c, b * 0.88f)
        } else {
            paint.color = color(tile.method); canvas.drawCircle(c, c, b * 0.88f, paint)
            text(canvas, paint, badge, c, c, if (badge.length > 1) 28f else 38f)
        }
        return out
    }

    /** Icon of the phone's own dialer app, so the badge looks familiar; a plain handset if there is none. */
    private fun dialer(context: Context, canvas: Canvas, center: Float, radius: Float) {
        val icon = runCatching {
            val pkg = context.getSystemService(TelecomManager::class.java).defaultDialerPackage
            context.packageManager.getApplicationIcon(pkg)
        }.getOrNull()
        fun draw(drawable: Drawable?, half: Float) = drawable?.run {
            setBounds((center - half).toInt(), (center - half).toInt(), (center + half).toInt(), (center + half).toInt())
            draw(canvas)
        }
        canvas.save()
        canvas.clipPath(Path().apply { addCircle(center, center, radius, Path.Direction.CW) })
        if (icon is AdaptiveIconDrawable) {
            // Adaptive layers are 108 dp wide with the middle 72 dp visible.
            draw(icon.background, radius * 1.5f)
            draw(icon.foreground, radius * 1.5f)
        } else {
            draw(icon ?: context.getDrawable(R.drawable.ic_call), if (icon == null) radius * 0.72f else radius)
        }
        canvas.restore()
    }

    private fun color(method: Method): Int = when (method) {
        Method.PHONE -> 0xFF5F6368.toInt()
        Method.SIGNAL, Method.SIGNAL_VIDEO -> 0xFF3A76F0.toInt()
        Method.WHATSAPP, Method.WHATSAPP_VIDEO -> 0xFF1FA855.toInt()
    }

    private fun badge(method: Method): String? = when (method) {
        Method.PHONE -> null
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
