package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import id.aon.inti.KameraIso
import id.aon.inti.Peta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Burung yang melintas di atas pemandangan beserta bayangannya di tanah: rombongan kuntul putih
 * berbentuk V dan sesekali elang. Hanya hiasan; tidak ikut permainan.
 */
class LukisBurung {
    /** Satu lintasan: dari (x0, y0) ke (x1, y1) dalam koordinat dunia (petak selebar 128). */
    private class Lintasan {
        var giliran = -1L
        var x0 = 0f
        var y0 = 0f
        var x1 = 0f
        var y1 = 0f
        var banyak = 0
        var elang = false
    }

    private val lintasan = Array(2) { Lintasan() }
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bentuk = Path()

    fun gambar(c: Canvas, kamera: KameraIso, milidetik: Long, gelap: Float) {
        // Malam hari burungnya pulang ke sarang.
        if (gelap > 0.5f) return
        val zoom = kamera.skala / 64f
        val nolX = kamera.keLayarX(0f, 0f)
        val nolY = kamera.keLayarY(0f, 0f)
        for ((i, l) in lintasan.withIndex()) {
            val jeda = PERIODE[i]
            val giliran = (milidetik + i * 7000L) / jeda
            if (giliran != l.giliran) rancang(l, giliran, i, c, zoom, nolX, nolY)
            val maju = ((milidetik + i * 7000L) % jeda) / jeda.toFloat()
            val x = l.x0 + (l.x1 - l.x0) * maju
            val y = l.y0 + (l.y1 - l.y0) * maju
            val panjang = kotlin.math.hypot(l.x1 - l.x0, l.y1 - l.y0).coerceAtLeast(1f)
            val ax = (l.x1 - l.x0) / panjang
            val ay = (l.y1 - l.y0) / panjang
            for (n in 0 until l.banyak) {
                // Formasi V: pemimpin di depan, lainnya berselang kiri dan kanan.
                val baris = (n + 1) / 2
                val sisi = if (n % 2 == 0) 1 else -1
                val goyang = sin(milidetik / 900f + n * 1.7f) * 6f
                val bx = nolX + (x - ax * baris * 58f - ay * sisi * baris * 40f + goyang) * zoom
                val by = nolY + (y - ay * baris * 58f + ax * sisi * baris * 40f) * zoom
                val kepak = sin(milidetik / (if (l.elang) 420f else 150f) + n * 0.9f)
                val rentang = (if (l.elang) 46f else 28f) * zoom
                burung(c, bx + 46f * zoom, by + 150f * zoom, ax, ay, rentang * 0.8f, kepak, Color.argb(52, 0, 0, 0), 0)
                val badan = if (l.elang) Color.rgb(84, 52, 30) else Color.rgb(246, 244, 232)
                burung(c, bx, by, ax, ay, rentang, kepak, badan, if (l.elang) Color.rgb(40, 24, 14) else Color.rgb(150, 156, 160))
            }
        }
    }

    /** Lintasan baru melewati daerah yang sedang tampak. */
    private fun rancang(l: Lintasan, giliran: Long, i: Int, c: Canvas, zoom: Float, nolX: Float, nolY: Float) {
        l.giliran = giliran
        val acak = Peta.acak((giliran % 100_000L).toInt(), i * 31 + 5)
        val tengahX = (c.width / 2f - nolX) / zoom
        val tengahY = (c.height * (0.2f + acak % 60 / 100f) - nolY) / zoom
        val arah = acak / 100 % 360 * (PI.toFloat() / 180f)
        val jauh = (c.width + c.height) / zoom * 0.75f
        val dx = cos(arah)
        val dy = sin(arah) * 0.5f
        l.x0 = tengahX - dx * jauh
        l.y0 = tengahY - dy * jauh
        l.x1 = tengahX + dx * jauh
        l.y1 = tengahY + dy * jauh
        l.elang = i == 1
        l.banyak = if (l.elang) 1 else 3 + acak / 7 % 5
    }

    private fun burung(c: Canvas, x: Float, y: Float, ax: Float, ay: Float, r: Float, kepak: Float, warna: Int, ujung: Int) {
        // Badan searah terbang; sayap melintang (dipipihkan karena dilihat miring), naik turun bersama.
        val sx = -ay
        val sy = ax * 0.5f
        val angkat = kepak * r * 0.6f
        fun px(depan: Float, samping: Float) = x + ax * depan * r + sx * samping * r
        fun py(depan: Float, samping: Float) = y + ay * depan * r + sy * samping * r
        cat.color = warna
        for (s in intArrayOf(-1, 1)) {
            bentuk.rewind()
            bentuk.moveTo(px(0.28f, 0f), py(0.28f, 0f))
            // Tepi depan melengkung sampai ujung sayap, tepi belakang kembali ke badan.
            bentuk.quadTo(px(0.38f, 0.6f * s), py(0.38f, 0.6f * s) - angkat * 0.9f, px(-0.2f, 1.25f * s), py(-0.2f, 1.25f * s) - angkat)
            bentuk.quadTo(px(-0.42f, 0.5f * s), py(-0.42f, 0.5f * s) - angkat * 0.3f, px(-0.24f, 0f), py(-0.24f, 0f))
            bentuk.close()
            c.drawPath(bentuk, cat)
        }
        cat.style = Paint.Style.STROKE
        cat.strokeCap = Paint.Cap.ROUND
        // Badan, leher, dan kepala.
        cat.strokeWidth = r * 0.26f
        c.drawLine(px(-0.36f, 0f), py(-0.36f, 0f), px(0.25f, 0f), py(0.25f, 0f), cat)
        cat.strokeWidth = r * 0.11f
        c.drawLine(px(0.25f, 0f), py(0.25f, 0f), px(0.68f, 0f), py(0.68f, 0f), cat)
        cat.strokeWidth = r * 0.18f
        c.drawPoint(px(0.7f, 0f), py(0.7f, 0f), cat)
        if (ujung != 0) {
            // Paruh di depan dan kaki yang terjulur di belakang.
            cat.color = ujung
            cat.strokeWidth = r * 0.07f
            c.drawLine(px(0.74f, 0f), py(0.74f, 0f), px(0.94f, 0f), py(0.94f, 0f), cat)
            c.drawLine(px(-0.42f, 0f), py(-0.42f, 0f), px(-0.86f, 0f), py(-0.86f, 0f), cat)
        }
        cat.style = Paint.Style.FILL
    }

    private companion object {
        /** Lama satu lintasan, dalam milidetik: rombongan kuntul, lalu elang. */
        val PERIODE = longArrayOf(17_000L, 31_000L)
    }
}
