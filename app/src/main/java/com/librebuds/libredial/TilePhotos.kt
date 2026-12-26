package com.librebuds.libredial

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File

/** Pictures the user chose for tiles, stored as small copies in private app storage. */
object TilePhotos {
    private const val SIZE = 512

    private fun dir(context: Context) = File(context.filesDir, "photos")
    private fun file(context: Context, photo: Long) = File(dir(context), "$photo.jpg")

    /** Copies the picture and returns its id for [Tile.photo]. */
    fun add(context: Context, uri: Uri): Long {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = SIZE / minOf(info.size.width, info.size.height).toFloat()
            if (scale < 1) decoder.setTargetSize(
                (info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1),
            )
        }
        val photo = System.currentTimeMillis()
        dir(context).mkdirs()
        file(context, photo).outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        return photo
    }

    fun load(context: Context, photo: Long): Bitmap? =
        if (photo == 0L) null else BitmapFactory.decodeFile(file(context, photo).path)

    fun keepOnly(context: Context, tiles: List<Tile>) {
        val used = tiles.map { "${it.photo}.jpg" }.toSet()
        dir(context).listFiles()?.filter { it.name !in used }?.forEach { it.delete() }
    }
}
