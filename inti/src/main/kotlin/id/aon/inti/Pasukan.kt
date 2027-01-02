package id.aon.inti

/**
 * Jenis unit. Urutannya ikut tersimpan: tambahkan hanya di akhir.
 *
 * [nyawa] dan [daya] bertambah [nyawaZaman] dan [dayaZaman] tiap naik zaman. [jangkau] = jarak
 * serang dalam petak (0 = harus bersebelahan), [jeda] = detik antara dua serangan, [laju] =
 * pengali kecepatan berjalan, [tempat] = jatah tempat tinggal (juga ruang yang dipakainya di kapal).
 * [laut] = kapal: hanya bisa berlayar. [muat] = ruang untuk penumpang. [khas] = kemampuan satuan
 * yang hanya dimiliki satu kerajaan; untung-ruginya melawan satuan lain mengikuti [golongan].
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
    golongan: JenisUnit? = null,
    val khas: Khas? = null,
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
    JUNG_PERANG("jung perang", 270, 70, 38, 9, jeda = 3.4f, laju = 0.85f, jangkau = 8f, tempat = 3, laut = true),

    // ---------- satuan khas, satu tiap kerajaan ----------
    PENGAWAL_BANDAR(
        "pengawal bandar", 66, 21, 10, 3, jeda = 1.08f, laju = 0.97f, golongan = PRAJURIT,
        khas = Khas("pasai", "tiap lawan bersenjata yang dikalahkannya memberi 12 emas", "Penjaga bandar lada, dibayar dengan dirham emas.", upeti = 12),
    ),
    PENGAWAL_BATANGHARI(
        "pengawal Batanghari", 76, 24, 9, 3, jeda = 1.12f, laju = 0.92f, golongan = PRAJURIT,
        khas = Khas("melayu", "di dekat bangunan sendiri menahan 35% kerusakan", "Berperisai lebar, menjaga kota-kota di tepi Batanghari.", tahanKota = 0.65f),
    ),
    PUHAWANG(
        "puhawang", 56, 17, 11, 2, jeda = 1.55f, laju = 0.93f, jangkau = 3.6f, golongan = PEMANAH,
        khas = Khas("sriwijaya", "berenang secepat berjalan, dan lembingnya menembus lambung kapal", "Orang kapal. Puhawang, sang nakhoda, disebut di Prasasti Telaga Batu.", tembusLambung = true, perenang = true),
    ),
    PRAJURIT_KUJANG(
        "prajurit kujang", 54, 18, 7, 2, jeda = 0.74f, laju = 1.36f, golongan = PENDEKAR,
        khas = Khas("pajajaran", "tebasannya dua kali lebih kuat pada lawan yang belum terluka", "Penyergap dari hutan Priangan yang bersenjata kujang.", utuh = 2f),
    ),
    PENGGADA(
        "penggada", 72, 22, 11, 3, jeda = 1.4f, laju = 0.94f, golongan = PRAJURIT,
        khas = Khas("mataram", "ayunan gadanya ikut mengenai lawan di sebelah sasarannya", "Pembawa gada, seperti arca Dwarapala yang menjaga candi.", ayun = 0.4f),
    ),
    BHAYANGKARA(
        "Bhayangkara", 72, 22, 10, 3, jeda = 1.12f, laju = 0.99f, golongan = PRAJURIT,
        khas = Khas("majapahit", "kawan di dekatnya menerima kerusakan 15% lebih sedikit", "Pasukan pengawal raja yang pernah dipimpin Gajah Mada.", lindungi = 0.85f),
    ),
    DULANG_MANGAP(
        "Dulang Mangap", 55, 18, 7, 2, jeda = 0.8f, laju = 1.27f, golongan = PENDEKAR,
        khas = Khas("bali", "makin terluka, serangannya makin kuat, sampai 50%", "Pasukan pengawal Dalem Waturenggong di Gelgel.", amuk = 0.5f),
    ),
    PEPADU(
        "pepadu", 58, 19, 6, 2, jeda = 0.76f, laju = 1.22f, golongan = PENDEKAR,
        khas = Khas("selaparang", "menangkis setiap pukulan ketiga dari lawan di depannya", "Petarung Sasak dengan rotan dan perisai kulit, seperti di peresean.", tangkis = 3),
    ),
    PENUNGGANG_JARA(
        "penunggang jara", 74, 22, 10, 2, jeda = 0.95f, laju = 1.7f, golongan = PENDEKAR,
        khas = Khas("bima", "sesudah berlari 4 petak, terjangan pertamanya dua kali lebih kuat", "Pasukan berkuda. Jara berarti kuda dalam bahasa Bima.", berkuda = true, terjang = 2f),
    ),
    PENUNGGANG_LEMBING(
        "penunggang lembing", 52, 16, 10, 2, jeda = 1.6f, laju = 1.45f, jangkau = 3.5f, golongan = PEMANAH,
        khas = Khas("umalulu", "melempar lembing dari atas kuda, paling lincah di antara penyerang jarak jauh", "Pulau Sumba terkenal akan kudanya, dan adu lembing berkuda masih dilakukan di barat pulau itu.", berkuda = true),
    ),
    PELEDANG(
        "peledang", 142, 38, 18, 4, jeda = 1.85f, laju = 1.55f, jangkau = 3.8f, tempat = 2, laut = true, golongan = LANCARAN,
        khas = Khas("larantuka", "tempulingnya bertali: yang kena melambat separuh", "Perahu pemburu paus orang Lamaholot, berlayar anyaman daun pandan.", menahan = true),
    ),
    MEO(
        "meo", 56, 19, 7, 2, jeda = 0.78f, laju = 1.29f, golongan = PENDEKAR,
        khas = Khas("wehali", "lawan di dekatnya menyerang 15% lebih lemah", "Gelar bagi pendekar perang yang disegani di Timor.", gentar = 0.85f),
    ),
    PENYUMPIT(
        "penyumpit", 42, 13, 6, 2, jeda = 1.65f, laju = 0.94f, jangkau = 5.5f, golongan = PEMANAH,
        khas = Khas("tanjungpura", "damaknya beracun: yang kena terus terluka selama 5 detik", "Pemburu bersumpit dari hutan Kalimantan.", racun = 3, gempur = 0.1f),
    ),
    PENDOBRAK(
        "pendobrak ulin", 130, 35, 11, 3, jeda = 2.5f, laju = 0.7f, tempat = 2, golongan = GAJAH,
        khas = Khas("dipa", "cepat merobohkan bangunan dan tahan panah, tetapi lemah melawan orang", "Regu pembawa balok ulin, kayu besi dari Kalimantan.", keOrang = 0.4f, tahanPanah = 0.5f, gempur = 2.2f),
    ),
    PRAJURIT_MANDAU(
        "prajurit mandau", 64, 21, 10, 3, jeda = 1.05f, laju = 1.01f, golongan = PRAJURIT,
        khas = Khas("kutai", "mengalahkan lawan bersenjata memulihkan seperempat nyawanya", "Bersenjata mandau dan perisai kayu berukir dari Kalimantan.", pulihMenang = 0.25f),
    ),
    TUBARANI(
        "tubarani", 64, 20, 7, 2, jeda = 0.77f, laju = 1.2f, golongan = PENDEKAR,
        khas = Khas("gowa", "baju rantainya menahan 45% luka dari panah dan menara", "Orang berani dalam bahasa Makassar; mereka bersumpah setia di hadapan raja.", tahanPanah = 0.55f),
    ),
    PANRE_BESSI(
        "panre bessi", 64, 21, 10, 3, jeda = 1.16f, laju = 0.96f, golongan = PRAJURIT,
        khas = Khas("luwu", "kawan di dekatnya menyerang 12% lebih kuat", "Pandai besi Luwu yang ikut berperang dan mengasah bilah kawannya.", semangat = 1.12f),
    ),
    KORA_KORA(
        "kora-kora", 160, 42, 12, 3, jeda = 1.55f, laju = 1.4f, jangkau = 5.5f, tempat = 2, laut = true, muat = 6, golongan = LANCARAN,
        khas = Khas("ternate", "kapal perang cepat yang juga mengangkut 6 orang", "Kapal dayung bercadik kesultanan di Maluku; yang terbesar didayung lebih dari seratus orang."),
    ),
    KAPITA(
        "kapita", 56, 18, 7, 2, jeda = 0.86f, laju = 1.31f, golongan = PENDEKAR,
        khas = Khas("jailolo", "selama terus bertarung serangannya makin cepat, sampai 50%", "Pemimpin perang berparang dan bersalawaku, seperti di tari cakalele.", giat = 0.5f),
    ),
    PEMBURU_ALIFURU(
        "pemburu Alifuru", 53, 18, 7, 2, jeda = 0.77f, laju = 1.33f, golongan = PENDEKAR,
        khas = Khas("sahulau", "di dalam hutan menahan 40% kerusakan dan pulih sendiri", "Orang pedalaman Seram yang mengenal hutannya.", tahanHutan = 0.6f),
    ),
    PEMBURU_KASUARI(
        "pemburu kasuari", 42, 13, 9, 2, jeda = 1.72f, laju = 0.945f, jangkau = 5f, golongan = PEMANAH,
        khas = Khas("onin", "panahnya 60% lebih kuat pada lawan yang nyawanya tinggal separuh", "Pemburu dari hutan Semenanjung Onin.", sekarat = 1.6f),
    ),

    /** Pengintai berjalan kaki: cepat, berpandangan jauh, lemah, dan sulit ketahuan. Tidak menyerang sendiri. */
    TELIK("telik", 30, 8, 3, 1, jeda = 1.2f, laju = 1.5f),
    /** Penjaga keamanan kota: melihat Telik dan penyusup dari jauh serta memadamkan api. */
    JAGABAYA("jagabaya", 50, 10, 4, 2, jeda = 1.0f, laju = 1.6f),
    /** Penyamar yang menyusup ke kota lawan dan membakar bangunannya. */
    PENYUSUP("penyusup", 35, 10, 4, 1, jeda = 1.3f, laju = 1.4f);

    /** Satuan Balai Sandi: tidak ikut gelombang serbuan lawan komputer. */
    val mengendap get() = this == TELIK || this == PENYUSUP
    val intelijen get() = this == TELIK || this == JAGABAYA || this == PENYUSUP

    /** Satuan biasa yang paling mirip dengannya; satuan biasa bergolongan dirinya sendiri. */
    val golongan: JenisUnit = golongan ?: this

    val jarakJauh get() = jangkau > 0f
    /** Perlu ruang lebih dari satu petak. */
    internal val besar get() = golongan == GAJAH || laut && this != PERAHU
    /** Bisa masuk menara. */
    val muatMenara get() = golongan != GAJAH && !laut && khas?.berkuda != true
    /** Untuk berperang; warga, perahu nelayan, dan kapal angkut tidak. */
    val tempur get() = this != WARGA && daya > 0

    /** Pengali kerusakan [this] terhadap [lawan]. */
    fun unggul(lawan: JenisUnit): Float = golongan.lawan(lawan.golongan, khas?.tembusLambung == true) * if (lawan.laut) 1f else khas?.keOrang ?: 1f

    private fun lawan(lawan: JenisUnit, tembus: Boolean): Float = when {
        this == JAGABAYA && lawan.mengendap -> 2f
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
        !laut && this != GAJAH && lawan.laut && !tembus -> 0.6f
        else -> 1f
    }

    /**
     * Pengali kerusakan terhadap bangunan. Gajah tetap yang terbaik, tetapi seekor pun perlu sekitar
     * sembilan hantaman untuk merobohkan sebuah rumah (lihat `PasukanTest.bangunanTidakRobohSekejap`).
     * Cetbang jung perang sedikit di bawah gajah, karena menembak dari jauh.
     */
    val gempur get() = khas?.gempur ?: when (golongan) {
        GAJAH -> 1.5f
        PRAJURIT -> 0.5f
        PENDEKAR, WARGA -> 0.4f
        PEMANAH -> 0.15f
        JUNG_PERANG -> 1f
        LANCARAN -> 0.1f
        else -> 0f
    }

    /** Satu baris untuk pemain: untuk apa satuan ini. */
    val keunggulan get() = when (this) {
        WARGA -> "bekerja dan membangun"
        PRAJURIT -> "tangguh, unggul atas pemanah dan gajah"
        PEMANAH -> "memanah dari jauh, unggul atas pendekar"
        PENDEKAR -> "gesit, unggul atas prajurit"
        GAJAH -> "lamban, menghantam kerumunan dan bangunan"
        PERAHU -> "menangkap ikan untuk makanan"
        JUNG -> "mengangkut $muat orang menyeberang laut (gajah dihitung dua)"
        LANCARAN -> "kapal perang cepat, unggul atas kapal lain"
        JUNG_PERANG -> "lamban, cetbangnya merobohkan bangunan dekat pantai"
        TELIK -> "mengintai dari persembunyian, berpandangan paling jauh"
        JAGABAYA -> "meronda kota, memburu Telik dan penyusup, serta memadamkan api"
        PENYUSUP -> "menyamar dan membakar bangunan lawan"
        else -> khas!!.teks
    }

    companion object {
        /** Satuan khas kerajaan [kode]. */
        fun khas(kode: String): JenisUnit? = values().firstOrNull { it.khas?.kerajaan == kode }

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
    JUNG_PERANG(JenisUnit.JUNG_PERANG, JenisBangunan.DERMAGA, 0, 110, 38f, kayu = 180, zaman = Zaman.KEMAHARAJAAN),

    PENGAWAL_BANDAR(JenisUnit.PENGAWAL_BANDAR, 65, 25),
    PENGAWAL_BATANGHARI(JenisUnit.PENGAWAL_BATANGHARI, 70, 25),
    PUHAWANG(JenisUnit.PUHAWANG, 0, 30, kayu = 65),
    PRAJURIT_KUJANG(JenisUnit.PRAJURIT_KUJANG, 65, 30),
    PENGGADA(JenisUnit.PENGGADA, 75, 35, 18f),
    BHAYANGKARA(JenisUnit.BHAYANGKARA, 70, 30, 18f),
    DULANG_MANGAP(JenisUnit.DULANG_MANGAP, 70, 30),
    PEPADU(JenisUnit.PEPADU, 70, 30),
    PENUNGGANG_JARA(JenisUnit.PENUNGGANG_JARA, 85, 40, 20f),
    PENUNGGANG_LEMBING(JenisUnit.PENUNGGANG_LEMBING, 30, 35, 20f, kayu = 45),
    PELEDANG(JenisUnit.PELEDANG, 0, 40, 22f, kayu = 105),
    MEO(JenisUnit.MEO, 70, 30),
    PENYUMPIT(JenisUnit.PENYUMPIT, 0, 30, kayu = 65),
    PENDOBRAK(JenisUnit.PENDOBRAK, 60, 40, 30f, kayu = 120),
    PRAJURIT_MANDAU(JenisUnit.PRAJURIT_MANDAU, 75, 25),
    TUBARANI(JenisUnit.TUBARANI, 65, 35, 18f),
    PANRE_BESSI(JenisUnit.PANRE_BESSI, 65, 30, 18f),
    KORA_KORA(JenisUnit.KORA_KORA, 0, 45, 26f, kayu = 120),
    KAPITA(JenisUnit.KAPITA, 65, 30),
    PEMBURU_ALIFURU(JenisUnit.PEMBURU_ALIFURU, 65, 30),
    PEMBURU_KASUARI(JenisUnit.PEMBURU_KASUARI, 0, 30, kayu = 70),
    TELIK(JenisUnit.TELIK, JenisBangunan.BALAI_SANDI, 50, 20, 15f),
    JAGABAYA(JenisUnit.JAGABAYA, JenisBangunan.BALAI_SANDI, 45, 15, 15f, zaman = Zaman.KEDATUAN),
    PENYUSUP(JenisUnit.PENYUSUP, JenisBangunan.BALAI_SANDI, 50, 35, 18f, zaman = Zaman.KEDATUAN);

    /** Satuan khas: sejak zaman Kedatuan, di tempat golongannya. */
    constructor(khas: JenisUnit, makanan: Int, emas: Int, lama: Float = 17f, kayu: Int = 0) :
        this(khas, if (khas.laut) JenisBangunan.DERMAGA else JenisBangunan.BARAK, makanan, emas, lama, kayu, Zaman.KEDATUAN)

    val nama get() = unit.nama
    /** Boleh dilatih kerajaan [kode]. */
    fun milik(kode: String) = unit.khas?.let { it.kerajaan == kode } ?: true
    val biaya get() = listOf(Sumber.MAKANAN to makanan, Sumber.KAYU to kayu, Sumber.EMAS to emas).filter { it.second > 0 }

    companion object {
        /** Satuan khas kerajaan [kode]. */
        fun khas(kode: String): Latihan? = values().firstOrNull { it.unit.khas?.kerajaan == kode }
    }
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
    /** Satuan yang melepasnya; null = menara. */
    val dari get() = penyerang?.jenis
    /** Panah beruntun dari menara menunggu gilirannya. */
    val dilepas get() = terbang >= 0f
    /** 0 (dilepas) sampai 1 (tiba). */
    val fase get() = (terbang / lama).coerceIn(0f, 1f)
}
