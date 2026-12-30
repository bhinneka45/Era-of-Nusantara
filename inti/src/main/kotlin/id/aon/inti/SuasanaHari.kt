package id.aon.inti

/**
 * Cahaya menurut jam permainan, berubah terus-menerus dari fajar sampai malam. Dipakai untuk mewarnai
 * seluruh pemandangan.
 */
class SuasanaHari private constructor(private val n: FloatArray) {
    /** Pengali warna. */
    val merah get() = n[0]
    val hijau get() = n[1]
    val biru get() = n[2]
    /** Kepekatan warna; 1 = asli. */
    val pekat get() = n[3]
    /** Tambahan warna pada bagian gelap (cahaya langit), 0..255. */
    val langitMerah get() = n[4]
    val langitHijau get() = n[5]
    val langitBiru get() = n[6]
    /** Sorot matahari dari arah terbit atau terbenamnya, ARGB. */
    val sorot get() = (n[7].toInt() shl 24) or (n[8].toInt() shl 16) or (n[9].toInt() shl 8) or n[10].toInt()
    /** Kabut pagi 0..1. */
    val kabut get() = n[11]
    /** Seberapa terasa malamnya 0..1: menentukan terangnya obor dan jendela. */
    val malam get() = n[12]

    companion object {
        // jam | merah hijau biru pekat | langit r g b | sorot a r g b | kabut | malam
        private val TITIK = arrayOf(
            floatArrayOf(0f, .34f, .46f, .80f, .50f, 2f, 6f, 16f, 0f, 150f, 110f, 220f, 0f, 1f),
            floatArrayOf(4f, .34f, .46f, .80f, .50f, 2f, 6f, 16f, 0f, 150f, 110f, 220f, 0f, 1f),
            // Fajar: ungu, berkabut.
            floatArrayOf(5f, .56f, .50f, .78f, .66f, 14f, 6f, 24f, 100f, 170f, 110f, 210f, .55f, .75f),
            // Matahari terbit: jingga kemerahan.
            floatArrayOf(6f, 1.00f, .75f, .70f, .90f, 22f, 6f, 10f, 125f, 255f, 146f, 112f, .80f, .20f),
            // Pagi keemasan.
            floatArrayOf(7.5f, 1.13f, .96f, .74f, 1.00f, 8f, 2f, 0f, 88f, 255f, 198f, 108f, .35f, 0f),
            floatArrayOf(9.5f, 1.05f, 1.03f, .94f, .96f, 0f, 0f, 2f, 40f, 255f, 236f, 180f, 0f, 0f),
            // Tengah hari: putih terik.
            floatArrayOf(12f, 1.10f, 1.11f, 1.09f, .88f, 6f, 6f, 6f, 24f, 255f, 250f, 232f, 0f, 0f),
            floatArrayOf(15f, 1.10f, 1.02f, .88f, .98f, 2f, 0f, 0f, 44f, 255f, 222f, 150f, 0f, 0f),
            // Sore keemasan.
            floatArrayOf(16.5f, 1.19f, .94f, .68f, 1.06f, 8f, 0f, 0f, 90f, 255f, 176f, 80f, 0f, 0f),
            // Petang: langit merah.
            floatArrayOf(17.75f, 1.14f, .70f, .50f, 1.08f, 20f, 0f, 8f, 135f, 255f, 104f, 52f, 0f, .10f),
            // Senja: ungu.
            floatArrayOf(18.75f, .76f, .52f, .70f, .85f, 16f, 4f, 22f, 96f, 208f, 88f, 148f, .10f, .65f),
            floatArrayOf(20f, .40f, .49f, .82f, .56f, 4f, 6f, 18f, 0f, 150f, 110f, 220f, .12f, 1f),
            floatArrayOf(24f, .34f, .46f, .80f, .50f, 2f, 6f, 16f, 0f, 150f, 110f, 220f, 0f, 1f),
        )

        /** Jam 0..24 pada [waktu] detik permainan; permainan dimulai pukul 06.00. */
        fun jam(waktu: Float): Float {
            val j = waktu.coerceAtLeast(0f).mod(Permainan.DETIK_SIANG + Permainan.DETIK_MALAM)
            val sejakEnam = if (j < Permainan.DETIK_SIANG) j / Permainan.DETIK_SIANG * 12f
            else 12f + (j - Permainan.DETIK_SIANG) / Permainan.DETIK_MALAM * 12f
            return (6f + sejakEnam).mod(24f)
        }

        /** Sebutan bagian hari pada [jam]. */
        fun nama(jam: Float): String {
            val h = jam.mod(24f)
            return when {
                h < 4.5f -> "malam"
                h < 6.25f -> "fajar"
                h < 10f -> "pagi"
                h < 15f -> "siang"
                h < 17f -> "sore"
                h < 19f -> "petang"
                else -> "malam"
            }
        }

        fun pada(jam: Float): SuasanaHari {
            val h = jam.mod(24f)
            val i = (1 until TITIK.size).first { h <= TITIK[it][0] }
            val a = TITIK[i - 1]
            val b = TITIK[i]
            val t = (h - a[0]) / (b[0] - a[0])
            return SuasanaHari(FloatArray(a.size - 1) { a[it + 1] + (b[it + 1] - a[it + 1]) * t })
        }
    }
}
