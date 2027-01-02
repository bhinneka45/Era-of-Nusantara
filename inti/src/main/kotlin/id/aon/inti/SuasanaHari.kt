package id.aon.inti

/**
 * Arah bayangan benda di layar menurut matahari atau bulan: ujung benda setinggi h jatuh sejauh
 * [x] * h ke kanan dan [y] * h ke atas dari kakinya. [pekat] 0..1.
 */
class Bayangan(val x: Float, val y: Float, val pekat: Float)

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
    /** Kontras di sekitar nada tengah; 1 = asli. */
    val kontras get() = n[4]
    /** Tambahan warna pada bagian gelap (cahaya langit), 0..255. */
    val bayangMerah get() = n[5]
    val bayangHijau get() = n[6]
    val bayangBiru get() = n[7]
    /** Tambahan warna pada bagian terang (matahari atau bulan), 0..255. */
    val sorotMerah get() = n[8]
    val sorotHijau get() = n[9]
    val sorotBiru get() = n[10]
    /** Kabut pagi 0..1. */
    val kabut get() = n[11]
    /** Seberapa terasa malamnya 0..1: menentukan terangnya obor dan jendela. */
    val malam get() = n[12]

    companion object {
        // jam | merah hijau biru | pekat kontras | bayang r g b | sorot r g b | kabut | malam
        private val TITIK = arrayOf(
            floatArrayOf(0f, .37f, .49f, .76f, .6f, 1.04f, 2f, 8f, 20f, -4f, 0f, 8f, 0f, 1f),
            floatArrayOf(4f, .37f, .49f, .76f, .6f, 1.04f, 2f, 8f, 20f, -4f, 0f, 8f, 0f, 1f),
            // Fajar: sejuk dan berkabut.
            floatArrayOf(5f, .6f, .62f, .8f, .72f, .98f, 8f, 8f, 22f, 6f, 0f, 6f, .34f, .7f),
            // Matahari terbit: sorot hangat, bayangan tetap sejuk.
            floatArrayOf(6f, 1.02f, .89f, .82f, .9f, 1f, 0f, 4f, 18f, 20f, 8f, -6f, .45f, .15f),
            // Pagi keemasan.
            floatArrayOf(7.5f, 1.03f, .97f, .86f, .96f, 1.05f, -2f, 2f, 12f, 16f, 8f, -8f, .22f, 0f),
            floatArrayOf(9.5f, 1.01f, 1.01f, .96f, .98f, 1.07f, -3f, 0f, 8f, 6f, 4f, -4f, 0f, 0f),
            // Tengah hari: netral.
            floatArrayOf(12f, 1.02f, 1.02f, 1f, .94f, 1.09f, -2f, 0f, 6f, 4f, 3f, -2f, 0f, 0f),
            floatArrayOf(15f, 1.03f, 1f, .94f, .98f, 1.07f, -3f, 0f, 8f, 10f, 5f, -6f, 0f, 0f),
            // Sore keemasan.
            floatArrayOf(16.5f, 1.08f, .95f, .8f, 1.02f, 1.05f, -4f, 0f, 14f, 22f, 8f, -14f, 0f, 0f),
            // Petang.
            floatArrayOf(17.75f, 1.05f, .82f, .7f, 1f, 1.03f, 2f, -2f, 20f, 24f, 2f, -14f, 0f, .1f),
            // Senja.
            floatArrayOf(18.75f, .72f, .6f, .8f, .82f, 1f, 8f, 4f, 24f, 10f, -2f, 8f, .08f, .65f),
            floatArrayOf(20f, .41f, .51f, .77f, .65f, 1.03f, 2f, 8f, 22f, -4f, 0f, 8f, .1f, 1f),
            floatArrayOf(24f, .37f, .49f, .76f, .6f, 1.04f, 2f, 8f, 20f, -4f, 0f, 8f, 0f, 1f),
        )

        // jam | arah x (kanan positif) | arah y (atas positif) | pekat
        // Terbit di timur (kanan layar), jadi pagi bayangan jatuh ke kiri. Di antara matahari dan bulan
        // pekatnya nol, sehingga arahnya boleh berbalik tanpa terlihat.
        private val LINTASAN = arrayOf(
            floatArrayOf(0f, -.15f, .62f, .22f),
            floatArrayOf(3f, .8f, .66f, .18f),
            floatArrayOf(5f, 1.4f, .7f, 0f),
            floatArrayOf(5.5f, -2f, .7f, 0f),
            floatArrayOf(6.5f, -1.7f, .7f, .30f),
            floatArrayOf(9f, -.9f, .6f, .40f),
            floatArrayOf(12f, -.15f, .55f, .46f),
            floatArrayOf(15f, .8f, .6f, .42f),
            floatArrayOf(17.5f, 1.8f, .7f, .30f),
            floatArrayOf(18.6f, 2.1f, .72f, 0f),
            floatArrayOf(19.4f, -1.4f, .7f, 0f),
            floatArrayOf(21f, -1f, .66f, .20f),
            floatArrayOf(24f, -.15f, .62f, .22f),
        )

        fun bayangan(jam: Float): Bayangan {
            val h = jam.mod(24f)
            val i = (1 until LINTASAN.size).first { h <= LINTASAN[it][0] }
            val a = LINTASAN[i - 1]
            val b = LINTASAN[i]
            val t = (h - a[0]) / (b[0] - a[0])
            fun antara(n: Int) = a[n] + (b[n] - a[n]) * t
            return Bayangan(antara(1), antara(2), antara(3))
        }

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
