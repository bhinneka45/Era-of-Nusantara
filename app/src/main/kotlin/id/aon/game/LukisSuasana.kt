package id.aon.game

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import id.aon.inti.KameraIso
import id.aon.inti.SuasanaHari
import kotlin.math.abs

/**
 * Pencahayaan seluruh pemandangan: dunia digambar ke satu lapisan lalu diwarnai menurut jam
 * ([SuasanaHari]), diberi bayangan awan atau kabut, sorot matahari dari arah terbit dan terbenamnya,
 * dan tepi layar yang gelap. Malam hari obor dan jendela menerangi sekitarnya. Tombol dan tulisan di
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
    private val catSorot = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN) }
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

    /** Mulai lapisan dunia; hasilnya diberikan lagi ke [akhiri]. */
    fun awali(c: Canvas, waktu: Float): Int {
        val kini = SuasanaHari.jam(waktu)
        // Disusun ulang hanya bila jamnya sudah bergeser.
        if (abs(kini - jam) > 0.02f || c.width != lebar || c.height != tinggi) {
            jam = kini
            suasana = SuasanaHari.pada(kini)
            siapkan(c.width, c.height)
        }
        return c.saveLayer(null, catLapisan)
    }

    /** Awan, kabut, dan sorot matahari di atas dunia, lalu tutup lapisannya. */
    fun akhiri(c: Canvas, lapisan: Int, kamera: KameraIso, milidetik: Long) {
        val s = suasana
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
        if (catSorot.alpha > 0) c.drawPaint(catSorot)
        c.drawPaint(catTepi)
        c.restoreToCount(lapisan)
    }

    /** Lingkaran cahaya hangat di tanah, berpusat di (x, y) layar; digambar sesudah [akhiri]. */
    fun cahaya(c: Canvas, x: Float, y: Float, jari: Float, kuat: Float) {
        val alfa = (255 * kuat * suasana.malam).toInt().coerceIn(0, 255)
        if (alfa < 4 || x < -jari || x > lebar + jari || y < -jari || y > tinggi + jari) return
        catCahaya.alpha = alfa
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
        warna.setSaturation(s.pekat)
        // Sedikit kontras supaya bayangan dan sorotnya terasa.
        val g = 128f * (1f - KONTRAS)
        pengali.set(
            floatArrayOf(
                s.merah * KONTRAS, 0f, 0f, 0f, g + s.langitMerah,
                0f, s.hijau * KONTRAS, 0f, 0f, g + s.langitHijau,
                0f, 0f, s.biru * KONTRAS, 0f, g + s.langitBiru,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        warna.postConcat(pengali)
        catLapisan.colorFilter = ColorMatrixColorFilter(warna)

        // Matahari terbit di timur (kanan layar) dan terbenam di barat (kiri).
        val maju = ((jam - 6f) / 12f).coerceIn(0f, 1f)
        val asal = l * (1f - maju)
        val sorot = s.sorot
        catSorot.alpha = 255
        catSorot.shader = LinearGradient(
            asal, 0f, l - asal, t * 0.8f,
            intArrayOf(sorot, Color.argb(Color.alpha(sorot) / 3, Color.red(sorot), Color.green(sorot), Color.blue(sorot)), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
        )
        if (Color.alpha(sorot) == 0) catSorot.alpha = 0
        catTepi.shader = RadialGradient(
            l / 2f, t / 2f, maxOf(l, t) * 0.72f,
            intArrayOf(Color.TRANSPARENT, Color.argb(70 + (80 * s.malam).toInt(), 0, 0, 8)), floatArrayOf(0.5f, 1f), Shader.TileMode.CLAMP,
        )
    }

    private companion object {
        const val KONTRAS = 1.07f
        /** Satu ubin awan 512 piksel selebar sekian petak dunia. */
        const val SKALA_AWAN = 5f
    }
}
