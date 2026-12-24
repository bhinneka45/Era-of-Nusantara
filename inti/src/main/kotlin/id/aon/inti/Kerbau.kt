package id.aon.inti

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Gerak kerbau di peternakan. Hanya untuk tampilan: letaknya ditentukan sepenuhnya oleh waktu
 * permainan, jadi tidak perlu disimpan dan ikut berhenti saat permainan dijeda.
 */
object Kerbau {
    const val BANYAK = 2
    /** Petak per detik saat berjalan. */
    const val LAJU = 0.22f
    /** Lama merumput di tiap titik. */
    const val DETIK_MAKAN = 4.5f

    /** [dx], [dy] dari pusat peternakan; [lama] = detik sejak mulai berjalan atau merumput. */
    class Keadaan(val dx: Float, val dy: Float, val arah: Int, val berjalan: Boolean, val lama: Float)

    // Tiap ekor punya daerah sendiri supaya tidak saling menembus; sudut teduhan dihindari.
    private val TITIK = arrayOf(
        floatArrayOf(0.75f, -0.75f, 0.3f, -0.3f, 0.8f, 0.05f, 0.25f, -0.8f),
        floatArrayOf(-0.75f, 0.5f, -0.1f, 0.8f, 0.35f, 0.45f, -0.5f, 0.75f),
    )

    fun keadaan(ekor: Int, waktu: Float, benih: Int): Keadaan {
        val t = TITIK[ekor]
        val n = t.size / 2
        fun jarak(i: Int): Float {
            val j = (i + 1) % n
            return hypot(t[j * 2] - t[i * 2], t[j * 2 + 1] - t[i * 2 + 1])
        }
        var putaran = 0f
        for (i in 0 until n) putaran += DETIK_MAKAN + jarak(i) / LAJU
        var sisa = (waktu + benih.mod(97) * 0.37f + ekor * 3.1f).mod(putaran)
        for (i in 0 until n) {
            val j = (i + 1) % n
            val x = t[i * 2]
            val y = t[i * 2 + 1]
            val arah = (atan2(t[j * 2 + 1] - y, t[j * 2] - x) / (Math.PI / 4).toFloat()).roundToInt().mod(8)
            // Merumput menghadap arah yang akan dituju, lalu berjalan.
            if (sisa < DETIK_MAKAN) return Keadaan(x, y, arah, false, sisa)
            sisa -= DETIK_MAKAN
            val lamaJalan = jarak(i) / LAJU
            if (sisa < lamaJalan) {
                val f = sisa / lamaJalan
                return Keadaan(x + (t[j * 2] - x) * f, y + (t[j * 2 + 1] - y) * f, arah, true, sisa)
            }
            sisa -= lamaJalan
        }
        return Keadaan(t[0], t[1], 0, false, 0f)
    }
}
