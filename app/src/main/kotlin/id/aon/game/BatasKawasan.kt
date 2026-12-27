package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import id.aon.inti.Bulatan
import id.aon.inti.JenisBangunan
import id.aon.inti.KameraIso
import id.aon.inti.Permainan

/**
 * Batas kawasan bangun saat memilih letak: di luarnya digelapkan, tepinya bergaris emas. Bentuknya
 * gabungan banyak lingkaran, jadi hanya disusun ulang bila kotanya berubah; tiap bingkai cukup digeser
 * dan dibesarkan menurut kamera.
 */
internal class BatasKawasan(private val permainan: Permainan) {
    /** Dalam petak isometrik: mendatar x - y, tegak (x + y) / 2. */
    private val tanah = Path()
    private val layar = Path()
    private val gelap = Path()
    private val matriks = Matrix()
    private var untuk = ""

    private fun gabung(daftar: List<Bulatan>) = Path().apply {
        for (b in daftar) {
            val u = (b.x - b.y).toFloat()
            val v = (b.x + b.y + 1) / 2f
            // Jaraknya dihitung antar tengah petak; setengah petak lagi sampai ke tepinya.
            val r = (b.jari + 0.5f) * AKAR_DUA
            addOval(u - r, v - r / 2, u + r, v + r / 2, Path.Direction.CW)
        }
        if (daftar.size > 1) op(this, Path.Op.UNION)
    }

    private fun susun(jenis: JenisBangunan) {
        // Pagar, menara, dan dermaga boleh sedikit lebih jauh; bangunan lain semuanya sama.
        val kunci = "${permainan.sudut} ${jenis.longgar} ${permainan.capKawasan}"
        if (kunci == untuk) return
        untuk = kunci
        val k = permainan.kawasan(jenis)
        val inti = gabung(listOf(k.inti))
        if (k.luas.isEmpty()) {
            tanah.set(inti)
            return
        }
        tanah.set(gabung(k.luas))
        if (k.lain.isNotEmpty()) tanah.op(gabung(k.lain), Path.Op.DIFFERENCE)
        tanah.op(inti, Path.Op.UNION)
    }

    fun gambar(c: Canvas, kamera: KameraIso, jenis: JenisBangunan, cat: Paint, tebal: Float) {
        susun(jenis)
        matriks.setScale(kamera.skala, kamera.skala)
        matriks.postTranslate(kamera.keLayarX(0f, 0f), kamera.keLayarY(0f, 0f))
        tanah.transform(matriks, layar)
        gelap.rewind()
        gelap.fillType = Path.FillType.EVEN_ODD
        gelap.addRect(0f, 0f, c.width.toFloat(), c.height.toFloat(), Path.Direction.CW)
        gelap.addPath(layar)
        cat.color = Color.argb(95, 0, 0, 0)
        c.drawPath(gelap, cat)
        cat.style = Paint.Style.STROKE
        cat.strokeWidth = tebal
        cat.color = Color.argb(200, 255, 214, 102)
        c.drawPath(layar, cat)
        cat.style = Paint.Style.FILL
    }

    private companion object {
        const val AKAR_DUA = 1.4142135f
    }
}
