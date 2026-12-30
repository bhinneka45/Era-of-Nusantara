package id.aon.inti

/**
 * Warna cahaya menurut jam permainan, untuk mewarnai seluruh pemandangan: pengali merah, hijau, biru,
 * dan kepekatan warnanya (1 = asli).
 */
class SuasanaHari(val merah: Float, val hijau: Float, val biru: Float, val pekat: Float) {
    companion object {
        /** Jam, lalu merah, hijau, biru, pekat; berulang tiap 24 jam. */
        private val TITIK = arrayOf(
            floatArrayOf(0f, 0.93f, 0.96f, 1.04f, 0.80f),
            floatArrayOf(5f, 0.95f, 0.94f, 1.03f, 0.82f),
            floatArrayOf(6.5f, 1.09f, 0.99f, 0.90f, 0.90f),
            floatArrayOf(9f, 1.03f, 1.01f, 0.96f, 0.90f),
            floatArrayOf(13f, 1.02f, 1.01f, 0.98f, 0.88f),
            floatArrayOf(16f, 1.07f, 1.00f, 0.92f, 0.90f),
            floatArrayOf(17.5f, 1.15f, 0.95f, 0.81f, 0.93f),
            floatArrayOf(19f, 0.99f, 0.91f, 0.97f, 0.84f),
            floatArrayOf(21f, 0.93f, 0.96f, 1.04f, 0.80f),
            floatArrayOf(24f, 0.93f, 0.96f, 1.04f, 0.80f),
        )

        /** Jam 0..24 pada [waktu] detik permainan; permainan dimulai pukul 06.00. */
        fun jam(waktu: Float): Float {
            val j = waktu.coerceAtLeast(0f).mod(Permainan.DETIK_SIANG + Permainan.DETIK_MALAM)
            val sejakEnam = if (j < Permainan.DETIK_SIANG) j / Permainan.DETIK_SIANG * 12f
            else 12f + (j - Permainan.DETIK_SIANG) / Permainan.DETIK_MALAM * 12f
            return (6f + sejakEnam).mod(24f)
        }

        fun pada(jam: Float): SuasanaHari {
            val h = jam.mod(24f)
            val i = (1 until TITIK.size).first { h <= TITIK[it][0] }
            val a = TITIK[i - 1]
            val b = TITIK[i]
            val n = (h - a[0]) / (b[0] - a[0])
            fun antara(k: Int) = a[k] + (b[k] - a[k]) * n
            return SuasanaHari(antara(1), antara(2), antara(3), antara(4))
        }
    }
}
