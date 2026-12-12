package com.omeronur.gelisio.integr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.omeronur.gelisio.data.OutfitLog
import com.omeronur.gelisio.data.StyleGuide
import java.io.File
import java.time.LocalDate

/**
 * Dolap fotoğrafları: parça adı → telefondaki küçültülmüş fotoğraf (yalnızca bu cihazda).
 * Parçalar kombin metinlerinden ayrıştırılır ("Koyu yeşil gömlek (önü açık) + bordo kazak" → 2 parça).
 */
object Wardrobe {
    private fun dir(ctx: Context) = File(ctx.filesDir, "wardrobe").apply { mkdirs() }
    private fun file(ctx: Context, piece: String) = File(dir(ctx), "${piece.lowercase().hashCode()}.jpg")

    fun photo(ctx: Context, piece: String): File? = file(ctx, piece).takeIf { it.exists() }

    fun setPhoto(ctx: Context, piece: String, uri: Uri): Boolean = runCatching {
        val src = ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it) }
        val scale = 640f / maxOf(src.width, src.height)
        val bmp = if (scale < 1f) Bitmap.createScaledBitmap(src, (src.width * scale).toInt(), (src.height * scale).toInt(), true) else src
        file(ctx, piece).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        true
    }.getOrDefault(false)

    fun removePhoto(ctx: Context, piece: String) { file(ctx, piece).delete() }

    /** Kombin metnini parçalara böler; parantez içi notlar atılır. */
    fun pieces(text: String): List<String> =
        text.replace(Regex("\\([^)]*\\)"), "").split("+", " veya ").map { it.trim() }.filter { it.isNotBlank() }

    fun allPieces(): List<String> =
        (StyleGuide.winter + StyleGuide.summer).flatMap { pieces(it.top) + pieces(it.bottom) + pieces(it.shoes) }.distinct()

    /** Son [days] günde hiç giyilmeyen parçalar (o mevsimin rotasyonunda olanlardan). */
    fun unworn(logs: Map<LocalDate, OutfitLog>, season: String, days: Int = 60): List<String> {
        val since = LocalDate.now().minusDays(days.toLong())
        val list = StyleGuide.list(season)
        val worn = logs.values.filter { !it.date.isBefore(since) && it.season == season }
            .mapNotNull { list.getOrNull(it.idx) }
            .flatMap { pieces(it.top) + pieces(it.bottom) + pieces(it.shoes) }.toSet()
        return list.flatMap { pieces(it.top) + pieces(it.bottom) + pieces(it.shoes) }.distinct().filter { it !in worn }
    }
}
