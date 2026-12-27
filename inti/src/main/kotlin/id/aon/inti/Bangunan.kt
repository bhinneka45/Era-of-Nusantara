package id.aon.inti

// Bangunan, zaman, bunyi, dan kejadian.

/** [gambar] hanya untuk bangunan yang sudah ada di peta sejak awal. */
class Bangunan(
    val jenis: JenisBangunan,
    x: Int,
    y: Int,
    val pihak: Int = PEMAIN,
    val setengahX: Int = jenis.setengah,
    val setengahY: Int = jenis.setengah,
    val gambar: String? = null,
) {
    var x = x
        internal set
    var y = y
        internal set
    var nyawa = jenis.nyawa
        internal set
    val runtuh get() = nyawa <= 0
    var kemajuan = jenis.lamaBangun
        internal set
    val selesai get() = kemajuan >= jenis.lamaBangun
    /** Sudah berdiri, pernah kena serang, dan belum runtuh: bisa diperbaiki warga. */
    val rusak get() = selesai && !runtuh && nyawa < jenis.nyawa
    /** Pecahan nyawa hasil perbaikan yang belum genap satu. */
    internal var sisaPerbaikan = 0f
    var antrean = 0
        internal set
    /** Petak titik kumpul prajurit baru dari barak ini; -1 bila tidak diatur. */
    var titikKumpul = -1
        internal set
    /** Petak lama bangunan yang dipindahkan; puingnya tampak sampai berdiri lagi. -1 bila tidak ada. */
    internal var puingDi = -1
    /** Puing bangunan runtuh ini sudah dibersihkan: tidak digambar lagi. */
    var puingBersih = false
        internal set
    /** Sisa makanan di ladang. */
    var isi = jenis.isi
        internal set
    var sedangDiisi = false
        internal set
    var kemajuanIsi = 0f
        internal set
    val kosong get() = jenis.panen > 0f && isi <= 0
    /** Hewan dan pintu kandang; null selama belum jadi, kosong, atau bukan kandang. */
    var kawanan: Kawanan? = null
        internal set
    /** Ada warga yang sedang mengurus isi ulang pada bingkai ini. */
    internal var diurus = false
    var lamaLatih = 0f
        internal set
    val latihan get() = Latihan.values().firstOrNull { it.tempat == jenis }
}

/** Zaman diteliti di candi; tiap naik, warga bekerja lebih cepat dan unit lebih kuat. */
enum class Zaman(val nama: String, val makanan: Int, val emas: Int, val lama: Float) {
    WANUA("Wanua", 0, 0, 0f),
    KEDATUAN("Kedatuan", 300, 100, 40f),
    KEMAHARAJAAN("Kemaharajaan", 600, 300, 60f);

    /** Pengali kecepatan mengumpulkan, bertani, dan membangun. */
    val lajuKerja get() = 1f + 0.2f * ordinal
    /** Tambahan laju kerja dan daya tampung penduduk selama istana berdiri. */
    val bonusIstana get() = 0.05f * (ordinal + 1)
    val pendudukIstana get() = 3 * (ordinal + 1)
    /** Banyak pegawai istana dan emas tiap kali menarik pajak satu rumah. */
    val pegawai get() = 2 * (ordinal + 1)
    val tukang get() = ordinal + 1
    val pajak get() = 4 + 2 * ordinal
}

/** Hal yang baru terjadi dan perlu terdengar. */
enum class Bunyi { TEBANG, TAMBANG, PETIK, TERNAK, TERNAK_AYAM, TERNAK_DOMBA, BANGUN, PUKUL, GUGUR, ROBOH, BANGUNAN_SELESAI, UNIT_JADI, DISERANG, ZAMAN, MENANG, KALAH, KOKOK, DEWASA }

/** Sebab seorang warga berhenti bekerja, untuk dikabarkan kepada pemain. */
enum class AlasanDiam(val teks: String) {
    BELUM_DIBERI("belum diberi tugas"),
    SUDAH_SAMPAI("sudah sampai dan menunggu perintah"),
    SUMBER_HABIS("sumber di sekitarnya habis atau tidak terjangkau"),
    SELESAI_BANGUN("bangunannya sudah selesai"),
    SELESAI_BERSIH("selesai membersihkan"),
    BANGUNAN_ROBOH("tempat kerjanya roboh"),
    TIDAK_TERJANGKAU("tidak bisa mencapai tempat kerjanya"),
    TIDAK_ADA_SETORAN("tidak ada candi atau lumbung yang bisa dicapai"),
}

class Kejadian(val bunyi: Bunyi, val x: Float, val y: Float, val pihak: Int)

/** Unit yang gugur, tampak sebentar lalu hilang. */
class Jenazah(val x: Float, val y: Float, val pihak: Int, val arah: Int, val prajurit: Boolean = false) {
    var sisa = Permainan.DETIK_JENAZAH
        internal set
}
