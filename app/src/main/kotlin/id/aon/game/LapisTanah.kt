package id.aon.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.util.LruCache
import id.aon.inti.Flora
import id.aon.inti.KameraIso
import id.aon.inti.LukisanSatelit
import id.aon.inti.Medan
import id.aon.inti.Peta
import id.aon.inti.PotretJalan
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Tanah dan jalan disimpan sebagai potongan gambar, sehingga ratusan petak tidak digambar ulang tiap
 * bingkai. Potongan dibuat di utas latar belakang supaya menggeser dan mencubit tidak tersendat;
 * [siap] dipanggil dari utas itu tiap ada potongan yang jadi.
 * Koordinat "dunia" = petak selebar 128. Saat kamera dekat, potongan dibuat dua kali lebih rapat supaya tajam.
 */
class LapisTanah(
    private val peta: Peta,
    private val gambar: Gambar,
    private val ambilPotret: () -> PotretJalan,
    private val siap: () -> Unit,
) {
    companion object {
        private val pekerja = Executors.newFixedThreadPool(2) { tugas ->
            Thread(tugas, "lapis-tanah").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY + 1
            }
        }

        /** Jalankan pekerjaan memuat gambar di utas yang sama. */
        fun diLatar(tugas: () -> Unit) = pekerja.execute(tugas)

        /** Potongan yang boleh dikerjakan sekaligus; sedikit supaya yang tampak selalu didahulukan. */
        private const val ANTREAN = 4
        /** Sisi bitmap potongan, dalam piksel. */
        private const val SISI = 512
        private const val MAKS_SEKITAR = 120f
        /**
         * Kerapatan 2 dipakai di atas [AMBANG_TAJAM] dan baru dilepas di bawah [AMBANG_LEPAS], supaya
         * cubitan di sekitar batas tidak membuat seluruh potongan berganti berkali-kali.
         */
        private const val AMBANG_TAJAM = 1.2f
        private const val AMBANG_LEPAS = 1.0f
        private val SISI_X = intArrayOf(-1, 1, 0, 0) // urutan sama dengan Gambar.tepi: xm, xp, ym, yp
        private val SISI_Y = intArrayOf(0, 0, -1, 1)
        private val URUTAN = Medan.values().map {
            when (it) {
                Medan.LAUT -> 0
                Medan.SUNGAI -> 1
                Medan.PANTAI -> 2
                Medan.DATARAN -> 3
                Medan.HUTAN -> 4
                Medan.GUNUNG -> 5
            }
        }.toIntArray()
        /** Gelap di luar tepi peta, senada dengan laut dalam di dalamnya. */
        private val LUAR = Color.argb(140, 6, 24, 52)
    }

    private val simpanan = object : LruCache<Long, Bitmap>(128 * 1024 * 1024) {
        override fun sizeOf(key: Long, value: Bitmap) = value.byteCount
    }
    private val cat = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val tujuan = RectF()
    private val bagian = RectF()
    private val sumber = Rect()
    private var rapat = 1
    /** Jaringan jalan yang tergambar di tanah. */
    var potret = ambilPotret()
        private set

    // Hanya disentuh utas tampilan; hasil dari utas latar masuk lewat [jadi].
    private val dikerjakan = HashSet<Long>()
    private val usang = HashSet<Long>()
    private val jadi = ConcurrentLinkedQueue<Pair<Long, Bitmap?>>()
    /** Gelap laut dalam dan bayangan lereng, senada dengan peta satelit; disusun sekali di utas latar. */
    private val ronaMalas = lazy {
        Bitmap.createBitmap(LukisanSatelit(peta, 1).rona(), peta.lebar, peta.tinggi, Bitmap.Config.ARGB_8888)
    }
    private val rona by ronaMalas
    private val pelukisLatar = object : ThreadLocal<Pelukis>() {
        override fun initialValue() = Pelukis(peta, gambar)
    }
    private val pelukis = Pelukis(peta, gambar)

    private fun kunci(rapat: Int, i: Int, j: Int) =
        (rapat.toLong() shl 48) or ((i.toLong() and 0xffffffL) shl 24) or (j.toLong() and 0xffffffL)

    /** Minta potongan (i, j) dibuat bila belum ada atau sudah usang. */
    private fun minta(rapat: Int, i: Int, j: Int) {
        val k = kunci(rapat, i, j)
        if (dikerjakan.size >= ANTREAN || k in dikerjakan || simpanan[k] != null && k !in usang) return
        dikerjakan.add(k)
        // Perubahan sesudah ini menandainya usang lagi, jadi tidak ada yang terlewat.
        usang.remove(k)
        val jalan = potret
        pekerja.execute {
            // Kehabisan memori: tanpa hasil, supaya diminta lagi pada bingkai berikutnya.
            val hasil = try {
                pelukisLatar.get()!!.buat(rapat, i, j, jalan, rona).apply { prepareToDraw() }
            } catch (e: OutOfMemoryError) {
                null
            }
            jadi.add(k to hasil)
            if (hasil != null) siap()
        }
    }

    private fun terima() {
        while (true) {
            val (k, potongan) = jadi.poll() ?: return
            dikerjakan.remove(k)
            if (potongan != null) simpanan.put(k, potongan)
        }
    }

    /** Siapkan tanah di sekitar kamera untuk zoom paling jauh, supaya memperkecil tidak menunggu. */
    private fun siapkanSekitar(c: Canvas, kamera: KameraIso) {
        val zoom = kamera.skalaMin / 64f
        val x = (kamera.pusatX - kamera.pusatY) * 64f
        val y = (kamera.pusatX + kamera.pusatY) * 32f
        val dx = c.width / 2 / zoom
        val dy = c.height / 2 / zoom
        // Layar yang terlalu luas akan mendesak potongan yang sedang tampak keluar dari simpanan.
        if ((dx * 2 / SISI + 2) * (dy * 2 / SISI + 2) > MAKS_SEKITAR) return
        for (j in floor((y - dy) / SISI).toInt()..floor((y + dy) / SISI).toInt()) {
            for (i in floor((x - dx) / SISI).toInt()..floor((x + dx) / SISI).toInt()) {
                if (dikerjakan.size >= ANTREAN) return
                minta(1, i, j)
            }
        }
    }

    /** Gambar tanah ke layar. Yang belum jadi digambar seadanya sampai [siap] dipanggil. */
    fun gambar(c: Canvas, kamera: KameraIso) {
        terima()
        tandaiYangBerubah()
        val zoom = kamera.skala / 64f
        // Letak titik dunia (0, 0) di layar.
        val nolX = kamera.keLayarX(0f, 0f)
        val nolY = kamera.keLayarY(0f, 0f)
        if (zoom > AMBANG_TAJAM) rapat = 2 else if (zoom < AMBANG_LEPAS) rapat = 1
        val sisi = SISI / rapat // luas dunia yang dimuat satu potongan
        for (j in floor(-nolY / zoom / sisi).toInt()..floor((c.height - nolY) / zoom / sisi).toInt()) {
            for (i in floor(-nolX / zoom / sisi).toInt()..floor((c.width - nolX) / zoom / sisi).toInt()) {
                tujuan.set(
                    nolX + i * sisi * zoom, nolY + j * sisi * zoom,
                    nolX + (i + 1) * sisi * zoom, nolY + (j + 1) * sisi * zoom,
                )
                minta(rapat, i, j)
                val potongan = simpanan[kunci(rapat, i, j)]
                if (potongan != null) {
                    c.drawBitmap(potongan, null, tujuan, cat)
                } else {
                    if (pinjam(c, rapat, i, j)) continue
                    c.save()
                    c.clipRect(tujuan)
                    c.translate(nolX, nolY)
                    c.scale(zoom, zoom)
                    // Gambar sementara: tanpa hiasan, karena digantikan potongan dalam beberapa bingkai.
                    pelukis.petakDalam(c, i * sisi, j * sisi, sisi, hias = false)
                    // Supaya terangnya sama dengan potongan jadi; dilewati selama belum tersusun.
                    if (ronaMalas.isInitialized()) pelukis.lukisRona(c, rona)
                    c.restore()
                }
            }
        }
        siapkanSekitar(c, kamera)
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

    /** Potongan yang memuat petak berubah (beserta tetangganya) dibuat ulang; yang lama dipakai dulu. */
    private fun tandaiYangBerubah() {
        if (peta.berubah.isEmpty()) return
        potret = ambilPotret()
        for (p in peta.berubah) {
            val x = p % peta.lebar
            val y = p / peta.lebar
            val px = (x - y) * 64
            val py = (x + y) * 32
            for (rapat in 1..2) {
                val sisi = SISI / rapat
                for (j in Math.floorDiv(py - 100, sisi)..Math.floorDiv(py + 150, sisi)) {
                    for (i in Math.floorDiv(px - 170, sisi)..Math.floorDiv(px + 170, sisi)) usang.add(kunci(rapat, i, j))
                }
            }
        }
        peta.berubah.clear()
    }

    /** Alat gambar satu utas. */
    private class Pelukis(private val peta: Peta, private val gambar: Gambar) {
        private val cat = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        private val kotak = RectF()
        private val miring = Matrix().apply { setValues(floatArrayOf(64f, -64f, 0f, 32f, 32f, 0f, 0f, 0f, 1f)) }
        private val lukisJalan by lazy { LukisJalan(gambar) }

        fun buat(rapat: Int, i: Int, j: Int, jalan: PotretJalan, rona: Bitmap): Bitmap {
            val sisi = SISI / rapat
            // Potongan yang berair harus tembus pandang (lautnya bergerak di bawahnya); daratan penuh cukup RGB_565.
            val berair = adaAir(i * sisi, j * sisi, sisi)
            val hasil = Bitmap.createBitmap(SISI, SISI, if (berair) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565)
            val c = Canvas(hasil)
            c.scale(rapat.toFloat(), rapat.toFloat())
            c.translate(-i * sisi.toFloat(), -j * sisi.toFloat())
            petakDalam(c, i * sisi, j * sisi, sisi)
            lukisRona(c, rona)
            if (berair) c.drawPath(luarPeta, catLuar)
            lukisJalan.gambar(c, jalan, peta.lebar, i * sisi, j * sisi, sisi)
            return hasil
        }

        private val catLuar = Paint().apply { color = LUAR }
        /** Semua yang di luar belah ketupat peta. */
        private val luarPeta = Path().apply {
            val l = peta.lebar.toFloat()
            val t = peta.tinggi.toFloat()
            fillType = Path.FillType.EVEN_ODD
            addRect(-t * 64f - 4096f, -4096f, l * 64f + 4096f, (l + t) * 32f + 4096f, Path.Direction.CW)
            moveTo(0f, 0f)
            lineTo(l * 64f, l * 32f)
            lineTo((l - t) * 64f, (l + t) * 32f)
            lineTo(-t * 64f, t * 32f)
            close()
        }

        private fun air(m: Medan) = m == Medan.LAUT || m == Medan.SUNGAI

        /** Persegi dunia mulai (kiri, atas) menyentuh air atau luar peta. */
        private fun adaAir(kiri: Int, atas: Int, sisi: Int): Boolean {
            for (d in floor((atas - 65) / 32f).toInt()..ceil((atas + sisi + 1) / 32f).toInt()) {
                for (s in floor((kiri - 65) / 64f).toInt()..ceil((kiri + sisi + 65) / 64f).toInt()) {
                    if ((d + s) and 1 != 0) continue
                    val x = (d + s) / 2
                    val y = (d - s) / 2
                    if (x !in 0 until peta.lebar || y !in 0 until peta.tinggi || air(peta.medan(x, y))) return true
                }
            }
            return false
        }

        /** Satu piksel rona = satu petak, diputar menjadi isometrik; penyaringan membuatnya halus. */
        fun lukisRona(c: Canvas, rona: Bitmap) = c.drawBitmap(rona, miring, cat)

        /** Gambar semua petak yang menyentuh persegi dunia mulai (kiri, atas), dari belakang ke depan. */
        fun petakDalam(c: Canvas, kiri: Int, atas: Int, sisi: Int, hias: Boolean = true) {
            val dAwal = maxOf(0, floor((atas - 65) / 32f).toInt())
            val dAkhir = minOf(peta.lebar + peta.tinggi - 2, ceil((atas + sisi + 1) / 32f).toInt())
            val sAwal = floor((kiri - 65) / 64f).toInt()
            val sAkhir = ceil((kiri + sisi + 65) / 64f).toInt()
            // Dua lintasan: semua petak dulu, baru hiasannya, supaya rumput tidak tertimpa petak di depannya.
            // Hiasan yang tinggi menjulur dari petak di bawah atau di samping potongan ini.
            val dHias = minOf(peta.lebar + peta.tinggi - 2, dAkhir + 3)
            for (lintasan in 0..(if (hias) 1 else 0)) for (d in dAwal..(if (lintasan == 0) dAkhir else dHias))
                for (s in (sAwal - lintasan)..(sAkhir + lintasan)) {
                if ((d + s) and 1 != 0) continue
                val x = (d + s) / 2
                val y = (d - s) / 2
                if (x !in 0 until peta.lebar || y !in 0 until peta.tinggi) continue
                if (lintasan == 0) petak(c, x, y) else hiasi(c, x, y)
            }
        }

        /** Rumput, bunga, semak hias, dan kerikil; letaknya tetap untuk petak yang sama. */
        private fun hiasi(c: Canvas, x: Int, y: Int) {
            var acak = Peta.acak(x * 7 + 3, y * 11 + 5)
            for ((i, h) in Flora.hiasan(peta, x, y).withIndex()) {
                acak = Peta.acak(acak, i)
                tempel(c, gambar.hijauan(h, acak % 97), x, y, acak / 97)
            }
            val m = peta.medan(x, y)
            if (m != Medan.DATARAN && m != Medan.HUTAN) return
            acak = Peta.acak(acak, 11)
            if (acak % 3 == 0) tempel(c, gambar.kerikil[acak / 3 % 3], x, y, acak / 11)
        }

        private fun tempel(c: Canvas, s: Gambar.Sprite, x: Int, y: Int, acak: Int) {
            // Posisi di dalam petak, menjauhi tepinya.
            val u = 0.12f + acak % 77 / 100f
            val v = 0.12f + acak / 77 % 77 / 100f
            val skala = 128f / Gambar.PETAK
            val kiri = (x + u - y - v) * 64f - s.jangkarX * skala
            val atas = (x + u + y + v) * 32f - s.jangkarY * skala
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
            // Petak air dibiarkan tembus pandang: airnya digambar [LukisLaut] di bawah potongan ini.
            if (!air(m)) c.drawBitmap(ragam[pilih], null, kotak, cat)
            // Tepian halus: medan yang lebih "tinggi" meluber ke petak ini.
            for (i in 0 until 4) {
                val nx = x + SISI_X[i]
                val ny = y + SISI_Y[i]
                if (nx !in 0 until peta.lebar || ny !in 0 until peta.tinggi) continue
                val n = peta.medan(nx, ny)
                if (URUTAN[n.ordinal] > URUTAN[m.ordinal] && !air(n)) c.drawBitmap(gambar.tepi[n.ordinal][i], null, kotak, cat)
            }
        }
    }
}
