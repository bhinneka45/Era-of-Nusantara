package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import id.aon.inti.Jenazah
import id.aon.inti.JenisUnit
import id.aon.inti.KameraIso
import id.aon.inti.Panah
import id.aon.inti.Permainan
import id.aon.inti.Warga
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Kapal yang oleng di atas ombak, jejak buihnya, asap dan peluru cetbang, dan kapal yang karam. */
class LukisKapal(
    private val kamera: KameraIso, private val gambar: Gambar, private val rupa: (Int) -> Gambar.Rupa,
    /** Menggambar satu sprite dengan kaki di (x, y) peta; pudarnya mengikuti cat yang dipakai layar. */
    private val sprite: (Canvas, Gambar.Sprite, Float, Float, Float) -> Unit,
    private val pudar: (Int) -> Unit,
) {
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

    private fun rupa(w: Warga): Gambar.Sprite {
        val r = rupa(w.pihak)
        val deret = r.kapal.getValue(w.jenis)
        val bingkai = when (w.jenis) {
            JenisUnit.JUNG, JenisUnit.JUNG_PERANG -> if (w.berjalan || w.menyerang) 1 else 0
            JenisUnit.PERAHU -> {
                if (w.bekerja && !w.berjalan) return r.jala[(w.lamaKerja / 0.7f).toInt() % 4][w.arah]
                if (w.berjalan) 1 + (w.tempuh * 7f).toInt() % 8 else 0
            }
            else -> if (w.berjalan) 1 + (w.tempuh * 5f).toInt() % 8 else 0
        }
        return deret[bingkai][w.arah]
    }

    fun gambar(c: Canvas, w: Warga, zoom: Float) {
        if (w.berjalan) jejak(c, w)
        val jam = SystemClock.uptimeMillis()
        val benih = w.id * 1.7f
        val px = kamera.keLayarX(w.x, w.y)
        val py = kamera.keLayarY(w.x, w.y)
        c.save()
        // Perahu kecil lebih mudah diombang-ambingkan daripada jung.
        val ringan = if (w.jenis == JenisUnit.PERAHU) 2.2f else 1.1f
        c.rotate(ringan * sin(jam / 760f + benih), px, py)
        c.translate(0f, kamera.skala * 0.022f * sin(jam / 520f + benih))
        sprite(c, rupa(w), w.x, w.y, zoom)
        c.restore()
    }

    /** Dua garis buih melebar di belakang buritan. */
    private fun jejak(c: Canvas, w: Warga) {
        val sudut = w.arah * SEPERDELAPAN
        val dx = cos(sudut)
        val dy = sin(sudut)
        val setengah = setengahPanjang(w.jenis)
        val sk = kamera.skala
        cat.style = Paint.Style.STROKE
        for (s in intArrayOf(-1, 1)) for (k in 0 until RUAS) {
            // Di tiap ruas makin jauh, makin lebar, dan makin samar.
            fun x(t: Float) = w.x - dx * (setengah * (0.55f + t)) - s * dy * (0.1f + 0.34f * t) * setengah
            fun y(t: Float) = w.y - dy * (setengah * (0.55f + t)) + s * dx * (0.1f + 0.34f * t) * setengah
            val a = k * PANJANG_RUAS
            val b = a + PANJANG_RUAS * 0.92f
            cat.color = Color.argb(150 - k * 150 / RUAS, 226, 244, 246)
            cat.strokeWidth = sk * (0.075f - 0.009f * k)
            c.drawLine(kamera.keLayarX(x(a), y(a)), kamera.keLayarY(x(a), y(a)), kamera.keLayarX(x(b), y(b)), kamera.keLayarY(x(b), y(b)), cat)
        }
        cat.style = Paint.Style.FILL
    }

    /** Kilat dan asap di haluan sesaat sesudah cetbang ditembakkan; digambar di atas semua kapal. */
    fun asap(c: Canvas, w: Warga) {
        if (w.jenis != JenisUnit.JUNG_PERANG || !w.menyerang) return
        val f = w.faseSerang / 0.4f
        if (f >= 1f) return
        val sudut = w.arah * SEPERDELAPAN
        val sk = kamera.skala
        val x = w.x + cos(sudut) * 1.35f
        val y = w.y + sin(sudut) * 1.35f
        val px = kamera.keLayarX(x, y)
        val py = kamera.keLayarY(x, y) - sk * 0.6f
        if (f < 0.12f) {
            cat.color = Color.rgb(255, 214, 110)
            c.drawCircle(px, py, sk * 0.17f, cat)
            cat.color = Color.rgb(255, 250, 222)
            c.drawCircle(px, py, sk * 0.08f, cat)
        }
        for (i in 0 until 5) {
            val a = i * 1.26f
            val r = sk * (0.09f + 0.2f * f) * (1f - 0.1f * i)
            cat.color = Color.argb((165 * (1f - f)).toInt(), 226, 224, 218)
            c.drawCircle(px + cos(a) * sk * 0.2f * f, py + sin(a) * sk * 0.1f * f - sk * 0.35f * f, r, cat)
        }
    }

    /** Peluru batu cetbang melambung dengan ekor asap, lalu memercik di sasarannya. */
    fun peluru(c: Canvas, p: Panah) {
        val sk = kamera.skala
        val lengkung = minOf(1.4f, hypot(p.x1 - p.x0, p.y1 - p.y0) * 0.2f)
        fun x(f: Float) = kamera.keLayarX(p.x0 + (p.x1 - p.x0) * f, p.y0 + (p.y1 - p.y0) * f)
        fun tanah(f: Float) = kamera.keLayarY(p.x0 + (p.x1 - p.x0) * f, p.y0 + (p.y1 - p.y0) * f)
        fun y(f: Float) = tanah(f) - sk * (0.6f - 0.4f * f + lengkung * 4 * f * (1 - f))
        val f = p.fase
        cat.color = Color.argb(70, 0, 0, 0)
        c.drawOval(x(f) - sk * 0.1f, tanah(f) - sk * 0.045f, x(f) + sk * 0.1f, tanah(f) + sk * 0.045f, cat)
        for (k in 5 downTo 1) {
            val g = f - k * 0.035f
            if (g <= 0f) continue
            cat.color = Color.argb(110 - k * 18, 214, 212, 206)
            c.drawCircle(x(g), y(g), sk * (0.05f + 0.012f * k), cat)
        }
        cat.color = Color.rgb(38, 34, 32)
        c.drawCircle(x(f), y(f), maxOf(sk * 0.085f, 2.5f), cat)
        cat.color = Color.rgb(132, 126, 120)
        c.drawCircle(x(f) - sk * 0.025f, y(f) - sk * 0.03f, sk * 0.028f, cat)
        if (f > 0.92f) {
            val t = (f - 0.92f) / 0.08f
            cat.color = Color.argb((210 * (1f - t * 0.5f)).toInt(), 255, 196, 96)
            c.drawCircle(x(1f), y(1f), sk * (0.12f + 0.3f * t), cat)
        }
    }

    /** Tempuling bambu melesat dari haluan peledang; talinya terulur sampai ke perahunya. */
    fun tempuling(c: Canvas, p: Panah) {
        val sk = kamera.skala
        fun x(f: Float) = kamera.keLayarX(p.x0 + (p.x1 - p.x0) * f, p.y0 + (p.y1 - p.y0) * f)
        fun y(f: Float) = kamera.keLayarY(p.x0 + (p.x1 - p.x0) * f, p.y0 + (p.y1 - p.y0) * f) - sk * (0.75f - 0.45f * f + 0.9f * f * (1 - f))
        val f = p.fase
        cat.style = Paint.Style.STROKE
        cat.color = Color.rgb(206, 180, 122)
        cat.strokeWidth = maxOf(sk * 0.022f, 1f)
        // Tali yang belum tegang melengkung ke bawah.
        for (k in 0 until 8) {
            val a = f * k / 8
            val b = f * (k + 1) / 8
            fun kendur(t: Float) = sk * 0.35f * (t / f.coerceAtLeast(0.01f)).let { it * (1 - it) }
            c.drawLine(x(a), y(a) + kendur(a), x(b), y(b) + kendur(b), cat)
        }
        val dx = x(f) - x(f - 0.05f)
        val dy = y(f) - y(f - 0.05f)
        val n = sk * 0.62f / hypot(dx, dy).coerceAtLeast(0.01f)
        cat.strokeWidth = maxOf(sk * 0.05f, 2f)
        cat.color = Color.rgb(160, 124, 66)
        c.drawLine(x(f) - dx * n, y(f) - dy * n, x(f), y(f), cat)
        cat.color = Color.rgb(224, 228, 236)
        c.drawLine(x(f) - dx * n * 0.2f, y(f) - dy * n * 0.2f, x(f), y(f), cat)
        cat.style = Paint.Style.FILL
    }

    /** Kapal karam: miring, tenggelam pelan sampai di bawah permukaan, menyisakan gelembung dan riak. */
    fun karam(c: Canvas, j: Jenazah, zoom: Float) {
        val lama = Permainan.DETIK_JENAZAH - j.sisa
        val f = (lama / DETIK_KARAM).coerceIn(0f, 1f)
        val sk = kamera.skala
        val px = kamera.keLayarX(j.x, j.y)
        val py = kamera.keLayarY(j.x, j.y)
        val besar = setengahPanjang(j.jenis)
        if (f < 1f) {
            val s = rupa(j.pihak).kapal.getValue(j.jenis)[0][j.arah]
            c.save()
            // Yang di bawah permukaan air tidak tampak.
            c.clipRect(px - sk * 5, py - sk * 6, px + sk * 5, py + sk * (0.55f - 0.35f * f) * besar)
            c.translate(0f, sk * 2.6f * besar * f * f)
            c.rotate((if (j.arah in 2..5) -1 else 1) * 34f * f, px, py)
            pudar((255 * (1f - f * f * 0.7f)).toInt())
            sprite(c, s, j.x, j.y, zoom)
            pudar(255)
            c.restore()
        }
        cat.style = Paint.Style.STROKE
        cat.strokeWidth = sk * 0.035f
        for (k in 0 until 3) {
            val t = (lama * 0.45f + k / 3f) % 1f
            val terang = (170 * (1f - t) * (j.sisa / 2f).coerceIn(0f, 1f)).toInt()
            cat.color = Color.argb(terang, 230, 246, 248)
            val r = sk * besar * (0.3f + 1.1f * t)
            c.drawOval(px - r, py - r * 0.5f, px + r, py + r * 0.5f, cat)
        }
        cat.style = Paint.Style.FILL
        for (k in 0 until 6) {
            val t = (lama * 0.8f + k * 0.37f) % 1f
            cat.color = Color.argb((190 * (1f - t) * (j.sisa / 2f).coerceIn(0f, 1f)).toInt(), 236, 250, 252)
            c.drawCircle(px + sin(k * 2.4f) * sk * 0.5f * besar, py + cos(k * 1.9f) * sk * 0.2f * besar - sk * 0.12f * t, sk * 0.045f * (1f - t * 0.5f), cat)
        }
    }

    fun ikan(c: Canvas, x: Int, y: Int, acak: Int, zoom: Float) {
        val s = gambar.ikan[acak / 100 % gambar.ikan.size]
        sprite(c, s[((SystemClock.uptimeMillis() / 210 + acak) % s.size).toInt()], x + 0.5f, y + 0.5f, zoom)
    }

    companion object {
        private const val SEPERDELAPAN = (Math.PI / 4).toFloat()
        private const val RUAS = 5
        private const val PANJANG_RUAS = 0.32f
        private const val DETIK_KARAM = 5f

        /** Setengah panjang kapal, dalam petak. */
        fun setengahPanjang(j: JenisUnit) = when (j) {
            JenisUnit.PERAHU -> 0.62f
            JenisUnit.LANCARAN -> 1.15f
            JenisUnit.PELEDANG -> 1.1f
            JenisUnit.JUNG -> 1.25f
            else -> 1.38f
        }

        /** Setengah lebar lingkaran pilihan, tinggi puncak tiang, dan tengah badan, dalam setengah lebar petak di layar. */
        fun lebarTapak(j: JenisUnit) = setengahPanjang(j) * 1.05f
        fun tinggi(j: JenisUnit) = when (j) {
            JenisUnit.PERAHU -> 0.75f
            JenisUnit.LANCARAN, JenisUnit.PELEDANG -> 1.75f
            JenisUnit.KORA_KORA -> 1.85f
            JenisUnit.JUNG -> 2.2f
            else -> 2.4f
        }
        fun tengah(j: JenisUnit) = if (j == JenisUnit.PERAHU) 0.2f else 0.55f
    }
}
