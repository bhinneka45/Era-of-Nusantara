package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

/** Warna dan bentuk bersama seluruh antarmuka: kayu gelap berbingkai emas. */
object Gaya {
    val PANEL = Color.argb(226, 36, 26, 18)
    val DASAR = Color.rgb(36, 26, 18)
    val BINGKAI = Color.rgb(140, 108, 56)
    val EMAS = Color.rgb(233, 196, 106)
    val TEKS = Color.rgb(246, 238, 220)
    val REDUP = Color.rgb(178, 164, 140)
    val UTAMA = Color.rgb(158, 66, 42)
    val TOMBOL = Color.rgb(78, 58, 38)
    val MATI = Color.argb(210, 62, 56, 50)
    val KITA = Color.rgb(86, 180, 240)
    val LAWAN = Color.rgb(232, 84, 66)
    /** Tulisan di atas lembar lontar. */
    val TINTA = Color.rgb(56, 36, 18)
    val TINTA_REDUP = Color.rgb(116, 88, 54)
    val TINTA_BATA = Color.rgb(134, 46, 26)

    fun panel(c: Canvas, cat: Paint, r: RectF, sudut: Float, dp: Float, isi: Int = PANEL, bingkai: Int = BINGKAI) {
        cat.style = Paint.Style.FILL
        cat.color = isi
        c.drawRoundRect(r, sudut, sudut, cat)
        cat.style = Paint.Style.STROKE
        cat.strokeWidth = dp
        cat.color = bingkai
        c.drawRoundRect(r, sudut, sudut, cat)
        cat.style = Paint.Style.FILL
    }
}
