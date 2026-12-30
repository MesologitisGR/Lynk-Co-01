package com.example.lynkdash

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/** Φωτογραφία του αυτοκινήτου: πρώτα αυτή που διάλεξες στην εφαρμογή, αλλιώς assets/car.png. */
object CarImage {
    private fun file(ctx: Context) = File(ctx.filesDir, "car.png")

    fun load(ctx: Context): ImageBitmap? {
        val f = file(ctx)
        val bmp = (if (f.exists()) BitmapFactory.decodeFile(f.path)
        else runCatching { ctx.assets.open("car.png").use { BitmapFactory.decodeStream(it) } }.getOrNull())
            ?: BitmapFactory.decodeResource(ctx.resources, R.drawable.car_hero)
        return bmp?.asImageBitmap()
    }

    /** Αντιγράφει την εικόνα που διάλεξες (σμίκρυνση ως 1600px πλάτος). */
    fun save(ctx: Context, uri: Uri): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 1600) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opts) }!!
        file(ctx).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }.isSuccess

    fun clear(ctx: Context) { file(ctx).delete() }
}
