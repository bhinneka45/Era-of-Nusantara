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
import android.graphics.RadialGradient
import android.graphics.Shader
import id.aon.inti.KameraIso
import id.aon.inti.SuasanaHari

/**
 * Pewarnaan seluruh pemandangan: dunia digambar ke satu lapisan lalu diwarnai menurut jam
 * ([SuasanaHari]), diberi bayangan awan yang lewat, cahaya matahari dari barat laut, dan tepi layar
 * yang sedikit gelap. Tombol dan tulisan di atasnya tidak ikut diwarnai.
 */
class LukisSuasana(konteks: Context) {
    private val awan = konteks.assets.open("laut/awan.webp").use { BitmapFactory.decodeStream(it)!! }
    private val catLapisan = Paint()
    private val warna = ColorMatrix()
    private val pengali = ColorMatrix()
    private var jamTerpasang = -1f

    private val shaderAwan = BitmapShader(awan, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    private val catAwan = Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = shaderAwan }
    private val letak = Matrix()
    private val catCahaya = Paint()
    private val catTepi = Paint()
    private var lebar = 0
    private var tinggi = 0

    /** Mulai lapisan dunia; hasilnya diberikan lagi ke [akhiri]. */
    fun awali(c: Canvas, waktu: Float): Int {
        // Disusun ulang hanya bila jamnya sudah bergeser.
        val jam = SuasanaHari.jam(waktu)
        if (kotlin.math.abs(jam - jamTerpasang) > 0.05f) {
            jamTerpasang = jam
            val s = SuasanaHari.pada(jam)
            warna.setSaturation(s.pekat)
            // Sedikit kontras supaya bayangan dan sorotnya terasa.
            val k = KONTRAS
            val g = 128f * (1f - k)
            pengali.set(
                floatArrayOf(
                    s.merah * k, 0f, 0f, 0f, g,
                    0f, s.hijau * k, 0f, 0f, g,
                    0f, 0f, s.biru * k, 0f, g,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            warna.postConcat(pengali)
            catLapisan.colorFilter = ColorMatrixColorFilter(warna)
        }
        return c.saveLayer(null, catLapisan)
    }

    /** Awan dan cahaya di atas dunia, lalu tutup lapisannya. [gelap] 0..1 dari permainan. */
    fun akhiri(c: Canvas, lapisan: Int, kamera: KameraIso, milidetik: Long, gelap: Float) {
        val l = c.width
        val t = c.height
        if (l != lebar || t != tinggi) siapkan(l, t)
        val terang = 1f - gelap
        if (terang > 0f) {
            // Awan hanyut pelan, menempel pada tanah.
            val zoom = kamera.skala / 64f
            val ubin = awan.width * SKALA_AWAN
            val hanyut = (milidetik % 3_600_000L) / 1000f
            letak.setScale(SKALA_AWAN * zoom, SKALA_AWAN * zoom * 0.6f)
            letak.postTranslate(
                kamera.keLayarX(0f, 0f) + (hanyut * 34f) % ubin * zoom,
                kamera.keLayarY(0f, 0f) + (hanyut * 12f) % (ubin * 0.6f) * zoom,
            )
            shaderAwan.setLocalMatrix(letak)
            catAwan.alpha = (255 * terang).toInt()
            c.drawPaint(catAwan)
            catCahaya.alpha = (255 * terang).toInt()
            c.drawPaint(catCahaya)
        }
        c.drawPaint(catTepi)
        c.restoreToCount(lapisan)
    }

    private fun siapkan(l: Int, t: Int) {
        lebar = l
        tinggi = t
        catCahaya.shader = LinearGradient(
            0f, 0f, l.toFloat(), t.toFloat(),
            intArrayOf(Color.argb(38, 255, 222, 150), Color.TRANSPARENT, Color.argb(34, 10, 24, 56)),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP,
        )
        catTepi.shader = RadialGradient(
            l / 2f, t / 2f, maxOf(l, t) * 0.72f,
            intArrayOf(Color.TRANSPARENT, Color.argb(84, 0, 0, 0)), floatArrayOf(0.55f, 1f), Shader.TileMode.CLAMP,
        )
    }

    private companion object {
        const val KONTRAS = 1.07f
        /** Satu ubin awan 512 piksel selebar sekian petak dunia. */
        const val SKALA_AWAN = 5f
    }
}
