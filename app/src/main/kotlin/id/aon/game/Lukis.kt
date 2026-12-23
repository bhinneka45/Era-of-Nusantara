package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import id.aon.inti.Kamera
import id.aon.inti.Medan

/** Alat gambar bersama layar Nusantara dan layar wilayah. */
class Lukis(private val dp: Float) {
    val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    val tulisan = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val bentuk = Path()

    fun warna(m: Medan) = when (m) {
        Medan.LAUT -> Color.rgb(30, 78, 110)
        Medan.PANTAI -> Color.rgb(214, 196, 140)
        Medan.DATARAN -> Color.rgb(112, 160, 76)
        Medan.HUTAN -> Color.rgb(66, 122, 62)
        Medan.GUNUNG -> Color.rgb(122, 112, 92)
        Medan.SUNGAI -> Color.rgb(64, 132, 168)
    }

    fun segitiga(c: Canvas, ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) {
        bentuk.rewind()
        bentuk.moveTo(ax, ay)
        bentuk.lineTo(bx, by)
        bentuk.lineTo(cx, cy)
        bentuk.close()
        c.drawPath(bentuk, cat)
    }

    /** Penanda ibu kota: candi bata dengan papan nama; [utama] diberi lingkaran berdenyut. */
    fun kota(c: Canvas, kamera: Kamera, mx: Float, my: Float, nama: String, utama: Boolean, milidetik: Long) {
        val x = kamera.keLayarX(mx)
        val y = kamera.keLayarY(my)
        val s = (kamera.skala * 1.1f).coerceIn(8 * dp, 22 * dp)
        if (utama) {
            val denyut = (milidetik % 1400) / 1400f
            cat.style = Paint.Style.STROKE
            cat.strokeWidth = 2 * dp
            cat.color = Color.argb((230 * (1 - denyut)).toInt(), 255, 214, 90)
            val r = s * (1f + denyut)
            c.drawOval(x - r, y - r * 0.5f, x + r, y + r * 0.5f, cat)
            cat.style = Paint.Style.FILL
        }
        cat.color = Color.argb(110, 0, 0, 0)
        c.drawOval(x - s * 0.8f, y - s * 0.15f, x + s * 0.9f, y + s * 0.35f, cat)
        // Tiga teras makin kecil ke atas, lalu puncak emas.
        for ((i, lebar) in floatArrayOf(0.65f, 0.47f, 0.3f).withIndex()) {
            val dasar = y + s * 0.1f - i * s * 0.34f
            cat.color = Color.rgb(176 + i * 18, 70 + i * 8, 48)
            c.drawRect(x - s * lebar, dasar - s * 0.34f, x + s * lebar, dasar, cat)
        }
        cat.color = Color.rgb(233, 196, 106)
        segitiga(c, x - s * 0.18f, y - s * 0.9f, x, y - s * 1.35f, x + s * 0.18f, y - s * 0.9f)
        if (kamera.skala >= 6 * dp) {
            tulisan.textSize = 12 * dp
            val setengah = tulisan.measureText(nama) / 2 + 6 * dp
            val atas = y + s * 0.45f
            cat.color = Color.argb(200, 30, 22, 16)
            c.drawRoundRect(x - setengah, atas, x + setengah, atas + 18 * dp, 9 * dp, 9 * dp, cat)
            tulisan.color = if (utama) Color.rgb(255, 214, 90) else Color.WHITE
            c.drawText(nama, x, atas + 13 * dp, tulisan)
        }
    }

    /** Judul dan pesan di bagian atas layar. */
    fun kepala(c: Canvas, atasAman: Float, judul: String, pesan: String) {
        cat.color = Color.argb(170, 0, 0, 0)
        val atas = atasAman + 8 * dp
        c.drawRect(0f, atas, c.width.toFloat(), atas + 52 * dp, cat)
        tulisan.textSize = 16 * dp
        tulisan.color = Color.rgb(233, 196, 106)
        c.drawText(judul, c.width / 2f, atas + 20 * dp, tulisan)
        tulisan.textSize = 13 * dp
        tulisan.color = Color.WHITE
        c.drawText(pesan, c.width / 2f, atas + 41 * dp, tulisan)
    }
}
