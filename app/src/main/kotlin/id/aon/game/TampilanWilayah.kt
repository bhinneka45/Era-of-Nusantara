package id.aon.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import id.aon.inti.KameraIso
import id.aon.inti.Medan
import id.aon.inti.Permainan
import id.aon.inti.Peta
import id.aon.inti.Sumber
import id.aon.inti.Sumatera
import id.aon.inti.Warga
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Layar permainan. Ketuk warga = pilih satu. Tahan lalu seret (atau mode Blok) = pilih banyak.
 * Ketuk tanah, atau seret dari warga terpilih = suruh berjalan. Ke pohon, semak, atau tambang =
 * suruh mengumpulkan. Dua jari = geser dan zoom.
 */
class TampilanWilayah(context: Context, private val keluar: () -> Unit) : View(context) {
    private companion object {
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
    }

    private enum class Sentuhan { TIDAK, TUNGGU, GESER, KOTAK, TARIK, DUA, TOMBOL }

    private val permainan = Permainan(Sumatera.buat())
    private val peta = permainan.peta
    private val kamera = KameraIso(peta.lebar, peta.tinggi)
    private val gambar = Gambar(context.assets)
    private val catGambar = Paint(Paint.FILTER_BITMAP_FLAG)
    private val kotak = RectF()
    private val dp = resources.displayMetrics.density
    private val lukis = Lukis(dp)
    private val geserMin = ViewConfiguration.get(context).scaledTouchSlop

    private var sentuhan = Sentuhan.TIDAK
    private var awalX = 0f
    private var awalY = 0f
    private var kiniX = 0f
    private var kiniY = 0f
    private var modeBlok = false
    private var sudahDiatur = false
    private var kameraAwal: FloatArray? = null
    private var waktu = 0L
    private var atasAman = 0f
    private var pesan = "Ketuk warga, atau tahan lalu seret untuk memilih banyak"

    private val namaTombol = listOf("Semua", "Blok", "Batal", "Peta")
    private val tombol = List(namaTombol.size) { RectF() }

    private val tahan = Runnable {
        if (sentuhan == Sentuhan.TUNGGU && wargaDi(awalX, awalY)?.terpilih != true) {
            sentuhan = Sentuhan.KOTAK
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            invalidate()
        }
    }

