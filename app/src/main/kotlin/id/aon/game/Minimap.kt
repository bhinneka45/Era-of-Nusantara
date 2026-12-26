package id.aon.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import id.aon.inti.JenisBangunan
import id.aon.inti.KameraIso
import id.aon.inti.PEMAIN
import id.aon.inti.Permainan
import id.aon.inti.Sumber

/**
 * Peta kecil berbentuk belah ketupat, searah dengan tampilan utama: medan, sumber daya,
 * bangunan, unit, daerah yang sedang tampak, dan tanda tempat kita diserang.
 */
class Minimap(private val permainan: Permainan, private val dp: Float, private val lukis: Lukis) {
    private val peta = permainan.peta
    private val piksel = IntArray(peta.lebar * peta.tinggi)
    private val medan = Bitmap.createBitmap(peta.lebar, peta.tinggi, Bitmap.Config.ARGB_8888)
    private var diperbarui = 0L
    private var baris = 0
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val matriks = Matrix()
    val kotak = RectF()
    /** Piksel layar per petak pada salah satu sumbu miring. */
    private var k = 1f
    private var nolX = 0f
    private var nolY = 0f

    private var seranganX = 0f
    private var seranganY = 0f
    private var seranganSampai = 0L

    /** Lebar seluruh minimap di layar. */
    val lebarnya get() = (LEBAR + 2 * TEPI) * dp

    fun atur(kanan: Float, atas: Float) {
        val lebar = LEBAR * dp
        kotak.set(kanan - lebar - 2 * TEPI * dp, atas, kanan, atas + lebar / 2 + 2 * TEPI * dp)
        k = lebar / (peta.lebar + peta.tinggi)
        nolX = kotak.left + TEPI * dp + peta.tinggi * k
        nolY = kotak.top + TEPI * dp
        matriks.setValues(floatArrayOf(k, -k, nolX, k / 2, k / 2, nolY, 0f, 0f, 1f))
    }

    private fun x(mx: Float, my: Float) = nolX + (mx - my) * k
    private fun y(mx: Float, my: Float) = nolY + (mx + my) * k / 2

    /** Pindahkan kamera ke titik peta yang diketuk di minimap. */
    fun pindah(px: Float, py: Float, kamera: KameraIso) {
        val selisih = (px - nolX) / k
        val jumlah = (py - nolY) * 2 / k
        kamera.atur((jumlah + selisih) / 2, (jumlah - selisih) / 2, kamera.skala)
    }

    fun diserang(mx: Float, my: Float) {
        seranganX = mx
        seranganY = my
        seranganSampai = SystemClock.uptimeMillis() + 6000
    }

    /** Susun sebagian baris medan; seluruhnya sekaligus akan membuat gerak tersendat. */
    private fun perbaruiMedan(banyak: Int) {
        val sampai = minOf(baris + banyak, peta.tinggi)
        for (my in baris until sampai) for (mx in 0 until peta.lebar) {
            piksel[my * peta.lebar + mx] = when (peta.sumberDi(mx, my)) {
                Sumber.EMAS -> Color.rgb(240, 200, 60)
                Sumber.BATU -> Color.rgb(165, 165, 170)
                Sumber.MAKANAN -> Color.rgb(200, 100, 150)
                else -> lukis.warna(peta.medan(mx, my))
            }
        }
        baris = sampai
        if (baris < peta.tinggi) return
        baris = 0
        diperbarui = SystemClock.uptimeMillis()
        medan.setPixels(piksel, 0, peta.lebar, 0, 0, peta.lebar, peta.tinggi)
    }

    fun gambar(c: Canvas, kamera: KameraIso, lebarLayar: Int, tinggiLayar: Int) {
        val kini = SystemClock.uptimeMillis()
        // Medan jarang berubah, jadi cukup disusun ulang tiap dua detik.
        if (diperbarui == 0L) perbaruiMedan(peta.tinggi) else if (kini - diperbarui > 2000) perbaruiMedan(4)
        cat.style = Paint.Style.FILL
        cat.color = Color.argb(190, 0, 0, 0)
        c.drawRoundRect(kotak, 8 * dp, 8 * dp, cat)
        c.save()
        c.clipRect(kotak)
        c.drawBitmap(medan, matriks, null)

        for (daftar in arrayOf(permainan.bangunan, permainan.bangunanMusuh)) for (b in daftar) {
            if (b.runtuh) continue
            val s = (if (b.jenis == JenisBangunan.CANDI) 3.5f else 2f) * dp
            val px = x(b.x + 0.5f, b.y + 0.5f)
            val py = y(b.x + 0.5f, b.y + 0.5f)
            cat.color = if (b.pihak == PEMAIN) Color.rgb(70, 190, 255) else Color.rgb(235, 60, 50)
            c.drawRect(px - s, py - s, px + s, py + s, cat)
        }
        for (daftar in arrayOf(permainan.warga, permainan.musuh)) for (w in daftar) {
            // Lawan yang tidur di rumah tidak tampak.
            if (w.tidur && w.pihak != PEMAIN) continue
            cat.color = if (w.pihak == PEMAIN) Color.WHITE else Color.rgb(255, 90, 70)
            c.drawCircle(x(w.x, w.y), y(w.x, w.y), 1.5f * dp, cat)
        }

        cat.style = Paint.Style.STROKE
        cat.strokeWidth = 1.5f * dp
        // Proyeksinya sama dengan tampilan utama, jadi daerah tampak berupa persegi.
        val f = k / kamera.skala
        val cx = x(kamera.pusatX, kamera.pusatY)
        val cy = y(kamera.pusatX, kamera.pusatY)
        cat.color = Color.WHITE
        c.drawRect(cx - lebarLayar * f / 2, cy - tinggiLayar * f / 2, cx + lebarLayar * f / 2, cy + tinggiLayar * f / 2, cat)
        if (kini < seranganSampai) {
            cat.strokeWidth = 2 * dp
            cat.color = Color.rgb(255, 60, 40)
            c.drawCircle(x(seranganX, seranganY), y(seranganX, seranganY), (4 + (kini % 600) / 60f) * dp, cat)
        }
        c.restore()
        cat.style = Paint.Style.FILL
    }

    private companion object {
        const val LEBAR = 112f
        const val TEPI = 4f
    }
}
