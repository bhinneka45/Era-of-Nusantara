package id.aon.inti

/**
 * Jenis unit. Urutannya ikut tersimpan: tambahkan hanya di akhir.
 *
 * [nyawa] dan [daya] bertambah [nyawaZaman] dan [dayaZaman] tiap naik zaman. [jangkau] = jarak
 * serang dalam petak (0 = harus bersebelahan), [jeda] = detik antara dua serangan, [laju] =
 * pengali kecepatan berjalan, [tempat] = jatah tempat tinggal (juga ruang yang dipakainya di kapal).
 * [laut] = kapal: hanya bisa berlayar. [muat] = ruang untuk penumpang.
 *
 * Laju dan jedanya sengaja berbeda semua. Yang unggul atas satuan lain bisa mengejarnya, atau
 * menembaknya dari jauh. Bila angkanya diubah, periksa lagi `PasukanTest.tiapSatuanPunyaPenangkal`.
 */
enum class JenisUnit(
    val nama: String,
    val nyawa: Int, val nyawaZaman: Int,
    val daya: Int, val dayaZaman: Int,
    val jeda: Float,
    val laju: Float,
    val jangkau: Float = 0f,
    val tempat: Int = 1,
    val laut: Boolean = false,
    val muat: Int = 0,
) {
    /** Memukul dengan alat kerjanya: pelan dan lemah. */
    WARGA("warga", 25, 5, 2, 1, jeda = 1.4f, laju = 1f),
    /** Bertombak dan berperisai: tangguh, menahan panah, menghentikan gajah. */
    PRAJURIT("prajurit", 60, 20, 9, 3, jeda = 1.1f, laju = 0.95f),
    /** Melukai dari jauh, tetapi lama membidik dan mudah terkejar. */
    PEMANAH("pemanah", 40, 12, 9, 2, jeda = 1.7f, laju = 0.9f, jangkau = 5f),
    /** Berpedang tanpa perisai: tercepat, tebasannya ringan tetapi beruntun, rapuh terhadap panah. */
    PENDEKAR("pendekar", 50, 18, 6, 2, jeda = 0.7f, laju = 1.3f),
    /** Paling lamban; sekali menghantam, semua yang di sekitar sasarannya ikut terluka. */
    GAJAH("gajah perang", 210, 55, 23, 6, jeda = 2.2f, laju = 0.75f, tempat = 2),
    /** Menjaring ikan di laut dan mengantarnya ke dermaga. */
    PERAHU("perahu nelayan", 45, 10, 0, 0, jeda = 1f, laju = 1.05f, laut = true),
    /** Kapal angkut besar bertiang ganda; tidak bersenjata. */
    JUNG("jung", 180, 50, 0, 0, jeda = 1f, laju = 1.15f, tempat = 2, laut = true, muat = 12),
    /** Kapal dayung bercadik yang ramping, berisi pemanah: pemburu di laut. */
    LANCARAN("lancaran", 130, 35, 12, 3, jeda = 1.5f, laju = 1.5f, jangkau = 5.5f, tempat = 2, laut = true),
    /** Jung bercetbang: pelurunya jauh dan melukai yang di sekitar sasarannya, tetapi lamban. */
    JUNG_PERANG("jung perang", 270, 70, 38, 9, jeda = 3.4f, laju = 0.85f, jangkau = 8f, tempat = 3, laut = true);

    val jarakJauh get() = jangkau > 0f
    /** Perlu ruang lebih dari satu petak. */
    internal val besar get() = this == GAJAH || laut && this != PERAHU
    /** Untuk berperang; warga, perahu nelayan, dan kapal angkut tidak. */
    val tempur get() = this != WARGA && daya > 0

    /** Pengali kerusakan [this] terhadap [lawan]. */
    fun unggul(lawan: JenisUnit): Float = when {
        this == PRAJURIT && lawan == PEMANAH -> 1.25f
        this == PRAJURIT && lawan == GAJAH -> 2f
        this == PENDEKAR && lawan == PRAJURIT -> 1.5f
        this == PEMANAH && lawan == PENDEKAR -> 1.75f
        // Perisai prajurit menahan sebagian anak panah.
        this == PEMANAH && lawan == PRAJURIT -> 0.8f
        this == LANCARAN && lawan == PRAJURIT -> 0.8f
        this == LANCARAN && lawan == JUNG_PERANG -> 1.6f
        this == LANCARAN && lawan.laut -> 1.25f
        // Perahu yang gesit sulit dibidik cetbang; orang di darat tersebar.
        this == JUNG_PERANG && (lawan == LANCARAN || !lawan.laut) -> 0.7f
        // Lambung kapal menahan anak panah dan tombak dari darat.
        !laut && this != GAJAH && lawan.laut -> 0.6f
        else -> 1f
    }

    /**
     * Pengali kerusakan terhadap bangunan. Gajah tetap yang terbaik, tetapi seekor pun perlu sekitar
     * sembilan hantaman untuk merobohkan sebuah rumah (lihat `PasukanTest.bangunanTidakRobohSekejap`).
     * Cetbang jung perang sedikit di bawah gajah, karena menembak dari jauh.
     */
    val gempur get() = when (this) { GAJAH -> 1.5f; PRAJURIT -> 0.5f; PENDEKAR, WARGA -> 0.4f; PEMANAH -> 0.15f; JUNG_PERANG -> 1f; LANCARAN -> 0.1f; PERAHU, JUNG -> 0f }

    /** Satu baris untuk pemain: untuk apa satuan ini. */
    val keunggulan get() = when (this) {
        WARGA -> "bekerja dan membangun"
        PRAJURIT -> "tangguh, unggul atas pemanah dan gajah"
        PEMANAH -> "memanah dari jauh, unggul atas pendekar"
        PENDEKAR -> "tercepat, unggul atas prajurit"
        GAJAH -> "lamban, menghantam kerumunan dan bangunan"
        PERAHU -> "menangkap ikan untuk makanan"
        JUNG -> "mengangkut $muat orang menyeberang laut (gajah dihitung dua)"
        LANCARAN -> "kapal perang cepat, unggul atas kapal lain"
        JUNG_PERANG -> "lamban, cetbangnya merobohkan bangunan dekat pantai"
    }

    companion object {
        /** Terjangan gajah: sasarannya terluka penuh, lawan lain sejauh ini darinya ikut terkena. */
        const val JARI_INJAK = 1.5f
        /** Sedekat ini dianggap tepat di bawah kakinya. */
        const val INTI_INJAK = 0.5f
        private const val INJAK_TERDEKAT = 0.6f
        private const val INJAK_TERJAUH = 0.2f

        /** Pecahan peluru cetbang: lawan lain sejauh ini dari titik jatuhnya mendapat [BAGIAN_LEDAK] kerusakannya. */
        const val JARI_LEDAK = 1.4f
        const val BAGIAN_LEDAK = 0.4f

        /** Bagian kerusakan bagi lawan sejauh [jarak] petak dari titik hantaman; makin jauh makin ringan. */
        fun bagianInjak(jarak: Float): Float = when {
            jarak <= INTI_INJAK -> INJAK_TERDEKAT
            jarak <= JARI_INJAK -> INJAK_TERDEKAT - (INJAK_TERDEKAT - INJAK_TERJAUH) * (jarak - INTI_INJAK) / (JARI_INJAK - INTI_INJAK)
            else -> 0f
        }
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
    GAJAH(JenisUnit.GAJAH, JenisBangunan.BARAK, 160, 90, 35f, zaman = Zaman.KEMAHARAJAAN),
    PERAHU(JenisUnit.PERAHU, JenisBangunan.DERMAGA, 0, 0, 14f, kayu = 60),
    JUNG(JenisUnit.JUNG, JenisBangunan.DERMAGA, 0, 0, 24f, kayu = 120),
    LANCARAN(JenisUnit.LANCARAN, JenisBangunan.DERMAGA, 0, 35, 20f, kayu = 90, zaman = Zaman.KEDATUAN),
    JUNG_PERANG(JenisUnit.JUNG_PERANG, JenisBangunan.DERMAGA, 0, 110, 38f, kayu = 180, zaman = Zaman.KEMAHARAJAAN);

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
    /** Peluru cetbang, bukan anak panah. */
    val peluru get() = penyerang?.jenis == JenisUnit.JUNG_PERANG
    /** Panah beruntun dari menara menunggu gilirannya. */
    val dilepas get() = terbang >= 0f
    /** 0 (dilepas) sampai 1 (tiba). */
    val fase get() = (terbang / lama).coerceIn(0f, 1f)
}