    private val cubit = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            kamera.perbesar(d.scaleFactor, d.focusX, d.focusY)
            return true
        }
    })

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w == 0 || h == 0) return
        kamera.aturLayar(w.toFloat(), h.toFloat(), 16 * dp, 80 * dp)
        if (!sudahDiatur) {
            val a = kameraAwal
            val kota = peta.kerajaan.first()
            if (a != null) kamera.atur(a[0], a[1], a[2]) else kamera.atur(kota.x, kota.y + 1f, 40 * dp)
            sudahDiatur = true
        }
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        atasAman = insets.systemWindowInsetTop.toFloat()
        return super.onApplyWindowInsets(insets)
    }

    fun simpan() = floatArrayOf(kamera.pusatX, kamera.pusatY, kamera.skala) + permainan.simpan()

    fun pulihkan(data: FloatArray) {
        if (data.size < 3) return
        kameraAwal = data.copyOfRange(0, 3)
        permainan.pulihkan(data.copyOfRange(3, data.size))
    }

    private fun layarX(w: Warga) = kamera.keLayarX(w.x, w.y)

    /** Tengah badan warga di layar, sedikit di atas titik kakinya. */
    private fun badanY(w: Warga) = kamera.keLayarY(w.x, w.y) - kamera.skala * 0.22f

    private fun wargaDi(x: Float, y: Float): Warga? =
        permainan.warga
            .minByOrNull { hypot(layarX(it) - x, badanY(it) - y) }
            ?.takeIf { hypot(layarX(it) - x, badanY(it) - y) < 24 * dp }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        cubit.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                awalX = e.x; awalY = e.y; kiniX = e.x; kiniY = e.y
                val t = tombol.indexOfFirst { it.contains(e.x, e.y) }
                if (t >= 0) {
                    sentuhan = Sentuhan.TOMBOL
                } else {
                    sentuhan = Sentuhan.TUNGGU
                    postDelayed(tahan, 300L)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                removeCallbacks(tahan)
                sentuhan = Sentuhan.DUA
                kiniX = tengahX(e, -1); kiniY = tengahY(e, -1)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                kiniX = tengahX(e, e.actionIndex); kiniY = tengahY(e, e.actionIndex)
            }
            MotionEvent.ACTION_MOVE -> {
                val x = tengahX(e, -1)
                val y = tengahY(e, -1)
                if (sentuhan == Sentuhan.TUNGGU && hypot(x - awalX, y - awalY) > geserMin) {
                    removeCallbacks(tahan)
                    sentuhan = when {
                        wargaDi(awalX, awalY)?.terpilih == true -> Sentuhan.TARIK
                        modeBlok -> Sentuhan.KOTAK
                        else -> Sentuhan.GESER
                    }
                }
                if (sentuhan == Sentuhan.GESER || sentuhan == Sentuhan.DUA) kamera.geser(x - kiniX, y - kiniY)
                kiniX = x; kiniY = y
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(tahan)
                selesai(e.x, e.y)
                sentuhan = Sentuhan.TIDAK
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(tahan)
                sentuhan = Sentuhan.TIDAK
            }
        }
        invalidate()
        return true
    }

    private fun tengahX(e: MotionEvent, kecuali: Int): Float {
        var j = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getX(i); n++ }
        return j / n
    }

    private fun tengahY(e: MotionEvent, kecuali: Int): Float {
        var j = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getY(i); n++ }
        return j / n
    }

    private fun selesai(x: Float, y: Float) {
        when (sentuhan) {
            Sentuhan.TOMBOL -> when (tombol.indexOfFirst { it.contains(x, y) && it.contains(awalX, awalY) }) {
                0 -> { permainan.pilihSemua(); pesanPilihan() }
                1 -> {
                    modeBlok = !modeBlok
                    pesan = if (modeBlok) "Mode Blok: seret satu jari untuk memilih" else "Mode Blok mati"
                }
                2 -> { permainan.batalPilih(); pesan = "Pilihan dibatalkan" }
                3 -> keluar()
            }
            Sentuhan.TUNGGU -> ketuk(x, y)
            Sentuhan.KOTAK -> if (hypot(x - awalX, y - awalY) <= geserMin) ketuk(x, y) else {
                val kiri = minOf(awalX, x); val kanan = maxOf(awalX, x)
                val atas = minOf(awalY, y); val bawah = maxOf(awalY, y)
                permainan.pilihYang { layarX(it) in kiri..kanan && badanY(it) in atas..bawah }
                pesanPilihan()
            }
            Sentuhan.TARIK -> jalan(x, y)
            else -> {}
        }
    }

    private fun ketuk(x: Float, y: Float) {
        val w = wargaDi(x, y)
        if (w != null) { permainan.pilih(w); pesanPilihan() } else jalan(x, y)
    }

    /**
     * Petak sumber yang kena ketuk. Gambarnya berdiri di atas petaknya, jadi petak di bawah
     * titik ketuk juga diperiksa (pohon lebih tinggi daripada semak dan batu).
     */
    private fun sumberKena(x: Float, y: Float): Pair<Int, Int>? {
        for (turun in floatArrayOf(0f, 0.3f, 0.7f, 1.2f, 1.8f, 2.5f)) {
            val py = y + turun * kamera.skala
            val px = floor(kamera.kePetaX(x, py)).toInt()
            val ppy = floor(kamera.kePetaY(x, py)).toInt()
            val s = peta.sumberDi(px, ppy) ?: continue
            val gunung = peta.medan(px, ppy) == Medan.GUNUNG
            if (turun <= 0.3f || (s == Sumber.KAYU && turun <= 1.8f) || gunung) return px to ppy
        }
        return null
    }

    private fun jalan(x: Float, y: Float) {
        val sumber = sumberKena(x, y)
        if (sumber != null) {
            val (sx, sy) = sumber
            val jenis = peta.sumberDi(sx, sy)!!
            if (permainan.jumlahTerpilih == 0) {
                pesan = "${namaSumber(jenis)}: ${peta.sisaDi(sx, sy)} tersisa"
                return
            }
            val n = permainan.kumpulkan(sx, sy)
            pesan = if (n > 0) "$n warga mengumpulkan ${namaSumber(jenis).lowercase()}" else "Tidak bisa dicapai"
            waktu = System.nanoTime()
            return
        }
        val n = permainan.perintahkan(kamera.kePetaX(x, y), kamera.kePetaY(x, y))
        if (n > 0) {
            pesan = "$n warga berjalan"
            waktu = System.nanoTime()
        }
    }

    private fun namaSumber(s: Sumber) = when (s) {
        Sumber.KAYU -> "Kayu"
        Sumber.MAKANAN -> "Makanan"
        Sumber.EMAS -> "Emas"
        Sumber.BATU -> "Batu"
    }

    private fun gambarStok(c: Canvas) {
        val atas = atasAman + 62 * dp
        lukis.cat.color = Color.argb(170, 0, 0, 0)
        c.drawRect(0f, atas, width.toFloat(), atas + 26 * dp, lukis.cat)
        lukis.tulisan.textSize = 13 * dp
        lukis.tulisan.color = Color.WHITE
        val lebar = minOf(width.toFloat(), 420 * dp) / 4
        val mulai = (width - lebar * 4) / 2
        for ((i, s) in Sumber.values().withIndex()) {
            c.drawText("${namaSumber(s)} ${permainan.stok(s)}", mulai + lebar * (i + 0.5f), atas + 18 * dp, lukis.tulisan)
        }
    }

    private fun pesanPilihan() {
        val n = permainan.jumlahTerpilih
        pesan = if (n == 0) "Tidak ada warga terpilih" else "$n warga terpilih. Ketuk atau seret ke tujuan"
    }

    override fun onDraw(c: Canvas) {
        val kini = System.nanoTime()
        if (permainan.adaKegiatan) {
            permainan.perbarui(((kini - waktu) / 1e9f).coerceIn(0f, 0.1f))
        }
        waktu = kini

        gambarDunia(c)

        if (sentuhan == Sentuhan.KOTAK) {
            lukis.cat.color = Color.argb(60, 255, 255, 255)
            c.drawRect(minOf(awalX, kiniX), minOf(awalY, kiniY), maxOf(awalX, kiniX), maxOf(awalY, kiniY), lukis.cat)
            lukis.cat.style = Paint.Style.STROKE
            lukis.cat.strokeWidth = 2 * dp
            lukis.cat.color = Color.WHITE
            c.drawRect(minOf(awalX, kiniX), minOf(awalY, kiniY), maxOf(awalX, kiniX), maxOf(awalY, kiniY), lukis.cat)
            lukis.cat.style = Paint.Style.FILL
        }
        if (sentuhan == Sentuhan.TARIK) {
            lukis.cat.color = Color.rgb(255, 230, 120)
            lukis.cat.strokeWidth = 2 * dp
            for (w in permainan.warga) if (w.terpilih) {
                c.drawLine(layarX(w), badanY(w), kiniX, kiniY, lukis.cat)
            }
            c.drawCircle(kiniX, kiniY, 8 * dp, lukis.cat)
        }

        lukis.kepala(c, atasAman, "Sriwijaya", pesan)
        gambarStok(c)
        gambarTombol(c)

        if (permainan.adaKegiatan) postInvalidateOnAnimation()
    }

    /**
     * Digambar per diagonal dari belakang ke depan (x + y naik), sehingga benda
     * di depan menutupi yang di belakangnya.
     */
    private fun gambarDunia(c: Canvas) {
        c.drawColor(Color.rgb(38, 104, 142))
        val sk = kamera.skala
        val zoom = sk / 64f // sprite dibuat untuk petak selebar 128 piksel
        // Rentang diagonal (x+y) dan selisih (x-y) yang terlihat, dengan ruang untuk benda tinggi.
        val tengahD = kamera.pusatX + kamera.pusatY
        val tengahS = kamera.pusatX - kamera.pusatY
        val dAwal = (tengahD - height / sk - 5).toInt().coerceAtLeast(0)
        val dAkhir = (tengahD + height / sk + 11).toInt().coerceAtMost(peta.lebar + peta.tinggi - 2)
        val sAwal = tengahS - width / 2f / sk - 5
        val sAkhir = tengahS + width / 2f / sk + 5
        fun xAwal(d: Int) = maxOf(0, d - peta.tinggi + 1, ((d + sAwal) / 2).toInt())
        fun xAkhir(d: Int) = minOf(peta.lebar - 1, d, ((d + sAkhir) / 2).toInt() + 1)

        for (d in dAwal..dAkhir) for (x in xAwal(d)..xAkhir(d)) tanah(c, x, d - x, zoom)

        // Lingkaran pilihan digambar di tanah.
        for (w in permainan.warga) if (w.terpilih) {
            val px = layarX(w)
            val py = kamera.keLayarY(w.x, w.y)
            lukis.cat.style = Paint.Style.STROKE
            lukis.cat.strokeWidth = 2 * dp
            lukis.cat.color = Color.rgb(255, 230, 120)
            c.drawOval(px - sk * 0.25f, py - sk * 0.12f, px + sk * 0.25f, py + sk * 0.12f, lukis.cat)
            lukis.cat.style = Paint.Style.FILL
        }

        val sendiri = peta.kerajaan.first()
        val warga = (permainan.warga.map { sendiri to it } + permainan.penduduk).sortedBy { it.second.x + it.second.y }
        val bangunan = peta.benda.sortedBy { it.x + it.y }
        var iw = 0
        var ib = 0
        for (d in 0..peta.lebar + peta.tinggi - 2) {
            while (ib < bangunan.size && bangunan[ib].x + bangunan[ib].y == d) {
                val b = bangunan[ib++]
                sprite(c, gambar[b.gambar], b.x + 0.5f, b.y + 0.5f, zoom)
            }
            if (d in dAwal..dAkhir) for (x in xAwal(d)..xAkhir(d)) tumbuhan(c, x, d - x, zoom)
            while (iw < warga.size && warga[iw].second.x + warga[iw].second.y < d + 2f) {
                val (kerajaan, w) = warga[iw++]
                sprite(c, rupa(kerajaan.nama, w), w.x, w.y, zoom)
            }
        }

        // Bayangan tembus: warga sendiri tetap terlihat di balik pohon, gunung, atau bangunan.
        catGambar.alpha = 100
        for (w in permainan.warga.sortedBy { it.x + it.y }) sprite(c, rupa(sendiri.nama, w), w.x, w.y, zoom)
        catGambar.alpha = 255

        // Tulisan hasil yang naik saat muatan ditaruh di candi.
        for (w in permainan.warga) if (w.lamaTaruh > 0f) {
            val jenis = w.jenisMuatan ?: continue
            val naik = 0.9f + w.lamaTaruh / Permainan.DETIK_TARUH * 0.7f
            lukis.tulisan.textSize = 13 * dp
            lukis.tulisan.color = Color.rgb(255, 230, 120)
            lukis.tulisan.setShadowLayer(3 * dp, 0f, 0f, Color.BLACK)
            c.drawText("+${w.muatan} ${namaSumber(jenis)}", layarX(w), kamera.keLayarY(w.x, w.y) - sk * naik, lukis.tulisan)
            lukis.tulisan.clearShadowLayer()
        }

        // Penanda kecil di atas warga terpilih, terlihat walau tertutup pohon.
        lukis.cat.color = Color.rgb(255, 230, 120)
        for (w in permainan.warga) if (w.terpilih) {
            val px = layarX(w)
            val py = kamera.keLayarY(w.x, w.y) - sk * 0.68f
            lukis.segitiga(c, px - 4 * dp, py - 6 * dp, px + 4 * dp, py - 6 * dp, px, py)
        }
        for (k in peta.kerajaan) {
            val px = kamera.keLayarX(k.x, k.y)
            val py = kamera.keLayarY(k.x, k.y) - sk * 3.8f
            lukis.tulisan.textSize = 13 * dp
            lukis.tulisan.color = Color.WHITE
            lukis.tulisan.setShadowLayer(3 * dp, 0f, 0f, Color.BLACK)
            c.drawText(k.nama, px, py, lukis.tulisan)
            lukis.tulisan.clearShadowLayer()
        }
    }

    /** Gambar warga menurut yang sedang dilakukannya. */
    private fun rupa(kerajaan: String, w: Warga): Gambar.Sprite {
        val jalan = if (w.berjalan) 1 + (w.tempuh * 7f).toInt() % 4 else 0
        val muatan = w.jenisMuatan?.takeIf { w.muatan > 0 }?.name?.lowercase()
        return when {
            muatan != null && w.lamaTaruh > 0f -> {
                val t = (w.lamaTaruh / Permainan.DETIK_TARUH * 3).toInt().coerceIn(0, 2)
                gambar["taruh_${muatan}_${t}_${w.arah}"]
            }
            w.bekerja -> {
                val aksi = when (w.tugas) {
                    Sumber.KAYU -> "tebang"
                    Sumber.MAKANAN -> "petik"
                    else -> "tambang"
                }
                gambar["kerja_${aksi}_${(w.lamaKerja * 6f).toInt() % 4}_${w.arah}"]
            }
            muatan != null -> gambar["bawa_${muatan}_${jalan}_${w.arah}"]
            else -> gambar.warga(kerajaan)[w.arah][jalan]
        }
    }

    private fun tanah(c: Canvas, x: Int, y: Int, zoom: Float) {
        val m = peta.medan(x, y)
        val px = kamera.keLayarX(x.toFloat(), y.toFloat())
        val py = kamera.keLayarY(x.toFloat(), y.toFloat())
        kotak.set(px - 65 * zoom, py - zoom, px + 65 * zoom, py + 65 * zoom)
        if (kotak.right < 0 || kotak.left > width || kotak.bottom < 0 || kotak.top > height) return
        c.drawBitmap(gambar.petak[m.ordinal][Peta.acak(x, y) % 3], null, kotak, catGambar)
        // Tepian halus: medan yang lebih "tinggi" meluber ke petak ini.
        for (i in 0 until 4) {
            val nx = x + SISI_X[i]
            val ny = y + SISI_Y[i]
            if (nx !in 0 until peta.lebar || ny !in 0 until peta.tinggi) continue
            val n = peta.medan(nx, ny)
            if (URUTAN[n.ordinal] > URUTAN[m.ordinal]) c.drawBitmap(gambar.tepi[n.ordinal][i], null, kotak, catGambar)
        }
    }

    private fun tumbuhan(c: Canvas, x: Int, y: Int, zoom: Float) {
        val acak = Peta.acak(x + 7, y + 13)
        val medan = peta.medan(x, y)
        val sumber = peta.sumberDi(x, y)
        val nama = when {
            // Tiap petak gunung tampak sebagai sumber: puncak besar berselang-seling bongkahan.
            medan == Medan.GUNUNG -> {
                val emas = sumber == Sumber.EMAS
                if ((x + y) % 2 == 0 && acak % 100 < 80) {
                    if (emas) "gunung_emas_${acak % 3}" else "gunung_${acak % 3}"
                } else if (emas) "emas" else "batu"
            }
            sumber == Sumber.MAKANAN -> "semak"
            sumber == Sumber.EMAS -> "emas"
            sumber == Sumber.BATU -> "batu"
            sumber == Sumber.KAYU -> "pohon_${acak / 100 % 3}"
            medan == Medan.PANTAI && acak % 100 < 18 -> "kelapa_${acak / 100 % 3}"
            else -> return
        }
        sprite(c, gambar[nama], x + 0.5f, y + 0.5f, zoom)
    }

    private fun sprite(c: Canvas, s: Gambar.Sprite, x: Float, y: Float, zoom: Float) {
        val kiri = kamera.keLayarX(x, y) - s.jangkarX * zoom
        val atas = kamera.keLayarY(x, y) - s.jangkarY * zoom
        kotak.set(kiri, atas, kiri + s.bitmap.width * zoom, atas + s.bitmap.height * zoom)
        if (kotak.right < 0 || kotak.left > width || kotak.bottom < 0 || kotak.top > height) return
        c.drawBitmap(s.bitmap, null, kotak, catGambar)
    }

    private fun gambarTombol(c: Canvas) {
        val celah = 8 * dp
        val l = minOf((width - celah * 5) / 4, 100 * dp)
        var x = (width - l * 4 - celah * 3) / 2
        for (i in namaTombol.indices) {
            val t = tombol[i]
            t.set(x, height - 76 * dp, x + l, height - 28 * dp)
            lukis.cat.color = if (i == 1 && modeBlok) Color.rgb(200, 85, 61) else Color.argb(200, 0, 0, 0)
            c.drawRoundRect(t, 10 * dp, 10 * dp, lukis.cat)
            lukis.tulisan.textSize = 14 * dp
            lukis.tulisan.color = Color.WHITE
            c.drawText(namaTombol[i], t.centerX(), t.centerY() + 5 * dp, lukis.tulisan)
            x += l + celah
        }
    }
}
