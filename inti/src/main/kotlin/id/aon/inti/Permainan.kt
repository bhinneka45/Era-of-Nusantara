package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Bangunan yang bisa berdiri di permainan. [setengah] 1 = menutup 3 x 3 petak. */
enum class JenisBangunan(val nama: String, val kayu: Int, val batu: Int, val lamaBangun: Float, val nyawa: Int) {
    CANDI("Candi", 0, 0, 0f, 1500),
    RUMAH("Rumah", 30, 0, 20f, 150),
    LUMBUNG("Lumbung", 60, 0, 25f, 150),
    BARAK("Barak", 100, 50, 40f, 250),
    KEBUN("Kebun", 40, 0, 15f, 100),
    SAWAH("Sawah", 70, 0, 25f, 100),
    PETERNAKAN("Kandang Kerbau", 100, 20, 30f, 150),
    // Ditambahkan di akhir: simpanan lama memakai nomor urut.
    KANDANG_AYAM("Kandang Ayam", 50, 0, 20f, 100),
    KANDANG_DOMBA("Kandang Domba", 80, 10, 25f, 120),
    ISTANA("Istana", 200, 100, 60f, 800),
    BENGKEL("Bengkel", 120, 40, 35f, 250),
    MENARA("Menara jaga", 80, 20, 25f, 250),
    PAGAR("Pagar kayu", 4, 0, 2.5f, 200),
    GERBANG_KAYU("Gerbang kayu", 20, 0, 6f, 260),
    BENTENG("Benteng bata", 0, 5, 5f, 500),
    GERBANG_BATA("Gerbang bata", 10, 15, 9f, 600),
    BALAI_TABIB("Balai tabib", 100, 30, 35f, 200);

    /** Ruas pagar atau benteng, termasuk gerbangnya: ditarik dari titik ke titik. */
    val dinding get() = this == PAGAR || this == BENTENG || gerbang
    val gerbang get() = this == GERBANG_KAYU || this == GERBANG_BATA
    val bahanKayu get() = this == PAGAR || this == GERBANG_KAYU
    /** Hanya menempati satu petak dan boleh berdampingan dengan bangunan lain; tidak disambung jalan. */
    val pertahanan get() = dinding || this == MENARA
    internal val versiGerbang get() = if (bahanKayu) GERBANG_KAYU else GERBANG_BATA
    /** Banyak orang yang bisa berlindung di dalamnya. */
    val tampung get() = when (this) { CANDI -> 99; ISTANA -> 10; RUMAH -> 5; MENARA -> 4; else -> 0 }
    /** Bagian serangan yang masih terasa; gajah tidak terhalang ketebalan dinding. */
    internal val tahan get() = when (this) { PAGAR, GERBANG_KAYU -> 0.7f; BENTENG, GERBANG_BATA -> 0.35f; MENARA -> 0.8f; else -> 1f }

    val setengah get() = if (pertahanan) 0 else 1
    /** Zaman sejak bangunan ini boleh didirikan. */
    val zaman get() = when (this) { BENGKEL, BENTENG, GERBANG_BATA, BALAI_TABIB -> Zaman.KEDATUAN; else -> Zaman.WANUA }
    /** Hewan yang dipelihara di sini; null = bukan kandang. */
    val ternak get() = when (this) {
        PETERNAKAN -> Ternak.KERBAU
        KANDANG_AYAM -> Ternak.AYAM
        KANDANG_DOMBA -> Ternak.DOMBA
        else -> null
    }
    /** Ladang berpagar: dimasuki dan ditinggalkan hanya lewat pintunya. */
    val berpagar get() = this == KEBUN || ternak != null
    /**
     * Makanan yang bisa dipanen sebelum ladang harus diisi ulang. Hasil kandang lebih lama didapat,
     * jadi totalnya diberi bonus: ayam 20% (dari 250), domba 35% (dari 400), kerbau 50% (dari 500).
     */
    val isi get() = when (this) { KEBUN -> 200; SAWAH -> 350; PETERNAKAN -> 750; KANDANG_AYAM -> 300; KANDANG_DOMBA -> 540; else -> 0 }
    val lamaIsiUlang get() = when (this) { KEBUN -> 20f; SAWAH -> 25f; PETERNAKAN -> 30f; KANDANG_AYAM -> 20f; KANDANG_DOMBA -> 25f; else -> 0f }
    /** Baris keterangan untuk pemain: biaya, lama mendirikan, dan hasilnya. */
    val keterangan: List<String>
        get() {
            val biaya = if (this == CANDI) "Ibu kota: sudah ada sejak awal"
            else "Biaya: " + listOfNotNull("$kayu kayu".takeIf { kayu > 0 }, "$batu batu".takeIf { batu > 0 }).joinToString(", ") +
                if (this == PAGAR || this == BENTENG) " tiap petak" else " · dibangun ${lamaBangun.toInt()} detik"
            val guna = when (this) {
                CANDI -> listOf(
                    "Melatih warga (${Latihan.WARGA.makanan} makanan) dan meneliti zaman",
                    "Tempat mengantar hasil; menampung ${Permainan.KAPASITAS_AWAL} penduduk",
                    "Pusat kota: bangunan lain paling jauh ${Permainan.JARI_KAWASAN.toInt()} petak dari sini",
                )
                RUMAH -> listOf("Menambah ${Permainan.PER_RUMAH} penduduk")
                ISTANA -> listOf(
                    "Wibawa raja: kerja lebih cepat dan penduduk bertambah, naik tiap zaman",
                    "Pegawai (2/4/6): pajak, obor, patroli, perbaikan, jalan, dan jembatan",
                    Zaman.values().joinToString(" · ") { "${it.nama} +${(it.bonusIstana * 100).roundToInt()}% +${it.pendudukIstana}" },
                )
                LUMBUNG -> listOf("Tempat warga mengantar kayu, makanan, emas, batu")
                BARAK -> listOf("Melatih pasukan; satuan baru terbuka saat naik zaman") +
                    Latihan.values().filter { it.tempat == this }.map { l ->
                        "${l.nama.replaceFirstChar(Char::uppercase)}: ${l.unit.keunggulan}" +
                            if (l.zaman == Zaman.WANUA) "" else " (${l.zaman.nama})"
                    }
                BENGKEL -> listOf("Pandai besi: menempa untuk seluruh kerajaan, dua tingkat") +
                    Ilmu.values().map { "${it.nama}: ${it.manfaat} tiap tingkat" }
                MENARA -> listOf(
                    "Memanah lawan yang mendekat; makin kuat tiap zaman",
                    "Muat $tampung orang: panahnya bertambah dan lebih jauh",
                )
                PAGAR -> listOf("Menahan lawan; gajah cepat merobohkannya", "Di atas jalan jadi gerbang; ketuk satu petak untuk gerbang lain")
                BENTENG -> listOf("Jauh lebih kuat daripada pagar kayu", "Tarik di atas pagar kayu untuk menggantinya")
                GERBANG_KAYU, GERBANG_BATA -> listOf("Terbuka sendiri untuk orang sendiri, tertutup bagi lawan")
                BALAI_TABIB -> listOf("Menyembuhkan orang sendiri di sekitarnya, dua kali lebih cepat daripada candi")
                else -> listOf(
                    "Hasil: $isi makanan per isi (panen ${"$panen".removeSuffix(".0")}x)",
                    "Habis: diisi ulang warga, gratis, ${lamaIsiUlang.toInt()} detik",
                )
            }
            return listOf(biaya) + guna
        }
    /** Kecepatan panen dibanding memetik semak; 0 = bukan penghasil makanan. */
    val panen get() = when (this) { KEBUN -> 1f; SAWAH -> 1.4f; PETERNAKAN -> 1.8f; KANDANG_AYAM -> 1.2f; KANDANG_DOMBA -> 1.5f; else -> 0f }
}

const val PEMAIN = 0
const val MUSUH = 1

