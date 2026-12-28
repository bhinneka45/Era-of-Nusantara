package id.aon.game

import android.graphics.Canvas
import android.os.SystemClock
import id.aon.inti.Bangunan
import id.aon.inti.JenisBangunan
import id.aon.inti.KameraIso
import id.aon.inti.Permainan
import id.aon.inti.alun

/** Isi kota selain gedungnya: alun-alun beserta hiasannya, dan pasar yang bisa dimasuki orang. */
internal class LukisKota(
    private val permainan: Permainan, private val gambar: Gambar, private val rupa: List<RupaKerajaan>,
    private val sprite: (Canvas, Gambar.Sprite, Float, Float, Float) -> Unit,
) {
    /** Satu benda, digeser [x], [y] petak dari tengah alun-alun atau pasarnya. */
    private class Benda(val gambar: Gambar.Sprite, val x: Float, val y: Float)

    /** Lantai alun-alun, lalu hiasannya, menurut kerajaan dan zamannya. */
    private val hiasan = HashMap<Int, List<Benda>>()

    private fun hiasan(n: Int): List<Benda> {
        val zaman = permainan.zaman(n).ordinal
        return hiasan.getOrPut(n * 8 + zaman) {
            val r = rupa[n]
            val gapura = gambar["gapura_alun_${r.lantaiAlun(zaman)}"]
            val panji = gambar["panji_alun_${r.kode}_$zaman"]
            listOf(
                Benda(gambar["lantai_alun_${r.lantaiAlun(zaman)}"], 0f, 0f),
                Benda(gambar["tugu_${r.kode}_$zaman"], 0.5f, 0f),
                Benda(gambar["beringin_alun"], -1.45f, -2.05f),
                Benda(gambar["balai_alun_${r.kode}_$zaman"], 1.45f, -2f),
                Benda(gambar["tabuh_alun_$zaman"], -1.35f, 2.05f),
                Benda(gambar[if (zaman == 0) "payung_alun_0" else "payung_alun_${r.kode}_$zaman"], 1.35f, 2.05f),
                // Gapura di sisi luar, berhadapan dengan pusat kota.
                Benda(gapura, 1.95f, -0.68f), Benda(gapura, 1.95f, 0.68f),
                Benda(panji, 0f, -2.4f), Benda(panji, 0f, 2.4f),
            )
        }
    }

    /** Lantai alun-alun, digambar paling bawah. */
    fun lantaiAlun(c: Canvas, zoom: Float) {
        for (n in rupa.indices) {
            val a = permainan.alun(n) ?: continue
            sprite(c, hiasan(n)[0].gambar, a.x + a.lebar / 2f, a.y + a.tinggi / 2f, zoom)
        }
    }

    /** Tikar dan jalan di antara lapak [b], digambar bersama ladang. */
    fun lantaiPasar(c: Canvas, b: Bangunan, zoom: Float) =
        sprite(c, bagianPasar(b.pihak)[0].gambar, b.x + 0.5f, b.y + 0.5f, zoom)

    private val pasar = HashMap<Int, List<Benda>>()

    /** Lantai pasar, lalu lapak dan barangnya. */
    private fun bagianPasar(n: Int): List<Benda> {
        val zaman = permainan.zaman(n).ordinal
        return pasar.getOrPut(n * 8 + zaman) {
            val r = rupa[n]
            listOf(Benda(gambar.berwarna("pasar_lantai_${r.rumpun}_$zaman", r), 0f, 0f)) +
                BAGIAN_PASAR.mapIndexed { k, (x, y) -> Benda(gambar.berwarna("pasar_${k}_${r.rumpun}_$zaman", r), x, y) }
        }
    }

    /** Sebutkan semua benda yang berdiri di alun-alun dan pasar, untuk diurutkan bersama orang. */
    fun berdiri(gedung: List<Bangunan>, tampak: (Int, Int) -> Boolean, aksi: (Gambar.Sprite, Float, Float) -> Unit) {
        for (n in rupa.indices) {
            val a = permainan.alun(n) ?: continue
            if (!tampak(a.x + a.lebar / 2, a.y + a.tinggi / 2)) continue
            val hiasan = hiasan(n)
            for (k in 1 until hiasan.size) aksi(hiasan[k].gambar, a.x + a.lebar / 2f + hiasan[k].x, a.y + a.tinggi / 2f + hiasan[k].y)
        }
        for (b in gedung) if (b.jenis == JenisBangunan.PASAR && b.selesai && !b.runtuh) {
            val bagian = bagianPasar(b.pihak)
            for (k in 1 until bagian.size) aksi(bagian[k].gambar, b.x + 0.5f + bagian[k].x, b.y + 0.5f + bagian[k].y)
            // Malam hari pasar tutup: tanpa pedagang.
            if (!permainan.malam) for ((n, letak) in PENJUAL.withIndex()) {
                aksi(penjual(b, n), b.x + 0.5f + letak.first, b.y + 0.5f + letak.second)
            }
        }
    }

    private val penjual = HashMap<Int, Array<Gambar.Sprite>>()

    /** Pedagang ke-[n] di pasar [b]; menawarkan dagangannya bila ada pengunjung di dekatnya. */
    private fun penjual(b: Bangunan, n: Int): Gambar.Sprite {
        val deret = penjual.getOrPut(b.pihak * PENJUAL.size + n) {
            val r = rupa[b.pihak]
            Array(ISYARAT) { gambar.berwarna("penjual_${n}_${r.rumpun}_$it", r) }
        }
        return deret[isyarat(b.id * 4 + n)]
    }

    companion object {
        /** Letak lapak dan pedagang dari tengah pasar; sama dengan di tools/gambar_kota.py. */
        private val BAGIAN_PASAR = listOf(
            -0.6f to -1f, 0.8f to -1f, -1f to 0.2f, 0.1f to 0.85f, 0.92f to 0.15f,
            -0.85f to 1.1f, 1.05f to 1f, -0.5f to -0.55f, -0.55f to 0.2f, 0.08f to 0.35f,
        )
        private val PENJUAL = listOf(-0.5f to -0.55f, -0.55f to 0.2f, 0.08f to 0.35f, 0.5f to 0.02f)
        /** Bingkai gerak tangan: 0 = diam, 1..3 = gerakannya, 4..6 = di antara diam dan gerakan itu. */
        const val ISYARAT = 7
        private val URUTAN = intArrayOf(0, 1, 1, 0, 2, 2, 0, 3, 3)
        private const val LAMA = 260L

        /** Bingkai gerak tangan orang yang bercakap menghadap [arah]; dua orang yang berhadapan bergantian. */
        fun isyarat(arah: Int, y: Float) = isyarat(arah / 4 + 2 * (y * 2).toInt())

        /** Bingkai gerak tangan orang bernomor [n] sekarang: yang genap dan ganjil bergantian bergerak dan mendengarkan. */
        fun isyarat(n: Int): Int {
            val jam = SystemClock.uptimeMillis()
            if ((jam / (LAMA * URUTAN.size) + n) % 2 != 0L) return 0
            val kini = URUTAN[((jam + n * LAMA) / LAMA % URUTAN.size).toInt()]
            val tadi = URUTAN[((jam + n * LAMA - 120) / LAMA % URUTAN.size).toInt()]
            return if (kini != tadi && (kini == 0 || tadi == 0)) 3 + maxOf(kini, tadi) else kini
        }
    }
}

