package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import id.aon.inti.Kamera
import id.aon.inti.Medan
import id.aon.inti.Peta

/** Menggambar medan dan ibu kota; dipakai layar Nusantara dan layar wilayah. */
class Lukis(private val dp: Float) {
    val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    val tulisan = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val ubin = Paint()
    private val bentuk = Path()

    fun warna(m: Medan) = when (m) {
        Medan.LAUT -> Color.rgb(30, 78, 110)
        Medan.PANTAI -> Color.rgb(214, 196, 140)
        Medan.DATARAN -> Color.rgb(112, 160, 76)
        Medan.HUTAN -> Color.rgb(66, 122, 62)
        Medan.GUNUNG -> Color.rgb(122, 112, 92)
        Medan.SUNGAI -> Color.rgb(64, 132, 168)
    }

    fun medan(c: Canvas, peta: Peta, kamera: Kamera) {
        c.drawColor(warna(Medan.LAUT))
        val x0 = kamera.kePetaX(0f).toInt().coerceAtLeast(0)
        val x1 = kamera.kePetaX(c.width.toFloat()).toInt().coerceAtMost(peta.lebar - 1)
        val y0 = kamera.kePetaY(0f).toInt().coerceAtLeast(0)
        val y1 = kamera.kePetaY(c.height.toFloat()).toInt().coerceAtMost(peta.tinggi - 1)

        // Petak sejenis yang berderet digambar sekali jalan.
        for (y in y0..y1) {
            var x = x0
            while (x <= x1) {
                val m = peta.medan(x, y)
                var akhir = x + 1
                while (akhir <= x1 && peta.medan(akhir, y) == m) akhir++
                if (m != Medan.LAUT) {
                    ubin.color = warna(m)
                    c.drawRect(
                        kamera.keLayarX(x.toFloat()), kamera.keLayarY(y.toFloat()),
                        kamera.keLayarX(akhir.toFloat()) + 1, kamera.keLayarY(y + 1f) + 1, ubin,
                    )
                }
                x = akhir
            }
        }
        if (kamera.skala >= 14 * dp) {
            for (y in y0..y1) for (x in x0..x1) hiasan(c, peta.medan(x, y), kamera, x, y)
        }
    }

    private fun hiasan(c: Canvas, m: Medan, kamera: Kamera, x: Int, y: Int) {
        val s = kamera.skala
        val px = kamera.keLayarX(x + 0.5f)
        val py = kamera.keLayarY(y + 0.8f)
        when (m) {
            Medan.HUTAN -> {
                cat.color = Color.rgb(96, 66, 40)
                c.drawRect(px - s * 0.05f, py - s * 0.25f, px + s * 0.05f, py, cat)
                cat.color = Color.rgb(36, 92, 46)
                c.drawCircle(px, py - s * 0.4f, s * 0.27f, cat)
            }
            Medan.GUNUNG -> {
                cat.color = Color.rgb(86, 78, 66)
                segitiga(c, px - s * 0.5f, py, px, py - s * 0.85f, px + s * 0.5f, py)
                cat.color = Color.rgb(220, 214, 200)
                segitiga(c, px - s * 0.14f, py - s * 0.61f, px, py - s * 0.85f, px + s * 0.14f, py - s * 0.61f)
            }
            else -> {}
        }
    }

    fun segitiga(c: Canvas, ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) {
        bentuk.rewind()
        bentuk.moveTo(ax, ay)
        bentuk.lineTo(bx, by)
        bentuk.lineTo(cx, cy)
        bentuk.close()
        c.drawPath(bentuk, cat)
    }

    /** Penanda ibu kota: gapura merah bata, dengan nama bila cukup besar. */
    fun kota(c: Canvas, kamera: Kamera, mx: Float, my: Float, nama: String) {
        val x = kamera.keLayarX(mx)
        val y = kamera.keLayarY(my)
        val s = (kamera.skala * 1.1f).coerceAtLeast(8 * dp)
        cat.color = Color.rgb(200, 85, 61)
        segitiga(c, x - s * 0.6f, y + s * 0.3f, x - s * 0.12f, y - s * 0.8f, x - s * 0.12f, y + s * 0.3f)
        segitiga(c, x + s * 0.6f, y + s * 0.3f, x + s * 0.12f, y - s * 0.8f, x + s * 0.12f, y + s * 0.3f)
        if (kamera.skala >= 6 * dp) {
            tulisan.textSize = 12 * dp
            tulisan.color = Color.WHITE
            tulisan.setShadowLayer(3 * dp, 0f, 0f, Color.BLACK)
            c.drawText(nama, x, y + s * 0.3f + 14 * dp, tulisan)
            tulisan.clearShadowLayer()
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