/** [gambar] hanya untuk bangunan yang sudah ada di peta sejak awal. */
class Bangunan(
    val jenis: JenisBangunan,
    val x: Int,
    val y: Int,
    val pihak: Int = PEMAIN,
    val setengahX: Int = jenis.setengah,
    val setengahY: Int = jenis.setengah,
    val gambar: String? = null,
) {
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
    /** Yang menunggu dilatih; yang pertama sedang dikerjakan. */
    internal val daftarLatih = ArrayDeque<Latihan>()
    val antrean get() = daftarLatih.size
    /** Yang sedang dilatih; null bila antreannya kosong. */
    val dilatih: Latihan? get() = daftarLatih.firstOrNull()
    /** Petak tujuan yang baru dilatih; -1 = menunggu di dekat bangunan. */
    var kumpul = -1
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
    /** Yang sedang berada di dalamnya: berlindung, atau mengisi menara. */
    internal val orangDalam = ArrayList<Warga>()
    val penghuni get() = orangDalam.size
    /** Waktu sejak menara terakhir memanah. */
    internal var lamaTembak = 0f
    /** Satuan yang bisa dilatih di sini, termasuk yang zamannya belum tiba. */
    val latihan get() = Latihan.values().filter { it.tempat == jenis }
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
enum class Bunyi { TEBANG, TAMBANG, PETIK, TERNAK, TERNAK_AYAM, TERNAK_DOMBA, BANGUN, PUKUL, GUGUR, ROBOH, BANGUNAN_SELESAI, UNIT_JADI, DISERANG, ZAMAN, MENANG, KALAH, KOKOK, DEWASA, PANAH, PANGKAT, TEMPA, KENTONGAN, KENTONGAN_AMAN }

class Kejadian(val bunyi: Bunyi, val x: Float, val y: Float, val pihak: Int)

/** Unit yang gugur, tampak sebentar lalu hilang. */
class Jenazah(val x: Float, val y: Float, val pihak: Int, val arah: Int, val jenis: JenisUnit = JenisUnit.WARGA) {
    var sisa = Permainan.DETIK_JENAZAH
        internal set
}

class Warga(
    var x: Float, var y: Float, val jenis: JenisUnit = JenisUnit.WARGA, val pihak: Int = PEMAIN,
    /** Pegawai istana: bekerja sendiri, tidak bisa diperintah, tidak memakan tempat tinggal. */
    val pegawai: Boolean = false,
    /** Pegawai tukang: hanya membuat jalan, jembatan, dan sumur; tidak bertarung. */
    val tukang: Boolean = false,
) {
    constructor(x: Float, y: Float, prajurit: Boolean, pihak: Int = PEMAIN) :
        this(x, y, if (prajurit) JenisUnit.PRAJURIT else JenisUnit.WARGA, pihak)

    /** Satuan tempur apa pun, termasuk pemanah dan gajah: tidak bekerja, tidak tidur. */
    val prajurit get() = jenis != JenisUnit.WARGA
    /** Banyak lawan bersenjata yang sudah dikalahkan; menentukan [pangkat]. */
    var kalahkan = 0
        internal set
    val pangkat get() = if (prajurit) Pangkat.dari(kalahkan) else Pangkat.BIASA
    /** Regu simpanan pemain (1..3); 0 = tidak masuk regu. */
    var regu = 0
        internal set
    /** Petak tujuan perjalanan sambil melawan yang ditemui; -1 = tidak. */
    internal var tujuanSergap = -1
    /** Letak saat meninggalkan perjalanan untuk melawan; ia tidak mengejar terlalu jauh dari sini. */
    internal var sergapX = Float.NaN
    internal var sergapY = 0f
    internal var jedaTengok = 0f
    /** Lama sejak terakhir bertarung, dan pecahan nyawa yang belum genap satu. */
    internal var lamaTenang = 0f
    internal var sisaPulih = 0f
    /** Sedang memulihkan diri, untuk tampilan. */
    var pulih = false
        internal set
    /** Sedang menghadang lawan: pedang dicabut. */
    val siaga get() = incaran != null
    /** Petak jalan yang sedang digarap pegawai; -1 bila tidak. */
    internal var garapJalan = -1
    /** Ruas jalan lama yang sedang dibongkar tukang; -1 bila tidak. */
    internal var bongkarJalan = -1
    /** Sumur yang sedang digali tukang. */
    internal var garapSumur: Sumur? = null
    /** Sisa waktu pegawai mencatat di bukunya sesudah menerima pajak. */
    var lamaTagih = 0f
        internal set
    /** Rumah yang sedang didatangi pegawai untuk ditarik pajaknya. */
    internal var pajakDari: Bangunan? = null
    /** Nomor zaman kerajaannya; menentukan nyawa dan daya serang. */
    internal var tingkat = 0
    val nyawaPenuh get() = if (pegawai && !tukang) 50 + 17 * tingkat
    else ((jenis.nyawa + jenis.nyawaZaman * tingkat) * (1f + pangkat.bonus)).roundToInt()
    /** Daya serang sebelum tempaan bengkel. */
    val daya get() = if (pegawai && !tukang) 6 + 2 * tingkat
    else ((jenis.daya + jenis.dayaZaman * tingkat) * (1f + pangkat.bonus)).roundToInt()
    /** Detik antara dua serangan. */
    val jedaSerang get() = if (pegawai && !tukang) JEDA_PEGAWAI else jenis.jeda
    /** Pengali kecepatan berjalan. */
    val laju get() = if (pegawai && !tukang) LAJU_PEGAWAI else jenis.laju
    var nyawa = nyawaPenuh
        internal set
    /** Sisa waktu kedip sesudah terkena pukulan, untuk tampilan. */
    var kena = 0f
        internal set
    /** Unit lawan yang sedang diserang; didahulukan daripada [incaranGedung]. */
    var incaran: Warga? = null
        internal set
    var incaranGedung: Bangunan? = null
        internal set
    /** Sasaran sebenarnya selama [incaranGedung] hanya pagar yang menghalanginya. */
    internal var incaranAsal: Bangunan? = null
    /** Sedang dalam jangkauan dan memukul. */
    var menyerang = false
        internal set
    var lamaSerang = 0f
        internal set
    /** Sisa waktu sebelum boleh menyerang lagi, supaya berganti sasaran tidak mempercepat serangan. */
    internal var pulihSerang = 0f
    /**
     * Tahap gerak menyerang untuk tampilan: 0 = saat menghantam, mendekati 1 = ayunan berikutnya.
     * Yang serangannya lambat bersiap sejenak di tengahnya, bukan bergerak seperti diperlambat.
     */
    val faseSerang: Float get() {
        val gerak = minOf(jedaSerang, GERAK_TERLAMA)
        val siap = if (jenis == JenisUnit.GAJAH) 0.15f else 0.5f
        val sisa = jedaSerang - lamaSerang
        return when {
            lamaSerang < gerak * siap -> lamaSerang / gerak
            sisa < gerak * (1f - siap) -> (1f - sisa / gerak).coerceIn(0f, 1f)
            else -> siap
        }
    }
    /** Petak sasaran saat jalur kejar terakhir dicari. */
    internal var petakKejar = -1
    internal var tunda = 0f
    /** Pos jaga unit lawan; ia kembali ke sini sesudah bertarung. */
    internal var posX = x
    internal var posY = y
    /** Prajurit komputer yang sedang menyerang kota pemain: tidak pulang ke pos. */
    internal var menyerbu = false
    /** Penyerbu komputer yang sedang lari pulang: tidak meladeni lawan. Tidak disimpan. */
    internal var mundur = false
    /** Sudah pulang dan tidur. */
    internal var lelap = false
    /** Bangunan tempat ia sedang berada di dalamnya. */
    var didalam: Bangunan? = null
        internal set
    /** Tidur atau di dalam bangunan: tidak tampak dan tidak bisa diserang. */
    val tidur get() = lelap || didalam != null
    /** Bangunan yang akan dimasuki sesampainya di sana. */
    internal var masukKe: Bangunan? = null
    /** Sedang berlindung karena kentongan, dan petak tempatnya semula. */
    internal var lindung = false
    internal var asalLindung = -1
    /** Sedang berkeliling membawa obor atau berjalan pulang. */
    var meronda = false
        internal set
    internal var pulangTidur = false
    /** Petak tunggul atau bekas semak yang sedang dibersihkan; -1 bila tidak. Tidak disimpan. */
    var bersihkan = -1
        internal set
    /**
     * Baru selesai dilatih dan belum pernah diberi perintah: di malam hari tetap tampak di sekitar
     * candi, tidak pulang tidur, supaya pemain tahu ia belum diberi kerja. Tidak disimpan.
     */
    internal var baru = false
    /** Lama menganggur, untuk bantuan otomatis. */
    internal var lamaDiam = 0f
    /** Petak yang masih akan didatangi saat meronda. */
    internal val singgahan = ArrayDeque<Int>()
    /** Hari ketika pemain memberi perintah di malam hari: malam itu tidak tidur. */
    internal var begadang = -1
    /** Kandang yang pintunya akan dibuka atau ditutup warga ini. */
    var urusPintu: Bangunan? = null
        internal set
    var inginBuka = false
        internal set
    /** Ladang atau kandang asal muatan makanan; null bila dipetik dari alam. */
    var asalMuatan: JenisBangunan? = null
        internal set
    /** Bangunan yang sedang didirikan warga ini. */
    var proyek: Bangunan? = null
        internal set
    var membangun = false
        internal set
    internal var depot: Bangunan? = null
    /** Kebun, sawah, atau peternakan yang digarap. */
    var ladang: Bangunan? = null
        internal set
    var terpilih = false
    /** Arah hadap 0..7: 0 = +x peta, berputar 45 derajat ke arah +y. */
    var arah = 1
        internal set
    /** Jarak yang sudah ditempuh, untuk animasi langkah. */
    var tempuh = 0f
        internal set
    internal val jalur = ArrayDeque<Pair<Float, Float>>()
    val berjalan get() = jalur.isNotEmpty()

    /** Sumber yang sedang dikerjakan; null = tidak sedang mengumpulkan. */
    var tugas: Sumber? = null
        internal set
    var muatan = 0
        internal set
    var jenisMuatan: Sumber? = null
        internal set
    /** Sedang diam di sumber dan mengambilnya. */
    var bekerja = false
        internal set
    /** Waktu kerja terkumpul, untuk laju pengambilan dan animasi. */
    var lamaKerja = 0f
        internal set
    /** Lama sedang menaruh muatan di candi; 0 = tidak sedang menaruh. */
    var lamaTaruh = 0f
        internal set
    internal var sasaran = 0
    internal var mengantar = false

    private companion object {
        /** Pegawai istana berpedang: sigap berpatroli, sedikit lebih lemah daripada prajurit. */
        const val JEDA_PEGAWAI = 1f
        const val LAJU_PEGAWAI = 1.1f
        /** Lama terpanjang satu gerakan menyerang, dalam detik. */
        const val GERAK_TERLAMA = 1.5f
    }
}

/** Satu kubu: unit, bangunan, dan persediaannya. Candi selalu bangunan pertama. */
internal class Pihak(val nomor: Int, val kerajaan: Kerajaan) {
    val unit = ArrayList<Warga>()
    val gedung = ArrayList<Bangunan>()
    val stok = IntArray(Sumber.values().size)
    val candi get() = gedung[0]
    var zaman = Zaman.WANUA
    /** Detik penelitian zaman berikutnya; kurang dari nol bila tidak sedang diteliti. */
    var naik = -1f
    /** Tingkat tiap [Ilmu], yang sedang ditempa, dan detik pengerjaannya. */
    val ilmu = IntArray(Ilmu.values().size)
    var tempa: Ilmu? = null
    var lamaTempa = 0f
    val berbengkel get() = gedung.any { it.jenis == JenisBangunan.BENGKEL && it.selesai && !it.runtuh }

    /** Ibu kota menampung [Permainan.KAPASITAS_AWAL]; tiap rumah yang didirikan menambah. */
    /** Istana yang sudah jadi memberi buff; hanya boleh satu. */
    val berIstana get() = gedung.any { it.jenis == JenisBangunan.ISTANA && it.selesai && !it.runtuh }
    /** Pengali kecepatan kerja: zaman, ditambah wibawa istana dan perkakas dari bengkel. */
    val lajuKerja get() = zaman.lajuKerja * (if (berIstana) 1f + zaman.bonusIstana else 1f) *
        (1f + Ilmu.PERKAKAS_PER_TINGKAT * ilmu[Ilmu.PERKAKAS.ordinal])
    /** Tambahan dari istana berlaku juga di atas batas rumah. */
    val kapasitas get() = (if (berIstana) zaman.pendudukIstana else 0) + minOf(
        Permainan.KAPASITAS_MAKS,
        Permainan.KAPASITAS_AWAL + gedung.count {
            it.jenis == JenisBangunan.RUMAH && it.gambar == null && it.selesai && !it.runtuh
        } * Permainan.PER_RUMAH,
    )
    val penduduk get() = unit.sumOf { if (it.pegawai) 0 else it.jenis.tempat }
    /** Unit hidup ditambah yang sedang dilatih. */
    val terisi get() = penduduk + gedung.sumOf { b -> b.daftarLatih.sumOf { it.unit.tempat } }
    val istana get() = gedung.firstOrNull { it.jenis == JenisBangunan.ISTANA && it.selesai && !it.runtuh }
    /** Rumah giliran ditarik pajak hari ini, hari penetapannya, dan urutan gilirannya. Tidak disimpan. */
    val pajakHariIni = ArrayDeque<Bangunan>()
    var hariPajak = -1
    var giliranPajak = 0
    /** Jeda sebelum pegawai baru datang. */
    var jedaPegawai = Permainan.DETIK_PEGAWAI
    var jedaTukang = Permainan.DETIK_TUKANG
    /** Sisa waktu tukang menganggap keadaan belum aman. */
    var terancam = 0f
    /** Kentongan sudah dipukul: warga berlindung di dalam bangunan. */
    var berlindung = false
}

/**
 * Keadaan permainan di satu wilayah. Semua koordinat dalam satuan petak.
 *
 * [pilihan] = nomor kerajaan pemain di peta; kerajaan lainnya menjadi lawan.
 * [cerdas] = lawan dijalankan komputer; bila tidak, ia hanya bertahan.
 */
class Permainan(
    val peta: Peta,
    jumlahWarga: Int = 6,
    modalKayu: Int = 100,
    modalMakanan: Int = 100,
    val pilihan: Int = 0,
    cerdas: Boolean = false,
    kesulitan: Kesulitan = Kesulitan.SEDANG,
    /** Warga pemain yang menganggur ikut membangun, atau mengumpulkan sumber terdekat. */
    private val bantuOtomatis: Boolean = false,
) {
    /** Tingkat lawan komputer; ikut dari simpanan saat dipulihkan. */
    var kesulitan = kesulitan
        private set
    /** Pencari jalur tiap pihak: gerbang hanya terbuka untuk pemiliknya. */
    internal val pencari = arrayOf(Jalur(peta, PEMAIN), Jalur(peta, MUSUH))
    private val kerapatan = Kerapatan(peta)
    private val pertahanan = Pertahanan(this)
    private val acakPintu = kotlin.random.Random(17)

    internal val kota by lazy { Kota(peta, pencari) }
    val insan: List<Insan> get() = kota.insan
    val obor: List<Obor> get() = kota.obor
    val sumur: List<Sumur> get() = kota.sumur
    val jalanTanah: Set<Int> get() = kota.jalan
    /** Jaringan jalan saat ini, untuk digambar. */
    fun potretJalan() = kota.potret(berpenghuni)

    internal val pihak = listOf(
        Pihak(PEMAIN, peta.kerajaan[pilihan]),
        Pihak(MUSUH, peta.kerajaan[1 - pilihan]),
    )
    private val saya = pihak[PEMAIN]
    private val dia = pihak[MUSUH]
    private val komputer = if (cerdas) Komputer(this) else null
    /** Kota yang berpenduduk; di sandbox kota tetangga kosong. */
    private val berpenghuni get() = if (kesulitan.tanpaMusuh) listOf(saya) else pihak


    init {
        for (s in pihak) {
            // Sandbox: kerajaan lawan tidak ada sama sekali.
            if (s.nomor == MUSUH && kesulitan.tanpaMusuh) {
                hapusLawan()
                continue
            }
            val nama = s.kerajaan.nama.lowercase()
            // Candi lebih dulu, lalu rumah yang sudah berdiri sejak awal.
            for (b in peta.benda.filter { it.gambar.startsWith("candi_$nama") || it.gambar.startsWith("rumah_$nama") }
                .sortedBy { !it.gambar.startsWith("candi") }) {
                val jenis = if (b.gambar.startsWith("candi")) JenisBangunan.CANDI else JenisBangunan.RUMAH
                s.gedung.add(Bangunan(jenis, b.x, b.y, s.nomor, b.setengahX, b.setengahY, b.gambar))
            }
            // Tanpa komputer, lawan sudah punya penjaga sejak awal (untuk latihan dan uji).
            val penjaga = s.nomor == MUSUH && !cerdas
            val banyak = when {
                penjaga -> WARGA_LAWAN + PRAJURIT_LAWAN
                else -> jumlahWarga
            }
            val x = s.kerajaan.x.toInt()
            val y = s.kerajaan.y.toInt() + 2
            pencari[s.nomor].tujuanSekitar(x, y, pencari[s.nomor].nomorDaratan(y * peta.lebar + x), banyak).forEachIndexed { i, t ->
                s.unit.add(Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, prajurit = penjaga && i >= WARGA_LAWAN, pihak = s.nomor))
            }
            s.stok[Sumber.KAYU.ordinal] = modalKayu
            s.stok[Sumber.MAKANAN.ordinal] = modalMakanan
        }
    }
    /** Jumlah bangunan tiap pihak yang sudah ada sejak awal. */
    private var bangunanAwal = pihak.map { it.gedung.size }

    /** Buang bangunan kerajaan lawan dari permainan dan peta. */
    private fun hapusLawan() {
        val nama = peta.kerajaan[1 - pilihan].nama.lowercase()
        for (b in peta.benda.filter { it.gambar.startsWith("candi_$nama") || it.gambar.startsWith("rumah_$nama") }) {
            peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
            peta.singkirkan(b)
        }
        pihak[MUSUH].gedung.clear()
        pihak[MUSUH].unit.clear()
        hitungDaratan()
    }

    val kerajaan get() = saya.kerajaan
    val kerajaanLawan get() = dia.kerajaan

    /** Semua unit milik pemain: warga dan prajurit. */
    val warga: List<Warga> get() = saya.unit
    /** Unit kerajaan lawan: tidak bisa diperintah pemain. */
    val musuh: List<Warga> get() = dia.unit
    /** Candi (selalu pertama) dan bangunan pemain, termasuk yang sudah runtuh. */
    val bangunan: List<Bangunan> get() = saya.gedung
    /** Bangunan lawan, termasuk yang sudah runtuh. */
    val bangunanMusuh: List<Bangunan> get() = dia.gedung
    val candi get() = saya.candi

    /** Lama permainan berjalan, dalam detik. */
    var waktu = 0f
        private set
    /** [PEMAIN] atau [MUSUH] bila sudah ada pemenang (candi lawannya roboh). */
    var hasil: Int? = null
        private set
    /** Lebih dari nol sesaat setelah unit atau bangunan pemain diserang. */
    var diserang = 0f
        private set

    private val gugur = ArrayList<Jenazah>()
    val jenazah: List<Jenazah> get() = gugur
    private val terbang = ArrayList<Panah>()
    /** Anak panah yang sedang melayang. */
    val panah: List<Panah> get() = terbang

    fun stok(s: Sumber) = if (sumberTakTerbatas) STOK_CHEAT else saya.stok[s.ordinal]

    val zaman get() = saya.zaman
    val zamanLawan get() = dia.zaman
    val sedangNaikZaman get() = saya.naik >= 0f
    /** 0..1 selama penelitian zaman berlangsung. */
    val kemajuanZaman get() = zamanBerikut(saya)?.let { saya.naik.coerceAtLeast(0f) / it.lama } ?: 0f
    val zamanBerikutnya get() = zamanBerikut(saya)

    private fun zamanBerikut(s: Pihak) = Zaman.values().getOrNull(s.zaman.ordinal + 1)

    /** null bila bisa mulai naik zaman; selain itu alasannya. */
    fun alasanTidakBisaNaik(): String? = alasanTidakBisaNaik(saya)

    private fun alasanTidakBisaNaik(s: Pihak): String? {
        val z = zamanBerikut(s) ?: return "Sudah zaman tertinggi"
        return when {
            s.naik >= 0f -> "Sedang menuju Zaman ${z.nama}"
            punya(s, Sumber.MAKANAN) < z.makanan -> "Makanan kurang (perlu ${z.makanan})"
            punya(s, Sumber.EMAS) < z.emas -> "Emas kurang (perlu ${z.emas})"
            else -> null
        }
    }

    fun naikZaman(): Boolean = naikZaman(saya)

    internal fun naikZaman(s: Pihak): Boolean {
        if (hasil != null || alasanTidakBisaNaik(s) != null) return false
        val z = zamanBerikut(s)!!
        bayar(s, Sumber.MAKANAN, z.makanan)
        bayar(s, Sumber.EMAS, z.emas)
        s.naik = 0f
        return true
    }

    private fun majukanZaman(detik: Float) {
        for (s in pihak) {
            val z = zamanBerikut(s) ?: continue
            if (s.naik < 0f) continue
            s.naik += detik
            if (s.naik < z.lama) continue
            s.naik = -1f
            s.zaman = z
            catat(Bunyi.ZAMAN, s.candi.x.toFloat(), s.candi.y.toFloat(), s.nomor)
        }
    }

    /** Unit lama maupun baru mengikuti zaman kerajaannya; nyawanya bertambah sebesar kenaikan. */
    private fun samakanTingkat() {
        for (s in pihak) for (w in s.unit) if (w.tingkat != s.zaman.ordinal) {
            val lama = w.nyawaPenuh
            w.tingkat = s.zaman.ordinal
            w.nyawa += w.nyawaPenuh - lama
        }
    }

    private val baruTerjadi = ArrayList<Kejadian>()
    /** Banyaknya kejadian yang sudah tampak lewat [kejadian] sesudah langkah terakhir. */
    private var sudahTerdengar = 0
    /** Kejadian pada [perbarui] terakhir, untuk suara. */
    val kejadian: List<Kejadian> get() = baruTerjadi

    private fun catat(bunyi: Bunyi, x: Float, y: Float, pihak: Int) {
        baruTerjadi.add(Kejadian(bunyi, x, y, pihak))
    }

    /** Catat bunyi kerja tiap kali [w] melewati satu [selang] waktu kerja. */
    private fun ketukan(w: Warga, sebelum: Float, selang: Float, bunyi: Bunyi) {
        if ((w.lamaKerja / selang).toInt() > (sebelum / selang).toInt()) catat(bunyi, w.x, w.y, w.pihak)
    }

    private fun peringatkan(x: Float, y: Float) {
        if (diserang <= 0f) catat(Bunyi.DISERANG, x, y, PEMAIN)
        diserang = DETIK_PERINGATAN
    }

    /** Cheat: semua biaya tidak memotong stok. */
    var sumberTakTerbatas = false
    /** Cheat: bangunan tanpa biaya. */
    var bangunGratis = false

    /** Persediaan yang boleh dipakai pihak [s]; cheat hanya berlaku untuk pemain. */
    internal fun punya(s: Pihak, jenis: Sumber) = if (s === saya) stok(jenis) else s.stok[jenis.ordinal]

    internal fun gratis(s: Pihak) = s === saya && bangunGratis

    internal fun bayar(s: Pihak, jenis: Sumber, n: Int) {
        if (s !== saya || !sumberTakTerbatas) s.stok[jenis.ordinal] -= n
    }

    /** Cheat: munculkan unit di dekat candi tanpa biaya dan batas rumah. Mengembalikan jumlahnya. */
    fun tambahPasukan(jenis: JenisUnit, jumlah: Int): Int {
        val n = minOf(jumlah, UNIT_CHEAT_MAKS - saya.unit.size)
        if (n <= 0) return 0
        val x = candi.x
        val y = candi.y + 2
        kerapatan.catat(saya.unit, dia.unit)
        val baru = List(n) { Warga(x + 0.5f, y + 0.5f, jenis) }
        val tempat = kerapatan.bagikan(baru, pencari[PEMAIN], x, y, pencari[PEMAIN].nomorDaratan(y * peta.lebar + x))
        for ((w, t) in tempat) {
            w.x = t % peta.lebar + 0.5f
            w.y = t / peta.lebar + 0.5f
            saya.unit.add(w)
        }
        return tempat.size
    }

    private val jam get() = waktu.mod(DETIK_SIANG + DETIK_MALAM)
    val malam get() = jam >= DETIK_SIANG
    /** Menjelang malam dan sepanjang malam: saatnya obor dinyalakan pegawai. */
    private val petang get() = jam >= DETIK_SIANG - DETIK_PETANG
    private val hari get() = (waktu / (DETIK_SIANG + DETIK_MALAM)).toInt()
    /** Paruh hari: genap siang, ganjil malam. */
    private val fase get() = hari * 2 + if (malam) 1 else 0

    /** Kegelapan 0 (siang) sampai 1 (malam), berubah perlahan menjelang pergantian. */
    val gelap: Float get() {
        val j = jam
        val akhir = DETIK_SIANG + DETIK_MALAM
        return when {
            j < DETIK_SIANG - DETIK_SENJA -> 0f
            j < DETIK_SIANG -> (j - (DETIK_SIANG - DETIK_SENJA)) / DETIK_SENJA
            j < akhir - DETIK_SENJA -> 1f
            else -> (akhir - j) / DETIK_SENJA
        }
    }

    /** Warga mulai meronda sekitar 15 detik sesudah malam. */
    private val waktuTidur get() = jam >= DETIK_SIANG + DETIK_SEBELUM_TIDUR

    val adaKegiatan get() = hasil == null && (
        komputer != null || gugur.isNotEmpty() || terbang.isNotEmpty() || saya.tempa != null || saya.unit.any { it.pulih } ||
            // Ternak terus bergerak.
            saya.gedung.any { it.jenis.ternak != null && it.selesai && !it.runtuh && !it.kosong } ||
            saya.unit.any { it.berjalan || it.tugas != null || it.proyek != null || it.bertempur } ||
            dia.unit.any { it.berjalan || it.bertempur } || saya.gedung.any { it.antrean > 0 })

    private val Warga.bertempur get() = incaran != null || incaranGedung != null

    /**
     * Angka kekuatan kerajaan [nomor] ([PEMAIN] atau [MUSUH]) untuk ditampilkan: unit menurut sisa
     * nyawa dan daya serangnya tiap detik, bangunan yang sudah jadi menurut ketahanannya, dan zamannya.
     */
    fun kekuatan(nomor: Int): Int {
        val s = pihak[nomor]
        return s.unit.sumOf { ((it.nyawa.coerceAtLeast(0) + it.daya / it.jedaSerang * 5) / 5).toInt() } +
            s.gedung.filter { it.selesai && !it.runtuh && !it.jenis.dinding }.sumOf { it.jenis.nyawa / 50 } +
            s.zaman.ordinal * 50
    }

    val kapasitas get() = saya.kapasitas
    val penduduknya get() = saya.penduduk

    val jumlahTerpilih get() = warga.count { it.terpilih }
    val adaYangBerjalan get() = warga.any { it.berjalan }

    /** Pilih hanya warga ini. */
    fun pilih(w: Warga) { warga.forEach { it.terpilih = it === w && !it.pegawai } }

    /** Pilih semua warga yang memenuhi syarat (mis. berada di dalam kotak pada layar). */
    fun pilihYang(syarat: (Warga) -> Boolean) { warga.forEach { it.terpilih = !it.pegawai && it.didalam == null && syarat(it) } }

    fun pilihSemua() { warga.forEach { it.terpilih = !it.pegawai && it.didalam == null } }

    fun batalPilih() { warga.forEach { it.terpilih = false } }

    /** Pilih semua warga di dalam kotak; urutan sudut bebas. */
    fun pilihKotak(x1: Float, y1: Float, x2: Float, y2: Float) {
        warga.forEach { it.terpilih = !it.pegawai && it.x in minOf(x1, x2)..maxOf(x1, x2) && it.y in minOf(y1, y2)..maxOf(y1, y2) }
    }

    /** Bila pagar sedang ditingkatkan, fondasi penggantinya didahulukan. */
    fun bangunanDi(x: Int, y: Int): Bangunan? = saya.gedung.filter { !it.runtuh && it.menempati(x, y) }.minByOrNull { it.selesai }

    fun bangunanMusuhDi(x: Int, y: Int): Bangunan? = dia.gedung.firstOrNull { !it.runtuh && it.menempati(x, y) }

    private fun Bangunan.menempati(tx: Int, ty: Int) = abs(tx - x) <= setengahX && abs(ty - y) <= setengahY

    /**
     * Apakah [jenis] di (x, y) masih di kawasan kota pihak [nomor]: seluruh tapaknya paling jauh
     * [JARI_KAWASAN] petak dari candi. Pagar dan menara boleh [LEBIH_PAGAR] petak di luarnya, supaya
     * bisa mengelilingi bangunan yang paling tepi.
     */
    fun diKawasan(jenis: JenisBangunan, x: Int, y: Int, nomor: Int = PEMAIN): Boolean {
        val pusat = pihak[nomor].gedung.firstOrNull() ?: return false
        val r = jenis.setengah
        return hypot(abs(x - pusat.x) + r + 0f, abs(y - pusat.y) + r + 0f) <= jariKawasan(jenis)
    }

    /** Jarak terjauh dari candi, dalam petak, untuk mendirikan [jenis]. */
    fun jariKawasan(jenis: JenisBangunan) = JARI_KAWASAN + if (jenis.pertahanan) LEBIH_PAGAR else 0f

    /** null bila [jenis] boleh berdiri di (x, y); selain itu alasannya, tanpa menghitung biaya. */
    fun alasanLetak(jenis: JenisBangunan, x: Int, y: Int): String? = when {
        !diKawasan(jenis, x, y) -> TERLALU_JAUH
        !bisaBangun(jenis, x, y) -> "Tidak bisa dibangun di sini"
        else -> null
    }

    /** Letak sah untuk [jenis] yang terdekat dengan (x, y); null bila kawasannya sudah penuh. */
    fun letakTerdekat(jenis: JenisBangunan, x: Int, y: Int): Pair<Int, Int>? {
        val r = jariKawasan(jenis).toInt()
        return (-r..r).flatMap { dy -> (-r..r).map { dx -> candi.x + dx to candi.y + dy } }
            .sortedBy { (tx, ty) -> hypot(tx - x + 0f, ty - y + 0f) }
            .firstOrNull { (tx, ty) -> bisaBangun(jenis, tx, ty) }
    }

    /**
     * Petak tempat bangunan harus di kawasan kota [nomor] dan lapang: tanah datar, tanpa sumber,
     * unit, atau menempel bangunan lain. Pagar dan menara boleh menempel.
     */
    fun bisaBangun(jenis: JenisBangunan, x: Int, y: Int, nomor: Int = PEMAIN): Boolean {
        if (!diKawasan(jenis, x, y, nomor)) return false
        if (jenis.pertahanan) return !peta.adaBangunan(x, y) && !peta.depanPintuPagar(x, y) && peta.bisaDilalui(x, y) &&
            peta.medan(x, y).let { it == Medan.DATARAN || it == Medan.PANTAI }
        val r = jenis.setengah
        for (dy in -r - 1..r + 1) for (dx in -r - 1..r + 1) {
            val tx = x + dx
            val ty = y + dy
            val tepi = abs(dx) > r || abs(dy) > r
            if (peta.adaBangunan(tx, ty) && !(tepi && peta.adaPertahanan(tx, ty))) return false
            if (tepi) continue
            val m = peta.medan(tx, ty)
            if (m != Medan.DATARAN && m != Medan.PANTAI || !peta.bisaDilalui(tx, ty)) return false
        }
        // Pintu pagar harus menghadap petak yang bisa dilalui.
        if (jenis.berpagar && !peta.bisaDilalui(x + r + 1, y)) return false
        fun menempati(w: Warga) = abs(floor(w.x).toInt() - x) <= r && abs(floor(w.y).toInt() - y) <= r
        return pihak.all { it.unit.none(::menempati) }
    }

    private fun alasanBiaya(s: Pihak, jenis: JenisBangunan): String? = when {
        s.zaman < jenis.zaman -> "Perlu Zaman ${jenis.zaman.nama}"
        jenis == JenisBangunan.ISTANA && s.gedung.any { it.jenis == jenis && !it.runtuh } -> "Istana hanya boleh satu"
        gratis(s) -> null
        punya(s, Sumber.KAYU) < jenis.kayu -> "Kayu kurang (perlu ${jenis.kayu})"
        punya(s, Sumber.BATU) < jenis.batu -> "Batu kurang (perlu ${jenis.batu})"
        else -> null
    }

    /** null bila [jenis] bisa dibayar dan ada warga terpilih; selain itu alasannya. */
    fun alasanTidakBisaBangun(jenis: JenisBangunan): String? =
        if (saya.unit.none { it.terpilih && !it.prajurit }) "Pilih warga dulu" else alasanBiaya(saya, jenis)

    /** Letakkan fondasi dan kirim warga terpilih membangunnya. */
    fun bangun(jenis: JenisBangunan, x: Int, y: Int): Bangunan? =
        if (alasanTidakBisaBangun(jenis) != null) null
        else suruhBangun(saya, jenis, x, y, saya.unit.filter { it.terpilih })

    internal fun suruhBangun(s: Pihak, jenis: JenisBangunan, x: Int, y: Int, regu: List<Warga>): Bangunan? {
        if (jenis == JenisBangunan.CANDI || jenis.dinding || alasanBiaya(s, jenis) != null || !bisaBangun(jenis, x, y, s.nomor)) return null
        if (!gratis(s)) {
            bayar(s, Sumber.KAYU, jenis.kayu)
            bayar(s, Sumber.BATU, jenis.batu)
        }
        val b = Bangunan(jenis, x, y, s.nomor).also { it.kemajuan = 0f }
        dirikan(b)
        alihkanJalur()
        suruhLanjutkan(regu, b)
        return b
    }

    internal fun dirikan(b: Bangunan) {
        pihak[b.pihak].gedung.add(b)
        tempati(b)
        // Fondasi pagar dan menara masih bisa dilewati.
        if (!b.jenis.pertahanan || b.selesai) hitungDaratan()
    }

    /** Rencana pagar atau benteng dari titik ke titik, untuk ditampilkan sebelum disetujui. */
    fun rencanaPagar(jenis: JenisBangunan, x0: Int, y0: Int, x1: Int, y1: Int) = pertahanan.rencana(saya, jenis, x0, y0, x1, y1)

    fun alasanTidakBisaPagar(r: RencanaPagar): String? =
        if (saya.unit.none { it.terpilih && !it.prajurit }) "Pilih warga dulu" else pertahanan.alasan(saya, r)

    fun bangunPagar(r: RencanaPagar): Boolean =
        alasanTidakBisaPagar(r) == null && pertahanan.bangun(saya, r, saya.unit.filter { it.terpilih })

    /** null bila ruas pagar [b] bisa dijadikan gerbang; selain itu alasannya. */
    fun alasanTidakBisaGerbang(b: Bangunan): String? {
        val g = b.jenis.versiGerbang
        return when {
            b.pihak != PEMAIN || b.runtuh || !b.selesai || !b.jenis.dinding || b.jenis.gerbang -> "Bukan ruas pagar"
            gratis(saya) -> null
            stok(Sumber.KAYU) < g.kayu - b.jenis.kayu -> "Kayu kurang (perlu ${g.kayu - b.jenis.kayu})"
            stok(Sumber.BATU) < g.batu - b.jenis.batu -> "Batu kurang (perlu ${g.batu - b.jenis.batu})"
            else -> null
        }
    }

    /** Ubah satu ruas pagar menjadi gerbang, langsung jadi. Mengembalikan gerbangnya. */
    fun jadikanGerbang(b: Bangunan): Bangunan? {
        if (alasanTidakBisaGerbang(b) != null) return null
        val g = Bangunan(b.jenis.versiGerbang, b.x, b.y, b.pihak)
        if (!gratis(saya)) {
            bayar(saya, Sumber.KAYU, g.jenis.kayu - b.jenis.kayu)
            bayar(saya, Sumber.BATU, g.jenis.batu - b.jenis.batu)
        }
        g.nyawa = maxOf(1, g.jenis.nyawa * b.nyawa / b.jenis.nyawa)
        saya.gedung.add(g)
        gantikan(b)
        jadikan(g)
        catat(Bunyi.BANGUNAN_SELESAI, g.x.toFloat(), g.y.toFloat(), g.pihak)
        return g
    }

    /** Pagar, gerbang, atau menara sendiri dibongkar; separuh bahannya kembali (semuanya bila belum dikerjakan). */
    fun bongkar(b: Bangunan): Boolean {
        if (b.pihak != PEMAIN || b.runtuh || !b.jenis.pertahanan) return false
        if (!gratis(saya)) {
            val bagian = if (b.kemajuan <= 0f) 1f else 0.5f * b.nyawa / b.jenis.nyawa
            saya.stok[Sumber.KAYU.ordinal] += (b.jenis.kayu * bagian).toInt()
            saya.stok[Sumber.BATU.ordinal] += (b.jenis.batu * bagian).toInt()
        }
        b.nyawa = 0
        catat(Bunyi.BANGUN, b.x.toFloat(), b.y.toFloat(), PEMAIN)
        singkirkan(b)
        // Tidak meninggalkan puing.
        saya.gedung.remove(b)
        return true
    }

    /** Pagar lama hilang tanpa suara karena penggantinya sudah jadi. */
    private fun gantikan(b: Bangunan) {
        b.nyawa = 0
        pertahanan.kosongkan(b)
        pihak[b.pihak].gedung.remove(b)
    }

    /** Pagar, gerbang, atau menara selesai: petaknya tertutup, kecuali gerbang bagi pemiliknya. */
    private fun jadikan(b: Bangunan) {
        pertahanan.sepetak(b)?.let(::gantikan)
        // Tidak ada pohon yang tumbuh menembus pagar.
        val t = b.y * peta.lebar + b.x
        if (peta.medan(b.x, b.y) == Medan.HUTAN) peta.tebang(t)
        peta.bersihkan(t)
        tempati(b)
        for (c in pencari) { c.buka(t); c.tutup(t) }
        alihkanJalur()
    }

    /** Petak bekas [b] terbuka lagi; fondasi pengganti yang masih ada tetap menempatinya. */
    private fun singkirkan(b: Bangunan) {
        pertahanan.kosongkan(b)
        peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
        if (b.jenis.pertahanan) pertahanan.sepetak(b)?.let(::tempati)
        hitungDaratan()
    }

    /** Suruh unit terpilih mengisi menara [b]. Mengembalikan jumlah yang berangkat. */
    fun isiMenara(b: Bangunan): Int {
        if (b.pihak != PEMAIN || b.jenis != JenisBangunan.MENARA || !b.selesai || b.runtuh) return 0
        val muat = b.jenis.tampung - b.orangDalam.size - saya.unit.count { it.masukKe === b }
        val regu = saya.unit.filter { it.terpilih && it.jenis != JenisUnit.GAJAH && it.didalam !== b }
            .sortedBy { hypot(it.x - b.x, it.y - b.y) }.sortedByDescending { it.jenis.jarakJauh }.take(maxOf(0, muat))
        for (w in regu) {
            w.berhenti()
            w.jalur.clear()
            w.masukKe = b
        }
        return regu.size
    }

    /** Semua yang mengisi menara [b] keluar. */
    fun kosongkanMenara(b: Bangunan) = pertahanan.kosongkan(b)

    /** Jarak panah menara [b] sekarang, atau menara kosong, dalam petak. */
    fun jangkauanMenara(b: Bangunan? = null) = pertahanan.jangkauan(b)

    val berlindung get() = saya.berlindung

    /** Pukul kentongan: warga, perempuan, dan anak berlindung; sekali lagi semuanya kembali. */
    fun kentongan() {
        if (hasil == null) kentongan(saya, !saya.berlindung)
    }

    internal fun kentongan(s: Pihak, nyala: Boolean) {
        if (s.berlindung == nyala) return
        pertahanan.kentongan(s, nyala)
        catat(if (nyala) Bunyi.KENTONGAN else Bunyi.KENTONGAN_AMAN, s.candi.x.toFloat(), s.candi.y.toFloat(), s.nomor)
    }

    /** Gerbang tampak terbuka selagi ada orang sendiri yang lewat. */
    fun gerbangTerbuka(b: Bangunan): Boolean {
        fun dekat(x: Float, y: Float) = abs(x - b.x - 0.5f) < 1.2f && abs(y - b.y - 0.5f) < 1.2f
        return pihak[b.pihak].unit.any { !it.tidur && dekat(it.x, it.y) } ||
            insan.any { it.pihak == b.pihak && !it.tidur && dekat(it.x, it.y) }
    }

    internal fun hentikan(w: Warga) {
        w.jalur.clear()
        w.lepasIncaran()
        w.tujuanSergap = -1
        w.meronda = false
        w.pulangTidur = false
        w.singgahan.clear()
        w.bekerja = false
        w.membangun = false
        w.lamaTaruh = 0f
    }

    internal fun tanpaTugas(w: Warga) = diam(w)

    /** Bisakah [w] berjalan sampai ke petak (x, y). */
    internal fun bisaKe(w: Warga, x: Int, y: Int) =
        peta.bisaDilalui(x, y, w.pihak) && pencari[w.pihak].nomorDaratan(y * peta.lebar + x) == daratan(w)

    private fun tempati(b: Bangunan) {
        if (b.jenis.pertahanan) {
            // Selama pagar lamanya masih berdiri, fondasi penggantinya tidak membuka apa pun.
            if (!b.selesai && pertahanan.sepetak(b)?.selesai == true) return
            peta.pasangPertahanan(b.x, b.y, b.selesai && !b.jenis.gerbang, if (!b.jenis.gerbang) 0 else if (b.selesai) b.pihak + 1 else -1)
            return
        }
        if (b.jenis.panen > 0f) {
            peta.tandaiLahan(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
            if (b.jenis.berpagar) {
                peta.sisakanPintu(b.x, b.y, b.jenis.setengah)
                // Selama masih dibangun pagarnya belum ada.
                if (b.selesai) peta.pagari(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
            }
        } else peta.tutup(b.x, b.y, b.setengahX, b.setengahY)
    }

    /** Jalur yang kini terhalang bangunan baru dicari ulang. */
    private fun alihkanJalur() {
        for (w in saya.unit + dia.unit) {
            var lx = floor(w.x).toInt()
            var ly = floor(w.y).toInt()
            val aman = w.jalur.all { (x, y) ->
                val boleh = peta.bisaDilalui(x.toInt(), y.toInt(), w.pihak) && peta.tembusPagar(lx, ly, x.toInt(), y.toInt())
                lx = x.toInt(); ly = y.toInt()
                boleh
            }
            if (aman) continue
            if (daratan(w) < 0) { w.jalur.clear(); continue } // keluar dulu, lihat maju()
            val (x, y) = w.jalur.last()
            val t = pencari[w.pihak].tujuanSekitar(x.toInt(), y.toInt(), daratan(w), 1).firstOrNull()
            if (t == null) w.jalur.clear() else tuju(w, t)
        }
    }

    /** Suruh warga terpilih (bukan prajurit) mendirikan atau memperbaiki [b]. */
    fun lanjutkanBangun(b: Bangunan): Int =
        if (b.pihak != PEMAIN) 0 else suruhLanjutkan(saya.unit.filter { it.terpilih }, b)

    internal fun suruhLanjutkan(regu: List<Warga>, b: Bangunan): Int {
        if (b.runtuh || b.selesai && !b.rusak) return 0
        var berangkat = 0
        var tukang = pihak[b.pihak].unit.count { it.proyek === b }
        for (w in regu) if (!w.prajurit) {
            // Perbaikan dibatasi supaya gempuran beberapa prajurit tetap bisa merobohkan.
            if (b.rusak && w.proyek !== b && tukang++ >= TUKANG_PERBAIKAN) break
            w.berhenti()
            w.proyek = b
            w.jalur.clear()
            val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY)
            if (t == null) w.proyek = null else { tuju(w, t); berangkat++ }
        }
        return berangkat
    }

    private fun Warga.bangunkan() {
        lelap = false
        meronda = false
        pulangTidur = false
        singgahan.clear()
        if (malam) begadang = hari
    }

    private fun Warga.berhenti() {
        baru = false
        bangunkan()
        urusPintu = null
        tugas = null
        proyek = null
        ladang = null
        bersihkan = -1
        bekerja = false
        membangun = false
        lamaTaruh = 0f
        tujuanSergap = -1
        masukKe = null
        lindung = false
        pertahanan.keluar(this)
        lepasIncaran()
    }

    /**
     * Suruh seorang warga pergi ke pintu kandang [b] lalu membukanya (atau menutupnya bila
     * sedang terbuka). Didahulukan penggarap kandang itu, lalu yang menganggur, lalu yang terdekat.
     */
    fun suruhPintu(b: Bangunan): Boolean {
        val k = b.kawanan ?: return false
        if (b.pihak != PEMAIN || b.runtuh) return false
        if (!kirimKePintu(b, k, false)) return false
        k.fasePerintah = fase
        return true
    }


    /** [otomatis] = pergantian hari; tidak mengganggu warga yang sedang disuruh berjalan. */
    private fun kirimKePintu(b: Bangunan, k: Kawanan, otomatis: Boolean): Boolean {
        val tujuan = b.y * peta.lebar + b.x + b.setengahX + 1
        val daratan = pencari[b.pihak].nomorDaratan(tujuan)
        val regu = pihak[b.pihak].unit
        val calon = regu
            .filter { !it.prajurit && !it.pegawai && it.proyek == null && !it.bertempur &&
                (!otomatis || !it.tidur && it.urusPintu == null && !(it.tugas == null && it.berjalan && !it.meronda)) && daratan(it) == daratan }
            .sortedWith(
                compareBy<Warga>({ it.baru }, { if (it.ladang === b) 0 else if (it.tugas == null) 1 else 2 })
                    .thenBy { hypot(it.x - b.x, it.y - b.y) },
            )
        val w = regu.firstOrNull { it.urusPintu === b } ?: calon.firstOrNull() ?: return false
        if (!otomatis) w.bangunkan()
        // Peronda yang dipanggil menggiring meletakkan obornya dulu.
        w.meronda = false
        w.pulangTidur = false
        w.singgahan.clear()
        w.baru = false
        w.urusPintu = b
        w.inginBuka = k.pintu != Pintu.TERBUKA
        w.bekerja = false
        w.membangun = false
        // Membuka: ke pintu dulu. Memasukkan ternak: langsung ke hewannya.
        if (w.inginBuka || k.semuaDiDalam) tuju(w, tujuan) else w.jalur.clear()
        return true
    }

    /** Di depan pintu: membukanya. Untuk menutup: menggiring semua hewan masuk dulu. */
    private fun urusPintuKandang(w: Warga) {
        val b = w.urusPintu!!
        val k = b.kawanan
        if (k == null || b.runtuh) {
            w.urusPintu = null
            return
        }
        w.bekerja = false
        w.membangun = false
        val diPintu = hypot(w.x - (b.x + b.setengahX + 1.5f), w.y - (b.y + 0.5f)) <= 1.2f
        if (w.inginBuka) {
            w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
            if (diPintu) k.buka()
            w.urusPintu = null
            return
        }
        k.tutup()
        if (!k.semuaDiDalam) return giringTernak(w, b, k)
        if (!diPintu) {
            tuju(w, b.y * peta.lebar + b.x + b.setengahX + 1)
            if (w.jalur.isEmpty()) w.urusPintu = null
            return
        }
        w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
        if (k.pintu == Pintu.TERTUTUP || k.rapatkan()) w.urusPintu = null
    }

    /** Datangi seekor hewan di luar, suruh pulang, lalu ikuti di belakangnya sampai masuk. */
    private fun giringTernak(w: Warga, b: Bangunan, k: Kawanan) {
        val cx = b.x + 0.5f
        val cy = b.y + 0.5f
        val digiring = k.ekor.firstOrNull { it.diLuar && it.pulang }
        val h = digiring ?: k.ekor.filter { it.diLuar }.minByOrNull { hypot(cx + it.dx - w.x, cy + it.dy - w.y) } ?: return
        val hx = cx + h.dx
        val hy = cy + h.dy
        w.arah = arahKe(hx - w.x, hy - w.y)
        if (digiring == null) {
            if (hypot(hx - w.x, hy - w.y) <= JARAK_GIRING || !dekati(w, b, hx, hy)) k.giring(h)
            return
        }
        // Di belakang hewan: di sisi yang menjauhi kandang.
        val jauh = hypot(h.dx, h.dy).coerceAtLeast(0.1f)
        val bx = hx + h.dx / jauh * 0.9f
        val by = hy + h.dy / jauh * 0.9f
        if (hypot(bx - w.x, by - w.y) > 0.8f) dekati(w, b, bx, by)
    }

    /** Berjalan ke petak di luar kandang [b] yang paling dekat dengan (x, y). false bila sudah sedekat mungkin. */
    private fun dekati(w: Warga, b: Bangunan, x: Float, y: Float): Boolean {
        val nomor = daratan(w)
        var terbaik = petak(w)
        var nilai = hypot(x - w.x, y - w.y)
        for (dy in -1..1) for (dx in -1..1) {
            val tx = floor(x).toInt() + dx
            val ty = floor(y).toInt() + dy
            if (!peta.bisaDilalui(tx, ty) || abs(tx - b.x) <= b.setengahX && abs(ty - b.y) <= b.setengahY) continue
            val t = ty * peta.lebar + tx
            val n = hypot(tx + 0.5f - x, ty + 0.5f - y)
            if (n < nilai && pencari[w.pihak].nomorDaratan(t) == nomor) { nilai = n; terbaik = t }
        }
        if (terbaik == petak(w)) return false
        tuju(w, terbaik)
        return w.jalur.isNotEmpty()
    }

    /**
     * Warga yang keluar dari kandang kadang meninggalkan pintunya terbuka, kadang menutupnya.
     * Ia tidak menunggu hewan yang masih di luar. Malam hari pintu selalu dirapatkan bila bisa.
     */
    private fun lewatPintu(w: Warga, dari: Int) {
        if (w.prajurit || w.urusPintu != null || dari == petak(w)) return
        val b = pihak[w.pihak].gedung.firstOrNull {
            it.kawanan != null && !it.runtuh &&
                abs(dari % peta.lebar - it.x) <= it.setengahX && abs(dari / peta.lebar - it.y) <= it.setengahY &&
                !diDalam(w, it)
        } ?: return
        val k = b.kawanan!!
        if (!malam && acakPintu.nextInt(4) > 0) k.buka() else k.rapatkan()
    }

    /**
     * Pagi: pintu dibuka bila belum ada yang membukanya hari itu. Malam: seorang warga datang
     * menggiring hewan masuk. Hanya sekali tiap paruh hari, supaya perintah pemain tidak dibatalkan.
     */
    private fun jagaKandang(b: Bangunan, k: Kawanan, detik: Float) {
        k.tunda -= detik
        if (!malam && k.pintu != Pintu.TERTUTUP) k.hariBuka = hari
        val perlu = if (malam) k.pintu != Pintu.TERTUTUP else k.pintu == Pintu.TERTUTUP && k.hariBuka != hari
        // Perintah pemain dihormati sampai paruh hari berikutnya; lawan boleh disuruh ulang.
        val sudah = b.pihak == PEMAIN && k.fasePerintah == fase
        if (!perlu || k.tunda > 0f || sudah || pihak[b.pihak].unit.any { it.urusPintu === b }) return
        k.tunda = 3f
        if (kirimKePintu(b, k, true)) k.fasePerintah = fase
    }

    /**
     * Pintu kandang tampak terbuka bila memang dibuka, atau pada siang hari saat penggembalanya
     * (warga yang menggarap atau mengurus pintu kandang itu) sedang lewat. Malam hari tetap
     * tertutup walau dimasuki warga. Kebun (tanpa hewan) terbuka siang hari.
     */
    fun pintuTampak(b: Bangunan): Boolean {
        if (b.jenis.ternak == null) return !malam
        if (b.kawanan?.pintu.let { it != null && it != Pintu.TERTUTUP }) return true
        if (malam) return false
        val x = b.x + 0.5f + PINTU_GAMBAR
        val y = b.y + 0.5f
        return pihak[b.pihak].unit.any {
            (it.ladang === b || it.urusPintu === b) && abs(it.x - x) < 0.8f && abs(it.y - y) < 0.6f
        }
    }

    private fun majukanKawanan(detik: Float) {
        for (s in pihak) for (b in s.gedung) {
            val jenis = b.jenis.ternak ?: continue
            if (!b.selesai || b.runtuh || b.kosong) { b.kawanan = null; continue }
            val k = b.kawanan ?: Kawanan(jenis, b.x * 31 + b.y).also { b.kawanan = it }
            // Yang hendak menutup disuruh pergi sebelum selesai: pintunya tertinggal terbuka.
            if (k.pintu == Pintu.PULANG && s.unit.none { it.urusPintu === b }) k.buka()
            jagaKandang(b, k, detik)
            k.malam = malam
            k.ditunggu = s.unit.any { it.urusPintu === b && !it.inginBuka }
            k.perbarui(detik) { x0, y0, x1, y1 -> bebasTernak(b, x0, y0, x1, y1) }
        }
    }

    /** Hewan lepas tidak menembus air, gunung, bangunan, atau pagar mana pun. */
    private fun bebasTernak(b: Bangunan, x0: Float, y0: Float, x1: Float, y1: Float): Boolean {
        var lx = floor(b.x + 0.5f + x0).toInt()
        var ly = floor(b.y + 0.5f + y0).toInt()
        val n = (hypot(x1 - x0, y1 - y0) * 4).toInt() + 1
        for (i in 1..n) {
            val px = floor(b.x + 0.5f + x0 + (x1 - x0) * i / n).toInt()
            val py = floor(b.y + 0.5f + y0 + (y1 - y0) * i / n).toInt()
            // Hewan yang petaknya baru dipagari masih boleh keluar.
            if (px == lx && py == ly && peta.adaPertahanan(px, py)) continue
            if (abs(px - b.x) <= b.setengahX && abs(py - b.y) <= b.setengahY) return false
            if (!peta.bisaDilalui(px, py) || !peta.tembusPagar(lx, ly, px, py)) return false
            lx = px; ly = py
        }
        return true
    }

    /** Suruh warga terpilih menggarap [b]. Mengembalikan jumlah yang berangkat. */
    fun garap(b: Bangunan): Int {
        if (b.pihak != PEMAIN) return 0
        return suruhGarap(saya.unit.filter { it.terpilih }, b)
    }

    internal fun suruhGarap(regu: List<Warga>, b: Bangunan): Int {
        if (!b.selesai || b.runtuh || b.jenis.panen <= 0f) return 0
        var berangkat = 0
        for (w in regu) if (!w.prajurit) {
            w.berhenti()
            w.jalur.clear()
            if (mulaiGarap(w, b)) berangkat++
        }
        return berangkat
    }

    private fun mulaiGarap(w: Warga, b: Bangunan): Boolean {
        if (w.jenisMuatan != Sumber.MAKANAN) { w.muatan = 0; w.jenisMuatan = null }
        w.ladang = b
        w.tugas = Sumber.MAKANAN
        w.mengantar = false
        if (w.muatan >= MUATAN_MAKS) antar(w) else keLadang(w, b)
        return w.tugas != null
    }

    private fun keLadang(w: Warga, b: Bangunan) = tuju(w, petakGarapan(w, b))

    /** Petak di dalam ladang: yang belum dipakai penggarap lain, terdekat dulu. */
    private fun petakGarapan(w: Warga, b: Bangunan): Int {
        val dipakai = pihak[w.pihak].unit.filter { it !== w && it.ladang === b }.map { o ->
            val t = o.jalur.lastOrNull()
            if (t == null) petak(o) else t.second.toInt() * peta.lebar + t.first.toInt()
        }
        var terbaik = b.y * peta.lebar + b.x
        var nilai = Float.MAX_VALUE
        for (dy in -b.setengahY..b.setengahY) for (dx in -b.setengahX..b.setengahX) {
            // Sudut belakang kandang ditempati teduhan.
            if (b.jenis.ternak != null && dx < 0 && dy < 0) continue
            val t = (b.y + dy) * peta.lebar + b.x + dx
            val jarak = hypot(b.x + dx + 0.5f - w.x, b.y + dy + 0.5f - w.y) + dipakai.count { it == t } * 100f
            if (jarak < nilai) { nilai = jarak; terbaik = t }
        }
        return terbaik
    }

    private fun diDalam(w: Warga, b: Bangunan) =
        abs(floor(w.x).toInt() - b.x) <= b.setengahX && abs(floor(w.y).toInt() - b.y) <= b.setengahY

    private fun Warga.lepasIncaran() {
        incaran = null
        incaranGedung = null
        incaranAsal = null
        menyerang = false
        lamaSerang = 0f
        petakKejar = -1
        tunda = 0f
        sergapX = Float.NaN
    }

    /** Suruh warga terpilih menyerang unit lawan. Mengembalikan jumlah yang berangkat. */
    fun serang(sasaran: Warga): Int =
        if (sasaran.pihak == PEMAIN || sasaran.tidur) 0 else suruhSerang(saya.unit.filter { it.terpilih }, sasaran, null)

    /** Suruh warga terpilih menyerang bangunan lawan. */
    fun serang(sasaran: Bangunan): Int =
        if (sasaran.pihak == PEMAIN || sasaran.runtuh || kesulitan.tanpaMusuh) 0
        else suruhSerang(saya.unit.filter { it.terpilih }, null, sasaran)

    /** Apakah [w] bisa berjalan sampai ke samping [b]. */
    internal fun bisaDidatangi(w: Warga, b: Bangunan) =
        bersebelahan(w, b) || tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY) != null

    internal fun suruhSerang(regu: List<Warga>, unit: Warga?, gedung: Bangunan?): Int {
        for (w in regu) {
            w.berhenti()
            w.jalur.clear()
            w.incaran = unit
            w.incaranGedung = gedung
        }
        return regu.size
    }

    /** null bila [b] bisa melatih satu lagi [l]; selain itu alasannya. */
    fun alasanTidakBisaLatih(b: Bangunan, l: Latihan? = b.latihan.firstOrNull()): String? {
        if (l == null || l.tempat != b.jenis) return "Tidak bisa melatih di sini"
        val s = pihak[b.pihak]
        return when {
            !b.selesai -> "Belum selesai dibangun"
            b.antrean >= ANTREAN_MAKS -> "Antrean penuh"
            b.runtuh -> "Sudah runtuh"
            s.zaman < l.zaman -> "Perlu Zaman ${l.zaman.nama}"
            s.terisi + l.unit.tempat > s.kapasitas -> "Penduduk penuh, bangun rumah"
            punya(s, Sumber.MAKANAN) < l.makanan -> "Makanan kurang (perlu ${l.makanan})"
            punya(s, Sumber.KAYU) < l.kayu -> "Kayu kurang (perlu ${l.kayu})"
            punya(s, Sumber.EMAS) < l.emas -> "Emas kurang (perlu ${l.emas})"
            else -> null
        }
    }

    fun latih(b: Bangunan, l: Latihan? = b.latihan.firstOrNull()): Boolean {
        if (l == null || alasanTidakBisaLatih(b, l) != null) return false
        val s = pihak[b.pihak]
        bayar(s, Sumber.MAKANAN, l.makanan)
        bayar(s, Sumber.KAYU, l.kayu)
        bayar(s, Sumber.EMAS, l.emas)
        b.daftarLatih.add(l)
        return true
    }

    private fun majukanLatihan(detik: Float) {
        for (s in pihak) for (b in s.gedung) {
            val l = b.dilatih ?: continue
            if (b.runtuh) continue
            b.lamaLatih = minOf(l.lama, b.lamaLatih + detik)
            if (b.lamaLatih < l.lama) continue
            val t = petakKeluar(b, l.unit) ?: continue // terkepung: tunggu
            val w = Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, l.unit, s.nomor)
            w.baru = s.nomor == PEMAIN && !w.prajurit
            w.lindung = s.berlindung && !w.prajurit
            w.tingkat = s.zaman.ordinal
            w.nyawa = w.nyawaPenuh
            s.unit.add(w)
            b.daftarLatih.removeFirst()
            b.lamaLatih = 0f
            catat(Bunyi.UNIT_JADI, b.x.toFloat(), b.y.toFloat(), s.nomor)
            keTitikKumpul(w, b)
        }
    }

    /**
     * Atur ke mana unit yang baru dilatih di [b] pergi. Di sumber daya atau ladang, warga langsung
     * mengerjakannya. Petak bangunan itu sendiri = hapus titik kumpul. false bila tidak terjangkau.
     */
    fun aturKumpul(b: Bangunan, x: Int, y: Int): Boolean {
        if (b.pihak != PEMAIN || b.runtuh || b.latihan.isEmpty()) return false
        if (b.menempati(x, y)) { b.kumpul = -1; return true }
        val keluar = petakKeluar(b) ?: return false
        if (x !in 0 until peta.lebar || y !in 0 until peta.tinggi) return false
        val nomor = pencari[b.pihak].nomorDaratan(keluar)
        if (pencari[b.pihak].tujuanSekitar(x, y, nomor, 1).none { hypot((it % peta.lebar - x).toFloat(), (it / peta.lebar - y).toFloat()) <= 2.5f }) return false
        b.kumpul = y * peta.lebar + x
        return true
    }

    private fun keTitikKumpul(w: Warga, b: Bangunan) {
        if (b.kumpul < 0) return
        val x = b.kumpul % peta.lebar
        val y = b.kumpul / peta.lebar
        if (!w.prajurit) {
            val ladang = pihak[w.pihak].gedung.firstOrNull { !it.runtuh && it.selesai && it.jenis.panen > 0f && it.menempati(x, y) }
            if (ladang != null && suruhGarap(listOf(w), ladang) > 0) return
            if (peta.sumberDi(x, y) != null && suruhKumpul(listOf(w), x, y) > 0) return
        }
        berangkatkan(listOf(w), x, y)
    }

    /**
     * Petak kosong di sekeliling bangunan, sisi depan diutamakan. Yang tersambung dengan candinya
     * didahulukan, supaya tidak keluar ke celah hutan yang buntu atau ke luar pagar.
     */
    private fun petakKeluar(b: Bangunan, jenis: JenisUnit = JenisUnit.WARGA): Int? {
        kerapatan.catat(saya.unit, dia.unit)
        val cari = pencari[b.pihak]
        val kota = kota.pintu(pihak[b.pihak].candi)?.let(cari::nomorDaratan)
        var cadangan: Int? = null
        for (r in b.setengahX + 1..b.setengahX + 3) {
            for (dx in r downTo -r) for (dy in r downTo -r) {
                if (maxOf(abs(dx), abs(dy)) != r || !peta.bisaDilalui(b.x + dx, b.y + dy, b.pihak)) continue
                if (peta.adaGerbang(b.x + dx, b.y + dy)) continue
                val t = (b.y + dy) * peta.lebar + b.x + dx
                if (!kerapatan.lapang(t, jenis)) continue
                if (kota == null || cari.nomorDaratan(t) == kota) return t
                if (cadangan == null) cadangan = t
            }
        }
        return cadangan
    }

    /**
     * Suruh unit terpilih berjalan ke sekitar (x, y). Pasukan melawan musuh yang ditemui di jalan,
     * kecuali perintah itu diberikan saat ia sedang bertarung: artinya mundur.
     * Mengembalikan jumlah yang berangkat.
     */
    fun perintahkan(x: Float, y: Float): Int =
        berangkatkan(saya.unit.filter { it.terpilih }, floor(x).toInt(), floor(y).toInt())

    private fun berangkatkan(regu: List<Warga>, x: Int, y: Int): Int {
        val mundur = regu.filterTo(HashSet()) { it.prajurit && (it.incaran != null || lawanDekat(it) != null) }
        regu.forEach { it.berhenti() }
        var berangkat = 0
        // Petak yang sudah ditempati atau dituju orang lain dilewati.
        val ikut = regu.toHashSet()
        kerapatan.catat(saya.unit, dia.unit) { it in ikut }
        for ((nomor, rombongan) in regu.groupBy(::daratan)) {
            for ((w, t) in kerapatan.bagikan(rombongan, pencari[rombongan[0].pihak], x, y, nomor)) {
                w.tujuanSergap = if (w.prajurit && w !in mundur) t else -1
                tuju(w, t)
                berangkat++
            }
        }
        return berangkat
    }

    /** Suruh warga terpilih mengumpulkan sumber di petak (x, y). Mengembalikan jumlah yang berangkat. */
    fun kumpulkan(x: Int, y: Int): Int = suruhKumpul(saya.unit.filter { it.terpilih }, x, y)

    /**
     * Suruh warga terpilih membersihkan tunggul atau bekas semak di (x, y). Tiap warga mendapat
     * satu petak; bila lebih dari seorang, yang lain mengerjakan yang di sekitarnya.
     * Mengembalikan jumlah yang berangkat.
     */
    fun suruhBersihkan(x: Int, y: Int): Int {
        if (peta.tunasDi(x, y) == null) return 0
        val sasaran = (-JARI_BERSIH..JARI_BERSIH).flatMap { dy -> (-JARI_BERSIH..JARI_BERSIH).map { dx -> dx to dy } }
            .filter { (dx, dy) -> peta.tunasDi(x + dx, y + dy) != null && !peta.adaBangunan(x + dx, y + dy) }
            .sortedBy { (dx, dy) -> hypot(dx.toFloat(), dy.toFloat()) }
        val regu = ArrayDeque(saya.unit.filter { it.terpilih && !it.prajurit })
        var berangkat = 0
        for ((dx, dy) in sasaran) {
            val w = regu.firstOrNull() ?: break
            val t = tempatBerdiri(w, x + dx, y + dy, 0, 0) ?: continue
            regu.removeFirst()
            w.berhenti()
            w.lamaKerja = 0f
            w.bersihkan = (y + dy) * peta.lebar + x + dx
            tuju(w, t)
            berangkat++
        }
        return berangkat
    }

    private fun bersihkanOleh(w: Warga, detik: Float) {
        val x = w.bersihkan % peta.lebar
        val y = w.bersihkan / peta.lebar
        val jenis = peta.tunasDi(x, y)
        // Terputus di tengah jalan, mis. sesudah berlindung.
        if (jenis != null && !bersebelahan(w, x, y, 0, 0)) {
            val t = tempatBerdiri(w, x, y, 0, 0)
            if (t != null && pergiKe(w, t)) return
        }
        // Sudah dibersihkan orang lain, tumbuh lagi, atau tidak terjangkau.
        if (jenis == null || !bersebelahan(w, x, y, 0, 0)) {
            w.bersihkan = -1
            w.bekerja = false
            return
        }
        w.bekerja = true
        w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
        val tadi = w.lamaKerja
        w.lamaKerja += detik * pihak[w.pihak].lajuKerja
        val kayu = jenis == Sumber.KAYU
        ketukan(w, tadi, DETIK_PER_SATUAN, if (kayu) Bunyi.TEBANG else Bunyi.PETIK)
        if (w.lamaKerja >= if (kayu) DETIK_BERSIH_TUNGGUL else DETIK_BERSIH_SEMAK) {
            peta.bersihkan(w.bersihkan)
            w.bersihkan = -1
            w.bekerja = false
        }
    }

    internal fun suruhKumpul(regu: List<Warga>, x: Int, y: Int): Int {
        val jenis = peta.sumberDi(x, y) ?: return 0
        var berangkat = 0
        for (w in regu.filter { !it.prajurit }) {
            w.berhenti()
            if (w.jenisMuatan != jenis) { w.muatan = 0; w.jenisMuatan = null }
            w.tugas = jenis
            w.sasaran = y * peta.lebar + x
            w.mengantar = false
            w.jalur.clear()
            if (w.muatan >= MUATAN_MAKS) { antar(w); berangkat++ }
            else if (datangi(w, jenis, w.sasaran)) berangkat++
        }
        return berangkat
    }

    internal fun petak(w: Warga) = floor(w.y).toInt() * peta.lebar + floor(w.x).toInt()

    private fun daratan(w: Warga) = pencari[w.pihak].nomorDaratan(petak(w))

    private fun hitungDaratan() = pencari.forEach { it.hitungDaratan() }

    /** Bisakah [w] sampai ke [lawan]; yang berdiri di gerbangnya sendiri didatangi dari sebelahnya. */
    private fun terjangkau(w: Warga, lawan: Warga): Boolean {
        val nomor = daratan(w)
        val t = petak(lawan)
        val cari = pencari[w.pihak]
        if (cari.nomorDaratan(t) == nomor) return true
        return cari.nomorDaratan(t) < 0 && (-1..1).any { dy -> (-1..1).any { dx ->
            val x = t % peta.lebar + dx
            val y = t / peta.lebar + dy
            x in 0 until peta.lebar && y in 0 until peta.tinggi && cari.nomorDaratan(y * peta.lebar + x) == nomor
        } }
    }

    internal fun tuju(w: Warga, t: Int) {
        val awal = petak(w)
        w.jalur.clear()
        // Lewati pusat petak sendiri dulu agar tidak memotong sudut.
        for (p in listOf(awal) + pencari[w.pihak].cari(awal, t))
            w.jalur.add(p % peta.lebar + 0.5f to p / peta.lebar + 0.5f)
        // Kecuali itu berarti mundur padahal jalan lurus ke titik berikutnya aman: tanpa ini unit
        // yang sering mencari jalur ulang (mengejar lawan) tampak tersentak-sentak.
        if (w.jalur.size > 1) {
            val (ax, ay) = w.jalur[0]
            val (bx, by) = w.jalur[1]
            if ((ax - w.x) * (bx - w.x) + (ay - w.y) * (by - w.y) < 0f && lurusAman(w.x, w.y, bx, by, w.pihak)) {
                w.jalur.removeFirst()
            }
        }
    }

    private fun lurusAman(x0: Float, y0: Float, x1: Float, y1: Float, pihak: Int): Boolean {
        var lx = floor(x0).toInt()
        var ly = floor(y0).toInt()
        for (i in 1..8) {
            val x = x0 + (x1 - x0) * i / 8f
            val y = y0 + (y1 - y0) * i / 8f
            val px = floor(x).toInt()
            val py = floor(y).toInt()
            if (!peta.tembusPagar(lx, ly, px, py)) return false
            lx = px
            ly = py
            // Sedikit dilebarkan supaya tidak menyerempet sudut petak yang tertutup.
            for (dx in floatArrayOf(-0.15f, 0.15f)) for (dy in floatArrayOf(-0.15f, 0.15f)) {
                if (!peta.bisaDilalui(floor(x + dx).toInt(), floor(y + dy).toInt(), pihak)) return false
            }
        }
        return true
    }

    /**
     * Petak kosong di sekeliling persegi panjang berpusat (x, y) berjari [rx], [ry] yang bisa
     * dicapai [w], terdekat dulu. [berbagi] = bila semuanya terisi, boleh yang sudah ada orangnya.
     */
    private fun tempatBerdiri(
        w: Warga, x: Int, y: Int, rx: Int, ry: Int, berbagi: Boolean = false, tambahan: (Int, Int) -> Float = { _, _ -> 0f },
    ): Int? {
        val nomor = daratan(w)
        kerapatan.catat(saya.unit, dia.unit) { it === w }
        var terbaik: Int? = null
        var nilai = Float.MAX_VALUE
        for (dy in -ry - 1..ry + 1) for (dx in -rx - 1..rx + 1) {
            if (abs(dx) <= rx && abs(dy) <= ry || !peta.bisaDilalui(x + dx, y + dy)) continue
            val t = (y + dy) * peta.lebar + x + dx
            if (pencari[w.pihak].nomorDaratan(t) != nomor) continue
            val lapang = kerapatan.lapang(t, w.jenis)
            if (!lapang && !berbagi) continue
            val jarak = hypot(x + dx + 0.5f - w.x, y + dy + 0.5f - w.y) + tambahan(dx, dy) + if (lapang) 0f else 100f
            if (jarak < nilai) { nilai = jarak; terbaik = t }
        }
        return terbaik
    }

    private fun bersebelahan(w: Warga, x: Int, y: Int, rx: Int, ry: Int) =
        abs(floor(w.x).toInt() - x) <= rx + 1 && abs(floor(w.y).toInt() - y) <= ry + 1

    private fun bersebelahan(w: Warga, b: Bangunan) = bersebelahan(w, b.x, b.y, b.setengahX, b.setengahY)

    /** Cari sumber [jenis] terdekat dengan petak [asal] yang masih punya tempat berdiri, lalu berangkat. */
    private fun datangi(w: Warga, jenis: Sumber, asal: Int): Boolean {
        val ax = asal % peta.lebar
        val ay = asal / peta.lebar
        for (r in 0..JARI_CARI) {
            var pilihan: Pair<Int, Int>? = null // sumber, tempat berdiri
            var nilai = Float.MAX_VALUE
            for (dy in -r..r) for (dx in -r..r) {
                if (maxOf(abs(dx), abs(dy)) != r || peta.sumberDi(ax + dx, ay + dy) != jenis) continue
                val t = tempatBerdiri(w, ax + dx, ay + dy, 0, 0) ?: continue
                val jarak = hypot(t % peta.lebar + 0.5f - w.x, t / peta.lebar + 0.5f - w.y)
                if (jarak < nilai) { nilai = jarak; pilihan = (ay + dy) * peta.lebar + ax + dx to t }
            }
            val (sumber, berdiri) = pilihan ?: continue
            w.sasaran = sumber
            tuju(w, berdiri)
            return true
        }
        w.tugas = null
        return false
    }

    private fun antar(w: Warga) {
        w.mengantar = true
        w.bekerja = false
        w.lamaTaruh = 0f
        // Candi atau lumbung terdekat yang bisa dicapai; sisi depan (arah +x) diutamakan.
        val tujuan = pihak[w.pihak].gedung
            .filter { it.selesai && !it.runtuh && (it.jenis == JenisBangunan.CANDI || it.jenis == JenisBangunan.LUMBUNG) }
            .sortedBy { hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) }
        for (b in tujuan) {
            val r = b.setengahX
            val t = tempatBerdiri(w, b.x, b.y, r, b.setengahY, berbagi = true) { dx, _ -> if (dx == r + 1) 0f else 6f } ?: continue
            w.depot = b
            tuju(w, t)
            return
        }
        w.tugas = null
    }

    private fun dirikanOleh(w: Warga, detik: Float) {
        val b = w.proyek ?: return
        if (b.runtuh || b.selesai && !b.rusak) return usaiMembangun(w, b)
        if (!bersebelahan(w, b)) {
            val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY)
            if (t == null) w.proyek = null else tuju(w, t)
            return
        }
        w.membangun = true
        w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
        val kerja = detik * pihak[w.pihak].lajuKerja
        val tadi = w.lamaKerja
        w.lamaKerja += kerja
        ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
        if (b.selesai) return perbaiki(w, b, kerja)
        b.kemajuan = minOf(b.jenis.lamaBangun, b.kemajuan + kerja)
        if (b.selesai) {
            if (b.jenis.pertahanan) jadikan(b)
            else if (b.jenis.berpagar) {
                // Pagar berdiri: daratan dan jalur yang sedang ditempuh dihitung ulang.
                tempati(b)
                hitungDaratan()
                alihkanJalur()
            }
            // Ruas pagar banyak: tanda bunyinya hanya untuk yang terakhir.
            if (!b.jenis.dinding || pertahanan.ruasBerikut(w, b) == null) catat(Bunyi.BANGUNAN_SELESAI, b.x.toFloat(), b.y.toFloat(), b.pihak)
            usaiMembangun(w, b)
        }
    }

    private fun usaiMembangun(w: Warga, b: Bangunan) {
        w.proyek = null
        w.membangun = false
        if (b.jenis.dinding) {
            val lain = pertahanan.ruasBerikut(w, b) ?: return
            suruhLanjutkan(listOf(w), lain)
        } else if (!b.runtuh && b.jenis.panen > 0f) mulaiGarap(w, b) // pembangun ladang langsung menggarapnya
    }

    private fun perbaiki(w: Warga, b: Bangunan, kerja: Float) {
        b.sisaPerbaikan += kerja * PULIH_PER_DETIK
        val pulih = b.sisaPerbaikan.toInt()
        b.sisaPerbaikan -= pulih
        b.nyawa = minOf(b.jenis.nyawa, b.nyawa + pulih)
        if (!b.rusak) usaiMembangun(w, b)
    }

    /**
     * Warga yang menganggur beberapa saat membantu bangunan belum jadi yang terdekat; bila tidak
     * ada, mengumpulkan sumber daya terdekat. Jeda memberi pemain waktu memberi perintah sendiri.
     */
    private fun bantu(detik: Float) {
        if (malam) return
        for (w in saya.unit) {
            if (!diam(w)) { w.lamaDiam = 0f; continue }
            w.lamaDiam += detik
            if (w.lamaDiam < DETIK_DIAM) continue
            w.lamaDiam = 0f
            val proyek = saya.gedung.filter { !it.runtuh && (!it.selesai || it.rusak) }
                .sortedWith(compareBy<Bangunan> { it.selesai }.thenBy { hypot(it.x - w.x, it.y - w.y) })
            if (proyek.any { suruhLanjutkan(listOf(w), it) > 0 }) continue
            kumpulkanTerdekat(w)
        }
    }

    private fun kumpulkanTerdekat(w: Warga) {
        val wx = floor(w.x).toInt()
        val wy = floor(w.y).toInt()
        val dekat = ArrayList<Pair<Int, Int>>()
        for (y in wy - JARI_BANTU..wy + JARI_BANTU) for (x in wx - JARI_BANTU..wx + JARI_BANTU) {
            if (x in 0 until peta.lebar && y in 0 until peta.tinggi && peta.sumberDi(x, y) != null) dekat.add(x to y)
        }
        dekat.sortBy { (x, y) -> hypot(x + 0.5f - w.x, y + 0.5f - w.y) }
        for ((x, y) in dekat.take(12)) {
            if (suruhKumpul(listOf(w), x, y) > 0) return
        }
    }

    private fun usaiBekerja(w: Warga) =
        !w.prajurit && !w.pegawai && !w.baru && !w.bertempur && malam && w.begadang != hari

    /** Antar muatan ke candi atau lumbung. false bila sudah disetor atau tidak bisa dicapai. */
    private fun setorMalam(w: Warga, detik: Float): Boolean {
        val d = w.depot
        if (!w.mengantar || d == null || d.runtuh || !bersebelahan(w, d)) {
            val tugas = w.tugas
            antar(w)
            w.tugas = tugas
            if (w.jalur.isNotEmpty()) return true
            w.mengantar = false
            return false
        }
        w.arah = arahKe(d.x + 0.5f - w.x, d.y + 0.5f - w.y)
        w.lamaTaruh += detik
        if (w.lamaTaruh < DETIK_TARUH) return true
        w.lamaTaruh = 0f
        w.jenisMuatan?.let { pihak[w.pihak].stok[it.ordinal] += w.muatan }
        w.muatan = 0
        w.jenisMuatan = null
        w.mengantar = false
        return false
    }

    /** Berkeliling di sekitar rumah sambil menyalakan obor, pulang, lalu tidur. */
    private fun ronda(w: Warga) {
        if (w.tidur) return
        // Sudah ada istana: obor urusan pegawai, warga langsung pulang.
        if (pihak[w.pihak].istana != null) return pulangKeRumah(w)
        val rumah = kota.rumah(pihak[w.pihak])
        val milik = rumah[pihak[w.pihak].unit.indexOf(w).coerceAtLeast(0) % rumah.size]
        val daratan = daratan(w)
        fun petakDi(x: Float, y: Float) = y.toInt() * peta.lebar + x.toInt()
        if (!w.meronda) {
            w.meronda = true
            w.bekerja = false
            w.membangun = false
            w.lamaTaruh = 0f
            val dekat = kota.obor
                .filter { it.pihak == w.pihak && !it.nyala && !it.dipesan && hypot(it.x - milik.x, it.y - milik.y) < JARI_RONDA }
                .sortedBy { hypot(it.x - milik.x, it.y - milik.y) }
                .take(3)
            dekat.forEach { it.dipesan = true }
            w.singgahan.addAll(dekat.map { petakDi(it.x, it.y) })
            // Kurang dari tiga obor: sisanya berjalan-jalan di sekitar rumah.
            val acak = kotlin.random.Random(w.pihak * 997 + pihak[w.pihak].unit.indexOf(w) * 31 + hari)
            var coba = 0
            while (w.singgahan.size < 3 && coba++ < 24) {
                val x = milik.x + acak.nextInt(-4, 5)
                val y = milik.y + acak.nextInt(-4, 5)
                if (peta.bisaDilalui(x, y)) w.singgahan.add(y * peta.lebar + x)
            }
        }
        while (w.singgahan.isNotEmpty()) {
            val t = w.singgahan.removeFirst()
            if (t != petak(w) && pencari[w.pihak].nomorDaratan(t) == daratan) return tuju(w, t)
        }
        val t = kota.pintu(milik)
        if (!w.pulangTidur && t != null && t != petak(w) && pencari[w.pihak].nomorDaratan(t) == daratan) {
            w.pulangTidur = true
            tuju(w, t)
            return
        }
        w.lelap = true
        w.meronda = false
    }

    private fun pulangKeRumah(w: Warga) {
        val rumah = kota.rumah(pihak[w.pihak])
        val t = kota.pintu(rumah[pihak[w.pihak].unit.indexOf(w).coerceAtLeast(0) % rumah.size])
        w.meronda = false
        w.bekerja = false
        w.membangun = false
        w.lamaTaruh = 0f
        w.singgahan.clear()
        if (!w.pulangTidur && t != null && t != petak(w) && pencari[w.pihak].nomorDaratan(t) == daratan(w)) {
            w.pulangTidur = true
            tuju(w, t)
            return
        }
        w.lelap = true
    }

    /** Bangunan di sekitar candi, yang dijaga pegawai istana. */
    private fun wilayah(s: Pihak) = s.gedung.filter {
        !it.runtuh && hypot((it.x - s.candi.x).toFloat(), (it.y - s.candi.y).toFloat()) <= JARI_WILAYAH
    }

    /**
     * Pegawai dan tukang datang satu per satu, bubar bila istananya roboh. Pegawai menghadang lawan
     * di wilayahnya; tukang bersembunyi di istana selagi ada serangan dan malam hari.
     */
    private fun aturPegawai(detik: Float) {
        for (s in pihak) {
            if (s.istana == null) {
                s.unit.removeAll { it.pegawai }
                s.jedaPegawai = DETIK_PEGAWAI
                s.jedaTukang = DETIK_TUKANG
                continue
            }
            // Satu orang tiap kali, tidak sekaligus; saat lengkap hitungannya diam.
            if (s.unit.count { it.pegawai && !it.tukang } >= s.zaman.pegawai) s.jedaPegawai = DETIK_PEGAWAI
            else {
                s.jedaPegawai -= detik
                if (s.jedaPegawai <= 0f && datangkanPegawai(s)) s.jedaPegawai = DETIK_PEGAWAI
            }
            if (s.unit.count { it.tukang } >= s.zaman.tukang) s.jedaTukang = DETIK_TUKANG
            else {
                s.jedaTukang -= detik
                if (s.jedaTukang <= 0f && datangkanPegawai(s, tukang = true)) s.jedaTukang = DETIK_TUKANG
            }
            awasiSerangan(s, detik)
            if (s.unit.none { it.pegawai }) continue
            val dijaga = wilayah(s)
            fun diWilayah(o: Warga) = dijaga.any { hypot(it.x + 0.5f - o.x, it.y + 0.5f - o.y) <= JARI_JAGA_PEGAWAI }
            val lawan = pihak[1 - s.nomor].unit.filter { it.nyawa > 0 && !it.tidur && diWilayah(it) }
            for (w in s.unit) {
                if (!w.pegawai || w.tukang) continue
                val sasaran = w.incaran
                if (sasaran != null && sasaran !in lawan) {
                    w.incaran = null
                    w.jalur.clear()
                }
                if (w.incaran != null) continue
                val dekat = lawan.filter { terjangkau(w, it) }
                    .minByOrNull { hypot(it.x - w.x, it.y - w.y) } ?: continue
                w.incaran = dekat
                w.meronda = false
                w.jalur.clear()
            }
        }
    }

    private fun awasiSerangan(s: Pihak, detik: Float) {
        val tadi = s.terancam
        s.terancam = maxOf(0f, tadi - detik)
        val diserbu = pihak[1 - s.nomor].unit.any { o ->
            o.nyawa > 0 && !o.tidur && (
                s.gedung.any { !it.runtuh && hypot(it.x + 0.5f - o.x, it.y + 0.5f - o.y) <= JARI_JAGA_PEGAWAI } ||
                    s.unit.any { it.tukang && !it.tidur && hypot(it.x - o.x, it.y - o.y) <= JARI_JAGA_PEGAWAI })
        }
        if (diserbu || s.berlindung) s.terancam = DETIK_AMAN
        for (w in s.unit) {
            if (!w.tukang) continue
            // Serangan baru: tinggalkan tujuan, langsung lari ke istana.
            if (tadi <= 0f && s.terancam > 0f) w.jalur.clear()
            if (w.lelap && s.terancam <= 0f && !petang) w.lelap = false
        }
    }

    /** Seorang pegawai atau tukang keluar dari istana, tanpa biaya. */
    private fun datangkanPegawai(s: Pihak, tukang: Boolean = false): Boolean {
        val t = petakKeluar(s.istana ?: return false) ?: return false
        val w = Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, pihak = s.nomor, pegawai = true, tukang = tukang)
        w.tingkat = s.zaman.ordinal
        w.nyawa = w.nyawaPenuh
        s.unit.add(w)
        return true
    }

    /** Untuk uji: semua pegawai dan tukang langsung datang. */
    internal fun lengkapiPegawai() {
        for (s in pihak) {
            while (s.unit.count { it.pegawai && !it.tukang } < s.zaman.pegawai && datangkanPegawai(s)) Unit
            while (s.unit.count { it.tukang } < s.zaman.tukang && datangkanPegawai(s, tukang = true)) Unit
        }
    }

    /** Berjalan ke [t] bila bisa dicapai dan belum di sana. */
    internal fun pergiKe(w: Warga, t: Int): Boolean {
        if (t == petak(w) || pencari[w.pihak].nomorDaratan(t) != daratan(w)) return false
        tuju(w, t)
        return w.jalur.isNotEmpty()
    }

    /**
     * Pegawai yang senggang: setor pajak, nyalakan obor, perbaiki bangunan, tarik pajak (siang),
     * atau berpatroli. Malam hari selalu membawa obor.
     */
    private fun tugasPegawai(w: Warga, detik: Float) {
        val s = pihak[w.pihak]
        val istana = s.istana ?: return
        if (w.tukang) return tugasTukang(s, w, istana, detik)
        w.meronda = petang
        w.bekerja = false
        w.membangun = false
        // Berhenti sebentar mencatat pajak yang baru diterima.
        if (w.lamaTagih > 0f) {
            w.lamaTagih = maxOf(0f, w.lamaTagih - detik)
            return
        }
        if (w.muatan > 0) {
            if (!bersebelahan(w, istana)) {
                val t = kota.pintu(istana)
                if (t != null && pergiKe(w, t)) return
            }
            w.lamaTaruh += detik
            if (w.lamaTaruh < DETIK_TARUH) return
            w.lamaTaruh = 0f
            s.stok[Sumber.EMAS.ordinal] += w.muatan
            w.muatan = 0
            w.jenisMuatan = null
        }
        if (petang) {
            val gelap = kota.obor.filter { it.pihak == w.pihak && !it.nyala && !it.dipesan }
                .sortedBy { hypot(it.x - w.x, it.y - w.y) }
            for (o in gelap) {
                o.dipesan = true
                if (pergiKe(w, o.y.toInt() * peta.lebar + o.x.toInt())) return
            }
        }
        if (perbaikiSendiri(w, detik)) return
        if (!petang && tarikPajak(s, w)) return
        val titik = wilayah(s).filter { !it.jenis.dinding }.mapNotNull { kota.pintu(it) }
        if (titik.isEmpty()) return
        repeat(4) {
            if (pergiKe(w, titik[acakPintu.nextInt(titik.size)])) return
        }
    }

    /** Tukang: gali sumur, buat jalan dan jembatan, lalu bongkar ruas lama. Malam atau ada serangan: masuk istana. */
    private fun tugasTukang(s: Pihak, w: Warga, istana: Bangunan, detik: Float) {
        w.meronda = false
        w.bekerja = false
        w.membangun = false
        val bersembunyi = petang || s.terancam > 0f
        if (!bersembunyi && (buatSumur(s, w, detik) || buatJalan(s, w, detik) || bongkarJalan(s, w, detik))) return
        if (!bersebelahan(w, istana)) {
            val t = kota.pintu(istana)
            if (t != null && pergiKe(w, t)) return
        }
        if (bersembunyi) w.lelap = true
    }

    /** Satu sumur digali oleh satu tukang. */
    private fun buatSumur(s: Pihak, w: Warga, detik: Float): Boolean {
        var u = w.garapSumur
        if (u == null) {
            if (s.unit.any { it.garapSumur != null }) return false
            u = kota.rencanaSumur(s) ?: return false
            w.garapSumur = u
            w.garapJalan = -1
            w.lamaKerja = 0f
        }
        if (!bersebelahan(w, u.x, u.y, 0, 0)) {
            val t = tempatBerdiri(w, u.x, u.y, 0, 0)
            if (t != null && pergiKe(w, t)) return true
        }
        w.membangun = true
        w.arah = arahKe(u.x + 0.5f - w.x, u.y + 0.5f - w.y)
        val tadi = w.lamaKerja
        w.lamaKerja += detik
        ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
        if (w.lamaKerja >= DETIK_SUMUR) {
            kota.bangunSumur(u)
            w.garapSumur = null
        }
        return true
    }

    private fun perbaikiSendiri(w: Warga, detik: Float): Boolean {
        val b = wilayah(pihak[w.pihak]).filter { it.rusak }.minByOrNull { hypot(it.x - w.x, it.y - w.y) } ?: return false
        if (!bersebelahan(w, b)) {
            val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY) ?: return false
            tuju(w, t)
            return true
        }
        w.membangun = true
        w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
        val tadi = w.lamaKerja
        w.lamaKerja += detik
        ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
        b.sisaPerbaikan += detik * PULIH_PER_DETIK
        val pulih = b.sisaPerbaikan.toInt()
        b.sisaPerbaikan -= pulih
        b.nyawa = minOf(b.jenis.nyawa, b.nyawa + pulih)
        return true
    }

    /** Sekitar 2-3 rumah tiap hari, bergiliran; pajaknya diterima dari perempuan penghuni rumah. */
    private fun tarikPajak(s: Pihak, w: Warga): Boolean {
        val rumah = s.gedung.filter { it.jenis == JenisBangunan.RUMAH && it.selesai && !it.runtuh }
        if (s.hariPajak != hari) {
            s.hariPajak = hari
            s.pajakHariIni.clear()
            s.unit.forEach { it.pajakDari = null }
            repeat(minOf(rumah.size, 2 + hari % 2)) { s.pajakHariIni.add(rumah[(s.giliranPajak++).mod(rumah.size)]) }
        }
        val b = w.pajakDari ?: s.pajakHariIni.removeFirstOrNull()?.also { w.pajakDari = it } ?: return false
        val ibu = if (b.runtuh) null else kota.penghuni(s, b)
        if (ibu == null) {
            // Belum ada yang di rumah: didatangi lagi nanti.
            if (!b.runtuh) s.pajakHariIni.addLast(b)
            w.pajakDari = null
            return false
        }
        if (hypot(ibu.x - w.x, ibu.y - w.y) <= JARAK_PAJAK) {
            // Keduanya berhenti dan berhadapan.
            ibu.jalur.clear()
            ibu.niat = null
            ibu.membawaAir = false
            ibu.kegiatan = Kegiatan.DIAM
            ibu.rehat = 3f
            ibu.arah = arahKe(w.x - ibu.x, w.y - ibu.y)
            w.arah = arahKe(ibu.x - w.x, ibu.y - w.y)
            w.pajakDari = null
            w.jenisMuatan = Sumber.EMAS
            w.muatan = s.zaman.pajak
            w.lamaTagih = DETIK_TAGIH
            return true
        }
        if (pergiKe(w, ibu.y.toInt() * peta.lebar + ibu.x.toInt())) return true
        w.pajakDari = null
        return false
    }

    /** Datangi petak jalan berikutnya lalu kerjakan. Di sungai jadinya jembatan. */
    private fun buatJalan(s: Pihak, w: Warga, detik: Float): Boolean {
        var p = w.garapJalan
        if (p < 0 || p in kota.jalan || !kota.bisaDiaspal(p)) {
            w.garapJalan = -1
            val dipesan = s.unit.filter { it !== w }.mapNotNullTo(HashSet()) { o -> o.garapJalan.takeIf { it >= 0 } }
            p = kota.petakJalanBerikut(s, dipesan) ?: return false
            w.garapJalan = p
            w.lamaKerja = 0f
        }
        val x = p % peta.lebar
        val y = p / peta.lebar
        if (hypot(x + 0.5f - w.x, y + 0.5f - w.y) > 1.6f) {
            // Petak berpohon didatangi dari sebelahnya.
            for (dy in intArrayOf(0, -1, 1)) for (dx in intArrayOf(0, -1, 1)) {
                val t = (y + dy) * peta.lebar + x + dx
                if (pergiKe(w, t)) return true
            }
            // Tak terjangkau: langsung dibuat supaya antrean tidak macet.
            kota.aspal(p)
            w.garapJalan = -1
            return false
        }
        w.membangun = true
        w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
        val tadi = w.lamaKerja
        w.lamaKerja += detik
        ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
        if (w.lamaKerja >= if (peta.medan(x, y) == Medan.SUNGAI) DETIK_JEMBATAN else DETIK_JALAN) {
            kota.aspal(p)
            w.garapJalan = -1
        }
        return true
    }

    /** Sesudah semua jalan baru jadi: bongkar ruas lama yang dobel atau lebih jauh. */
    private fun bongkarJalan(s: Pihak, w: Warga, detik: Float): Boolean {
        var p = w.bongkarJalan
        if (p < 0 || p !in kota.jalan) {
            w.bongkarJalan = -1
            val dipesan = s.unit.filter { it !== w }.mapNotNullTo(HashSet()) { o -> o.bongkarJalan.takeIf { it >= 0 } }
            // Ruas milik jalan baru yang masih dikerjakan tukang lain ditunggu dulu.
            if (s.unit.any { it.garapJalan >= 0 }) return false
            p = usang(s, dipesan) ?: return false
            w.bongkarJalan = p
            w.lamaKerja = 0f
        }
        val x = p % peta.lebar
        val y = p / peta.lebar
        if (hypot(x + 0.5f - w.x, y + 0.5f - w.y) > 1.6f && pergiKe(w, p)) return true
        w.membangun = true
        w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
        val tadi = w.lamaKerja
        w.lamaKerja += detik
        ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
        if (w.lamaKerja >= DETIK_BONGKAR) {
            // Rencana bisa berubah selama dikerjakan.
            if (usang(s, emptySet(), p) == p) kota.bongkar(p)
            w.bongkarJalan = -1
        }
        return true
    }

    private fun usang(s: Pihak, dipesan: Set<Int>, hanya: Int = -1) =
        kota.petakUsang(s, pihak[1 - s.nomor].takeIf { it in berpenghuni }, dipesan, hanya)

    /** Obor di dekat peronda menyala. */
    private fun nyalakanObor() {
        for (s in pihak) for (w in s.unit) if (w.meronda) {
            for (o in kota.obor) if (!o.nyala && hypot(o.x - w.x, o.y - w.y) < 1.4f) o.nyala = true
        }
    }

    /** Tiap [DETIK_TUMBUH] seorang anak tumbuh menjadi warga, selama masih ada tempat tinggal. */
    private fun tumbuhDewasa() {
        for (s in pihak) {
            if (s.gedung.isEmpty() || s.candi.runtuh || s.terisi >= s.kapasitas) continue
            val anak = kota.insan.firstOrNull { it.pihak == s.nomor && it.jenis == Jiwa.ANAK } ?: continue
            val t = petakKeluar(s.candi)
            val wx = if (t != null) t % peta.lebar + 0.5f else anak.x
            val wy = if (t != null) t / peta.lebar + 0.5f else anak.y
            kota.insan.remove(anak)
            val w = Warga(wx, wy, false, s.nomor)
            w.tingkat = s.zaman.ordinal
            w.baru = s.nomor == PEMAIN
            s.unit.add(w)
            catat(Bunyi.DEWASA, w.x, w.y, s.nomor)
        }
    }

    /** Langkah berikut untuk warga yang sedang diam tetapi punya tugas. */
    private fun kerjakan(w: Warga, detik: Float) {
        if (w.pegawai) return tugasPegawai(w, detik)
        if (w.urusPintu != null) return urusPintuKandang(w)
        if (usaiBekerja(w)) {
            // Muatan disetor dulu, berapa pun isinya, lalu langsung mengambil obor.
            if (!w.meronda && !w.tidur && w.muatan > 0 && w.jenisMuatan != null) {
                if (setorMalam(w, detik)) return
                return ronda(w)
            }
            // Yang menganggur langsung meronda; yang masih bekerja meneruskan sampai waktunya.
            if (w.meronda || w.tidur || waktuTidur || w.tugas == null && w.proyek == null && w.bersihkan < 0) return ronda(w)
        }
        if (w.proyek != null) return dirikanOleh(w, detik)
        // Perintah lain (mengumpulkan, menggarap) mengalahkan bersih-bersih.
        if (w.tugas == null && w.bersihkan >= 0) return bersihkanOleh(w, detik)
        val jenis = w.tugas ?: return
        if (w.mengantar) {
            val d = w.depot
            if (d == null || d.runtuh || !bersebelahan(w, d)) return antar(w)
            w.arah = arahKe(d.x + 0.5f - w.x, d.y + 0.5f - w.y)
            w.lamaTaruh += detik
            if (w.lamaTaruh < DETIK_TARUH) return
            w.lamaTaruh = 0f
            w.jenisMuatan?.let { pihak[w.pihak].stok[it.ordinal] += w.muatan }
            w.muatan = 0
            w.jenisMuatan = null
            w.mengantar = false
            val l = w.ladang
            if (l != null) keLadang(w, l) else datangi(w, jenis, w.sasaran)
            return
        }
        val l = w.ladang
        if (l != null) {
            if (l.runtuh) { w.ladang = null; w.tugas = null; w.bekerja = false; w.membangun = false; return }
            return panen(w, l, detik)
        }
        val x = w.sasaran % peta.lebar
        val y = w.sasaran / peta.lebar
        if (peta.sumberDi(x, y) != jenis) {
            w.bekerja = false
            if (!datangi(w, jenis, w.sasaran) && w.muatan > 0) { w.tugas = jenis; antar(w) }
            return
        }
        if (!bersebelahan(w, x, y, 0, 0)) {
            w.bekerja = false
            datangi(w, jenis, w.sasaran)
            return
        }
        w.bekerja = true
        w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
        val sebelum = (w.lamaKerja / DETIK_PER_SATUAN).toInt()
        val tadi = w.lamaKerja
        w.lamaKerja += detik * pihak[w.pihak].lajuKerja
        ketukan(w, tadi, DETIK_PER_SATUAN, when (jenis) {
            Sumber.KAYU -> Bunyi.TEBANG
            Sumber.MAKANAN -> Bunyi.PETIK
            else -> Bunyi.TAMBANG
        })
        if ((w.lamaKerja / DETIK_PER_SATUAN).toInt() > sebelum && peta.ambil(x, y)) {
            w.jenisMuatan = jenis
            w.asalMuatan = null
            w.muatan++
            if (peta.sumberDi(x, y) == null) pencari.forEach { it.buka(w.sasaran) }
            if (w.muatan >= MUATAN_MAKS) antar(w)
        }
    }

    private fun panen(w: Warga, b: Bangunan, detik: Float) {
        if (!diDalam(w, b)) {
            w.bekerja = false
            w.membangun = false
            keLadang(w, b)
            return
        }
        if (b.kosong) return isiUlang(w, b, detik)
        w.membangun = false
        w.bekerja = true
        val per = DETIK_PER_SATUAN / b.jenis.panen
        val sebelum = (w.lamaKerja / per).toInt()
        val tadi = w.lamaKerja
        w.lamaKerja += detik * pihak[w.pihak].lajuKerja
        ketukan(w, tadi, per, bunyiLadang(b))
        if ((w.lamaKerja / per).toInt() > sebelum) {
            w.jenisMuatan = Sumber.MAKANAN
            w.asalMuatan = b.jenis
            w.muatan++
            b.isi--
            if (w.muatan >= MUATAN_MAKS) antar(w)
        }
    }

    /** Warga mengurus ladang yang habis; lamanya tidak bergantung pada jumlah warga. */
    private fun isiUlang(w: Warga, b: Bangunan, detik: Float) {
        w.bekerja = false
        w.membangun = true
        val tadi = w.lamaKerja
        w.lamaKerja += detik
        ketukan(w, tadi, SELANG_PALU, bunyiLadang(b))
        b.sedangDiisi = true
        b.diurus = true
    }

    private fun bunyiLadang(b: Bangunan) =
        b.jenis.ternak?.bunyi ?: Bunyi.PETIK

    private fun majukanIsiUlang(detik: Float) {
        for (s in pihak) for (b in s.gedung) {
            if (!b.diurus) continue
            b.diurus = false
            b.kemajuanIsi += detik
            if (b.kemajuanIsi < b.jenis.lamaIsiUlang) continue
            b.isi = b.jenis.isi
            b.sedangDiisi = false
            b.kemajuanIsi = 0f
        }
    }

    private fun arahKe(dx: Float, dy: Float) = (kotlin.math.atan2(dy, dx) / (Math.PI / 4)).roundToInt().mod(8)

    fun perbarui(detik: Float) {
        // Yang dicatat perintah pemain di antara dua langkah belum sempat terdengar.
        baruTerjadi.subList(0, sudahTerdengar).clear()
        sudahTerdengar = 0
        majukan(detik)
        sudahTerdengar = baruTerjadi.size
    }

    private fun majukan(detik: Float) {
        if (hasil != null) return
        val kemarin = hari
        val dewasaKe = (waktu / DETIK_TUMBUH).toInt()
        waktu += detik
        // Kokok ayam menandai pagi.
        if (hari != kemarin) catat(Bunyi.KOKOK, saya.candi.x.toFloat(), saya.candi.y.toFloat(), PEMAIN)
        if (!petang) for (s in pihak) for (w in s.unit) if (w.pegawai) w.meronda = false
        if (!malam) for (s in pihak) for (w in s.unit) if (!w.pegawai && (w.lelap || w.meronda)) {
            w.lelap = false
            w.meronda = false
            w.pulangTidur = false
            w.singgahan.clear()
            w.jalur.clear()
        }
        diserang = maxOf(0f, diserang - detik)
        for (g in gugur) g.sisa -= detik
        gugur.removeAll { it.sisa <= 0f }
        aturPegawai(detik)
        for (s in pihak) for (w in s.unit) maju(w, detik)
        renggangkan(detik)
        pertahanan.majukanMenara(detik)
        terbangkanPanah(detik)
        pulihkanPasukan(detik)
        for (s in pihak) {
            // Pegawai yang gugur baru diganti sesudah jeda panjang.
            if (s.unit.any { it.pegawai && !it.tukang && it.nyawa <= 0 }) s.jedaPegawai = DETIK_GANTI_PEGAWAI
            if (s.unit.any { it.tukang && it.nyawa <= 0 }) s.jedaTukang = DETIK_TUKANG
            s.unit.removeAll { it.nyawa <= 0 }
        }
        majukanLatihan(detik)
        majukanIsiUlang(detik)
        majukanKawanan(detik)
        if (bantuOtomatis) bantu(detik)
        kota.majukan(berpenghuni, detik, malam, petang)
        nyalakanObor()
        if ((waktu / DETIK_TUMBUH).toInt() != dewasaKe) tumbuhDewasa()
        majukanZaman(detik)
        majukanTempa(detik)
        samakanTingkat()
        tumbuh(detik)
        komputer?.pikir(detik)
    }

    /** Majukan hanya tunas; dipakai layar saat tidak ada kegiatan lain. */
    fun tumbuh(detik: Float) {
        // Tunas tidak tumbuh di atas jalan atau sumur.
        if (peta.tumbuhkan(detik) { x, y -> tanpaUnit(x, y) && y * peta.lebar + x !in jalanTanah && sumur.none { it.x == x && it.y == y } }) {
            hitungDaratan()
            alihkanJalur()
        }
    }

    /** Tidak ada unit di petak itu dan sekelilingnya, supaya tidak ada yang terkurung. */
    private fun tanpaUnit(x: Int, y: Int): Boolean {
        fun dekat(w: Warga) = abs(floor(w.x).toInt() - x) <= 1 && abs(floor(w.y).toInt() - y) <= 1
        return pihak.all { it.unit.none(::dekat) }
    }

    private fun maju(w: Warga, detik: Float) {
        if (w.nyawa <= 0) return
        if (w.kena > 0f) w.kena = maxOf(0f, w.kena - detik)
        if (w.pulihSerang > 0f) w.pulihSerang = maxOf(0f, w.pulihSerang - detik)
        if (w.didalam != null) return
        if (w.jalur.isEmpty() && !w.lelap && daratan(w) < 0) keluarDariPagar(w)
        if (w.masukKe != null || w.lindung && !w.lelap) {
            if (w.jalur.isEmpty()) pertahanan.menujuBangunan(w)
        } else if (!bertarung(w, detik)) {
            if (w.tujuanSergap >= 0) sergap(w, detik)
            if (w.jalur.isEmpty()) {
                kerjakan(w, detik)
                jaga(w)
                if (w.pihak == MUSUH && w.prajurit && !w.menyerbu && !w.bertempur) pulang(w)
            }
        }
        if (w.jalur.isNotEmpty()) { w.bekerja = false; w.membangun = false }
        val dari = petak(w)
        var sisa = detik * laju(w)
        while (sisa > 0f && w.jalur.isNotEmpty()) {
            val (tx, ty) = w.jalur.first()
            val jarak = hypot(tx - w.x, ty - w.y)
            if (jarak > 0.001f) {
                w.arah = arahKe(tx - w.x, ty - w.y)
                w.tempuh += minOf(jarak, sisa)
            }
            if (jarak <= sisa) {
                w.x = tx; w.y = ty
                w.jalur.removeFirst()
                sisa -= jarak
            } else {
                w.x += (tx - w.x) / jarak * sisa
                w.y += (ty - w.y) / jarak * sisa
                sisa = 0f
            }
        }
        lewatPintu(w, dari)
    }

    /** Petak tempatnya berdiri baru saja ditutup pagar: melangkah ke petak terbuka terdekat, sisi dalam kota lebih dulu. */
    private fun keluarDariPagar(w: Warga) {
        val cari = pencari[w.pihak]
        val rumah = pihak[w.pihak].gedung.firstOrNull()?.let(kota::pintu)?.let(cari::nomorDaratan)
        val px = floor(w.x).toInt()
        val py = floor(w.y).toInt()
        val (x, y) = (-2..2).flatMap { dy -> (-2..2).map { dx -> px + dx to py + dy } }
            .filter { (x, y) -> peta.bisaDilalui(x, y, w.pihak) }
            .minByOrNull { (x, y) ->
                hypot(x + 0.5f - w.x, y + 0.5f - w.y) + if (cari.nomorDaratan(y * peta.lebar + x) == rumah) 0f else 1f
            } ?: return
        w.jalur.add(x + 0.5f to y + 0.5f)
    }

    /**
     * Yang sudah berhenti tidak menumpuk di satu titik: yang senggang melangkah ke petak kosong
     * terdekat, yang sedang bekerja atau bertarung bergeser sedikit tanpa meninggalkan tugasnya.
     */
    private fun renggangkan(detik: Float) {
        val diam = (saya.unit + dia.unit).filter { it.jalur.isEmpty() && !it.tidur && it.nyawa > 0 }
        kerapatan.tumpukan(diam) { a, b ->
            // Salah satunya bisa saja sudah disuruh menepi pada pasangan sebelumnya.
            if (a.jalur.isEmpty() && b.jalur.isEmpty()) {
                val ngalah = if (senggang(b)) b else if (senggang(a)) a else null
                if (ngalah == null || !menepi(ngalah, diam)) {
                    val (dx, dy) = kerapatan.arahJauh(a, b, diam.indexOf(b))
                    val langkah = Kerapatan.LAJU_GESER * detik
                    val bergeser = geserkan(a, dx * langkah, dy * langkah)
                    if (!geserkan(b, -dx * langkah, -dy * langkah) && !bergeser) {
                        // Terjepit: coba menyamping.
                        geserkan(b, dy * langkah, -dx * langkah)
                    }
                }
            }
        }
    }

    private fun senggang(w: Warga) = if (w.prajurit) !w.bertempur && w.masukKe == null else diam(w)

    /** Tepat di atas kawan yang sedang berhenti; yang hanya sedikit rapat cukup bergeser sesudahnya. */
    private fun bertumpuk(w: Warga) = pihak[w.pihak].unit.any { o ->
        o !== w && o.jalur.isEmpty() && !o.tidur && o.nyawa > 0 && hypot(o.x - w.x, o.y - w.y) < Kerapatan.JARAK_TUMPUK
    }

    /** Berjalan ke petak terdekat yang benar-benar lowong. false bila sekelilingnya penuh. */
    private fun menepi(w: Warga, diam: List<Warga>): Boolean {
        kerapatan.catat(saya.unit, dia.unit) { it === w }
        val t = pencari[w.pihak].tujuanSekitar(floor(w.x).toInt(), floor(w.y).toInt(), daratan(w), 1) { p ->
            val x = p % peta.lebar
            val y = p / peta.lebar
            kerapatan.lapang(p, w.jenis) && !peta.adaGerbang(x, y) &&
                diam.none { it !== w && it.jalur.isEmpty() && kerapatan.terlaluRapat(x + 0.5f, y + 0.5f, w.jenis, it) }
        }.firstOrNull() ?: return false
        if (hypot(t % peta.lebar + 0.5f - w.x, t / peta.lebar + 0.5f - w.y) > JARI_MENEPI) return false
        tuju(w, t)
        // Dekat di peta, tetapi di balik tembok.
        if (w.jalur.size > JARI_MENEPI * 2) { w.jalur.clear(); return false }
        // Penjaga lawan pindah pos, supaya tidak bolak-balik ke tempat yang sudah terisi.
        w.posX = t % peta.lebar + 0.5f
        w.posY = t / peta.lebar + 0.5f
        return w.jalur.isNotEmpty()
    }

    /** Geser sedikit selama tugasnya masih bisa dikerjakan dari tempat baru. */
    private fun geserkan(w: Warga, dx: Float, dy: Float): Boolean {
        val x = w.x + dx
        val y = w.y + dy
        val lama = petak(w)
        val tx = floor(x).toInt()
        val ty = floor(y).toInt()
        if (ty * peta.lebar + tx != lama) {
            if (!peta.bisaDilalui(tx, ty, w.pihak) || !peta.tembusPagar(lama % peta.lebar, lama / peta.lebar, tx, ty)) return false
            // Serong tidak memotong sudut yang tertutup.
            if (!peta.bisaDilalui(tx, lama / peta.lebar, w.pihak) || !peta.bisaDilalui(lama % peta.lebar, ty, w.pihak)) return false
            val u = w.incaran
            val g = w.incaranGedung
            val l = w.ladang
            val boleh = when {
                u != null -> true
                g != null -> abs(tx - g.x) <= g.setengahX + 1 && abs(ty - g.y) <= g.setengahY + 1 || w.jenis.jarakJauh
                l != null && diDalam(w, l) -> abs(tx - l.x) <= l.setengahX && abs(ty - l.y) <= l.setengahY
                else -> false
            }
            if (!boleh) return false
        }
        val u = w.incaran
        if (u != null && w.menyerang && hypot(u.x - x, u.y - y) > maxOf(jangkauan(w) - 0.1f, hypot(u.x - w.x, u.y - w.y))) return false
        w.x = x
        w.y = y
        return true
    }

    /** Kejar atau pukul sasaran. false bila [w] tidak punya sasaran. */
    private fun bertarung(w: Warga, detik: Float): Boolean {
        w.incaran?.let {
            val terlaluJauh = w.pihak == MUSUH && w.prajurit && !w.menyerbu && hypot(it.x - w.posX, it.y - w.posY) > JARAK_KEJAR
            // Yang mencegat sambil lewat tidak terpancing jauh dari jalannya.
            val terpancing = !w.sergapX.isNaN() && hypot(it.x - w.sergapX, it.y - w.sergapY) > JARAK_SERGAP
            if (it.nyawa <= 0 || it.tidur || terlaluJauh || terpancing || !terjangkau(w, it) && !terpanah(w, it)) {
                // Sasarannya tumbang di tengah kerumunan: ayunannya diteruskan ke lawan di sebelahnya.
                w.incaran = if (it.nyawa <= 0 && w.menyerang && w.prajurit) lawanSejangkau(w) else null
                w.petakKejar = -1
                w.jalur.clear()
                // Yang memancing dibiarkan pergi; tidak langsung dikejar lagi.
                if (terpancing) w.jedaTengok = 3f
            }
        }
        if (w.incaran == null) w.sergapX = Float.NaN
        w.incaranAsal?.let {
            // Pagarnya sudah jebol, olehnya atau oleh kawannya: teruskan ke sasaran semula.
            if (it.runtuh) w.incaranAsal = null
            else if (w.incaranGedung?.runtuh == true || !terhalang(w, it)) {
                w.incaranGedung = it
                w.incaranAsal = null
                w.petakKejar = -1
                w.jalur.clear()
            }
        }
        if (w.incaranGedung?.runtuh == true) {
            w.incaranGedung = null
            w.petakKejar = -1
            w.jalur.clear()
        }
        val u = w.incaran
        val g = if (u == null) w.incaranGedung else null
        if (u == null && g == null) { w.menyerang = false; return false }
        val dekat = if (u != null) {
            // Sekali sudah memukul, jangkauannya sedikit lebih longgar supaya animasinya tidak putus-putus.
            hypot(u.x - w.x, u.y - w.y) <= jangkauan(w) ||
                w.jalur.isEmpty() && bersebelahan(w, floor(u.x).toInt(), floor(u.y).toInt(), 0, 0)
        } else bersebelahan(w, g!!) || w.jenis.jarakJauh && jarakKe(w, g) <= jangkauan(w)
        // Sudah dalam jangkauan tetapi tepat di atas orang lain: maju terus sampai ke tempatnya sendiri.
        if (dekat && (w.jalur.isEmpty() || !bertumpuk(w))) {
            w.jalur.clear()
            w.petakKejar = -1
            // Mulai dari ancang-ancang, bukan dari pose menghantam.
            if (!w.menyerang) w.lamaSerang = minOf(AWAL_SERANG * w.jedaSerang, w.jedaSerang - w.pulihSerang)
            w.menyerang = true
            val dx = (u?.x ?: (g!!.x + 0.5f)) - w.x
            val dy = (u?.y ?: (g!!.y + 0.5f)) - w.y
            // Tepat setitik dengan lawannya: tetap menghadap ke arah semula.
            if (hypot(dx, dy) > 0.05f) w.arah = arahKe(dx, dy)
            w.lamaSerang += detik
            if (w.lamaSerang >= w.jedaSerang) {
                w.lamaSerang -= w.jedaSerang
                w.pulihSerang = w.jedaSerang
                when {
                    w.jenis.jarakJauh -> lepasPanah(w, u, g)
                    u != null -> { lukai(u, w); if (w.jenis == JenisUnit.GAJAH) injak(w, u) }
                    else -> gempur(g!!, w)
                }
            }
            return true
        }
        w.menyerang = false
        w.lamaSerang = 0f
        w.tunda -= detik
        val x = if (u != null) floor(u.x).toInt() else g!!.x
        val y = if (u != null) floor(u.y).toInt() else g!!.y
        val sasaran = y * peta.lebar + x
        // Yang barusan tidak kebagian tempat menunggu sebentar sebelum mencari lagi.
        if (w.jalur.isEmpty() && w.petakKejar != TANPA_TEMPAT || sasaran != w.petakKejar && w.tunda <= 0f) {
            val t = tempatBerdiri(w, x, y, g?.setengahX ?: 0, g?.setengahY ?: 0)
                // Pemanah cukup sampai dalam jarak tembak walau sekeliling sasaran sudah penuh.
                ?: if (w.jenis.jarakJauh) pencari[w.pihak].tujuanSekitar(x, y, daratan(w), 1).firstOrNull() else null
            if (t == null && g != null && terhalang(w, g)) {
                // Tidak ada jalan ke sana: robohkan dulu pagar yang menghalangi.
                val pagar = penghalang(w, g)
                if (pagar != null) w.incaranAsal = g
                w.incaranGedung = pagar
            } else if (t == null) {
                w.tunda = JEDA_ANTRE
                w.petakKejar = TANPA_TEMPAT
                if (g != null) mendekat(w, g)
            } else {
                w.petakKejar = sasaran
                w.tunda = JEDA_KEJAR
                tuju(w, t)
            }
        }
        return true
    }

    /** Sekeliling [b] sudah penuh kawan: pindah ke ruas pagar sebelahnya, atau menunggu giliran di dekatnya. */
    private fun mendekat(w: Warga, b: Bangunan) {
        val asal = w.incaranAsal
        if (asal != null) {
            val lain = penghalang(w, asal)
            if (lain != null && lain !== b && tempatBerdiri(w, lain.x, lain.y, lain.setengahX, lain.setengahY) != null) {
                w.incaranGedung = lain
                return
            }
        }
        if (w.jalur.isNotEmpty() || jarakKe(w, b) <= JARAK_ANTRE) return
        kerapatan.catat(saya.unit, dia.unit) { it === w }
        pencari[w.pihak].tujuanSekitar(b.x, b.y, daratan(w), 1) { kerapatan.lapang(it, w.jenis) }.firstOrNull()?.let { tuju(w, it) }
    }

    /** Semua sisi [b] tertutup bagi [w], mis. oleh pagar; bukan sekadar penuh orang. */
    private fun terhalang(w: Warga, b: Bangunan): Boolean {
        val asal = daratan(w)
        if (bersebelahan(w, b) || asal < 0) return false
        for (dy in -b.setengahY - 1..b.setengahY + 1) for (dx in -b.setengahX - 1..b.setengahX + 1) {
            if (abs(dx) <= b.setengahX && abs(dy) <= b.setengahY) continue
            val x = b.x + dx
            val y = b.y + dy
            if (x in 0 until peta.lebar && y in 0 until peta.tinggi && pencari[w.pihak].nomorDaratan(y * peta.lebar + x) == asal) return false
        }
        return true
    }

    /** Ruas pagar lawan yang paling mudah ditembus [w] dalam perjalanan ke [b]: dekat, tipis, atau sudah retak. */
    private fun penghalang(w: Warga, b: Bangunan): Bangunan? = pihak[b.pihak].gedung
        .filter { it !== b && it.jenis.pertahanan && it.selesai && !it.runtuh }
        .sortedBy {
            hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) + 1.5f * hypot((it.x - b.x).toFloat(), (it.y - b.y).toFloat()) +
                it.nyawa / it.jenis.tahan / NYAWA_SEPETAK
        }
        .filterTo(ArrayList()) { !terhalang(w, it) }
        .let { ruas -> ruas.take(RUAS_DICOBA).firstOrNull { tempatBerdiri(w, it.x, it.y, 0, 0) != null } ?: ruas.firstOrNull() }

    /** Bisa menyerang [b]: jalannya terbuka, atau hanya terhalang pagar yang bisa dirobohkan. */
    internal fun bisaDiserbu(w: Warga, b: Bangunan) = !terhalang(w, b) || penghalang(w, b) != null

    /** Jarak serang; sekali sudah memukul sedikit lebih longgar supaya animasinya tidak putus-putus. */
    private fun jangkauan(w: Warga) = maxOf(w.jenis.jangkau, JANGKAUAN) + if (w.menyerang) JANGKAUAN_LEPAS - JANGKAUAN else 0f

    /** Jarak ke tepi bangunan terdekat. */
    private fun jarakKe(w: Warga, b: Bangunan) = hypot(
        maxOf(0f, abs(w.x - b.x - 0.5f) - b.setengahX - 0.5f), maxOf(0f, abs(w.y - b.y - 0.5f) - b.setengahY - 0.5f),
    )

    private fun tingkatIlmu(w: Warga, i: Ilmu) = if (w.prajurit) pihak[w.pihak].ilmu[i.ordinal] else 0

    /** Kerusakan satu serangan sesudah keunggulan jenis dan tempaan bengkel; paling sedikit 1. */
    internal fun kerusakan(penyerang: Warga, korban: Warga): Int = maxOf(
        1,
        (penyerang.daya * penyerang.jenis.unggul(korban.jenis) *
            (1f + Ilmu.BILAH_PER_TINGKAT * tingkatIlmu(penyerang, Ilmu.BILAH)) *
            (1f - Ilmu.PERISAI_PER_TINGKAT * tingkatIlmu(korban, Ilmu.PERISAI))).roundToInt(),
    )

    /** Pemanah bisa mengenai lawan di balik pagar. */
    private fun terpanah(w: Warga, o: Warga) = w.jenis.jarakJauh && hypot(o.x - w.x, o.y - w.y) <= jangkauan(w)

    internal fun panahMenara(b: Bangunan, u: Warga, nomor: Int) {
        val x = b.x + 0.5f
        val y = b.y + 0.5f
        catat(Bunyi.PANAH, x, y, b.pihak)
        // Dilepas beruntun, tidak serempak.
        val lama = maxOf(0.12f, hypot(u.x - x, u.y - y) / LAJU_PANAH)
        terbang.add(Panah(x, y, null, u, null, u.x, u.y, b).also { it.lama = lama; it.terbang = -0.09f * nomor })
    }

    /** Panah [w] ke [sasaran] atau [g]; bila sasaran itu sudah pasti tumbang, yang di dekatnya yang dibidik. */
    private fun lepasPanah(w: Warga, sasaran: Warga?, g: Bangunan?) {
        val u = if (sasaran != null && akanGugur(sasaran)) lawanSejangkau(w, sasaran) ?: sasaran else sasaran
        val x = u?.x ?: (g!!.x + 0.5f)
        val y = u?.y ?: (g!!.y + 0.5f)
        catat(Bunyi.PANAH, w.x, w.y, w.pihak)
        terbang.add(Panah(w.x, w.y, w, u, g, x, y).also { it.lama = maxOf(0.12f, hypot(x - w.x, y - w.y) / LAJU_PANAH) })
    }

    private fun lukaPanah(p: Panah, korban: Warga) =
        if (p.menara != null) lukaMenara(p.menara, korban) else kerusakan(p.penyerang!!, korban)

    /** Anak panah yang sudah melayang ke [u] cukup untuk menumbangkannya. */
    internal fun akanGugur(u: Warga) =
        terbang.isNotEmpty() && terbang.sumOf { if (it.sasaran === u) lukaPanah(it, u) else 0 } >= u.nyawa

    /**
     * Lawan yang bisa langsung diserang [w] dari tempatnya berdiri; yang bersenjata didahulukan.
     * Selagi merobohkan bangunan hanya yang bersenjata. [dekat] = sasaran semula seorang pemanah:
     * dicari yang terdekat dengannya dan belum pasti tumbang.
     */
    private fun lawanSejangkau(w: Warga, dekat: Warga? = null): Warga? {
        val jangkau = jangkauan(w)
        val pusat = dekat ?: w
        return pihak[1 - w.pihak].unit.filter { o ->
            o.nyawa > 0 && !o.tidur && (o.prajurit || w.incaranGedung == null) && hypot(o.x - w.x, o.y - w.y) <= jangkau &&
                (w.jenis.jarakJauh || terjangkau(w, o)) && (dekat == null || !akanGugur(o))
        }.minByOrNull { hypot(it.x - pusat.x, it.y - pusat.y) + if (it.prajurit) 0f else jangkau }
    }

    /**
     * Panah mengikuti sasarannya dan melukai satu orang saat tiba. Bila sasarannya keburu gugur atau
     * masuk bangunan, yang kena ialah lawan yang berdiri bertumpuk di titik itu, kalau ada.
     */
    private fun terbangkanPanah(detik: Float) {
        if (terbang.isEmpty()) return
        for (p in terbang) {
            p.sasaran?.let { p.x1 = it.x; p.y1 = it.y }
            p.terbang += detik
            if (p.terbang < p.lama) continue
            if (p.sasaran == null) {
                gempur(p.gedung!!, p.penyerang!!)
                continue
            }
            val kena = p.sasaran.takeIf { it.nyawa > 0 && !it.tidur } ?: pihak[p.sasaran.pihak].unit
                .filter { it.nyawa > 0 && !it.tidur && hypot(it.x - p.x1, it.y - p.y1) <= JARI_PANAH }
                .minByOrNull { hypot(it.x - p.x1, it.y - p.y1) } ?: continue
            if (p.menara != null) lukaiOlehMenara(kena, p.menara) else lukai(kena, p.penyerang!!)
        }
        terbang.removeAll { it.terbang >= it.lama }
    }

    /**
     * Terjangan gajah: semua lawan lain di sekitar sasaran, atau tepat di bawah kaki gajahnya, terluka
     * sekali menurut jaraknya. Yang bertumpuk setitik terkena sama berat.
     */
    private fun injak(gajah: Warga, sasaran: Warga) {
        for (o in pihak[sasaran.pihak].unit) {
            if (o === sasaran || o.nyawa <= 0 || o.tidur) continue
            val jarak = minOf(hypot(o.x - sasaran.x, o.y - sasaran.y), hypot(o.x - gajah.x, o.y - gajah.y) + JenisUnit.INTI_INJAK)
            val bagian = JenisUnit.bagianInjak(jarak)
            if (bagian > 0f) lukai(o, gajah, bagian)
        }
    }

    private fun lukaMenara(b: Bangunan, korban: Warga) = (pertahanan.daya(b) * JenisUnit.PEMANAH.unggul(korban.jenis) *
        (1f - Ilmu.PERISAI_PER_TINGKAT * tingkatIlmu(korban, Ilmu.PERISAI))).roundToInt()

    private fun lukaiOlehMenara(korban: Warga, b: Bangunan) {
        kurangi(korban, lukaMenara(b, korban))
        if (korban.nyawa <= 0 || b.runtuh || !korban.prajurit) return
        // Pasukan yang sedang tidak disuruh apa-apa mendatangi menaranya.
        if (korban.bertempur || korban.mundur || korban.masukKe != null || korban.berjalan && korban.pihak == PEMAIN) return
        if (bisaDidatangi(korban, b)) korban.incaranGedung = b
    }

    private fun lukai(korban: Warga, penyerang: Warga, bagian: Float = 1f) {
        if (korban.nyawa <= 0 || korban.tidur) return
        kurangi(korban, (kerusakan(penyerang, korban) * bagian).roundToInt())
        if (korban.nyawa <= 0) {
            if (korban.prajurit || korban.pegawai && !korban.tukang) naikkanPangkat(penyerang)
            return
        }
        // Panah bisa datang dari pemanah yang sudah gugur.
        if (penyerang.nyawa <= 0) return
        // Balas: lawan selalu; unit pemain hanya bila tidak sedang diperintah mengerjakan hal lain.
        val bebas = !korban.berjalan && (korban.prajurit || korban.tugas == null && korban.proyek == null)
        if (korban.tukang) pihak[korban.pihak].terancam = DETIK_AMAN
        if (korban.incaran == null && !korban.mundur && !korban.tukang && korban.masukKe == null && !korban.lindung &&
            (korban.pihak == MUSUH || korban.pegawai || bebas)
        ) korban.incaran = penyerang
        if (korban.pihak == MUSUH) panggil(korban.x, korban.y, penyerang)
    }

    private fun kurangi(korban: Warga, luka: Int) {
        if (korban.pihak == PEMAIN) peringatkan(korban.x, korban.y)
        catat(Bunyi.PUKUL, korban.x, korban.y, korban.pihak)
        korban.kena = DETIK_KEDIP
        korban.lamaTenang = 0f
        korban.nyawa -= maxOf(1, luka)
        if (korban.nyawa > 0) return
        korban.jalur.clear()
        gugur.add(Jenazah(korban.x, korban.y, korban.pihak, korban.arah, korban.jenis))
        catat(Bunyi.GUGUR, korban.x, korban.y, korban.pihak)
    }

    private fun naikkanPangkat(w: Warga) {
        if (!w.prajurit || w.nyawa <= 0) return
        val lama = w.pangkat
        val nyawaLama = w.nyawaPenuh
        w.kalahkan++
        if (w.pangkat == lama) return
        w.nyawa += w.nyawaPenuh - nyawaLama
        catat(Bunyi.PANGKAT, w.x, w.y, w.pihak)
    }

    /**
     * Yang terluka pulih di dekat candi atau istananya sendiri sesudah beberapa saat tidak
     * bertarung, dan lebih cepat di dekat balai tabib; Senapati pulih di mana saja.
     */
    private fun pulihkanPasukan(detik: Float) {
        for (s in pihak) {
            if (s.gedung.isEmpty()) continue
            val tabib = s.gedung.filter { it.jenis == JenisBangunan.BALAI_TABIB && it.selesai && !it.runtuh }
            for (w in s.unit) {
                w.pulih = false
                w.lamaTenang = if (w.menyerang) 0f else w.lamaTenang + detik
                if (w.nyawa <= 0 || w.nyawa >= w.nyawaPenuh || w.lamaTenang < DETIK_TABIB) continue
                val diobati = tabib.any { jarakKe(w, it) <= JARI_TABIB }
                if (!diobati && w.lamaTenang < DETIK_TENANG) continue
                val dekat = w.didalam != null || !s.candi.runtuh && jarakKe(w, s.candi) <= JARI_PULIH ||
                    s.istana?.let { jarakKe(w, it) <= JARI_PULIH } == true
                if (!diobati && !dekat && w.pangkat != Pangkat.SENAPATI) continue
                w.pulih = true
                w.sisaPulih += detik * w.nyawaPenuh * (if (diobati) PULIH_TABIB else if (dekat) PULIH_DEKAT else PULIH_SENAPATI)
                val n = w.sisaPulih.toInt()
                w.sisaPulih -= n
                w.nyawa = minOf(w.nyawaPenuh, w.nyawa + n)
            }
        }
    }

    /** Pasukan yang sedang berjalan mencegat lawan yang ditemuinya, lalu meneruskan perjalanan. */
    private fun sergap(w: Warga, detik: Float) {
        val t = w.tujuanSergap
        if (w.jalur.isEmpty()) {
            if (petak(w) == t || pencari[w.pihak].nomorDaratan(t) != daratan(w)) { w.tujuanSergap = -1; return }
            tuju(w, t)
            // Tujuannya sudah tertutup atau tidak ada jalan lagi.
            if (w.jalur.size <= 1) w.tujuanSergap = -1
        }
        w.jedaTengok -= detik
        if (w.jedaTengok > 0f) return
        w.jedaTengok = JEDA_KEJAR
        val lawan = lawanDekat(w) ?: return
        w.incaran = lawan
        w.sergapX = w.x
        w.sergapY = w.y
        w.jalur.clear()
    }

    private fun gempur(b: Bangunan, penyerang: Warga) {
        if (b.runtuh) return
        if (b.pihak == PEMAIN) peringatkan(b.x.toFloat(), b.y.toFloat())
        catat(Bunyi.PUKUL, b.x.toFloat(), b.y.toFloat(), b.pihak)
        pihak[b.pihak].terancam = DETIK_AMAN
        val luka = penyerang.daya * penyerang.jenis.gempur * (if (penyerang.jenis == JenisUnit.GAJAH) 1f else b.jenis.tahan) * (1f + Ilmu.BILAH_PER_TINGKAT * tingkatIlmu(penyerang, Ilmu.BILAH))
        b.nyawa = maxOf(0, b.nyawa - maxOf(1, luka.roundToInt()))
        if (b.pihak == MUSUH && penyerang.nyawa > 0) panggil(b.x + 0.5f, b.y + 0.5f, penyerang)
        if (b.runtuh) runtuhkan(b)
    }

    val tempa: Ilmu? get() = saya.tempa
    /** 0..1 selama bengkel menempa. */
    val kemajuanTempa get() = saya.tempa?.let { saya.lamaTempa / it.lama(saya.ilmu[it.ordinal] + 1) } ?: 0f
    fun tingkatIlmu(i: Ilmu) = saya.ilmu[i.ordinal]

    /** null bila tingkat [i] berikutnya bisa ditempa sekarang; selain itu alasannya. */
    fun alasanTidakBisaTempa(i: Ilmu): String? = alasanTidakBisaTempa(saya, i)

    internal fun alasanTidakBisaTempa(s: Pihak, i: Ilmu): String? {
        val t = s.ilmu[i.ordinal] + 1
        val sedang = s.tempa
        return when {
            t > Ilmu.TINGKAT_MAKS -> "Sudah tingkat tertinggi"
            !s.berbengkel -> "Perlu bengkel"
            sedang != null -> "Sedang menempa ${sedang.nama.lowercase()}"
            s.zaman < i.zaman(t) -> "Perlu Zaman ${i.zaman(t).nama}"
            punya(s, Sumber.MAKANAN) < i.makanan * t -> "Makanan kurang (perlu ${i.makanan * t})"
            punya(s, Sumber.KAYU) < i.kayu * t -> "Kayu kurang (perlu ${i.kayu * t})"
            punya(s, Sumber.EMAS) < i.emas * t -> "Emas kurang (perlu ${i.emas * t})"
            punya(s, Sumber.BATU) < i.batu * t -> "Batu kurang (perlu ${i.batu * t})"
            else -> null
        }
    }

    fun tempa(i: Ilmu): Boolean = tempa(saya, i)

    internal fun tempa(s: Pihak, i: Ilmu): Boolean {
        if (hasil != null || alasanTidakBisaTempa(s, i) != null) return false
        val t = s.ilmu[i.ordinal] + 1
        bayar(s, Sumber.MAKANAN, i.makanan * t)
        bayar(s, Sumber.KAYU, i.kayu * t)
        bayar(s, Sumber.EMAS, i.emas * t)
        bayar(s, Sumber.BATU, i.batu * t)
        s.tempa = i
        s.lamaTempa = 0f
        return true
    }

    /** Bila bengkelnya roboh, tempaan berhenti sampai ada bengkel lagi. */
    private fun majukanTempa(detik: Float) {
        for (s in pihak) {
            val i = s.tempa ?: continue
            if (!s.berbengkel) continue
            s.lamaTempa += detik
            if (s.lamaTempa < i.lama(s.ilmu[i.ordinal] + 1)) continue
            s.ilmu[i.ordinal]++
            s.tempa = null
            val b = s.gedung.first { it.jenis == JenisBangunan.BENGKEL && it.selesai && !it.runtuh }
            catat(Bunyi.TEMPA, b.x.toFloat(), b.y.toFloat(), s.nomor)
        }
    }

    /** Simpan unit terpilih sebagai regu [n] (1..3), menggantikan isi lamanya. Mengembalikan jumlahnya. */
    fun simpanRegu(n: Int): Int {
        if (saya.unit.none { it.terpilih }) return 0
        for (w in saya.unit) if (w.terpilih) w.regu = n else if (w.regu == n) w.regu = 0
        return isiRegu(n).size
    }

    fun isiRegu(n: Int): List<Warga> = saya.unit.filter { it.regu == n && it.nyawa > 0 }

    /** Pilih seluruh regu [n]. Mengembalikan jumlahnya. */
    fun pilihRegu(n: Int): Int {
        pilihYang { it.regu == n }
        return jumlahTerpilih
    }

    /** Warga pemain yang tidak punya pekerjaan. */
    val menganggur: List<Warga> get() = saya.unit.filter(::diam)

    private fun diam(w: Warga) = !w.prajurit && !w.pegawai && w.tugas == null && w.proyek == null && w.ladang == null &&
        w.urusPintu == null && w.bersihkan < 0 && w.jalur.isEmpty() && !w.bertempur && !w.meronda && !w.tidur &&
        w.masukKe == null && !w.lindung

    private fun runtuhkan(b: Bangunan) {
        singkirkan(b)
        b.daftarLatih.clear()
        b.sedangDiisi = false
        catat(Bunyi.ROBOH, b.x.toFloat(), b.y.toFloat(), b.pihak)
        if (b.jenis == JenisBangunan.CANDI && hasil == null) {
            hasil = 1 - b.pihak
            catat(if (hasil == PEMAIN) Bunyi.MENANG else Bunyi.KALAH, b.x.toFloat(), b.y.toFloat(), PEMAIN)
        }
    }

    /** Prajurit lawan di sekitar (x, y) datang membantu. */
    private fun panggil(x: Float, y: Float, penyerang: Warga) {
        for (o in dia.unit) if (o.prajurit && o.nyawa > 0 && !o.mundur && o.incaran == null && hypot(o.x - x, o.y - y) <= JARAK_BANTU) {
            o.incaran = penyerang
            o.jalur.clear()
        }
    }

    /** Prajurit yang menganggur menyerang lawan terdekat. */
    private fun jaga(w: Warga) {
        if (!w.prajurit || w.mundur || w.bertempur || w.tujuanSergap >= 0 || w.masukKe != null) return
        w.incaran = lawanDekat(w)
    }

    /** Lawan terdekat yang terlihat [w]; yang bersenjata didahulukan. */
    private fun lawanDekat(w: Warga): Warga? {
        var pilihan: Warga? = null
        var nilai = Float.MAX_VALUE
        val pandang = maxOf(JARAK_JAGA, w.jenis.jangkau + 1f)
        for (o in pihak[1 - w.pihak].unit) {
            val jarak = hypot(o.x - w.x, o.y - w.y)
            if (o.nyawa <= 0 || o.tidur || jarak > pandang || !terjangkau(w, o) && !terpanah(w, o)) continue
            val n = if (o.prajurit) jarak else jarak + pandang
            if (n < nilai) { nilai = n; pilihan = o }
        }
        return pilihan
    }

    private fun pulang(w: Warga) {
        if (hypot(w.posX - w.x, w.posY - w.y) < 0.8f) {
            w.mundur = false
            return
        }
        val t = floor(w.posY).toInt() * peta.lebar + floor(w.posX).toInt()
        if (pencari[w.pihak].nomorDaratan(t) == daratan(w)) tuju(w, t)
    }

    /** Hanya untuk uji: semua jalan yang direncanakan langsung jadi. */
    internal fun selesaikanJalan() {
        kota.majukan(berpenghuni, 0f, malam, petang)
        for (s in berpenghuni) while (true) kota.aspal(kota.petakJalanBerikut(s) ?: break)
        for (s in berpenghuni) while (true) kota.bongkar(usang(s, emptySet()) ?: break)
        for (s in berpenghuni) while (true) kota.bangunSumur(kota.rencanaSumur(s) ?: break)
        kota.majukan(berpenghuni, 0f, malam, petang)
    }

    /** Hanya untuk uji. */
    internal fun tambah(w: Warga) {
        pihak[w.pihak].unit.add(w)
    }

    /** Petak per detik: di jalan kecepatan jalan kaki biasa, di tanah dan rumput lebih pelan. */
    // Di sungai orang berenang, kecuali di atas jembatan.
    private fun laju(w: Warga) = w.laju * if (peta.jalanTanah[petak(w)]) LAJU_DI_JALAN
    else LAJU_DI_JALAN / Jalur.LAJU_JALAN * when (peta.medan(w.x.toInt(), w.y.toInt())) {
        Medan.SUNGAI -> 0.45f
        Medan.HUTAN -> 0.7f
        else -> 1f
    }

    /** Seluruh keadaan permainan, untuk saat aplikasi dihentikan sistem. */
    fun simpan(): FloatArray {
        val data = mutableListOf<Float>()
        fun tulis(vararg nilai: Number) = nilai.forEach { data.add(it.toFloat()) }
        tulis(
            VERSI_SIMPAN, pilihan, waktu, hasil ?: -1, kesulitan.kode * KODE_KESULITAN + (komputer?.besarGelombang ?: 0),
            if (sumberTakTerbatas) 1 else 0, if (bangunGratis) 1 else 0,
        )
        for (s in pihak) {
            val lawan = pihak[1 - s.nomor]
            s.stok.forEach { tulis(it) }
            tulis(s.zaman.ordinal, s.naik)
            tulis(s.gedung.size)
            for (b in s.gedung) tulis(
                b.jenis.ordinal, b.x, b.y, b.kemajuan, kodeAntrean(b), b.lamaLatih,
                b.isi, if (b.sedangDiisi) 1 else 0, b.kemajuanIsi, b.nyawa,
            )
            // Pegawai tidak disimpan: datang lagi dari istana.
            val warga = s.unit.filter { !it.pegawai }
            tulis(warga.size)
            for (w in warga) tulis(
                w.jenis.ordinal + 10 * minOf(w.kalahkan, 9) + 100 * w.regu, w.x, w.y, w.muatan, w.jenisMuatan?.ordinal ?: -1,
                w.tugas?.ordinal ?: -1, w.sasaran, if (w.mengantar) 1 else 0,
                w.proyek?.let { s.gedung.indexOf(it) } ?: -1, w.depot?.let { s.gedung.indexOf(it) } ?: -1,
                w.nyawa, lawan.unit.filter { !it.pegawai }.indexOf(w.incaran), lawan.gedung.indexOf(w.incaranGedung),
                w.ladang?.let { s.gedung.indexOf(it) } ?: -1, w.posX, w.posY, if (w.menyerbu) 1 else 0,
            )
        }
        val perubahan = peta.perubahan()
        tulis(perubahan.size)
        for ((p, n) in perubahan) tulis(p, n)
        // Yang sudah dibersihkan bernilai negatif; ditandai sendiri supaya tidak dikira petak jalan.
        for ((p, detik) in peta.waktuTunas()) tulis(p, if (detik < 0f) TANDA_BERSIH else detik)
        // Petak jalan, ditandai nilai -1 di tempat waktu tunas.
        for (p in kota.jalan) tulis(p, TANDA_JALAN)
        // Banyak pegawai per pihak, supaya sesudah dimuat tidak menunggu dari nol.
        for (s in pihak) tulis(s.nomor * 100 + s.unit.count { it.pegawai && !it.tukang }, TANDA_PEGAWAI)
        for (s in pihak) tulis(s.nomor * 100 + s.unit.count { it.tukang }, TANDA_TUKANG)
        for (u in kota.sumur) tulis((u.y * peta.lebar + u.x) * 10 + u.pihak, TANDA_SUMUR)
        for (s in pihak) {
            for (i in Ilmu.values()) if (s.ilmu[i.ordinal] > 0) tulis(s.nomor * 100 + i.ordinal * 10 + s.ilmu[i.ordinal], TANDA_ILMU)
            s.tempa?.let { tulis((s.nomor * 10 + it.ordinal) * 10000 + (s.lamaTempa * 10).toInt(), TANDA_TEMPA) }
        }
        for (s in pihak) {
            if (s.berlindung) tulis(s.nomor, TANDA_BERLINDUNG)
            // Yang berlindung masuk lagi sendiri sesudah dimuat.
            for ((n, w) in s.unit.filter { !it.pegawai }.withIndex()) {
                val b = w.didalam ?: continue
                if (!w.lindung) tulis((s.nomor * UNIT_SIMPAN + n) * GEDUNG_SIMPAN + s.gedung.indexOf(b), TANDA_DIDALAM)
            }
        }
        for ((n, b) in saya.gedung.withIndex()) if (b.kumpul >= 0) tulis(n * peta.lebar * peta.tinggi + b.kumpul, TANDA_KUMPUL)
        return data.toFloatArray()
    }

    /**
     * Isi antrean latihan sebagai satu angka. Simpanan lama hanya mencatat banyaknya (0..5) dari
     * satuan pertama; yang campuran ditulis sebagai deret angka jenis berawalan 1.
     */
    private fun kodeAntrean(b: Bangunan): Int {
        val pertama = b.latihan.firstOrNull()
        return if (b.daftarLatih.all { it == pertama }) b.antrean else b.daftarLatih.fold(1) { n, l -> n * 10 + l.ordinal }
    }

    private fun bacaAntrean(b: Bangunan, kode: Int) {
        b.daftarLatih.clear()
        if (kode <= ANTREAN_MAKS) b.latihan.firstOrNull()?.let { l -> repeat(kode) { b.daftarLatih.add(l) } }
        else kode.toString().drop(1).mapNotNullTo(b.daftarLatih) { Latihan.values().getOrNull(it - '0') }
    }

    /** Hanya untuk permainan yang baru dibuat dengan [pilihan] yang sama. */
    fun pulihkan(data: FloatArray) {
        if (data.size < 7 || data[0] != VERSI_SIMPAN.toFloat() || data[1].toInt() != pilihan) return
        var i = 2
        fun baca() = data[i++]
        fun angka() = data[i++].toInt()
        val lama = baca()
        val pemenang = angka()
        val gelombang = angka()
        sumberTakTerbatas = angka() == 1
        bangunGratis = angka() == 1
        kesulitan = Kesulitan.values().firstOrNull { it.kode == gelombang / KODE_KESULITAN } ?: Kesulitan.SEDANG
        if (kesulitan.tanpaMusuh) {
            hapusLawan()
            bangunanAwal = listOf(bangunanAwal[PEMAIN], 0)
        }
        val sumber = Sumber.values()
        val jenisBangunan = JenisBangunan.values()
        // Sasaran serang menunjuk pihak lawan, jadi disambung setelah keduanya dibaca.
        val sasaran = ArrayList<Triple<Warga, Int, Int>>()
        for (s in pihak) {
            for (k in s.stok.indices) s.stok[k] = angka()
            s.zaman = Zaman.values()[angka()]
            s.naik = baca()
            val jumlahGedung = angka()
            for (k in 0 until jumlahGedung) {
                val jenis = jenisBangunan[angka()]
                val x = angka()
                val y = angka()
                val b = if (k < bangunanAwal[s.nomor]) s.gedung[k]
                else Bangunan(jenis, x, y, s.nomor).also { s.gedung.add(it) }
                b.kemajuan = baca()
                bacaAntrean(b, angka())
                b.lamaLatih = baca()
                b.isi = angka()
                b.sedangDiisi = angka() == 1
                b.kemajuanIsi = baca()
                b.nyawa = angka()
            }
            s.unit.clear()
            repeat(angka()) {
                val kode = angka()
                val w = Warga(baca(), baca(), JenisUnit.values()[kode % 10], s.nomor)
                w.kalahkan = kode / 10 % 10
                w.regu = kode / 100
                w.tingkat = s.zaman.ordinal
                w.muatan = angka()
                w.jenisMuatan = sumber.getOrNull(angka())
                w.tugas = sumber.getOrNull(angka())
                w.sasaran = angka()
                w.mengantar = angka() == 1
                w.proyek = s.gedung.getOrNull(angka())
                w.depot = s.gedung.getOrNull(angka())
                w.nyawa = angka()
                sasaran.add(Triple(w, angka(), angka()))
                w.ladang = s.gedung.getOrNull(angka())
                w.posX = baca()
                w.posY = baca()
                w.menyerbu = angka() == 1
                s.unit.add(w)
            }
        }
        for ((w, u, g) in sasaran) {
            w.incaran = pihak[1 - w.pihak].unit.getOrNull(u)
            w.incaranGedung = pihak[1 - w.pihak].gedung.getOrNull(g)
        }
        repeat(angka()) { peta.aturSisa(angka(), angka()) }
        val jalanSimpanan = ArrayList<Int>()
        val pegawaiSimpanan = ArrayList<Int>()
        val tukangSimpanan = ArrayList<Int>()
        val sumurSimpanan = ArrayList<Sumur>()
        val didalam = ArrayList<Int>()
        val berlindung = ArrayList<Int>()
        while (i + 1 < data.size) {
            val p = angka()
            val v = baca()
            when (v) {
                TANDA_JALAN -> jalanSimpanan.add(p)
                TANDA_PEGAWAI -> pegawaiSimpanan.add(p)
                TANDA_TUKANG -> tukangSimpanan.add(p)
                TANDA_ILMU -> pihak[p / 100].ilmu[p / 10 % 10] = p % 10
                TANDA_TEMPA -> pihak[p / 100000].let { it.tempa = Ilmu.values()[p / 10000 % 10]; it.lamaTempa = p % 10000 / 10f }
                TANDA_KUMPUL -> (peta.lebar * peta.tinggi).let { n -> saya.gedung.getOrNull(p / n)?.kumpul = p % n }
                TANDA_BERLINDUNG -> berlindung.add(p)
                TANDA_DIDALAM -> didalam.add(p)
                TANDA_SUMUR -> sumurSimpanan.add(Sumur((p / 10) % peta.lebar, (p / 10) / peta.lebar, p % 10))
                else -> peta.aturWaktuTunas(p, v)
            }
        }
        // Yang runtuh membuka petaknya dulu; yang masih berdiri (bisa di atas puing) menutupnya lagi.
        val semua = pihak.flatMap { it.gedung }
        for (b in semua) if (b.runtuh) peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
        for (b in semua) if (!b.runtuh) tempati(b)
        hitungDaratan()
        for (p in didalam) {
            val s = pihak[p / GEDUNG_SIMPAN / UNIT_SIMPAN]
            val w = s.unit.getOrNull(p / GEDUNG_SIMPAN % UNIT_SIMPAN) ?: continue
            s.gedung.getOrNull(p % GEDUNG_SIMPAN)?.let { pertahanan.masuk(w, it) }
        }
        for (n in berlindung) pertahanan.kentongan(pihak[n], true)
        waktu = lama
        hasil = pemenang.takeIf { it >= 0 }
        komputer?.besarGelombang = gelombang % KODE_KESULITAN
        kota.seketika(berpenghuni, jalanSimpanan, sumurSimpanan)
        for (p in pegawaiSimpanan) repeat(p % 100) { datangkanPegawai(pihak[p / 100]) }
        for (p in tukangSimpanan) repeat(p % 100) { datangkanPegawai(pihak[p / 100], tukang = true) }
    }

    /** Petak sumber [jenis] terdekat dari candi [s] yang bisa didatangi; dipakai komputer. */
    internal fun cariSumber(s: Pihak, jenis: Sumber): Pair<Int, Int>? {
        val cx = s.candi.x
        val cy = s.candi.y
        val nomor = daratan(s.unit.firstOrNull() ?: return null)
        for (r in 1..JARI_KOMPUTER) for (dy in -r..r) for (dx in -r..r) {
            if (maxOf(abs(dx), abs(dy)) != r || peta.sumberDi(cx + dx, cy + dy) != jenis) continue
            for (ty in -1..1) for (tx in -1..1) {
                val x = cx + dx + tx
                val y = cy + dy + ty
                if (peta.bisaDilalui(x, y) && pencari[s.nomor].nomorDaratan(y * peta.lebar + x) == nomor) return cx + dx to cy + dy
            }
        }
        return null
    }

    companion object {
        const val MUATAN_MAKS = 10
        const val STOK_CHEAT = 99999
        const val UNIT_CHEAT_MAKS = 100
        const val DETIK_PER_SATUAN = 0.6f
        const val DETIK_TARUH = 1f
        const val KAPASITAS_AWAL = 10
        const val PER_RUMAH = 5
        const val KAPASITAS_MAKS = 50
        const val ANTREAN_MAKS = 5
        private const val JARI_CARI = 8
        /** Sejauh ini orang yang senggang mau pindah untuk memberi ruang. */
        private const val JARI_MENEPI = 9f
        const val DETIK_BERSIH_TUNGGUL = 5f
        const val DETIK_BERSIH_SEMAK = 3f
        private const val JARI_BERSIH = 2
        /** Sedekat ini gembala sudah bisa menghalau seekor hewan. */
        private const val JARAK_GIRING = 1.3f
        internal const val KODE_KESULITAN = 1000
        const val VERSI_SIMPAN = 7
        private const val SELANG_PALU = 0.7f
        private const val JARI_KOMPUTER = 60
        const val DETIK_PERINGATAN = 5f
        const val DETIK_KEDIP = 0.2f
        private const val AWAL_SERANG = 0.35f
        private const val JEDA_KEJAR = 0.35f
        private const val JANGKAUAN_LEPAS = 2f
        const val WARGA_LAWAN = 5
        const val PRAJURIT_LAWAN = 4
        /** Petak per detik anak panah. */
        const val LAJU_PANAH = 11f
        /**
         * Bangunan paling jauh sekian petak dari candi. Cukup untuk seluruh bangunan yang diperlukan
         * dengan jarak di antaranya, tetapi tidak sampai ke kota lawan (dua candi berjarak 47 petak).
         */
        const val JARI_KAWASAN = 20f
        const val LEBIH_PAGAR = 2f
        internal const val TERLALU_JAUH = "Terlalu jauh dari candi"
        /** Panah yang kehilangan sasarannya mengenai lawan lain sedekat ini dari titik jatuhnya. */
        const val JARI_PANAH = 0.6f
        /** Pasukan pulih sedekat ini dari candi atau istana, sekian detik sesudah pertarungan. */
        const val JARI_PULIH = 5f
        const val DETIK_TENANG = 5f
        /** Bagian nyawa yang pulih tiap detik. */
        const val PULIH_DEKAT = 0.025f
        const val PULIH_SENAPATI = 0.01f
        private const val JEDA_ANTRE = 0.5f
        /** Isi petakKejar bila sekeliling sasaran penuh. */
        private const val TANPA_TEMPAT = -2
        /** Yang menunggu giliran menyerang berdiri sedekat ini. */
        private const val JARAK_ANTRE = 3f
        private const val RUAS_DICOBA = 8
        /** Nyawa pagar yang dianggap setara dengan berjalan memutar satu petak. */
        private const val NYAWA_SEPETAK = 100f
        /** Balai tabib: jangkauan, bagian nyawa tiap detik, dan jeda sesudah terakhir bertarung. */
        const val JARI_TABIB = 6f
        const val PULIH_TABIB = 0.05f
        const val DETIK_TABIB = 1f
        /** Sejauh ini pasukan yang sedang berjalan mau mengejar lawan yang ditemuinya. */
        private const val JARAK_SERGAP = 9f
        const val LAJU_DI_JALAN = 1.8f
        /** Nyawa bangunan yang dipulihkan satu warga per detik (naik bersama zaman). */
        const val PULIH_PER_DETIK = 4f
        const val TUKANG_PERBAIKAN = 3
        const val DETIK_JENAZAH = 8f
        const val DETIK_SIANG = 150f
        /** Jarak pintu pagar dari pusat kandang (sisi +x). */
        const val PINTU_GAMBAR = 1.45f
        const val DETIK_MALAM = 90f
        /** Lama peralihan terang ke gelap dan sebaliknya. */
        const val DETIK_SENJA = 8f
        /** Lama warga masih beraktivitas sesudah malam tiba. */
        const val DETIK_SEBELUM_TIDUR = 15f
        /** Selang seorang anak tumbuh menjadi warga (10 menit). */
        const val DETIK_TUMBUH = 600f
        /** Lama menganggur sebelum warga membantu sendiri, dan sejauh mana ia mencari sumber. */
        const val DETIK_DIAM = 60f
        const val JARI_BANTU = 15
        /** Obor sejauh ini dari rumah masih dinyalakan penghuninya. */
        const val JARI_RONDA = 9f
        /** Pegawai istana: lama sampai yang berikutnya datang, jeda pajak per rumah. */
        const val DETIK_PEGAWAI = 60f
        const val DETIK_GANTI_PEGAWAI = 60f
        const val DETIK_JALAN = 1.5f
        const val DETIK_JEMBATAN = 4f
        const val DETIK_BONGKAR = 1f
        const val DETIK_SUMUR = 10f
        /** Tukang datang dan diganti; sekian lama sesudah serangan reda baru keluar lagi. */
        const val DETIK_TUKANG = 30f
        const val DETIK_AMAN = 8f
        /** Lama pegawai membuka bukunya saat menagih pajak. */
        const val DETIK_TAGIH = 2.5f
        private const val TANDA_JALAN = -1f
        private const val TANDA_PEGAWAI = -2f
        private const val TANDA_SUMUR = -3f
        private const val TANDA_TUKANG = -4f
        private const val TANDA_ILMU = -5f
        private const val TANDA_TEMPA = -6f
        private const val TANDA_KUMPUL = -7f
        private const val TANDA_BERSIH = -8f
        private const val TANDA_BERLINDUNG = -9f
        private const val TANDA_DIDALAM = -10f
        /** Pengali nomor unit dan bangunan dalam satu angka simpanan. */
        private const val UNIT_SIMPAN = 300
        private const val GEDUNG_SIMPAN = 8000
        const val DETIK_PETANG = 15f
        /** Bangunan sejauh ini dari candi dijaga, dan lawan sedekat ini darinya dihadang. */
        const val JARI_WILAYAH = 12f
        const val JARI_JAGA_PEGAWAI = 5f
        private const val JARAK_PAJAK = 1.6f
        private const val JANGKAUAN = 1.5f
        private const val JARAK_JAGA = 5f
        private const val JARAK_BANTU = 8f
        private const val JARAK_KEJAR = 14f
    }
}
