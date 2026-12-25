package id.aon.game

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import id.aon.inti.KameraIso
import id.aon.inti.Medan
import id.aon.inti.Peta
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Tanah disimpan sebagai potongan gambar, sehingga ratusan petak tidak digambar ulang tiap bingkai.
 * Koordinat "dunia" = petak selebar 128. Saat kamera dekat, potongan dibuat dua kali lebih rapat supaya tajam.
 */
class LapisTanah(private val peta: Peta, private val gambar: Gambar) {
    private companion object {
        /** Sisi bitmap potongan, dalam piksel. */
        const val SISI = 512
        /**
         * Kerapatan 2 dipakai di atas [AMBANG_TAJAM] dan baru dilepas di bawah [AMBANG_LEPAS], supaya
         * cubitan di sekitar batas tidak membuat seluruh potongan berganti berkali-kali.
         */
        const val AMBANG_TAJAM = 1.2f
        const val AMBANG_LEPAS = 1.0f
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
        /** Setengah dari delapan arah, supaya tiap sambungan jalan digambar sekali. */
        val SAMBUNGAN = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
    }

    private val simpanan = object : LruCache<Long, Bitmap>(64 * 1024 * 1024) {
        override fun sizeOf(key: Long, value: Bitmap) = value.byteCount
    }
    private val cat = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val kotak = RectF()
    private val tujuan = RectF()
    private val bagian = RectF()
    private val sumber = Rect()
    private var rapat = 1

