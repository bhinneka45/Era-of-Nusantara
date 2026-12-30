package id.aon.game

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kamera
import id.aon.inti.Peta
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Yang bergerak dan berdiri di atas peta halaman awal: jung yang berlayar, bangunan pusat tiap kerajaan,
 * asap gunung api, kilau air, awan beserta bayangannya, dan burung. Hanya hiasan, tidak memengaruhi permainan.
 */
class BerandaHidup(private val aset: AssetManager, private val dp: Float) {
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    /** Khusus gambar: tidak ikut pudar oleh warna tembus pandang yang dipakai [cat]. */
    private val catGambar = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val catAwan = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val kotak = RectF()
    private val garis = Path()

    private fun muat(nama: String, perkecil: Int = 1) = aset.open("gambar/$nama.webp").use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = perkecil })!!
    }

    private val candi = DaftarKerajaan.semua.associate { it.kode to muat("candi_${it.kode}", 4) }
    private val jung = listOf("sriwijaya", "melayu").map { rupa -> Array(8) { muat("jung_${rupa}_1_$it", 4) } }
    private val awan = muat("awan")
    private val bayangan = PorterDuffColorFilter(Color.rgb(6, 24, 40), PorterDuff.Mode.SRC_IN)

    private val abu = PorterDuffColorFilter(Color.rgb(214, 208, 200), PorterDuff.Mode.SRC_IN)

    /** Jalur pelayaran (bujur, lintang), dilayari bolak-balik. */
    private class Jalur(vararg t: Float) {
        val x = FloatArray(t.size / 2) { Peta.keX(t[it * 2]) }
        val y = FloatArray(t.size / 2) { Peta.keY(t[it * 2 + 1]) }
        val panjang = (1 until x.size).sumOf { hypot(x[it] - x[it - 1], y[it] - y[it - 1]).toDouble() }.toFloat()
    }

    private val jalur = listOf(
        Jalur(96.3f, 6.4f, 98.8f, 4.9f, 100.4f, 3.4f, 101.2f, 2.6f),
        Jalur(107.4f, -4.6f, 110.0f, -5.2f, 113.0f, -6.2f, 116.0f, -6.1f, 118.4f, -6.6f),
        Jalur(117.6f, -5.0f, 117.9f, -3.2f, 118.4f, -1.4f, 119.3f, 0.6f, 119.6f, 2.4f, 123.6f, 3.0f),
        Jalur(124.6f, -6.7f, 126.4f, -6.0f, 129.2f, -5.0f, 131.6f, -6.0f),
        Jalur(103.0f, -7.0f, 106.6f, -8.8f, 110.8f, -9.6f, 115.0f, -10.0f),
        Jalur(106.2f, 0.7f, 107.4f, 2.2f, 108.4f, 3.2f, 110.8f, 4.6f),
    )

    /** Gunung api yang berasap (bujur, lintang): Sinabung, Kerinci, Krakatau, Merapi, Semeru, Lewotobi, Lokon, Gamalama. */
    private val asap = floatArrayOf(
        98.39f, 3.17f, 101.26f, -1.70f, 105.42f, -6.10f, 110.45f, -7.54f,
        112.92f, -8.11f, 122.77f, -8.54f, 124.79f, 1.36f, 127.33f, 0.81f,
    )

    private fun besar(kamera: Kamera) = (kamera.skala / (18 * dp)).coerceIn(0.45f, 1.35f)

    private fun tampak(c: Canvas, x: Float, y: Float, tepi: Float) = x > -tepi && x < c.width + tepi && y > -tepi && y < c.height + tepi

    /** Segala yang menempel di permukaan: kilau air, jung, dan asap. */
    fun bawah(c: Canvas, kamera: Kamera, peta: Peta, lukisan: Bitmap, jam: Long) {
        kilau(c, kamera, peta, lukisan, jam)
        for ((i, j) in jalur.withIndex()) kapal(c, kamera, j, i, jam)
        asapGunung(c, kamera, jam)
    }

    private fun kilau(c: Canvas, kamera: Kamera, peta: Peta, lukisan: Bitmap, jam: Long) {
        val x0 = kamera.kePetaX(0f).toInt().coerceAtLeast(1)
        val x1 = kamera.kePetaX(c.width.toFloat()).toInt().coerceAtMost(peta.lebar - 2)
        val y0 = kamera.kePetaY(0f).toInt().coerceAtLeast(0)
        val y1 = kamera.kePetaY(c.height.toFloat()).toInt().coerceAtMost(peta.tinggi - 1)
        cat.style = Paint.Style.STROKE
        cat.strokeCap = Paint.Cap.ROUND
        cat.strokeWidth = 1.2f * dp
        for (y in y0..y1) for (x in x0..x1) {
            val acak = Peta.acak(x + 3, y + 5)
            if (acak % 11 != 0 || !laut(lukisan, peta, x + (acak % 90) / 100f, y + 0.5f)) continue
            val denyut = ((jam / 12 + acak % 997) % 260) / 260f
            val terang = sin(denyut * PI).toFloat()
            cat.color = Color.argb((110 * terang * terang * terang).toInt(), 220, 246, 250)
            val px = kamera.keLayarX(x + (acak % 90) / 100f)
            val py = kamera.keLayarY(y + 0.5f)
            val l = kamera.skala * 0.28f * terang
            c.drawLine(px - l, py, px + l, py, cat)
        }
        cat.style = Paint.Style.FILL
    }

    private fun laut(lukisan: Bitmap, peta: Peta, x: Float, y: Float): Boolean {
        val w = lukisan.getPixel(
            (x / peta.lebar * lukisan.width).toInt().coerceIn(0, lukisan.width - 1),
            (y / peta.tinggi * lukisan.height).toInt().coerceIn(0, lukisan.height - 1),
        )
        return Color.blue(w) > Color.green(w) && Color.blue(w) > Color.red(w) + 30
    }

    private fun kapal(c: Canvas, kamera: Kamera, j: Jalur, nomor: Int, jam: Long) {
        // Pergi dan pulang: jarak tempuh berupa gelombang segitiga sepanjang jalur.
        val tempuh = (jam / 1000.0 * 0.32 + nomor * 7.3) % (2.0 * j.panjang)
        val pulang = tempuh > j.panjang
        var sisa = (if (pulang) 2.0 * j.panjang - tempuh else tempuh).toFloat()
        var i = 1
        while (i < j.x.size - 1) {
            val ruas = hypot(j.x[i] - j.x[i - 1], j.y[i] - j.y[i - 1])
            if (sisa <= ruas) break
            sisa -= ruas
            i++
        }
        val ruas = hypot(j.x[i] - j.x[i - 1], j.y[i] - j.y[i - 1])
        val t = (sisa / ruas).coerceIn(0f, 1f)
        val x = kamera.keLayarX(j.x[i - 1] + (j.x[i] - j.x[i - 1]) * t)
        val y = kamera.keLayarY(j.y[i - 1] + (j.y[i] - j.y[i - 1]) * t)
        val s = besar(kamera)
        if (!tampak(c, x, y, 80 * dp)) return
        var dx = j.x[i] - j.x[i - 1]
        var dy = (j.y[i] - j.y[i - 1]) * Kamera.MIRING
        if (pulang) {
            dx = -dx
            dy = -dy
        }
        // Gambar 7 menghadap timur, lalu tiap nomor berikutnya berputar 45 derajat searah jarum jam.
        val arah = (((atan2(dy, dx) / (PI.toFloat() / 4)).roundToInt() + 7) % 8 + 8) % 8
        val d = hypot(dx, dy)
        val ux = dx / d
        val uy = dy / d
        // Jejak buih di belakang buritan.
        cat.style = Paint.Style.STROKE
        cat.strokeCap = Paint.Cap.ROUND
        for (k in 1..4) {
            val jauh = (10 + k * 9) * dp * s
            val lebar = (2 + k * 3) * dp * s
            cat.strokeWidth = (2.4f - k * 0.4f) * dp
            cat.color = Color.argb(120 - k * 24, 224, 244, 244)
            c.drawLine(x - ux * jauh - uy * lebar, y - uy * jauh + ux * lebar * 0.6f, x - ux * (jauh - 6 * dp) - uy * lebar * 0.7f, y - uy * (jauh - 6 * dp) + ux * lebar * 0.4f, cat)
            c.drawLine(x - ux * jauh + uy * lebar, y - uy * jauh - ux * lebar * 0.6f, x - ux * (jauh - 6 * dp) + uy * lebar * 0.7f, y - uy * (jauh - 6 * dp) - ux * lebar * 0.4f, cat)
        }
        cat.style = Paint.Style.FILL
        val gambar = jung[nomor % 2][arah]
        val l = 46 * dp * s
        val tinggi = l * gambar.height / gambar.width
        val ayun = sin(jam / 420.0 + nomor).toFloat() * 1.2f * dp
        // Titik kaki gambar jung ada di (290, 372) dari 580 x 540.
        kotak.set(x - l * 0.5f, y - tinggi * 0.689f + ayun, x + l * 0.5f, y + tinggi * 0.311f + ayun)
        c.drawBitmap(gambar, null, kotak, catGambar)
    }

    private fun asapGunung(c: Canvas, kamera: Kamera, jam: Long) {
        val s = besar(kamera)
        for (g in asap.indices step 2) {
            val x = kamera.keLayarX(Peta.keX(asap[g]))
            val y = kamera.keLayarY(Peta.keY(asap[g + 1]))
            if (!tampak(c, x, y, 90 * dp)) continue
            for (k in 0 until 7) {
                val umur = ((jam + k * 640 + g * 310) % 4480) / 4480f
                // Gumpalan lembut dari gambar awan, makin besar dan makin tipis.
                catAwan.colorFilter = abu
                catAwan.alpha = (210 * (1 - umur) * (umur * 5).coerceAtMost(1f)).toInt()
                val px = x + umur * umur * 34 * dp * s
                val py = y - umur * 42 * dp * s
                val r = (5 + umur * 15) * dp * s
                kotak.set(px - r, py - r * 0.8f, px + r, py + r * 0.8f)
                c.drawBitmap(awan, null, kotak, catAwan)
            }
        }
    }

    /** Bangunan pusat kerajaan sebagai penanda kota; titik kakinya (360, 640) dari 720 x 840. */
    fun kota(c: Canvas, x: Float, y: Float, kode: String, kamera: Kamera, dipilih: Boolean, jam: Long) {
        val gambar: Bitmap = candi[kode] ?: return
        val l = 58 * dp * besar(kamera)
        if (!tampak(c, x, y, l)) return
        val tinggi = l * gambar.height / gambar.width
        if (dipilih) {
            val denyut = (jam % 1400) / 1400f
            cat.style = Paint.Style.STROKE
            cat.strokeWidth = 2.5f * dp
            for (d in floatArrayOf(denyut, (denyut + 0.5f) % 1f)) {
                cat.color = Color.argb((235 * (1 - d)).toInt(), 255, 216, 96)
                val r = l * (0.35f + d * 0.45f)
                c.drawOval(x - r, y - r * 0.55f, x + r, y + r * 0.55f, cat)
            }
            cat.style = Paint.Style.FILL
        }
        kotak.set(x - l * 0.5f, y - tinggi * 0.762f, x + l * 0.5f, y + tinggi * 0.238f)
        c.drawBitmap(gambar, null, kotak, catGambar)
    }

    /** Bayangan awan, awannya, dan burung: semua di atas peta. */
    fun atas(c: Canvas, kamera: Kamera, peta: Peta, jam: Long) {
        val lebar = peta.lebar + 40f
        for (i in 0 until 9) {
            val acak = Peta.acak(i + 11, i * 7 + 2)
            val x = ((acak % 1000) / 1000f * lebar + jam / 1000f * (0.35f + i % 3 * 0.12f)) % lebar - 20f
            val y = (i * 8.6f + acak % 7) % peta.tinggi
            val l = (13 + acak % 9) * kamera.skala
            val t = l * awan.height / awan.width
            val px = kamera.keLayarX(x)
            val py = kamera.keLayarY(y)
            if (!tampak(c, px, py, l * 1.5f)) continue
            catAwan.colorFilter = bayangan
            catAwan.alpha = 52
            kotak.set(px - l / 2 + 3 * kamera.skala, py - t / 2 + 3 * kamera.skala, px + l / 2 + 3 * kamera.skala, py + t / 2 + 3 * kamera.skala)
            c.drawBitmap(awan, null, kotak, catAwan)
            catAwan.colorFilter = null
            catAwan.alpha = 60
            kotak.set(px - l / 2, py - t / 2, px + l / 2, py + t / 2)
            c.drawBitmap(awan, null, kotak, catAwan)
        }
        burung(c, kamera, jam)
    }

    private fun burung(c: Canvas, kamera: Kamera, jam: Long) {
        val pusat = floatArrayOf(58f, 40f, 82f, 58f, 108f, 30f)
        cat.style = Paint.Style.STROKE
        cat.strokeCap = Paint.Cap.ROUND
        cat.strokeWidth = 1.6f * dp
        val s = besar(kamera)
        for (k in pusat.indices step 2) {
            val sudut = jam / 9000.0 + k
            val x = kamera.keLayarX(pusat[k] + cos(sudut).toFloat() * 9)
            val y = kamera.keLayarY(pusat[k + 1] + sin(sudut).toFloat() * 6)
            if (!tampak(c, x, y, 90 * dp)) continue
            for (b in 0 until 5) {
                val px = x + (b - 2) * 13 * dp * s
                val py = y + kotlin.math.abs(b - 2) * 8 * dp * s
                val kepak = sin(jam / 130.0 + b * 1.7).toFloat() * 3 * dp * s
                val r = 5 * dp * s
                garis.rewind()
                garis.moveTo(px - r, py - kepak)
                garis.quadTo(px - r * 0.4f, py - r * 0.5f, px, py)
                garis.quadTo(px + r * 0.4f, py - r * 0.5f, px + r, py - kepak)
                cat.color = Color.argb(215, 244, 240, 228)
                c.drawPath(garis, cat)
            }
        }
        cat.style = Paint.Style.FILL
    }
}
