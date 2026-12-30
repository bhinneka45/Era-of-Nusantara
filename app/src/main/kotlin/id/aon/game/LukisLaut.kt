package id.aon.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import id.aon.inti.KameraIso
import id.aon.inti.Peta
import kotlin.math.PI
import kotlin.math.sin

/**
 * Laut yang bergerak di bawah potongan tanah (petak lautnya tembus pandang): warna dasar beralun,
 * dua lapis kilau riak yang hanyut berlawanan, dan buih yang memukul pantai.
 * Teksturnya dibuat oleh tools/buat_laut.py.
 */
class LukisLaut(konteks: Context) {
    private class Lapisan(b: Bitmap, val skala: Float, val lajuX: Float, val lajuY: Float, val cat: Paint) {
        val shader = BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        /** Lebar dan tinggi satu ubin dalam koordinat dunia; hanyutnya berulang di sini. */
        val lebar = b.width * skala
        val tinggi = b.height * skala * PIPIH

        init {
            cat.shader = shader
        }
    }

    private val lapisan: List<Lapisan>
    private val letak = Matrix()
    private val catBuih = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val jalur = Path()

    init {
        fun muat(nama: String) = konteks.assets.open("laut/$nama.webp").use { BitmapFactory.decodeStream(it)!! }
        fun cat(alfa: Int) = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = alfa }
        val kilau = muat("kilau")
        lapisan = listOf(
            Lapisan(muat("dasar"), 2.2f, 7f, 3f, cat(255)),
            Lapisan(kilau, 1.35f, 17f, 6f, cat(200)),
            Lapisan(kilau, 2.3f, -11f, 4f, cat(110)),
        )
    }

    /** Penuhi layar dengan air; koordinatnya ikut kamera. */
    fun gambar(c: Canvas, kamera: KameraIso, milidetik: Long) {
        val zoom = kamera.skala / 64f
        val nolX = kamera.keLayarX(0f, 0f)
        val nolY = kamera.keLayarY(0f, 0f)
        val detik = (milidetik % 3_600_000L) / 1000f
        for (l in lapisan) {
            letak.setScale(l.skala * zoom, l.skala * PIPIH * zoom)
            letak.postTranslate(nolX + (detik * l.lajuX) % l.lebar * zoom, nolY + (detik * l.lajuY) % l.tinggi * zoom)
            l.shader.setLocalMatrix(letak)
            c.drawPaint(l.cat)
        }
    }

    /**
     * Ombak pecah di tepi petak laut (x, y) yang menempel ke darat di sisi [sisi] (urutan xm, xp, ym, yp):
     * garis buih melengkung yang maju ke pantai lalu memudar.
     */
    fun buih(c: Canvas, kamera: KameraIso, x: Int, y: Int, sisi: Int, milidetik: Long) {
        val acak = Peta.acak(x * 7 + sisi, y * 11 + 3)
        for (ke in 0..1) {
            val fase = ((milidetik % PERIODE) / PERIODE.toFloat() + (acak % 100) / 100f + ke * 0.5f) % 1f
            val kuat = sin(PI.toFloat() * fase)
            // Jarak dari tepi darat, dalam petak.
            val o = 0.74f - 0.4f * fase
            val g1 = o + ((acak shr 3) % 9 - 4) * 0.035f
            val g2 = o + ((acak shr 7) % 9 - 4) * 0.035f
            jalur.rewind()
            fun titik(sepanjang: Float, jauh: Float, ke: Int) {
                val px = x + when (sisi) { 0 -> jauh; 1 -> 1f - jauh; else -> sepanjang }
                val py = y + when (sisi) { 2 -> jauh; 3 -> 1f - jauh; else -> sepanjang }
                titikX[ke] = kamera.keLayarX(px, py)
                titikY[ke] = kamera.keLayarY(px, py)
            }
            titik(-0.05f, o, 0)
            titik(0.3f, g1, 1)
            titik(0.7f, g2, 2)
            titik(1.05f, o, 3)
            jalur.moveTo(titikX[0], titikY[0])
            jalur.cubicTo(titikX[1], titikY[1], titikX[2], titikY[2], titikX[3], titikY[3])
            catBuih.color = Color.argb((kuat * 55).toInt(), 190, 236, 232)
            catBuih.strokeWidth = kamera.skala * 0.22f
            c.drawPath(jalur, catBuih)
            catBuih.color = Color.argb((kuat * 165).toInt(), 238, 250, 248)
            catBuih.strokeWidth = kamera.skala * (0.035f + 0.035f * fase)
            c.drawPath(jalur, catBuih)
        }
    }

    private val titikX = FloatArray(4)
    private val titikY = FloatArray(4)

    private companion object {
        /** Ubinnya dipipihkan supaya terlihat terbaring, searah pandangan isometrik. */
        const val PIPIH = 0.62f
        const val PERIODE = 4200L
    }
}
