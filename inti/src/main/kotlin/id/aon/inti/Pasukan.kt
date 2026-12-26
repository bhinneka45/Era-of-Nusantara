package id.aon.inti

/**
 * Jenis unit. Urutannya ikut tersimpan: tambahkan hanya di akhir.
 *
 * [nyawa] dan [daya] bertambah [nyawaZaman] dan [dayaZaman] tiap naik zaman. [jangkau] = jarak
 * serang dalam petak (0 = harus bersebelahan), [jeda] = detik antara dua serangan, [laju] =
 * pengali kecepatan berjalan, [tempat] = jatah tempat tinggal.
 */
enum class JenisUnit(
    val nama: String,
    val nyawa: Int, val nyawaZaman: Int,
    val daya: Int, val dayaZaman: Int,
    val jangkau: Float = 0f,
    val jeda: Float = 1f,
    val laju: Float = 1f,
    val tempat: Int = 1,
) {
    WARGA("warga", 25, 5, 2, 1),
    /** Bertombak dan berperisai: menahan panah, menghentikan gajah. */
    PRAJURIT("prajurit", 60, 20, 8, 3),
    PEMANAH("pemanah", 40, 12, 8, 2, jangkau = 5f, jeda = 1.5f),
    /** Berpedang tanpa perisai: lincah menembus barisan tombak, tetapi rapuh terhadap panah. */
    PENDEKAR("pendekar", 50, 18, 9, 3, laju = 1.2f),
    GAJAH("gajah perang", 210, 55, 17, 4, jeda = 1.6f, laju = 0.8f, tempat = 2);

    val jarakJauh get() = jangkau > 0f

    /** Pengali kerusakan [this] terhadap [lawan]. */
    fun unggul(lawan: JenisUnit): Float = when {
        this == PRAJURIT && lawan == PEMANAH -> 1.25f
        this == PRAJURIT && lawan == GAJAH -> 2f
        this == PENDEKAR && lawan == PRAJURIT -> 1.5f
        this == PEMANAH && lawan == PENDEKAR -> 1.75f
        // Perisai prajurit menahan sebagian anak panah.
        this == PEMANAH && lawan == PRAJURIT -> 0.8f
        else -> 1f
    }

    /** Pengali kerusakan terhadap bangunan. */
    val gempur get() = when (this) { GAJAH -> 3f; PEMANAH -> 0.3f; else -> 1f }

    /** Satu baris untuk pemain: untuk apa satuan ini. */
    val keunggulan get() = when (this) {
        WARGA -> "bekerja dan membangun"
        PRAJURIT -> "unggul atas pemanah dan gajah"
        PEMANAH -> "memanah dari jauh, unggul atas pendekar"
        PENDEKAR -> "lincah, unggul atas prajurit"
        GAJAH -> "menerjang kerumunan dan bangunan"
    }
}

/** Unit yang bisa dilatih, di bangunan [tempat], sejak [zaman]. Urutannya ikut tersimpan. */
enum class Latihan(
    val unit: JenisUnit, val tempat: JenisBangunan,
    val makanan: Int, val emas: Int, val lama: Float,
    val kayu: Int = 0, val zaman: Zaman = Zaman.WANUA,
) {
    WARGA(JenisUnit.WARGA, JenisBangunan.CANDI, 50, 0, 10f),
    PRAJURIT(JenisUnit.PRAJURIT, JenisBangunan.BARAK, 60, 20, 15f),
    PEMANAH(JenisUnit.PEMANAH, JenisBangunan.BARAK, 0, 25, 15f, kayu = 60, zaman = Zaman.KEDATUAN),
    PENDEKAR(JenisUnit.PENDEKAR, JenisBangunan.BARAK, 60, 25, 15f, zaman = Zaman.KEDATUAN),
    GAJAH(JenisUnit.GAJAH, JenisBangunan.BARAK, 160, 90, 35f, zaman = Zaman.KEMAHARAJAAN);

    val nama get() = unit.nama
    val biaya get() = listOf(Sumber.MAKANAN to makanan, Sumber.KAYU to kayu, Sumber.EMAS to emas).filter { it.second > 0 }
}

/** Yang ditempa di bengkel, masing-masing dua tingkat; biayanya dikalikan tingkatnya. Urutannya ikut tersimpan. */
enum class Ilmu(val nama: String, val makanan: Int, val kayu: Int, val emas: Int, val batu: Int, val manfaat: String) {
    BILAH("Bilah", 100, 0, 80, 0, "serangan pasukan +15%"),
    PERISAI("Perisai", 0, 100, 80, 0, "pasukan menahan 12% kerusakan"),
    PERKAKAS("Perkakas", 0, 120, 0, 40, "warga bekerja 10% lebih cepat");

    /** Zaman yang diperlukan untuk [tingkat] 1 atau 2. */
    fun zaman(tingkat: Int) = Zaman.values()[tingkat]
    fun lama(tingkat: Int) = 20f + 10f * tingkat
    fun biaya(tingkat: Int) = listOf(
        Sumber.MAKANAN to makanan * tingkat, Sumber.KAYU to kayu * tingkat, Sumber.EMAS to emas * tingkat, Sumber.BATU to batu * tingkat,
    ).filter { it.second > 0 }

    companion object {
        const val TINGKAT_MAKS = 2
        const val BILAH_PER_TINGKAT = 0.15f
        const val PERISAI_PER_TINGKAT = 0.12f
        const val PERKAKAS_PER_TINGKAT = 0.1f
    }
}

/** Pangkat satuan tempur menurut banyak lawan bersenjata yang dikalahkannya. */
enum class Pangkat(val nama: String, val perlu: Int, val bonus: Float) {
    BIASA("", 0, 0f),
    HULUBALANG("Hulubalang", 3, 0.15f),
    SENAPATI("Senapati", 7, 0.3f);

    companion object {
        fun dari(kalahkan: Int) = values().last { kalahkan >= it.perlu }
    }
}

/** Anak panah yang sedang terbang ke [sasaran] atau [gedung]; lukanya terjadi saat tiba. [menara] = dilepas dari menara. */
class Panah internal constructor(
    val x0: Float, val y0: Float, internal val penyerang: Warga?,
    internal val sasaran: Warga?, internal val gedung: Bangunan?,
    var x1: Float, var y1: Float,
    val menara: Bangunan? = null,
) {
    var terbang = 0f
        internal set
    internal var lama = 0.1f
    /** Panah beruntun dari menara menunggu gilirannya. */
    val dilepas get() = terbang >= 0f
    /** 0 (dilepas) sampai 1 (tiba). */
    val fase get() = (terbang / lama).coerceIn(0f, 1f)
}