/**
 * Benda tinggi yang tergambar di bingkai ini, supaya api obor di belakangnya tidak menembusnya
 * (api digambar paling akhir, di atas gelapnya malam).
 */
internal class Penutup(private val kamera: KameraIso) {
    private var benda = arrayOfNulls<Gambar.Sprite>(256)
    /** Tiga angka tiap benda: x, y, dan letaknya dari belakang ke depan. */
    private var angka = FloatArray(benda.size * 3)
    private var banyak = 0

    fun kosongkan() { banyak = 0 }

    fun catat(s: Gambar.Sprite, x: Float, y: Float, letak: Float = x + y) {
        if (banyak == benda.size) {
            benda = benda.copyOf(banyak * 2)
            angka = angka.copyOf(banyak * 6)
        }
        benda[banyak] = s
        angka[banyak * 3] = x
        angka[banyak * 3 + 1] = y
        angka[banyak * 3 + 2] = letak
        banyak++
    }

    /** Titik layar (px, py) tertimpa benda yang berdiri di depan [letak]. */
    fun menutupi(px: Float, py: Float, letak: Float, zoom: Float): Boolean {
        for (i in 0 until banyak) {
            if (angka[i * 3 + 2] <= letak) continue
            val s = benda[i]!!
            val gx = (px - kamera.keLayarX(angka[i * 3], angka[i * 3 + 1])) / zoom + s.jangkarX
            val gy = (py - kamera.keLayarY(angka[i * 3], angka[i * 3 + 1])) / zoom + s.jangkarY
            if (gx < 0f || gy < 0f || gx >= s.lebar || gy >= s.tinggi) continue
            val b = s.bitmap
            // Bayangan yang tembus pandang tidak menutupi.
            if (b.getPixel((gx * b.width / s.lebar).toInt(), (gy * b.height / s.tinggi).toInt()) ushr 24 > 200) return true
        }
        return false
    }
}
