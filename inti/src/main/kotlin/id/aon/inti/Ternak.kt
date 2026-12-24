package id.aon.inti

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Hewan kandang. [laju] = petak per detik saat berjalan; [detikMakan] = lama makan di tiap titik.
 * [titik] = rute tiap ekor di dalam kandang (x, y dari pusat). Sudut belakang (teduhan) dihindari.
 */
enum class Ternak(val bunyi: Bunyi, val laju: Float, val detikMakan: Float, internal val titik: Array<FloatArray>) {
    KERBAU(
        Bunyi.TERNAK, 0.22f, 4.5f,
        arrayOf(
            floatArrayOf(0.75f, -0.75f, 0.3f, -0.3f, 0.8f, 0.05f, 0.25f, -0.8f),
            floatArrayOf(-0.75f, 0.5f, -0.1f, 0.8f, 0.35f, 0.45f, -0.5f, 0.75f),
        ),
    ),
    AYAM(
        Bunyi.TERNAK_AYAM, 0.3f, 1.8f,
        arrayOf(
            floatArrayOf(0.55f, -0.8f, 0.85f, -0.5f, 0.5f, -0.35f, 0.25f, -0.7f),
            floatArrayOf(0.75f, 0f, 0.4f, 0.2f, 0.2f, -0.1f, 0.6f, -0.1f),
            floatArrayOf(0.75f, 0.55f, 0.5f, 0.8f, 0.35f, 0.5f, 0.65f, 0.4f),
            floatArrayOf(-0.1f, 0.5f, 0.15f, 0.8f, -0.25f, 0.8f, -0.2f, 0.35f),
            floatArrayOf(-0.7f, 0.3f, -0.45f, 0.6f, -0.75f, 0.75f, -0.4f, 0.15f),
        ),
    ),
    DOMBA(
        Bunyi.TERNAK_DOMBA, 0.18f, 4f,
        arrayOf(
            floatArrayOf(0.7f, -0.7f, 0.35f, -0.35f, 0.8f, -0.15f, 0.25f, -0.75f),
            floatArrayOf(0.7f, 0.45f, 0.2f, 0.75f, 0.3f, 0.3f, 0.75f, 0.8f),
            floatArrayOf(-0.7f, 0.3f, -0.2f, 0.45f, -0.6f, 0.8f, -0.35f, 0.1f),
        ),
    );

    val banyak get() = titik.size
}

/** PULANG: pintu masih terbuka, menunggu semua hewan masuk sebelum ditutup. */
enum class Pintu { TERTUTUP, TERBUKA, PULANG }

/** Satu ekor. [dx], [dy] dari pusat kandang; [lama] = detik sejak mulai berjalan atau diam. */
class Hewan internal constructor(var dx: Float, var dy: Float) {
    var arah = 0
        internal set
    var berjalan = false
        internal set
    var lama = 0f
        internal set
    /** Sudah melewati pintu keluar dan belum masuk lagi. */
    var diLuar = false
        internal set
    internal val antrean = ArrayDeque<Pair<Float, Float>>()
    /** Titik yang dilalui di luar, untuk pulang lewat jalan yang sama. */
    internal val jejak = ArrayList<Pair<Float, Float>>()
    internal var rehat = 0f
    internal var ke = 0
    internal var singgah = 0
    internal var pulang = false
}

/**
 * Hewan dan pintu satu kandang. Pintu buka-tutup sendiri secara berkala; selama terbuka hewan
 * boleh keluar, berkeliaran di sekitar kandang, lalu pulang. Tidak ikut disimpan.
 */
class Kawanan(val jenis: Ternak, benih: Int) {
    private val acak = Random(benih)
    var pintu = Pintu.TERTUTUP
        private set
    /** Detik sampai pintu berubah sendiri. */
    private var sisa = DETIK_TERTUTUP * (0.3f + acak.nextFloat() * 0.7f)
    val ekor = jenis.titik.map { t -> Hewan(t[0], t[1]).also { it.rehat = acak.nextFloat() * jenis.detikMakan } }

    fun buka() {
        pintu = Pintu.TERBUKA
        sisa = DETIK_TERBUKA
    }

    /** Memanggil pulang; pintu menutup setelah semuanya di dalam. */
    fun tutup() {
        if (pintu != Pintu.TERBUKA) return
        pintu = Pintu.PULANG
        for (h in ekor) if (h.diLuar && !h.pulang) {
            // Berbalik di jalan yang sedang ditempuh: titik tujuan terakhir dibuang.
            if (h.jejak.size > 1) h.jejak.removeAt(h.jejak.lastIndex)
            pulangkan(h)
        }
    }

