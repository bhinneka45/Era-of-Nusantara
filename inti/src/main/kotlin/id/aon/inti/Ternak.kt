package id.aon.inti

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Hewan kandang dan geraknya. Geraknya hanya untuk tampilan: letaknya ditentukan sepenuhnya oleh
 * waktu permainan, jadi tidak perlu disimpan dan ikut berhenti saat permainan dijeda.
 *
 * [laju] = petak per detik saat berjalan; [detikMakan] = lama makan di tiap titik.
 * [titik] = rute tiap ekor (x, y dari pusat kandang). Daerahnya terpisah supaya tidak saling
 * menembus, dan sudut belakang (tempat teduhan) dihindari.
 */
enum class Ternak(val bunyi: Bunyi, val laju: Float, val detikMakan: Float, private val titik: Array<FloatArray>) {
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

    /** [dx], [dy] dari pusat kandang; [lama] = detik sejak mulai berjalan atau makan. */
    class Keadaan(val dx: Float, val dy: Float, val arah: Int, val berjalan: Boolean, val lama: Float)

    fun keadaan(ekor: Int, waktu: Float, benih: Int): Keadaan {
        val t = titik[ekor]
        val n = t.size / 2
        fun jarak(i: Int): Float {
            val j = (i + 1) % n
            return hypot(t[j * 2] - t[i * 2], t[j * 2 + 1] - t[i * 2 + 1])
        }
        var putaran = 0f
        for (i in 0 until n) putaran += detikMakan + jarak(i) / laju
        var sisa = (waktu + benih.mod(97) * 0.37f + ekor * 3.1f).mod(putaran)
        for (i in 0 until n) {
            val j = (i + 1) % n
            val x = t[i * 2]
            val y = t[i * 2 + 1]
            val arah = (atan2(t[j * 2 + 1] - y, t[j * 2] - x) / (Math.PI / 4).toFloat()).roundToInt().mod(8)
            // Makan menghadap arah yang akan dituju, lalu berjalan.
            if (sisa < detikMakan) return Keadaan(x, y, arah, false, sisa)
            sisa -= detikMakan
            val lamaJalan = jarak(i) / laju
            if (sisa < lamaJalan) {
                val f = sisa / lamaJalan
                return Keadaan(x + (t[j * 2] - x) * f, y + (t[j * 2 + 1] - y) * f, arah, true, sisa)
            }
            sisa -= lamaJalan
        }
        return Keadaan(t[0], t[1], 0, false, 0f)
    }
}