    private val jalan = HashSet<Int>()
    private val jalur = Path()
    private val catJalan = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val tekstur = BitmapShader(gambar.teksturJalan, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        .apply { setLocalMatrix(Matrix().apply { setScale(0.5f, 0.5f) }) }

    private fun kunci(rapat: Int, i: Int, j: Int) =
        (rapat.toLong() shl 48) or ((i.toLong() and 0xffffffL) shl 24) or (j.toLong() and 0xffffffL)

    /** Jalan ikut tersimpan di potongan tanah; hanya potongan yang jalannya berubah yang dibuat ulang. */
    fun aturJalan(baru: Set<Int>) {
        if (baru.size == jalan.size && jalan.containsAll(baru)) return
        for (p in jalan) if (p !in baru) buang(p)
        for (p in baru) if (p !in jalan) buang(p)
        jalan.clear()
        jalan.addAll(baru)
    }

    /** Gambar tanah ke layar. Mengembalikan true bila masih ada potongan yang perlu dibuat. */
    fun gambar(c: Canvas, kamera: KameraIso): Boolean {
        buangYangBerubah()
        val zoom = kamera.skala / 64f
        // Letak titik dunia (0, 0) di layar.
        val nolX = kamera.keLayarX(0f, 0f)
        val nolY = kamera.keLayarY(0f, 0f)
        var jatah = JATAH
        if (zoom > AMBANG_TAJAM) rapat = 2 else if (zoom < AMBANG_LEPAS) rapat = 1
        val sisi = SISI / rapat // luas dunia yang dimuat satu potongan
        var kurang = false
        for (j in floor(-nolY / zoom / sisi).toInt()..floor((c.height - nolY) / zoom / sisi).toInt()) {
            for (i in floor(-nolX / zoom / sisi).toInt()..floor((c.width - nolX) / zoom / sisi).toInt()) {
                tujuan.set(
                    nolX + i * sisi * zoom, nolY + j * sisi * zoom,
                    nolX + (i + 1) * sisi * zoom, nolY + (j + 1) * sisi * zoom,
                )
                var potongan = simpanan[kunci(rapat, i, j)]
                if (potongan == null && jatah > 0) {
                    jatah--
                    potongan = buat(rapat, i, j)
                    simpanan.put(kunci(rapat, i, j), potongan)
                }
                if (potongan != null) {
                    c.drawBitmap(potongan, null, tujuan, cat)
                } else {
                    kurang = true
                    if (pinjam(c, rapat, i, j)) continue
                    c.save()
                    c.clipRect(tujuan)
                    c.translate(nolX, nolY)
                    c.scale(zoom, zoom)
                    // Gambar sementara: tanpa hiasan, karena digantikan potongan dalam beberapa bingkai.
                    petakDalam(c, i * sisi, j * sisi, sisi, hias = false)
                    c.restore()
                }
            }
        }
        return kurang
    }

    /**
     * Selagi potongan (i, j) belum jadi, pakai potongan berkerapatan lain yang masih tersimpan:
     * seperempat potongan renggang, atau empat potongan rapat. Menggambar di [tujuan].
     */
    private fun pinjam(c: Canvas, rapat: Int, i: Int, j: Int): Boolean {
        if (rapat == 2) {
            val induk = simpanan[kunci(1, Math.floorDiv(i, 2), Math.floorDiv(j, 2))] ?: return false
            val x = Math.floorMod(i, 2) * SISI / 2
            val y = Math.floorMod(j, 2) * SISI / 2
            sumber.set(x, y, x + SISI / 2, y + SISI / 2)
            c.drawBitmap(induk, sumber, tujuan, cat)
            return true
        }
        for (k in 0 until 4) if (simpanan[kunci(2, i * 2 + k % 2, j * 2 + k / 2)] == null) return false
        val lebar = tujuan.width() / 2
        val tinggi = tujuan.height() / 2
        for (k in 0 until 4) {
            val anak = simpanan[kunci(2, i * 2 + k % 2, j * 2 + k / 2)] ?: continue
            val x = tujuan.left + k % 2 * lebar
            val y = tujuan.top + k / 2 * tinggi
            bagian.set(x, y, x + lebar, y + tinggi)
            c.drawBitmap(anak, null, bagian, cat)
        }
        return true
    }

    private fun buat(rapat: Int, i: Int, j: Int): Bitmap {
        val hasil = Bitmap.createBitmap(SISI, SISI, Bitmap.Config.RGB_565)
        val c = Canvas(hasil)
        c.drawColor(LAUT)
        val sisi = SISI / rapat
        c.scale(rapat.toFloat(), rapat.toFloat())
        c.translate(-i * sisi.toFloat(), -j * sisi.toFloat())
        petakDalam(c, i * sisi, j * sisi, sisi)
        return hasil
    }

    /** Gambar semua petak yang menyentuh persegi dunia mulai (kiri, atas), dari belakang ke depan. */
    private fun petakDalam(c: Canvas, kiri: Int, atas: Int, sisi: Int, hias: Boolean = true) {
        val dAwal = maxOf(0, floor((atas - 65) / 32f).toInt())
        val dAkhir = minOf(peta.lebar + peta.tinggi - 2, ceil((atas + sisi + 1) / 32f).toInt())
        val sAwal = floor((kiri - 65) / 64f).toInt()
        val sAkhir = ceil((kiri + sisi + 65) / 64f).toInt()
        // Dua lintasan: semua petak dulu, baru hiasannya, supaya rumput tidak tertimpa petak di depannya.
        for (lintasan in 0..(if (hias) 1 else 0)) {
            for (d in dAwal..dAkhir) for (s in sAwal..sAkhir) {
                if ((d + s) and 1 != 0) continue
                val x = (d + s) / 2
                val y = (d - s) / 2
                if (x !in 0 until peta.lebar || y !in 0 until peta.tinggi) continue
                if (lintasan == 0) petak(c, x, y) else hiasi(c, x, y)
            }
            if (lintasan == 0) lukisJalan(c, kiri, atas, sisi, hias)
        }
    }

    /**
     * Jalan tanah berbatu: tepi yang memudar ke rumput, badan bertekstur, bekas pijakan di tengah,
     * lalu rumput dan kerikil di pinggirnya. Titik tengah petak digeser sedikit agar tidak kaku.
     */
    private fun lukisJalan(c: Canvas, kiri: Int, atas: Int, sisi: Int, hias: Boolean) {
        val tampak = jalan.filter {
            val x = it % peta.lebar
            val y = it / peta.lebar
            (x - y) * 64 in kiri - 200..kiri + sisi + 200 && (x + y) * 32 in atas - 150..atas + sisi + 100
        }.sorted()
        if (tampak.isEmpty()) return
        fun ada(x: Int, y: Int) = x in 0 until peta.lebar && y in 0 until peta.tinggi && y * peta.lebar + x in jalan
        fun simpulX(x: Int, y: Int) = (x - y) * 64f + Peta.acak(x * 7 + 3, y * 11 + 5) % 13 - 6
        fun simpulY(x: Int, y: Int) = (x + y + 1) * 32f + Peta.acak(x * 5 + 1, y * 13 + 7) % 7 - 3
        jalur.rewind()
        for (p in tampak) {
            val x = p % peta.lebar
            val y = p / peta.lebar
            val ax = simpulX(x, y)
            val ay = simpulY(x, y)
            jalur.moveTo(ax, ay)
            jalur.lineTo(ax + 0.1f, ay)
            for ((dx, dy) in SAMBUNGAN) {
                if (!ada(x + dx, y + dy)) continue
                // Serong hanya bila tidak ada sambungan siku.
                if (dx != 0 && dy != 0 && (ada(x + dx, y) || ada(x, y + dy))) continue
                jalur.moveTo(ax, ay)
                jalur.lineTo(simpulX(x + dx, y + dy), simpulY(x + dx, y + dy))
            }
        }
        fun sapuan(warna: Int, lebar: Float, isi: Shader? = null) {
            catJalan.color = warna
            catJalan.shader = isi
            catJalan.strokeWidth = lebar
            c.drawPath(jalur, catJalan)
        }
        sapuan(Color.argb(70, 92, 76, 42), 58f)
        sapuan(Color.argb(170, 122, 96, 62), 47f)
        sapuan(Color.BLACK, 39f, tekstur)
        sapuan(Color.argb(55, 226, 202, 152), 15f)
        if (!hias) return
        for (p in tampak) {
            val x = p % peta.lebar
            val y = p / peta.lebar
            for (i in 0 until 4) {
                if (ada(x + SISI_X[i], y + SISI_Y[i])) continue
                var acak = Peta.acak(x * 9 + i, y * 17 + 4)
                for (k in 0 until 2) {
                    acak = Peta.acak(acak, k)
                    if (acak % 4 == 0) continue
                    val samping = acak / 4 % 71 / 100f - 0.35f
                    val jauh = 0.34f + acak / 300 % 9 / 100f
                    val u = 0.5f + SISI_X[i] * jauh + SISI_Y[i] * samping
                    val v = 0.5f + SISI_Y[i] * jauh + SISI_X[i] * samping
                    val s = if (acak / 7 % 3 == 0) gambar.kerikil[acak / 21 % 3] else gambar.rumput[acak / 21 % 6]
                    tempelDi(c, s, x + u, y + v)
                }
            }
        }
    }

    /** Rumpun rumput, bunga, dan kerikil; letaknya tetap untuk petak yang sama. */
    private fun hiasi(c: Canvas, x: Int, y: Int) {
        val m = peta.medan(x, y)
        if (m != Medan.DATARAN && m != Medan.HUTAN || y * peta.lebar + x in jalan) return
        var acak = Peta.acak(x * 3 + 1, y * 5 + 2)
        val banyak = 2 + acak % 3
        for (i in 0 until banyak) {
            acak = Peta.acak(acak, i)
            tempel(c, gambar.rumput[acak % 6], x, y, acak / 7)
        }
        acak = Peta.acak(acak, 11)
        if (acak % 3 == 0) tempel(c, gambar.kerikil[acak / 3 % 3], x, y, acak / 11)
        acak = Peta.acak(acak, 13)
        if (m == Medan.DATARAN && acak % 4 == 0) tempel(c, gambar.bunga[acak / 4 % 3], x, y, acak / 13)
    }

    private fun tempel(c: Canvas, s: Gambar.Sprite, x: Int, y: Int, acak: Int) {
        // Posisi di dalam petak, menjauhi tepinya.
        tempelDi(c, s, x + 0.12f + acak % 77 / 100f, y + 0.12f + acak / 77 % 77 / 100f)
    }

    /** Tempel hiasan di titik (u, v) dalam satuan petak. */
    private fun tempelDi(c: Canvas, s: Gambar.Sprite, u: Float, v: Float) {
        val skala = 128f / Gambar.PETAK
        val kiri = (u - v) * 64f - s.jangkarX * skala
        val atas = (u + v) * 32f - s.jangkarY * skala
        kotak.set(kiri, atas, kiri + s.lebar * skala, atas + s.tinggi * skala)
        c.drawBitmap(s.bitmap, null, kotak, cat)
    }

    private fun petak(c: Canvas, x: Int, y: Int) {
        val m = peta.medan(x, y)
        val px = (x - y) * 64f
        val py = (x + y) * 32f
        kotak.set(px - 65, py - 1, px + 65, py + 65)
        val ragam = gambar.petak[m.ordinal]
        val pilih = if (ragam.size == 16) x % 4 + 4 * (y % 4) else Peta.acak(x, y) % ragam.size
        c.drawBitmap(ragam[pilih], null, kotak, cat)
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
        for (p in peta.berubah) buang(p)
        peta.berubah.clear()
    }

    private fun buang(p: Int) {
        val x = p % peta.lebar
        val y = p / peta.lebar
        val px = (x - y) * 64
        val py = (x + y) * 32
        for (rapat in 1..2) {
            val sisi = SISI / rapat
            for (j in Math.floorDiv(py - 40, sisi)..Math.floorDiv(py + 100, sisi)) {
                for (i in Math.floorDiv(px - 130, sisi)..Math.floorDiv(px + 130, sisi)) simpanan.remove(kunci(rapat, i, j))
            }
        }
    }
}
