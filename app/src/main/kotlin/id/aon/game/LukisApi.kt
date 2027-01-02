package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.sin

/**
 * Nyala obor: lidah api yang meruncing ke atas karena udara panas naik, berlapis dari tepi jingga kemerahan yang
 * tipis sampai inti kekuningan dekat sumbunya, meliuk tidak beraturan, dengan bunga api dan asap tipis.
 */
class LukisApi {
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lidah = Path()

    /** Pangkal nyala di (x, y); [s] = satu petak dalam piksel, [malam] 0..1. */
    fun gambar(c: Canvas, x: Float, y: Float, s: Float, milidetik: Long, benih: Int, malam: Float) {
        val t = (milidetik % 600_000L) / 1000f + benih * 1.37f
        // Beberapa getaran berbeda laju dijumlahkan, supaya kedipnya tidak berulang teratur.
        val tinggi = s * 0.15f * (1f + 0.14f * sin(t * 11.3f) + 0.09f * sin(t * 23.7f + 1.1f))
        val liuk = s * (0.016f * sin(t * 6.1f) + 0.010f * sin(t * 14.9f + 2f))

        // Asap tipis naik dan memudar; hanya kelihatan selagi langit masih terang.
        for (i in 0..2) {
            val u = (t * 0.5f + i / 3f) % 1f
            cat.color = Color.argb((45 * (1f - u) * (1f - malam)).toInt(), 90, 84, 78)
            c.drawCircle(x + liuk * 2f + s * 0.07f * u, y - tinggi - s * 0.2f * u, s * (0.012f + 0.03f * u), cat)
        }

        lapis(c, x, y, s * 0.046f, tinggi, liuk, Color.argb(150, 196, 62, 22))
        lapis(c, x, y, s * 0.033f, tinggi * 0.74f, liuk * 0.65f, Color.argb(225, 232, 118, 30))
        lapis(c, x, y, s * 0.019f, tinggi * 0.46f, liuk * 0.3f, Color.argb(240, 250, 190, 78))

        // Bunga api sesekali terlepas ke atas.
        for (i in 0..1) {
            val u = (t * 0.9f + i * 0.53f) % 1f
            cat.color = Color.argb((180 * (1f - u)).toInt(), 255, 168, 64)
            c.drawCircle(x + liuk + s * 0.04f * sin(u * 7f + i * 3f), y - tinggi * 0.7f - s * 0.18f * u, s * 0.006f, cat)
        }
    }

    /** Satu lapis lidah api: bulat di pangkal, meruncing ke ujung yang meliuk. */
    private fun lapis(c: Canvas, x: Float, y: Float, lebar: Float, tinggi: Float, liuk: Float, warna: Int) {
        lidah.rewind()
        lidah.moveTo(x + liuk, y - tinggi)
        lidah.cubicTo(x + lebar * 0.3f, y - tinggi * 0.6f, x + lebar * 1.25f, y - tinggi * 0.3f, x + lebar * 0.75f, y - tinggi * 0.04f)
        lidah.quadTo(x, y + lebar * 0.9f, x - lebar * 0.75f, y - tinggi * 0.04f)
        lidah.cubicTo(x - lebar * 1.25f, y - tinggi * 0.3f, x - lebar * 0.3f, y - tinggi * 0.6f, x + liuk, y - tinggi)
        lidah.close()
        cat.color = warna
        c.drawPath(lidah, cat)
    }
}
