package id.aon.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.LruCache
import id.aon.inti.KameraIso
import id.aon.inti.Medan
import id.aon.inti.Peta
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Tanah disimpan sebagai potongan gambar, sehingga ratusan petak tidak digambar ulang tiap bingkai.
 * Koordinat "dunia" = piksel pada ukuran asli sprite (petak selebar 128).
 */
class LapisTanah(private val peta: Peta, private val gambar: Gambar) {
    private companion object {
        const val SISI = 512
        /** Potongan baru per bingkai; sisanya digambar langsung dulu supaya tidak tersendat. */
        const val JATAH = 2
        val SISI_X = intArrayOf(-1, 1, 0, 0) // urutan sama dengan Gambar.tepi: xm, xp, ym, yp
        val SISI_Y = intArrayOf(0, 0, -1, 1)
        val URUTAN = Medan.values().map {
            when (it) {
                Medan.LAUT -> 0
                Medan.SUNGAI -> 1
                Medan.PANTAI -> 2
                Medan.DATARAN -> 3
                Medan.HUTAN -> 4
                Medan.GUNUNG -> 5
            }
        }.toIntArray()
        val LAUT = Color.rgb(38, 104, 142)
    }

    private val simpanan = object : LruCache<Long, Bitmap>(64 * 1024 * 1024) {
        override fun sizeOf(key: Long, value: Bitmap) = value.byteCount
    }
    private val cat = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val kotak = RectF()
    private val tujuan = RectF()

    private fun kunci(i: Int, j: Int) = (i.toLong() shl 32) or (j.toLong() and 0xffffffffL)

    /** Gambar tanah ke layar. Mengembalikan true bila masih ada potongan yang perlu dibuat. */
    fun gambar(c: Canvas, kamera: KameraIso): Boolean {
        buangYangBerubah()
        val zoom = kamera.skala / 64f
        // Letak titik dunia (0, 0) di layar.
        val nolX = kamera.keLayarX(0f, 0f)
        val nolY = kamera.keLayarY(0f, 0f)
        var jatah = JATAH
        var kurang = false
        for (j in floor(-nolY / zoom / SISI).toInt()..floor((c.height - nolY) / zoom / SISI).toInt()) {
            for (i in floor(-nolX / zoom / SISI).toInt()..floor((c.width - nolX) / zoom / SISI).toInt()) {
                tujuan.set(
                    nolX + i * SISI * zoom, nolY + j * SISI * zoom,
                    nolX + (i + 1) * SISI * zoom, nolY + (j + 1) * SISI * zoom,
                )
                var potongan = simpanan[kunci(i, j)]
                if (potongan == null && jatah > 0) {
                    jatah--
                    potongan = buat(i, j)
                    simpanan.put(kunci(i, j), potongan)
                }
                if (potongan != null) {
                    c.drawBitmap(potongan, null, tujuan, cat)
                } else {
                    kurang = true
                    c.save()
                    c.clipRect(tujuan)
                    c.translate(nolX, nolY)
                    c.scale(zoom, zoom)
                    petakDalam(c, i * SISI, j * SISI)
                    c.restore()
                }
            }
        }
        return kurang
    }

    private fun buat(i: Int, j: Int): Bitmap {
        val hasil = Bitmap.createBitmap(SISI, SISI, Bitmap.Config.RGB_565)
        val c = Canvas(hasil)
        c.drawColor(LAUT)
        c.translate(-i * SISI.toFloat(), -j * SISI.toFloat())
        petakDalam(c, i * SISI, j * SISI)
        return hasil
    }

    /** Gambar semua petak yang menyentuh persegi dunia mulai (kiri, atas), dari belakang ke depan. */
    private fun petakDalam(c: Canvas, kiri: Int, atas: Int) {
        val dAwal = maxOf(0, floor((atas - 65) / 32f).toInt())
        val dAkhir = minOf(peta.lebar + peta.tinggi - 2, ceil((atas + SISI + 1) / 32f).toInt())
        val sAwal = floor((kiri - 65) / 64f).toInt()
        val sAkhir = ceil((kiri + SISI + 65) / 64f).toInt()
        for (d in dAwal..dAkhir) for (s in sAwal..sAkhir) {
            if ((d + s) and 1 != 0) continue
            val x = (d + s) / 2
            val y = (d - s) / 2
            if (x in 0 until peta.lebar && y in 0 until peta.tinggi) petak(c, x, y)
        }
    }

    private fun petak(c: Canvas, x: Int, y: Int) {
        val m = peta.medan(x, y)
        val px = (x - y) * 64f
        val py = (x + y) * 32f
        kotak.set(px - 65, py - 1, px + 65, py + 65)
        c.drawBitmap(gambar.petak[m.ordinal][Peta.acak(x, y) % 3], null, kotak, cat)
        // Tepian halus: medan yang lebih "tinggi" meluber ke petak ini.
        for (i in 0 until 4) {
            val nx = x + SISI_X[i]
            val ny = y + SISI_Y[i]
            if (nx !in 0 until peta.lebar || ny !in 0 until peta.tinggi) continue
            val n = peta.medan(nx, ny)
            if (URUTAN[n.ordinal] > URUTAN[m.ordinal]) c.drawBitmap(gambar.tepi[n.ordinal][i], null, kotak, cat)
        }
    }

    /** Buang potongan yang memuat petak berubah (beserta tetangganya, karena tepian). */
    private fun buangYangBerubah() {
        for (p in peta.berubah) {
            val x = p % peta.lebar
            val y = p / peta.lebar
            val px = (x - y) * 64
            val py = (x + y) * 32
            for (j in Math.floorDiv(py - 40, SISI)..Math.floorDiv(py + 100, SISI)) {
                for (i in Math.floorDiv(px - 130, SISI)..Math.floorDiv(px + 130, SISI)) simpanan.remove(kunci(i, j))
            }
        }
        peta.berubah.clear()
    }
}
