package id.aon.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import id.aon.inti.Medan
import id.aon.inti.Nusantara
import id.aon.inti.Peta
import kotlin.math.hypot

/**
 * Gambar seluruh peta permainan dari atas, utara di atas, dengan tanda tiap kerajaan. Dipakai layar
 * sebelum bermain dan [PetaBesar] di dalam permainan.
 */
class PetaNusantara(private val dp: Float, private val lukis: Lukis) {
    /** Satu kerajaan di peta. */
    class Titik(val x: Float, val y: Float, val nama: String, val warna: Int, val peran: Peran)
    /** TERBUKA = di room, boleh dipilih pemain tetapi belum ada yang mengambilnya. */
    enum class Peran { SAYA, IKUT, TERBUKA, TIDAK_IKUT, RUNTUH }

    /** Tempat petanya di layar, selalu berbanding sama dengan aslinya. */
    val kotak = RectF()
    private val catPeta = Paint(Paint.FILTER_BITMAP_FLAG)
    private val label = RectF()
    private val terpakai = ArrayList<RectF>()

    /** Taruh petanya sebesar mungkin di tengah [ruang]. */
    fun atur(kiri: Float, atas: Float, kanan: Float, bawah: Float) {
        val s = minOf((kanan - kiri) / Nusantara.LEBAR, (bawah - atas) / Nusantara.TINGGI)
        val l = s * Nusantara.LEBAR / 2
        val t = s * Nusantara.TINGGI / 2
        val x = (kiri + kanan) / 2
        val y = (atas + bawah) / 2
        kotak.set(x - l, y - t, x + l, y + t)
    }

    fun keLayarX(x: Float) = kotak.left + x * kotak.width() / Nusantara.LEBAR
    fun keLayarY(y: Float) = kotak.top + y * kotak.height() / Nusantara.TINGGI
    fun kePetaX(x: Float) = (x - kotak.left) * Nusantara.LEBAR / kotak.width()
    fun kePetaY(y: Float) = (y - kotak.top) * Nusantara.TINGGI / kotak.height()

    /** Titik terdekat dari sentuhan, atau -1 bila terlalu jauh. */
    fun kena(titik: List<Titik>, x: Float, y: Float): Int {
        fun jarak(t: Titik) = hypot(keLayarX(t.x) - x, keLayarY(t.y) - y)
        val i = titik.indices.minByOrNull { jarak(titik[it]) } ?: return -1
        return if (jarak(titik[i]) < 30 * dp) i else -1
    }

    fun gambar(c: Canvas, dasar: Bitmap?, titik: List<Titik>, dipilih: Int) {
        val cat = lukis.cat
        cat.color = LAUT
        c.drawRect(kotak, cat)
        if (dasar != null) c.drawBitmap(dasar, null, kotak, catPeta)
        for ((i, t) in titik.withIndex()) {
            val x = keLayarX(t.x)
            val y = keLayarY(t.y)
            val besar = when (t.peran) {
                Peran.SAYA -> 7f
                Peran.IKUT, Peran.TERBUKA -> 5.5f
                else -> 4f
            } * dp
            if (i == dipilih) {
                cat.color = Color.argb(120, 255, 236, 160)
                c.drawCircle(x, y, besar + 6 * dp, cat)
            }
            cat.color = if (t.peran == Peran.SAYA) Color.rgb(255, 224, 96) else Color.rgb(20, 14, 10)
            c.drawCircle(x, y, besar + 1.5f * dp, cat)
            cat.color = if (t.peran == Peran.TIDAK_IKUT || t.peran == Peran.RUNTUH) Color.rgb(150, 146, 136) else t.warna
            c.drawCircle(x, y, besar, cat)
            if (t.peran == Peran.TERBUKA) {
                cat.color = Color.rgb(250, 244, 226)
                c.drawCircle(x, y, besar * 0.5f, cat)
            }
            if (t.peran == Peran.RUNTUH) {
                cat.color = Color.rgb(200, 40, 30)
                cat.strokeWidth = 2 * dp
                c.drawLine(x - besar, y - besar, x + besar, y + besar, cat)
                c.drawLine(x - besar, y + besar, x + besar, y - besar, cat)
            }
        }
        // Namanya: yang penting dulu, dan yang tidak muat dilewati supaya tidak bertumpuk.
        terpakai.clear()
        for (t in titik) {
            val x = keLayarX(t.x)
            val y = keLayarY(t.y)
            terpakai.add(RectF(x - 4 * dp, y - 4 * dp, x + 4 * dp, y + 4 * dp))
        }
        val urut = titik.indices.sortedBy { if (it == dipilih) -1 else titik[it].peran.ordinal }
        for (i in urut) nama(c, titik[i], i == dipilih)
    }

