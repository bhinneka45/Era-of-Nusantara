package id.aon.game

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import id.aon.inti.KameraIso
import id.aon.inti.SuasanaHari
import kotlin.math.abs

/**
 * Pencahayaan seluruh pemandangan: dunia digambar ke satu lapisan lalu diwarnai menurut jam
 * ([SuasanaHari]), diberi bayangan awan atau kabut, dan tepi layar yang gelap. Malam hari obor dan jendela menerangi sekitarnya. Tombol dan tulisan di
 * atasnya tidak ikut diwarnai.
 */
class LukisSuasana(konteks: Context) {
    private val awan = konteks.assets.open("laut/awan.webp").use { BitmapFactory.decodeStream(it)!! }
    private val catLapisan = Paint()
    private val warna = ColorMatrix()
    private val pengali = ColorMatrix()
    private var jam = -100f
    /** Cahaya saat ini. */
    var suasana = SuasanaHari.pada(6f)
        private set

    private val shaderAwan = BitmapShader(awan, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    private val catAwan = Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = shaderAwan }
    private val catKabut = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = shaderAwan
        colorFilter = PorterDuffColorFilter(Color.rgb(214, 214, 232), PorterDuff.Mode.SRC_IN)
    }
    private val letak = Matrix()
    private val catTepi = Paint()
    private val catCahaya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        shader = RadialGradient(
            0f, 0f, 1f, intArrayOf(Color.argb(255, 255, 160, 66), Color.argb(120, 220, 112, 36), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
        )
    }
    private var lebar = 0
    private var tinggi = 0

    /** Hanya Android 13 ke atas; selebihnya warna diolah [ColorMatrix] dan cahaya ditempel sebagai lingkaran. */
    private val pengolah = if (Build.VERSION.SDK_INT >= 33) PengolahWarna.buat() else null
    /** Bingkai ini direkam untuk shader, bukan digambar ke lapisan. */
    private var direkam = false
    private var lapisan = 0
    /** Cahaya bingkai ini: x, y, jari-jari, kekuatan (0 = kosong). */
    private val lampu = FloatArray(PengolahWarna.LAMPU * 4)
    private val kuatLampu = FloatArray(PengolahWarna.LAMPU)
    private var banyakLampu = 0

    /** Mulai lapisan dunia; dunia digambar ke kanvas yang dikembalikan, lalu ditutup [akhiri]. */
    fun awali(c: Canvas, waktu: Float): Canvas {
        val kini = SuasanaHari.jam(waktu)
        // Disusun ulang hanya bila jamnya sudah bergeser.
        if (abs(kini - jam) > 0.02f || c.width != lebar || c.height != tinggi) {
            jam = kini
            suasana = SuasanaHari.pada(kini)
            siapkan(c.width, c.height)
        }
        banyakLampu = 0
        lampu.fill(0f)
        // Perekaman hanya bisa ditampilkan kanvas yang dipercepat perangkat keras.
        direkam = pengolah != null && c.isHardwareAccelerated
        if (direkam && Build.VERSION.SDK_INT >= 33) return pengolah!!.rekam(c.width, c.height)
        lapisan = c.saveLayer(null, catLapisan)
        return c
    }

    /**
     * Awan, kabut, dan tepi gelap di atas [dunia], lalu tampilkan ke [layar] dengan warna dan cahaya
     * menurut jam. Cahaya dicatat [cahaya] sebelumnya.
     */
    fun akhiri(layar: Canvas, dunia: Canvas, kamera: KameraIso, milidetik: Long) {
        val s = suasana
        val c = dunia
        // Awan membayangi siang hari, kabut mengambang di pagi hari.
        hanyutkan(kamera, milidetik, SKALA_AWAN, 34f, 12f)
        catAwan.alpha = (255 * (1f - s.malam)).toInt()
        c.drawPaint(catAwan)
        if (s.kabut > 0.02f) {
            hanyutkan(kamera, milidetik, SKALA_AWAN * 0.6f, -16f, 5f)
            catKabut.alpha = (255 * s.kabut).toInt()
            // Alfa bayangan awan tipis, jadi ditumpuk supaya kabutnya terasa.
            c.drawPaint(catKabut)
            c.drawPaint(catKabut)
        }
        c.drawPaint(catTepi)
        if (direkam && Build.VERSION.SDK_INT >= 33) {
            pengolah!!.gambar(layar, s, lampu)
            return
        }
        c.restoreToCount(lapisan)
        for (i in 0 until banyakLampu) lingkaran(layar, lampu[i * 4], lampu[i * 4 + 1], lampu[i * 4 + 2], kuatLampu[i])
    }

    /**
     * Catat cahaya hangat di tanah, berpusat di (x, y) layar; dipakai [akhiri]. Bila penuh, yang dicatat
     * belakangan diabaikan.
     */
    fun cahaya(x: Float, y: Float, jari: Float, kuat: Float) {
        if (banyakLampu >= PengolahWarna.LAMPU || kuat * suasana.malam < 0.016f) return
        if (x < -jari || x > lebar + jari || y < -jari || y > tinggi + jari) return
        val i = banyakLampu++
        kuatLampu[i] = kuat
        lampu[i * 4] = x
        lampu[i * 4 + 1] = y
        // Shader memunculkan warna asli, jadi jangkauannya dibuat sedikit lebih lebar dan lebih kuat.
        lampu[i * 4 + 2] = if (direkam) jari * 1.2f else jari
        lampu[i * 4 + 3] = (kuat * 2.5f).coerceAtMost(1f)
    }

    private fun lingkaran(c: Canvas, x: Float, y: Float, jari: Float, kuat: Float) {
        catCahaya.alpha = (255 * kuat * suasana.malam).toInt().coerceIn(0, 255)
        c.save()
        c.translate(x, y)
        // Dipipihkan: cahayanya terbaring di tanah.
        c.scale(jari, jari * 0.6f)
        c.drawCircle(0f, 0f, 1f, catCahaya)
        c.restore()
    }

    private fun hanyutkan(kamera: KameraIso, milidetik: Long, skala: Float, lajuX: Float, lajuY: Float) {
        val zoom = kamera.skala / 64f
        val ubin = awan.width * skala
        val detik = (milidetik % 3_600_000L) / 1000f
        letak.setScale(skala * zoom, skala * zoom * 0.6f)
        letak.postTranslate(
            kamera.keLayarX(0f, 0f) + (detik * lajuX) % ubin * zoom,
            kamera.keLayarY(0f, 0f) + (detik * lajuY) % (ubin * 0.6f) * zoom,
        )
        shaderAwan.setLocalMatrix(letak)
    }

    private fun siapkan(l: Int, t: Int) {
        lebar = l
        tinggi = t
        val s = suasana
        // Urutannya: pengali warna, kepekatan, lalu kontras di sekitar nada tengah.
        warna.setScale(s.merah, s.hijau, s.biru, 1f)
        pengali.setSaturation(s.pekat)
        warna.postConcat(pengali)
        val k = s.kontras
        val g = 255f * TENGAH * (1f - k)
        pengali.set(floatArrayOf(k, 0f, 0f, 0f, g, 0f, k, 0f, 0f, g, 0f, 0f, k, 0f, g, 0f, 0f, 0f, 1f, 0f))
        warna.postConcat(pengali)
        catLapisan.colorFilter = ColorMatrixColorFilter(warna)

        catTepi.shader = RadialGradient(
            l / 2f, t / 2f, maxOf(l, t) * 0.72f,
            intArrayOf(Color.TRANSPARENT, Color.argb(40 + (50 * s.malam).toInt(), 0, 0, 8)), floatArrayOf(0.5f, 1f), Shader.TileMode.CLAMP,
        )
    }

    private companion object {
        /** Titik tengah kontras. */
        const val TENGAH = 0.45f
        /** Satu ubin awan 512 piksel selebar sekian petak dunia. */
        const val SKALA_AWAN = 5f
    }
}