    /** [bebas] = garis lurus antara dua titik (dari pusat kandang) boleh dilalui di luar pagar. */
    fun perbarui(detik: Float, bebas: (Float, Float, Float, Float) -> Boolean) {
        sisa -= detik
        if (sisa <= 0f) when (pintu) {
            Pintu.TERTUTUP -> buka()
            Pintu.TERBUKA -> tutup()
            Pintu.PULANG -> Unit
        }
        for (h in ekor) gerak(h, detik, bebas)
        if (pintu == Pintu.PULANG && ekor.none { it.diLuar }) {
            pintu = Pintu.TERTUTUP
            sisa = DETIK_TERTUTUP
        }
    }

    private fun pulangkan(h: Hewan) {
        h.pulang = true
        h.rehat = 0f
        h.antrean.clear()
        for (i in h.jejak.indices.reversed()) h.antrean.add(h.jejak[i])
        h.antrean.add(PINTU_DALAM to 0f)
        val t = jenis.titik[ekor.indexOf(h)]
        h.antrean.add(t[h.ke * 2] to t[h.ke * 2 + 1])
    }

    private fun gerak(h: Hewan, detik: Float, bebas: (Float, Float, Float, Float) -> Boolean) {
        if (h.antrean.isEmpty()) {
            if (h.berjalan) {
                h.berjalan = false
                h.lama = 0f
                h.rehat = jenis.detikMakan
            }
            h.lama += detik
            h.rehat -= detik
            if (h.rehat <= 0f) rencanakan(h, bebas)
            return
        }
        if (!h.berjalan) { h.berjalan = true; h.lama = 0f }
        h.lama += detik
        var langkah = jenis.laju * detik * if (h.pulang) 1.6f else 1f
        while (langkah > 0f && h.antrean.isNotEmpty()) {
            val (tx, ty) = h.antrean.first()
            val jarak = hypot(tx - h.dx, ty - h.dy)
            if (jarak > 0.001f) h.arah = (atan2(ty - h.dy, tx - h.dx) / (Math.PI / 4).toFloat()).roundToInt().mod(8)
            if (jarak <= langkah) {
                h.dx = tx; h.dy = ty
                h.antrean.removeFirst()
                langkah -= jarak
                // Tiba di sisi dalam pintu saat pulang: sudah masuk.
                if (h.pulang && tx == PINTU_DALAM && ty == 0f) { h.diLuar = false; h.pulang = false; h.jejak.clear() }
            } else {
                h.dx += (tx - h.dx) * langkah / jarak
                h.dy += (ty - h.dy) * langkah / jarak
                langkah = 0f
            }
        }
    }

    private fun rencanakan(h: Hewan, bebas: (Float, Float, Float, Float) -> Boolean) {
        if (!h.diLuar) {
            if (pintu == Pintu.TERBUKA && sisa > 8f && acak.nextFloat() < 0.6f) {
                h.diLuar = true
                h.singgah = 2 + acak.nextInt(4)
                h.jejak.clear()
                h.jejak.add(PINTU_LUAR to 0f)
                h.antrean.add(PINTU_DALAM to 0f)
                h.antrean.add(PINTU_LUAR to 0f)
            } else {
                val t = jenis.titik[ekor.indexOf(h)]
                h.ke = (h.ke + 1) % (t.size / 2)
                h.antrean.add(t[h.ke * 2] to t[h.ke * 2 + 1])
            }
            return
        }
        if (h.singgah > 0) {
            h.singgah--
            val (ax, ay) = h.jejak.last()
            repeat(10) {
                val x = -JELAJAH + acak.nextFloat() * 2 * JELAJAH
                val y = -JELAJAH + acak.nextFloat() * 2 * JELAJAH
                if (abs(x - ax) + abs(y - ay) < 3f && bebas(ax, ay, x, y)) {
                    h.jejak.add(x to y)
                    h.antrean.add(x to y)
                    return
                }
            }
        }
        // Puas berkeliling: pulang lewat jalan yang sama.
        if (h.jejak.size > 1) h.jejak.removeAt(h.jejak.lastIndex)
        pulangkan(h)
    }

    companion object {
        const val DETIK_TERTUTUP = 25f
        const val DETIK_TERBUKA = 40f
        /** Titik di sisi dalam dan luar pintu (sisi +x), dari pusat kandang. */
        const val PINTU_DALAM = 1.1f
        const val PINTU_LUAR = 2.05f
        /** Sejauh ini hewan boleh berkeliling dari pusat kandang. */
        const val JELAJAH = 4f
    }
}