    private fun nama(c: Canvas, t: Titik, dipilih: Boolean) {
        val tulisan = lukis.tulisan
        tulisan.textSize = (if (dipilih) 10.5f else 9f) * dp
        val x = keLayarX(t.x)
        val y = keLayarY(t.y)
        val setengah = tulisan.measureText(t.nama) / 2 + 4 * dp
        val tinggi = 14 * dp
        // Di bawah titiknya; bila sudah terpakai dicoba di atas, kanan, kiri, lalu serong.
        for (letak in 0..7) {
            val atas = when (letak) {
                0, 4, 5 -> y + 8 * dp
                1, 6, 7 -> y - 8 * dp - tinggi
                else -> y - tinggi / 2
            }
            val tengah = when (letak) {
                2 -> x + setengah + 8 * dp
                3 -> x - setengah - 8 * dp
                4, 6 -> x + setengah - 6 * dp
                5, 7 -> x - setengah + 6 * dp
                else -> x
            }
            val kiri = (tengah - setengah).coerceIn(kotak.left, maxOf(kotak.left, kotak.right - 2 * setengah))
            label.set(kiri, atas, kiri + 2 * setengah, atas + tinggi)
            if (label.bottom > kotak.bottom + 3 * dp || terpakai.any { RectF.intersects(it, label) }) continue
            terpakai.add(RectF(label))
            lukis.cat.color = Color.argb(if (dipilih) 235 else 170, 30, 22, 16)
            c.drawRoundRect(label, 5 * dp, 5 * dp, lukis.cat)
            tulisan.color = when {
                t.peran == Peran.SAYA -> Color.rgb(255, 224, 96)
                t.peran == Peran.IKUT || t.peran == Peran.TERBUKA || dipilih -> Color.WHITE
                else -> Color.rgb(190, 182, 164)
            }
            c.drawText(t.nama, label.centerX(), label.bottom - 3.5f * dp, tulisan)
            return
        }
    }

    companion object {
        private val LAUT = Color.rgb(28, 84, 118)

        /** Lukisan medannya, satu piksel tiap petak. Butuh sekejap, jadi disiapkan di utas latar. */
        val lukisan: Bitmap get() = pembuat.value
        val siap get() = pembuat.isInitialized()
        private val pembuat = lazy {
            val peta = Nusantara.buat()
            val piksel = IntArray(peta.lebar * peta.tinggi)
            for (y in 0 until peta.tinggi) for (x in 0 until peta.lebar) piksel[y * peta.lebar + x] = warna(peta, x, y)
            Bitmap.createBitmap(piksel, peta.lebar, peta.tinggi, Bitmap.Config.ARGB_8888)
        }

        private fun warna(peta: Peta, x: Int, y: Int): Int {
            val m = peta.medan(x, y)
            fun laut(dx: Int, dy: Int) = peta.medan(x + dx, y + dy) == Medan.LAUT
            val dasar = when (m) {
                Medan.LAUT -> {
                    // Makin dekat daratan makin dangkal.
                    val jauh = (1..5).firstOrNull { r -> !laut(r, 0) || !laut(-r, 0) || !laut(0, r) || !laut(0, -r) } ?: 6
                    return Color.rgb(28 + (6 - jauh) * 8, 84 + (6 - jauh) * 11, 118 + (6 - jauh) * 9)
                }
                Medan.PANTAI -> intArrayOf(222, 206, 152)
                Medan.DATARAN -> intArrayOf(134, 176, 88)
                Medan.HUTAN -> intArrayOf(76, 132, 66)
                Medan.GUNUNG -> intArrayOf(140, 122, 96)
                Medan.SUNGAI -> intArrayOf(74, 146, 182)
            }
            // Lereng barat laut terang dan tenggara gelap, seperti peta relief.
            val lereng = if (m != Medan.GUNUNG) 0 else (if (peta.medan(x - 1, y - 1) != Medan.GUNUNG) 34 else 0) -
                (if (peta.medan(x + 1, y + 1) != Medan.GUNUNG) 34 else 0)
            val n = Peta.acak(x, y) % 13 - 6 + lereng
            return Color.rgb((dasar[0] + n).coerceIn(0, 255), (dasar[1] + n).coerceIn(0, 255), (dasar[2] + n).coerceIn(0, 255))
        }
    }
}
