package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.sin

/**
 * Riak air bergerak: garis-garis pendek yang timbul, bergeser, lalu hilang. Titik dikumpulkan
 * dulu menurut terangnya, sehingga seluruh air cukup digambar dengan beberapa panggilan.
 */
class Riak(dp: Float) {
    private val terang = 4
    private val titik = Array(terang) { FloatArray(4 * 512) }
    private val isi = IntArray(terang)
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 1.5f * dp
        strokeCap = Paint.Cap.ROUND
    }

    /**
     * Satu riak berpusat di (x, y) layar. [acak] membedakan irama tiap petak, [milidetik] jam
     * animasi, [panjang] setengah panjang garis, [geser] jarak tempuhnya selama tampak.
     */
    fun tambah(x: Float, y: Float, acak: Int, milidetik: Long, panjang: Float, geser: Float) {
        val fase = ((milidetik % PERIODE) / PERIODE.toFloat() + (acak % 100) / 100f) % 1f
        val kuat = sin(PI.toFloat() * fase)
        val k = (kuat * terang).toInt().coerceIn(0, terang - 1)
        val n = isi[k]
        if (n + 4 > titik[k].size) return
        val xx = x + (fase - 0.5f) * geser
        val setengah = panjang * (0.5f + 0.5f * kuat)
        val t = titik[k]
        t[n] = xx - setengah; t[n + 1] = y; t[n + 2] = xx + setengah; t[n + 3] = y
        isi[k] = n + 4
    }

    fun gambar(c: Canvas) {
        for (k in 0 until terang) {
            cat.color = Color.argb(30 + 35 * k, 210, 240, 250)
            c.drawLines(titik[k], 0, isi[k], cat)
            isi[k] = 0
        }
    }

    private companion object { const val PERIODE = 2600L }
}
