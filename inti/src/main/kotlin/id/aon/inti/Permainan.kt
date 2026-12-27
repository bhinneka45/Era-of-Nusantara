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
    PASAR("Pasar", 80, 20, 30f, 200);

    /**
     * Setengah lebar tapak. Rumah, lumbung, dan barak gambarnya jauh lebih kecil dari 3 x 3
     * petak, jadi hanya petak tengahnya yang terpakai supaya bisa dibangun berdempetan.
     */
    val setengah get() = if (this == RUMAH || this == LUMBUNG || this == BARAK) 0 else 1
    /** Setengah lebar penanda searah y. Rumah memanjang searah x, penandanya 1 x 3 petak. */
    val penandaY get() = if (this == RUMAH) 0 else 1
    internal val bisaRapat get() = this == RUMAH || this == LUMBUNG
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
            else "Biaya: $kayu kayu" + (if (batu > 0) ", $batu batu" else "") + " · dibangun ${lamaBangun.toInt()} detik"
            val guna = when (this) {
                CANDI -> listOf(
                    "Melatih warga (${Latihan.WARGA.makanan} makanan) dan meneliti zaman",
                    "Tempat mengantar hasil; menampung ${Permainan.KAPASITAS_AWAL} penduduk",
                )
                RUMAH -> listOf("Menambah ${Permainan.PER_RUMAH} penduduk")
                ISTANA -> listOf(
                    "Wibawa raja: kerja lebih cepat dan penduduk bertambah, naik tiap zaman",
                    "Pegawai (2/4/6): pajak, obor, patroli, perbaikan, jalan, dan jembatan",
                    Zaman.values().joinToString(" · ") { "${it.nama} +${(it.bonusIstana * 100).roundToInt()}% +${it.pendudukIstana}" },
                )
                PASAR -> listOf(
                    "Jual beli kayu, makanan, batu dengan emas",
                    "Jual ${Permainan.PAKET_PASAR} dapat ${Permainan.JUAL_PASAR} emas · beli ${Permainan.PAKET_PASAR} seharga ${Permainan.BELI_PASAR} emas",
                )
                LUMBUNG -> listOf("Tempat warga mengantar kayu, makanan, emas, batu")
                BARAK -> listOf(
                    "Melatih prajurit: ${Latihan.PRAJURIT.makanan} makanan, ${Latihan.PRAJURIT.emas} emas, ${Latihan.PRAJURIT.lama.toInt()} detik",
                )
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

/** Unit yang bisa dilatih, di bangunan [tempat]. */
enum class Latihan(val nama: String, val tempat: JenisBangunan, val makanan: Int, val emas: Int, val lama: Float) {
    WARGA("warga", JenisBangunan.CANDI, 50, 0, 10f),
    PRAJURIT("prajurit", JenisBangunan.BARAK, 60, 20, 15f),
}

const val PEMAIN = 0
const val MUSUH = 1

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

class Warga(
    var x: Float, var y: Float, val prajurit: Boolean = false, val pihak: Int = PEMAIN,
    /** Pegawai istana: bekerja sendiri, tidak bisa diperintah, tidak memakan tempat tinggal. */
    val pegawai: Boolean = false,
    /** Pegawai tukang: hanya membuat jalan, jembatan, dan sumur; tidak bertarung. */
    val tukang: Boolean = false,
) {
    /** Sedang menghadang lawan: pedang dicabut. */
    val siaga get() = incaran != null
    /** Sebab ia berhenti bekerja; bermakna selagi menganggur. Tidak disimpan. */
    internal var alasanDiam = AlasanDiam.BELUM_DIBERI
    /** Lama menganggur sejauh ini, dan apakah sudah dikabarkan. Tidak disimpan. */
    internal var lamaNganggur = 0f
    internal var sudahDikabari = false
    /** Petak jalan yang sedang digarap pegawai; -1 bila tidak. */
    internal var garapJalan = -1
    /** Sumur kotor yang sedang dibersihkan tukang. */
    internal var bersihSumur: Sumur? = null
    /** Sedang menguras sumur, bukan menyapu. */
    val menguras get() = menyapu && bersihSumur != null
    /** Sumur yang sedang digali tukang. */
    internal var garapSumur: Sumur? = null
    /** Sisa waktu pegawai mencatat di bukunya sesudah menerima pajak. */
    var lamaTagih = 0f
        internal set
    /** Rumah yang sedang didatangi pegawai untuk ditarik pajaknya. */
    internal var pajakDari: Bangunan? = null
    /** Nomor zaman kerajaannya; menentukan nyawa dan daya serang. */
    internal var tingkat = 0
    val nyawaPenuh get() = if (prajurit) 60 + 20 * tingkat else if (pegawai && !tukang) 50 + 17 * tingkat else 25 + 5 * tingkat
    val daya get() = if (prajurit) 8 + 3 * tingkat else if (pegawai && !tukang) 6 + 2 * tingkat else 2 + tingkat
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
    /** Sedang dalam jangkauan dan memukul. */
    var menyerang = false
        internal set
    var lamaSerang = 0f
        internal set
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
    /** Sudah pulang dan tidur: tidak tampak dan tidak bisa diserang. */
    var tidur = false
        internal set
    /** Sedang berkeliling membawa obor atau berjalan pulang. */
    var meronda = false
        internal set
    internal var pulangTidur = false
    /** Tukang sedang menyapu alun-alun. */
    var menyapu = false
        internal set
    /** Sedang mengobrol sepulang kerja sebelum tidur. */
    var mengobrol = false
        internal set
    /** Waktu mulai mengobrol malam ini; -1 bila belum. */
    internal var mulaiNgobrol = -1f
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
    /** Sudah mampir ke pasar sejak terakhir diberi tugas. */
    /** Lama berdiri menganggur di pasar, misalnya sesudah membangunnya. */
    internal var lamaDiPasar = 0f
    /** Sedang bercakap dengan orang di dekatnya: digambar dengan gerak tangan. */
    var berisyarat = false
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

    /** Ibu kota menampung [Permainan.KAPASITAS_AWAL]; tiap rumah yang didirikan menambah. */
    /** Istana yang sudah jadi memberi buff; hanya boleh satu. */
    val berIstana get() = gedung.any { it.jenis == JenisBangunan.ISTANA && it.selesai && !it.runtuh }
    /** Pengali kecepatan kerja: zaman, ditambah wibawa istana. */
    val lajuKerja get() = zaman.lajuKerja * (if (berIstana) 1f + zaman.bonusIstana else 1f)
    /** Tambahan dari istana berlaku juga di atas batas rumah. */
    val kapasitas get() = (if (berIstana) zaman.pendudukIstana else 0) + minOf(
        Permainan.KAPASITAS_MAKS,
        Permainan.KAPASITAS_AWAL + gedung.count {
            it.jenis == JenisBangunan.RUMAH && it.gambar == null && it.selesai && !it.runtuh
        } * Permainan.PER_RUMAH,
    )
    /** Unit hidup ditambah yang sedang dilatih. */
    val terisi get() = unit.count { !it.pegawai } + gedung.sumOf { it.antrean }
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
    internal val bantuOtomatis: Boolean = false,
) {
    /** Tingkat lawan komputer; ikut dari simpanan saat dipulihkan. */
    var kesulitan = kesulitan
        internal set
    internal val pencari = Jalur(peta)
    internal val acakPintu = kotlin.random.Random(17)

    internal val kota by lazy { Kota(peta, pencari) }
    val insan: List<Insan> get() = kota.insan
    val obor: List<Obor> get() = kota.obor
    /** Di peta alun-alun bernomor kerajaan; di sini bernomor pihak ([PEMAIN] atau [MUSUH]). */
    val alun: List<Alun> = peta.alun.map { it.copy(pihak = if (it.pihak == pilihan) PEMAIN else MUSUH) }
    fun zamanPihak(n: Int): Zaman = pihak[n].zaman
    val sumur: List<Sumur> get() = kota.sumur
    val jalanTanah: Set<Int> get() = kota.jalan
    /** Jaringan jalan saat ini, untuk digambar. */
    fun potretJalan() = kota.potret(bangunan + bangunanMusuh)

    internal val pihak = listOf(
        Pihak(PEMAIN, peta.kerajaan[pilihan]),
        Pihak(MUSUH, peta.kerajaan[1 - pilihan]),
    )
    internal val saya = pihak[PEMAIN]
    internal val dia = pihak[MUSUH]
    internal val komputer = if (cerdas) Komputer(this) else null
    /** Kota yang berpenduduk; di sandbox kota tetangga kosong. */
    internal val berpenghuni get() = if (kesulitan.tanpaMusuh) listOf(saya) else pihak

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
            pencari.tujuanSekitar(x, y, pencari.nomorDaratan(y * peta.lebar + x), banyak).forEachIndexed { i, t ->
                s.unit.add(Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, penjaga && i >= WARGA_LAWAN, s.nomor))
            }
            s.stok[Sumber.KAYU.ordinal] = modalKayu
            s.stok[Sumber.MAKANAN.ordinal] = modalMakanan
        }
    }
    /** Jumlah bangunan tiap pihak yang sudah ada sejak awal. */
    internal var bangunanAwal = pihak.map { it.gedung.size }

    /** Buang bangunan kerajaan lawan dari permainan dan peta. */
    internal fun hapusLawan() {
        val nama = peta.kerajaan[1 - pilihan].nama.lowercase()
        for (b in peta.benda.filter { it.gambar.startsWith("candi_$nama") || it.gambar.startsWith("rumah_$nama") }) {
            peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
            peta.singkirkan(b)
        }
        pihak[MUSUH].gedung.clear()
        pihak[MUSUH].unit.clear()
        pencari.hitungDaratan()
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
        internal set
    /** [PEMAIN] atau [MUSUH] bila sudah ada pemenang (candi lawannya roboh). */
    var hasil: Int? = null
        internal set
    /** Lebih dari nol sesaat setelah unit atau bangunan pemain diserang. */
    var diserang = 0f
        internal set

    internal val gugur = ArrayList<Jenazah>()
    val jenazah: List<Jenazah> get() = gugur

    fun stok(s: Sumber) = if (sumberTakTerbatas) STOK_CHEAT else saya.stok[s.ordinal]

    val zaman get() = saya.zaman
    val zamanLawan get() = dia.zaman
    val sedangNaikZaman get() = saya.naik >= 0f
    /** 0..1 selama penelitian zaman berlangsung. */
    val kemajuanZaman get() = zamanBerikut(saya)?.let { saya.naik.coerceAtLeast(0f) / it.lama } ?: 0f
    val zamanBerikutnya get() = zamanBerikut(saya)

    internal fun zamanBerikut(s: Pihak) = Zaman.values().getOrNull(s.zaman.ordinal + 1)

    /** null bila bisa mulai naik zaman; selain itu alasannya. */
    fun alasanTidakBisaNaik(): String? = alasanTidakBisaNaik(saya)

    internal fun alasanTidakBisaNaik(s: Pihak): String? {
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

    internal fun majukanZaman(detik: Float) {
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
    internal fun samakanTingkat() {
        for (s in pihak) for (w in s.unit) if (w.tingkat != s.zaman.ordinal) {
            val lama = w.nyawaPenuh
            w.tingkat = s.zaman.ordinal
            w.nyawa += w.nyawaPenuh - lama
        }
    }

    internal val baruTerjadi = ArrayList<Kejadian>()
    /** Kejadian pada [perbarui] terakhir, untuk suara. */
    val kejadian: List<Kejadian> get() = baruTerjadi

    internal fun catat(bunyi: Bunyi, x: Float, y: Float, pihak: Int) {
        baruTerjadi.add(Kejadian(bunyi, x, y, pihak))
    }

    /** Catat bunyi kerja tiap kali [w] melewati satu [selang] waktu kerja. */
    internal fun ketukan(w: Warga, sebelum: Float, selang: Float, bunyi: Bunyi) {
        if ((w.lamaKerja / selang).toInt() > (sebelum / selang).toInt()) catat(bunyi, w.x, w.y, w.pihak)
    }

    internal fun peringatkan(x: Float, y: Float) {
        if (diserang <= 0f) catat(Bunyi.DISERANG, x, y, PEMAIN)
        diserang = DETIK_PERINGATAN
    }

    /** Cheat: semua biaya tidak memotong stok. */
    var sumberTakTerbatas = false
    /** Cheat: bangunan tanpa biaya. */
    var bangunGratis = false

    /** Persediaan yang boleh dipakai pihak [s]; cheat hanya berlaku untuk pemain. */
    internal fun punya(s: Pihak, jenis: Sumber) = if (s === saya) stok(jenis) else s.stok[jenis.ordinal]

    internal fun bayar(s: Pihak, jenis: Sumber, n: Int) {
        if (s !== saya || !sumberTakTerbatas) s.stok[jenis.ordinal] -= n
    }

    /** Cheat: munculkan unit di dekat candi tanpa biaya dan batas rumah. Mengembalikan jumlahnya. */
    fun tambahPasukan(prajurit: Boolean, jumlah: Int): Int {
        val n = minOf(jumlah, UNIT_CHEAT_MAKS - saya.unit.size)
        if (n <= 0) return 0
        val x = candi.x
        val y = candi.y + 2
        val dipakai = (saya.unit + dia.unit).mapTo(HashSet()) { petak(it) }
        val petakKosong = pencari.tujuanSekitar(x, y, pencari.nomorDaratan(y * peta.lebar + x), n + dipakai.size)
            .filter { it !in dipakai }.take(n)
        for (t in petakKosong) saya.unit.add(Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, prajurit))
        return petakKosong.size
    }

    internal val jam get() = waktu.mod(DETIK_SIANG + DETIK_MALAM)
    val malam get() = jam >= DETIK_SIANG
    /** Menjelang malam dan sepanjang malam: saatnya obor dinyalakan pegawai. */
    internal val petang get() = jam >= DETIK_SIANG - DETIK_PETANG
    /** Langit mulai gelap: baru saat ini obor dibawa dan dinyalakan. */
    internal val saatObor get() = jam >= DETIK_SIANG - DETIK_OBOR
    internal val hari get() = (waktu / (DETIK_SIANG + DETIK_MALAM)).toInt()
    /** Paruh hari: genap siang, ganjil malam. */
    internal val fase get() = hari * 2 + if (malam) 1 else 0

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
    internal val waktuTidur get() = jam >= DETIK_SIANG + DETIK_SEBELUM_TIDUR

    val adaKegiatan get() = hasil == null && (
        komputer != null || gugur.isNotEmpty() ||
            // Ternak terus bergerak.
            saya.gedung.any { it.jenis.ternak != null && it.selesai && !it.runtuh && !it.kosong } ||
            saya.unit.any { it.berjalan || it.tugas != null || it.proyek != null || it.bertempur } ||
            dia.unit.any { it.berjalan || it.bertempur } || saya.gedung.any { it.antrean > 0 })

    internal val Warga.bertempur get() = incaran != null || incaranGedung != null

    /**
     * Angka kekuatan kerajaan [nomor] ([PEMAIN] atau [MUSUH]) untuk ditampilkan: unit menurut sisa
     * nyawa dan daya serangnya, bangunan yang sudah jadi menurut ketahanannya, dan zamannya.
     */
    fun kekuatan(nomor: Int): Int {
        val s = pihak[nomor]
        return s.unit.sumOf { (it.nyawa.coerceAtLeast(0) + it.daya * 5) / 5 } +
            s.gedung.filter { it.selesai && !it.runtuh }.sumOf { it.jenis.nyawa / 50 } +
            s.zaman.ordinal * 50
    }

    val kapasitas get() = saya.kapasitas
    val penduduknya get() = saya.unit.count { !it.pegawai }

    val jumlahTerpilih get() = warga.count { it.terpilih }
    val adaYangBerjalan get() = warga.any { it.berjalan }

    /** Pilih hanya warga ini. */
    fun pilih(w: Warga) { warga.forEach { it.terpilih = it === w && !it.pegawai } }

    /** Pilih semua warga yang memenuhi syarat (mis. berada di dalam kotak pada layar). */
    fun pilihYang(syarat: (Warga) -> Boolean) { warga.forEach { it.terpilih = !it.pegawai && syarat(it) } }

    fun pilihSemua() { warga.forEach { it.terpilih = !it.pegawai } }

    fun batalPilih() { warga.forEach { it.terpilih = false } }

    /** Pilih semua prajurit, atau semua warga biasa, yang juga memenuhi [syarat]. */
    fun pilihJenis(prajurit: Boolean, syarat: (Warga) -> Boolean = { true }) =
        pilihYang { it.prajurit == prajurit && syarat(it) }

    /** Atur titik kumpul barak sendiri. false bila petaknya tidak bisa ditempati. */
    fun aturTitikKumpul(b: Bangunan, x: Int, y: Int): Boolean {
        if (b.pihak != PEMAIN || b.jenis != JenisBangunan.BARAK || b.runtuh || !peta.bisaDilalui(x, y)) return false
        b.titikKumpul = y * peta.lebar + x
        return true
    }

    fun hapusTitikKumpul(b: Bangunan) { b.titikKumpul = -1 }

    /** Pilih semua warga di dalam kotak; urutan sudut bebas. */
    fun pilihKotak(x1: Float, y1: Float, x2: Float, y2: Float) {
        warga.forEach { it.terpilih = !it.pegawai && it.x in minOf(x1, x2)..maxOf(x1, x2) && it.y in minOf(y1, y2)..maxOf(y1, y2) }
    }

    fun bangunanDi(x: Int, y: Int): Bangunan? = saya.gedung.firstOrNull { !it.runtuh && it.menempati(x, y) }
        // Gambar rumah kecil menjulur melewati tapaknya: ketukan di sebelahnya tetap kena.
        ?: saya.gedung.firstOrNull { !it.runtuh && abs(x - it.x) <= 1 && abs(y - it.y) <= 1 }

    fun bangunanMusuhDi(x: Int, y: Int): Bangunan? = dia.gedung.firstOrNull { !it.runtuh && it.menempati(x, y) }

    internal fun Bangunan.menempati(tx: Int, ty: Int) = abs(tx - x) <= setengahX && abs(ty - y) <= setengahY

    /** Petak tempat bangunan harus lapang: tanah datar, tanpa sumber, unit, atau menempel bangunan lain. */
    fun bisaBangun(jenis: JenisBangunan, x: Int, y: Int): Boolean =
        muat(jenis, x, y, jenis.setengah, jenis.setengah, rapat = true)

    /** Tempat untuk komputer, yang menata kotanya longgar. */
    internal fun bisaBangunLonggar(jenis: JenisBangunan, x: Int, y: Int): Boolean =
        muat(jenis, x, y, jenis.setengah, jenis.setengah, rapat = false)

    /**
     * Petak mana saja di sekitar ([pusatX], [pusatY]) yang bisa menjadi tengah bangunan [jenis], baris
     * demi baris selebar 2 [jari] + 1. [pindah] diisi bila bangunan itu yang sedang dipindahkan.
     */
    fun petakSah(jenis: JenisBangunan, pusatX: Int, pusatY: Int, jari: Int, pindah: Bangunan? = null): BooleanArray {
        val lebar = 2 * jari + 1
        return BooleanArray(lebar * lebar) { i ->
            bisaDitaruh(jenis, pusatX - jari + i % lebar, pusatY - jari + i / lebar, pindah)
        }
    }

    /** Sama dengan [bisaBangun], atau dengan syarat [pindahkan] bila [pindah] diisi. */
    fun bisaDitaruh(jenis: JenisBangunan, x: Int, y: Int, pindah: Bangunan? = null) =
        if (pindah == null) bisaBangun(jenis, x, y)
        else muat(jenis, x, y, pindah.setengahX, pindah.setengahY, rapat = true, diabaikan = pindah)

    /**
     * Benar bila ada gunung dalam [JARAK_GUNUNG] petak dari penanda bangunan. Penanda rumah
     * 1 x 3, bangunan lain minimal 3 x 3.
     */
    private fun dekatGunung(jenis: JenisBangunan, x: Int, y: Int, sx: Int, sy: Int): Boolean {
        val jx = maxOf(sx, 1) + JARAK_GUNUNG
        val jy = maxOf(sy, jenis.penandaY) + JARAK_GUNUNG
        return (-jy..jy).any { dy -> (-jx..jx).any { dx -> peta.medan(x + dx, y + dy) == Medan.GUNUNG } }
    }

    /** Apakah tapak selebar (2 [sx] + 1) x (2 [sy] + 1) bisa ditempati; rumah awal tapaknya melebar. */
    private fun muat(
        jenis: JenisBangunan, x: Int, y: Int, sx: Int, sy: Int, rapat: Boolean, diabaikan: Bangunan? = null,
    ): Boolean {
        val r = jenis.setengah
        // Tapak bangunan yang sedang dipindahkan dianggap sudah kosong.
        fun bekas(tx: Int, ty: Int) = diabaikan?.menempati(tx, ty) == true
        for (dy in -sy..sy) for (dx in -sx..sx) {
            val tx = x + dx
            val ty = y + dy
            if (peta.adaBangunan(tx, ty) && !bekas(tx, ty) || peta.diAlun(tx, ty)) return false
            val m = peta.medan(tx, ty)
            // Petak hutan yang tidak berpohon cuma semak rendah: dianggap tanah kosong.
            val kosong = m == Medan.DATARAN || m == Medan.PANTAI || m == Medan.HUTAN && !peta.adaPohon(tx, ty)
            if (!kosong || !peta.bisaDilalui(tx, ty) && !bekas(tx, ty)) return false
        }
        if (dekatGunung(jenis, x, y, sx, sy)) return false
        // Rumah dan lumbung boleh berderet rapat; bangunan lain dijaga jaraknya supaya gambarnya
        // tidak saling menimpa, dan pintu pagar tetangga tidak tertutup.
        for (p in pihak) for (g in p.gedung) {
            if (g.runtuh || g === diabaikan) continue
            // Hanya pemain yang boleh merapatkan; komputer menata kotanya longgar.
            val dekat = if (rapat && r == 0 && jenis.bisaRapat && g.jenis.bisaRapat) abs(g.x - x) < 2 && abs(g.y - y) < 1
            else maxOf(abs(g.x - x), abs(g.y - y)) < if (r == 0 && g.setengahX == 0) 2 else 3
            if (dekat) return false
            // Pintu tetangga, dan pintu bangunan yang baru, tidak boleh tertutup.
            if (rapat && (abs(g.x + g.setengahX + 1 - x) <= sx && abs(g.y - y) <= sy ||
                    abs(x + sx + 1 - g.x) <= g.setengahX && abs(y - g.y) <= g.setengahY)) return false
            if (g.jenis.berpagar && abs(g.x + g.setengahX + 1 - x) <= r && abs(g.y - y) <= r) return false
        }
        // Pintu pagar harus menghadap petak yang bisa dilalui.
        if (jenis.berpagar && !peta.bisaDilalui(x + r + 1, y) && !bekas(x + r + 1, y)) return false
        fun menempati(w: Warga) = abs(floor(w.x).toInt() - x) <= r && abs(floor(w.y).toInt() - y) <= r
        return pihak.all { it.unit.none(::menempati) }
    }

    internal fun alasanBiaya(s: Pihak, jenis: JenisBangunan): String? = when {
        jenis == JenisBangunan.ISTANA && s.gedung.any { it.jenis == jenis && !it.runtuh } -> "Istana hanya boleh satu"
        s === saya && bangunGratis -> null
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
        if (jenis == JenisBangunan.CANDI || alasanBiaya(s, jenis) != null ||
            !muat(jenis, x, y, jenis.setengah, jenis.setengah, rapat = s === saya)
        ) return null
        if (s !== saya || !bangunGratis) {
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
        pencari.hitungDaratan()
    }

    internal fun tempati(b: Bangunan) {
        for (dy in -b.setengahY..b.setengahY) for (dx in -b.setengahX..b.setengahX) peta.bersihkanSemak(b.x + dx, b.y + dy)
        if (b.jenis.panen > 0f) {
            peta.tandaiLahan(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
            if (b.jenis.berpagar) {
                peta.sisakanPintu(b.x, b.y, b.jenis.setengah)
                // Selama masih dibangun pagarnya belum ada.
                if (b.selesai) peta.pagari(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
            }
        } else if (b.jenis == JenisBangunan.PASAR) peta.tandaiLahan(b.x, b.y, b.setengahX, b.setengahY) // bisa dimasuki
        else peta.tutup(b.x, b.y, b.setengahX, b.setengahY)
    }

    /** Jalur yang kini terhalang bangunan baru dicari ulang. */
    internal fun alihkanJalur() {
        for (w in saya.unit + dia.unit) {
            var lx = floor(w.x).toInt()
            var ly = floor(w.y).toInt()
            val aman = w.jalur.all { (x, y) ->
                val boleh = peta.bisaDilalui(x.toInt(), y.toInt()) && peta.tembusPagar(lx, ly, x.toInt(), y.toInt())
                lx = x.toInt(); ly = y.toInt()
                boleh
            }
            if (aman) continue
            val (x, y) = w.jalur.last()
            val t = pencari.tujuanSekitar(x.toInt(), y.toInt(), pencari.nomorDaratan(petak(w)), 1).firstOrNull()
            if (t == null) w.jalur.clear() else tuju(w, t)
        }
    }

    /** Apakah bangunan sendiri [b] punya pekerjaan untuk warga: dibangun, diperbaiki, atau digarap. */
    fun butuhPekerja(b: Bangunan) =
        b.pihak == PEMAIN && !b.runtuh && (!b.selesai || b.rusak || b.jenis.panen > 0f)

    /** Banyak warga yang sedang ditugaskan di [b]. */
    fun pekerjaDi(b: Bangunan) = saya.unit.count { it.proyek === b || it.ladang === b }

    /**
     * Warga yang bisa ditempatkan di [b], terdekat dulu: yang menganggur, atau (bila [menganggur]
     * false) yang sudah punya tugas di tempat lain.
     */
    fun calonPekerja(b: Bangunan, menganggur: Boolean): List<Warga> = saya.unit
        .filter { !it.prajurit && !it.pegawai && it.proyek !== b && it.ladang !== b && bebas(it) == menganggur }
        .sortedBy { hypot(b.x + 0.5f - it.x, b.y + 0.5f - it.y) }

    internal fun bebas(w: Warga) = w.tugas == null && w.proyek == null && w.ladang == null &&
        w.urusPintu == null && w.bersihkan < 0

    /** Tempatkan satu warga di [b]. false bila tidak ada yang bisa berangkat. */
    fun tempatkan(b: Bangunan, menganggur: Boolean): Boolean {
        if (!butuhPekerja(b)) return false
        val membangun = !b.selesai || b.rusak
        for (w in calonPekerja(b, menganggur)) {
            // Yang tidak bisa sampai dilewati, supaya tugas lamanya tidak hilang.
            if (!bisaDidatangi(w, b)) continue
            val n = if (membangun) suruhLanjutkan(listOf(w), b) else suruhGarap(listOf(w), b)
            if (n > 0) return true
        }
        return false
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
            if (t == null) { w.proyek = null; w.alasanDiam = AlasanDiam.TIDAK_TERJANGKAU } else { tuju(w, t); berangkat++ }
        }
        return berangkat
    }

    internal fun Warga.bangunkan() {
        tidur = false
        mengobrol = false
        meronda = false
        pulangTidur = false
        singgahan.clear()
        if (malam) begadang = hari
    }

    internal fun Warga.berhenti() {
        baru = false
        alasanDiam = AlasanDiam.SUDAH_SAMPAI
        lamaNganggur = 0f
        sudahDikabari = false
        bangunkan()
        urusPintu = null
        tugas = null
        proyek = null
        ladang = null
        bersihkan = -1
        bekerja = false
        membangun = false
        lamaTaruh = 0f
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

    internal fun mulaiGarap(w: Warga, b: Bangunan): Boolean {
        if (w.jenisMuatan != Sumber.MAKANAN) { w.muatan = 0; w.jenisMuatan = null }
        w.ladang = b
        w.tugas = Sumber.MAKANAN
        w.mengantar = false
        if (w.muatan >= MUATAN_MAKS) antar(w) else keLadang(w, b)
        return w.tugas != null
    }

    internal fun keLadang(w: Warga, b: Bangunan) = tuju(w, petakGarapan(w, b))

    /** Petak di dalam ladang: yang belum dipakai penggarap lain, terdekat dulu. */
    internal fun petakGarapan(w: Warga, b: Bangunan): Int {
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

    internal fun diDalam(w: Warga, b: Bangunan) =
        abs(floor(w.x).toInt() - b.x) <= b.setengahX && abs(floor(w.y).toInt() - b.y) <= b.setengahY

    internal fun Warga.lepasIncaran() {
        incaran = null
        incaranGedung = null
        menyerang = false
        lamaSerang = 0f
        petakKejar = -1
        tunda = 0f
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

    /** null bila [b] bisa melatih satu lagi; selain itu alasannya. */
    fun alasanTidakBisaLatih(b: Bangunan): String? {
        val l = b.latihan ?: return "Tidak bisa melatih di sini"
        return when {
            !b.selesai -> "Belum selesai dibangun"
            b.antrean >= ANTREAN_MAKS -> "Antrean penuh"
            b.runtuh -> "Sudah runtuh"
            pihak[b.pihak].terisi >= pihak[b.pihak].kapasitas -> "Penduduk penuh, bangun rumah"
            punya(pihak[b.pihak], Sumber.MAKANAN) < l.makanan -> "Makanan kurang (perlu ${l.makanan})"
            punya(pihak[b.pihak], Sumber.EMAS) < l.emas -> "Emas kurang (perlu ${l.emas})"
            else -> null
        }
    }

    fun latih(b: Bangunan): Boolean {
        if (alasanTidakBisaLatih(b) != null) return false
        val l = b.latihan!!
        bayar(pihak[b.pihak], Sumber.MAKANAN, l.makanan)
        bayar(pihak[b.pihak], Sumber.EMAS, l.emas)
        b.antrean++
        return true
    }

    internal fun majukanLatihan(detik: Float) {
        for (s in pihak) for (b in s.gedung) {
            val l = b.latihan ?: continue
            if (b.antrean == 0 || b.runtuh) continue
            b.lamaLatih = minOf(l.lama, b.lamaLatih + detik)
            if (b.lamaLatih < l.lama) continue
            val t = petakKeluar(b) ?: continue // terkepung: tunggu
            val w = Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, l == Latihan.PRAJURIT, s.nomor)
            w.baru = s.nomor == PEMAIN && !w.prajurit
            s.unit.add(w)
            if (!w.prajurit) kumpulDiAlun(w) else if (b.titikKumpul >= 0) keTitikKumpul(w, b.titikKumpul)
            b.antrean--
            b.lamaLatih = 0f
            catat(Bunyi.UNIT_JADI, b.x.toFloat(), b.y.toFloat(), s.nomor)
        }
    }

    /** Prajurit baru berjalan ke titik kumpul baraknya, ke petak di sekitarnya yang belum ditempati. */
    internal fun keTitikKumpul(w: Warga, titik: Int) {
        val dipakai = pihak[w.pihak].unit.filter { it !== w }
            .mapTo(HashSet()) { o -> o.jalur.lastOrNull()?.let { it.second.toInt() * peta.lebar + it.first.toInt() } ?: petak(o) }
        val tujuan = pencari.tujuanSekitar(titik % peta.lebar, titik / peta.lebar, pencari.nomorDaratan(petak(w)), dipakai.size + 1)
        tujuan.firstOrNull { it !in dipakai }?.let { tuju(w, it) }
    }

    /** Warga baru berjalan ke petak alun-alun yang belum ditempati; tengah dan sudutnya untuk hiasan. */
    internal fun kumpulDiAlun(w: Warga) {
        val a = alun.firstOrNull { it.pihak == w.pihak } ?: return
        val dipakai = pihak[w.pihak].unit.filter { it !== w }
            .mapTo(HashSet()) { o -> o.jalur.lastOrNull()?.let { it.second.toInt() * peta.lebar + it.first.toInt() } ?: petak(o) }
        for (y in a.y until a.y + a.tinggi) for (x in a.x until a.x + a.lebar) {
            val t = y * peta.lebar + x
            // Hanya warga pemain: urutan kumpul komputer jangan berubah (keseimbangannya peka).
            val sudut = w.pihak == PEMAIN && (x == a.x || x == a.x + a.lebar - 1) && (y == a.y || y == a.y + a.tinggi - 1)
            if (sudut || x == a.x + a.lebar / 2 && y == a.y + a.tinggi / 2 || t in dipakai || !peta.bisaDilalui(x, y)) continue
            tuju(w, t)
            return
        }
    }

    /** Petak kosong di sekeliling bangunan, sisi depan diutamakan. */
    internal fun petakKeluar(b: Bangunan): Int? {
        val dipakai = (saya.unit + dia.unit).mapTo(HashSet()) { petak(it) }
        for (r in b.jenis.setengah + 1..b.jenis.setengah + 3) {
            for (dx in r downTo -r) for (dy in r downTo -r) {
                if (maxOf(abs(dx), abs(dy)) != r || !peta.bisaDilalui(b.x + dx, b.y + dy)) continue
                val t = (b.y + dy) * peta.lebar + b.x + dx
                if (t !in dipakai) return t
            }
        }
        return null
    }

    /** Suruh warga terpilih berjalan ke sekitar (x, y). Mengembalikan jumlah yang berangkat. */
    fun perintahkan(x: Float, y: Float): Int {
        val terpilih = warga.filter { it.terpilih }
        if (terpilih.isEmpty()) return 0
        terpilih.forEach { it.berhenti() }
        var berangkat = 0
        for ((nomor, rombongan) in terpilih.groupBy { pencari.nomorDaratan(petak(it)) }) {
            val tujuan = pencari.tujuanSekitar(floor(x).toInt(), floor(y).toInt(), nomor, rombongan.size)
            for ((w, t) in rombongan.zip(tujuan)) {
                tuju(w, t)
                berangkat++
            }
        }
        return berangkat
    }

    /** Suruh warga terpilih mengumpulkan sumber di petak (x, y). Mengembalikan jumlah yang berangkat. */
    fun kumpulkan(x: Int, y: Int): Int = suruhKumpul(saya.unit.filter { it.terpilih }, x, y)

    /** Petak puing yang masih tampak: bangunan runtuh, dan tempat lama bangunan yang dipindahkan. */
    internal fun petakPuing(): List<Int> = buildList {
        for (s in pihak) for (b in s.gedung) {
            if (b.runtuh && !b.puingBersih && bangunanDi(b.x, b.y) == null && bangunanMusuhDi(b.x, b.y) == null) {
                add(b.y * peta.lebar + b.x)
            }
        }
        for ((x, y) in puingPindah()) add(y * peta.lebar + x)
    }

    /** Puing di petak (x, y) atau tepat di sebelahnya, yang paling dekat. */
    fun puingDekat(x: Int, y: Int): Pair<Int, Int>? = petakPuing().map { it % peta.lebar to it / peta.lebar }
        .filter { (px, py) -> abs(px - x) <= 1 && abs(py - y) <= 1 }
        .minByOrNull { (px, py) -> abs(px - x) + abs(py - y) }

    internal fun bersihkanPuing(p: Int) {
        for (s in pihak) for (b in s.gedung) {
            if (b.runtuh && b.y * peta.lebar + b.x == p) b.puingBersih = true
            if (b.puingDi == p) b.puingDi = -1
        }
    }

    /** Suruh semua warga terpilih memungut puing di petak [p]. */
    private fun suruhPungut(p: Int): Int {
        var berangkat = 0
        for (w in saya.unit.filter { it.terpilih && !it.prajurit }) {
            val t = tempatBerdiri(w, p % peta.lebar, p / peta.lebar, 0, 0) ?: continue
            w.berhenti()
            w.lamaKerja = 0f
            w.bersihkan = p
            tuju(w, t)
            berangkat++
        }
        return berangkat
    }

    /**
     * Suruh warga terpilih membersihkan tunggul atau bekas semak di (x, y). Tiap warga mendapat
     * satu petak; bila lebih dari seorang, yang lain mengerjakan yang di sekitarnya.
     * Mengembalikan jumlah yang berangkat.
     */
    fun suruhBersihkan(x: Int, y: Int): Int {
        if (peta.tunasDi(x, y) == null) return puingDekat(x, y)?.let { (px, py) -> suruhPungut(py * peta.lebar + px) } ?: 0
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

    internal fun tuju(w: Warga, t: Int) {
        val awal = petak(w)
        w.jalur.clear()
        // Lewati pusat petak sendiri dulu agar tidak memotong sudut.
        for (p in listOf(awal) + pencari.cari(awal, t))
            w.jalur.add(p % peta.lebar + 0.5f to p / peta.lebar + 0.5f)
        // Kecuali itu berarti mundur padahal jalan lurus ke titik berikutnya aman: tanpa ini unit
        // yang sering mencari jalur ulang (mengejar lawan) tampak tersentak-sentak.
        if (w.jalur.size > 1) {
            val (ax, ay) = w.jalur[0]
            val (bx, by) = w.jalur[1]
            if ((ax - w.x) * (bx - w.x) + (ay - w.y) * (by - w.y) < 0f && lurusAman(w.x, w.y, bx, by)) {
                w.jalur.removeFirst()
            }
        }
    }

    internal fun lurusAman(x0: Float, y0: Float, x1: Float, y1: Float): Boolean {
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
                if (!peta.bisaDilalui(floor(x + dx).toInt(), floor(y + dy).toInt())) return false
            }
        }
        return true
    }

    /**
     * Petak kosong di sekeliling persegi panjang berpusat (x, y) berjari [rx], [ry] yang bisa
     * dicapai [w], terdekat dulu.
     */
    internal fun tempatBerdiri(
        w: Warga, x: Int, y: Int, rx: Int, ry: Int, tambahan: (Int, Int) -> Float = { _, _ -> 0f },
    ): Int? {
        val nomor = pencari.nomorDaratan(petak(w))
        val dipakai = HashSet<Int>()
        for (daftar in arrayOf(saya.unit, dia.unit)) for (o in daftar) if (o !== w) {
            val t = o.jalur.lastOrNull()
            dipakai.add(if (t == null) petak(o) else t.second.toInt() * peta.lebar + t.first.toInt())
        }
        var terbaik: Int? = null
        var nilai = Float.MAX_VALUE
        for (dy in -ry - 1..ry + 1) for (dx in -rx - 1..rx + 1) {
            if (abs(dx) <= rx && abs(dy) <= ry || !peta.bisaDilalui(x + dx, y + dy)) continue
            val t = (y + dy) * peta.lebar + x + dx
            if (pencari.nomorDaratan(t) != nomor || t in dipakai) continue
            val jarak = hypot(x + dx + 0.5f - w.x, y + dy + 0.5f - w.y) + tambahan(dx, dy)
            if (jarak < nilai) { nilai = jarak; terbaik = t }
        }
        return terbaik
    }

    internal fun bersebelahan(w: Warga, x: Int, y: Int, rx: Int, ry: Int) =
        abs(floor(w.x).toInt() - x) <= rx + 1 && abs(floor(w.y).toInt() - y) <= ry + 1

    internal fun bersebelahan(w: Warga, b: Bangunan) = bersebelahan(w, b.x, b.y, b.setengahX, b.setengahY)

    /** Warga pemain yang tidak sedang mengerjakan apa pun di siang hari. */
    internal fun menganggur(w: Warga) = !w.prajurit && !w.pegawai && w.tugas == null && w.proyek == null &&
        w.ladang == null && w.urusPintu == null && w.bersihkan < 0 && w.jalur.isEmpty() && !w.bertempur &&
        !w.meronda && !w.tidur

    val jumlahMenganggur get() = saya.unit.count(::menganggur)

    /** Sebab warga yang baru saja cukup lama menganggur; kosong pada kebanyakan bingkai. */
    var kabarDiam: List<AlasanDiam> = emptyList()
        internal set

    internal fun bunyiLadang(b: Bangunan) =
        b.jenis.ternak?.bunyi ?: Bunyi.PETIK

    internal fun arahKe(dx: Float, dy: Float) = (kotlin.math.atan2(dy, dx) / (Math.PI / 4)).roundToInt().mod(8)

    fun perbarui(detik: Float) {
        baruTerjadi.clear()
        if (hasil != null) return
        val kemarin = hari
        val dewasaKe = (waktu / DETIK_TUMBUH).toInt()
        waktu += detik
        // Kokok ayam menandai pagi.
        if (hari != kemarin) catat(Bunyi.KOKOK, saya.candi.x.toFloat(), saya.candi.y.toFloat(), PEMAIN)
        if (!saatObor) for (s in pihak) for (w in s.unit) if (w.pegawai) w.meronda = false
        if (!malam) for (s in pihak) for (w in s.unit) if (!w.pegawai && (w.tidur || w.meronda)) {
            w.tidur = false
            w.meronda = false
            w.pulangTidur = false
            w.mengobrol = false
            w.mulaiNgobrol = -1f
            w.singgahan.clear()
            w.jalur.clear()
        }
        diserang = maxOf(0f, diserang - detik)
        for (g in gugur) g.sisa -= detik
        gugur.removeAll { it.sisa <= 0f }
        aturPegawai(detik)
        for (s in pihak) for (w in s.unit) maju(w, detik)
        for (s in pihak) {
            // Pegawai yang gugur baru diganti sesudah jeda panjang.
            if (s.unit.any { it.pegawai && !it.tukang && it.nyawa <= 0 }) s.jedaPegawai = DETIK_GANTI_PEGAWAI
            if (s.unit.any { it.tukang && it.nyawa <= 0 }) s.jedaTukang = DETIK_TUKANG
            s.unit.removeAll { it.nyawa <= 0 }
        }
        majukanLatihan(detik)
        majukanIsiUlang(detik)
        majukanKawanan(detik)
        kabariYangDiam(detik)
        if (bantuOtomatis) bantu(detik)
        kota.majukan(berpenghuni, detik, malam, saatObor)
        nyalakanObor()
        for (u in kota.sumur) u.lamaKotor += detik
        tandaiIsyarat()
        if ((waktu / DETIK_TUMBUH).toInt() != dewasaKe) tumbuhDewasa()
        majukanZaman(detik)
        samakanTingkat()
        tumbuh(detik)
        komputer?.pikir(detik)
    }

    /** Majukan hanya tunas; dipakai layar saat tidak ada kegiatan lain. */
    fun tumbuh(detik: Float) {
        // Tunas tidak tumbuh di atas jalan atau sumur.
        if (peta.tumbuhkan(detik) { x, y -> tanpaUnit(x, y) && y * peta.lebar + x !in jalanTanah && sumur.none { it.x == x && it.y == y } }) {
            pencari.hitungDaratan()
            alihkanJalur()
        }
    }

    /** Tidak ada unit di petak itu dan sekelilingnya, supaya tidak ada yang terkurung. */
    internal fun tanpaUnit(x: Int, y: Int): Boolean {
        fun dekat(w: Warga) = abs(floor(w.x).toInt() - x) <= 1 && abs(floor(w.y).toInt() - y) <= 1
        return pihak.all { it.unit.none(::dekat) }
    }

    internal fun maju(w: Warga, detik: Float) {
        if (w.nyawa <= 0) return
        if (w.kena > 0f) w.kena = maxOf(0f, w.kena - detik)
        if (!bertarung(w, detik)) {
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

    /** Hanya untuk uji. */
    internal fun hantam(b: Bangunan, penyerang: Warga) = gempur(b, penyerang)

    /** Kayu dan batu untuk memindahkan [jenis]: sekitar 30% lebih murah daripada membangunnya. */
    fun biayaPindah(jenis: JenisBangunan): Pair<Int, Int> =
        if (bangunGratis) 0 to 0 else jenis.kayu * 7 / 10 to jenis.batu * 7 / 10

    /** null bila biaya pindahnya cukup. */
    fun alasanTidakBisaPindah(jenis: JenisBangunan): String? {
        val (kayu, batu) = biayaPindah(jenis)
        return when {
            punya(saya, Sumber.KAYU) < kayu -> "Kayu kurang (perlu $kayu)"
            punya(saya, Sumber.BATU) < batu -> "Batu kurang (perlu $batu)"
            else -> null
        }
    }

    /**
     * Pindahkan bangunan sendiri yang sudah jadi ke (x, y). Di tempat baru ia dibangun ulang dengan
     * biaya [biayaPindah]; di tempat lama tertinggal puing sampai pembangunannya selesai.
     */
    fun pindahkan(b: Bangunan, x: Int, y: Int): Boolean {
        if (b.pihak != PEMAIN || b.runtuh || !b.selesai || b.jenis == JenisBangunan.CANDI || hasil != null) return false
        val lamaX = b.x
        val lamaY = b.y
        // Diangkat dulu supaya tapak lamanya tidak menghalangi geseran dekat.
        // Urutannya dipertahankan: simpanan mengenali bangunan awal dari nomor urutnya.
        val urut = saya.gedung.indexOf(b)
        if (urut < 0) return false
        saya.gedung.removeAt(urut)
        peta.lepas(lamaX, lamaY, b.setengahX, b.setengahY)
        val bisa = muat(b.jenis, x, y, b.setengahX, b.setengahY, rapat = true)
        if (bisa) {
            for (w in saya.unit) if (w.ladang === b || w.proyek === b || w.urusPintu === b) w.berhenti()
            if (b.jenis == JenisBangunan.RUMAH) keluarDariRumah(b)
            val (kayu, batu) = biayaPindah(b.jenis)
            bayar(saya, Sumber.KAYU, kayu)
            bayar(saya, Sumber.BATU, batu)
            geser(b, x, y)
            b.puingDi = lamaY * peta.lebar + lamaX
            b.kemajuan = 0f
            b.nyawa = b.jenis.nyawa
            b.sedangDiisi = false
        }
        saya.gedung.add(urut, b)
        tempati(b)
        pencari.hitungDaratan()
        if (bisa) {
            alihkanJalur()
            kota.segarkan()
            // Dua warga terdekat, yang menganggur lebih dulu, langsung membangunnya.
            val regu = saya.unit.filter { !it.prajurit && !it.pegawai && !it.tidur }
                .sortedWith(compareBy<Warga> { it.tugas != null || it.proyek != null }.thenBy { hypot(x - it.x, y - it.y) })
            suruhLanjutkan(regu.take(TUKANG_PINDAH), b)
        }
        return bisa
    }

    /** Petak lama bangunan yang sedang dipindahkan, selama belum ditempati yang lain. */
    fun puingPindah(): List<Pair<Int, Int>> = saya.gedung.filter { it.puingDi >= 0 && !it.selesai && !it.runtuh }
        .map { it.puingDi % peta.lebar to it.puingDi / peta.lebar }
        .filter { (x, y) -> saya.gedung.none { !it.runtuh && it.menempati(x, y) } }

    internal fun geser(b: Bangunan, x: Int, y: Int) {
        b.x = x
        b.y = y
        b.gambar?.let { peta.geserBenda(it, x, y) }
    }

    /** Pemain membongkar bangunannya sendiri; separuh biayanya kembali. */
    fun bongkar(b: Bangunan): Boolean {
        if (b.pihak != PEMAIN || b.runtuh || b.jenis == JenisBangunan.CANDI || hasil != null) return false
        saya.stok[Sumber.KAYU.ordinal] += b.jenis.kayu / 2
        saya.stok[Sumber.BATU.ordinal] += b.jenis.batu / 2
        b.nyawa = 0
        runtuhkan(b)
        return true
    }

    val adaPasar get() = saya.gedung.any { it.jenis == JenisBangunan.PASAR && it.selesai && !it.runtuh }

    /** Jual satu paket [jenis] menjadi emas. */
    fun jual(jenis: Sumber): Boolean {
        if (!adaPasar || jenis == Sumber.EMAS || stok(jenis) < PAKET_PASAR) return false
        bayar(saya, jenis, PAKET_PASAR)
        saya.stok[Sumber.EMAS.ordinal] += JUAL_PASAR
        return true
    }

    /** Beli satu paket [jenis] dengan emas. */
    fun beli(jenis: Sumber): Boolean {
        if (!adaPasar || jenis == Sumber.EMAS || stok(Sumber.EMAS) < BELI_PASAR) return false
        bayar(saya, Sumber.EMAS, BELI_PASAR)
        saya.stok[jenis.ordinal] += PAKET_PASAR
        return true
    }

    /** Hanya untuk uji: semua jalan yang direncanakan langsung jadi. */
    internal fun selesaikanJalan() {
        kota.majukan(berpenghuni, 0f, malam, petang)
        for (s in berpenghuni) while (true) kota.aspal(kota.petakJalanBerikut(s) ?: break)
        for (s in berpenghuni) while (true) kota.bongkar(kota.petakJalanUsang(s, berpenghuni) ?: break)
        for (s in berpenghuni) while (true) kota.bangunSumur(kota.rencanaSumur(s) ?: break)
        kota.majukan(berpenghuni, 0f, malam, petang)
    }

    /** Hanya untuk uji. */
    internal fun tambah(w: Warga) {
        pihak[w.pihak].unit.add(w)
    }

    /** Petak per detik: di jalan kecepatan jalan kaki biasa, di tanah dan rumput lebih pelan. */
    // Di sungai orang berenang, kecuali di atas jembatan.
    internal fun laju(w: Warga) = if (peta.jalanTanah[petak(w)]) LAJU_DI_JALAN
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
                b.jenis.ordinal, b.x, b.y, b.kemajuan, b.antrean, b.lamaLatih,
                b.isi, if (b.sedangDiisi) 1 else 0, b.kemajuanIsi, b.nyawa,
            )
            // Pegawai tidak disimpan: datang lagi dari istana.
            val warga = s.unit.filter { !it.pegawai }
            tulis(warga.size)
            for (w in warga) tulis(
                if (w.prajurit) 1 else 0, w.x, w.y, w.muatan, w.jenisMuatan?.ordinal ?: -1,
                w.tugas?.ordinal ?: -1, w.sasaran, if (w.mengantar) 1 else 0,
                w.proyek?.let { s.gedung.indexOf(it) } ?: -1, w.depot?.let { s.gedung.indexOf(it) } ?: -1,
                w.nyawa, lawan.unit.filter { !it.pegawai }.indexOf(w.incaran), lawan.gedung.indexOf(w.incaranGedung),
                w.ladang?.let { s.gedung.indexOf(it) } ?: -1, w.posX, w.posY, if (w.menyerbu) 1 else 0,
            )
        }
        val perubahan = peta.perubahan()
        tulis(perubahan.size)
        for ((p, n) in perubahan) tulis(p, n)
        for ((p, detik) in peta.waktuTunas()) tulis(p, detik)
        // Petak jalan, ditandai nilai -1 di tempat waktu tunas.
        for (p in kota.jalan) tulis(p, TANDA_JALAN)
        // Banyak pegawai per pihak, supaya sesudah dimuat tidak menunggu dari nol.
        for (s in pihak) tulis(s.nomor * 100 + s.unit.count { it.pegawai && !it.tukang }, TANDA_PEGAWAI)
        for (s in pihak) tulis(s.nomor * 100 + s.unit.count { it.tukang }, TANDA_TUKANG)
        for (u in kota.sumur) tulis((u.y * peta.lebar + u.x) * 10 + u.pihak, TANDA_SUMUR)
        for ((i, b) in saya.gedung.withIndex()) if (b.titikKumpul >= 0) tulis(b.titikKumpul, TANDA_KUMPUL - i)
        for ((i, b) in saya.gedung.withIndex()) if (b.puingDi >= 0 && !b.selesai) tulis(b.puingDi, TANDA_PUING - i)
        for (s in pihak) for (b in s.gedung) if (b.runtuh && b.puingBersih) tulis(b.y * peta.lebar + b.x, TANDA_PUING_BERSIH)
        return data.toFloatArray()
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
                val awal = if (k < bangunanAwal[s.nomor]) s.gedung[k] else null
                val b = if (awal?.jenis == jenis) awal else Bangunan(jenis, x, y, s.nomor).also { baru ->
                    if (awal == null) s.gedung.add(baru)
                    else {
                        // Simpanan build-164: urutannya teracak sesudah rumah awal dipindahkan.
                        peta.lepas(awal.x, awal.y, awal.setengahX, awal.setengahY)
                        peta.benda.firstOrNull { it.gambar == awal.gambar }?.let { peta.singkirkan(it) }
                        s.gedung[k] = baru
                    }
                }
                // Bangunan awal yang pernah dipindahkan pemain.
                if (b.x != x || b.y != y) {
                    peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
                    geser(b, x, y)
                }
                b.kemajuan = baca()
                b.antrean = angka()
                b.lamaLatih = baca()
                b.isi = angka()
                b.sedangDiisi = angka() == 1
                b.kemajuanIsi = baca()
                b.nyawa = angka()
            }
            s.unit.clear()
            repeat(angka()) {
                val prajurit = angka() == 1
                val w = Warga(baca(), baca(), prajurit, s.nomor)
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
        val puingBersih = HashSet<Int>()
        while (i + 1 < data.size) {
            val p = angka()
            val v = baca()
            if (v <= TANDA_PUING) {
                saya.gedung.getOrNull((TANDA_PUING - v).toInt())?.puingDi = p
                continue
            }
            if (v <= TANDA_KUMPUL) {
                saya.gedung.getOrNull((TANDA_KUMPUL - v).toInt())?.titikKumpul = p
                continue
            }
            when (v) {
                TANDA_JALAN -> jalanSimpanan.add(p)
                TANDA_PUING_BERSIH -> puingBersih.add(p)
                TANDA_PEGAWAI -> pegawaiSimpanan.add(p)
                TANDA_TUKANG -> tukangSimpanan.add(p)
                TANDA_SUMUR -> sumurSimpanan.add(Sumur((p / 10) % peta.lebar, (p / 10) / peta.lebar, p % 10))
                else -> peta.aturWaktuTunas(p, v)
            }
        }
        // Yang runtuh membuka petaknya dulu; yang masih berdiri (bisa di atas puing) menutupnya lagi.
        val semua = pihak.flatMap { it.gedung }
        for (b in semua) if (b.runtuh) {
            peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
            b.puingBersih = b.y * peta.lebar + b.x in puingBersih
        }
        for (b in semua) if (!b.runtuh) tempati(b)
        pencari.hitungDaratan()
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
        val nomor = pencari.nomorDaratan(s.unit.firstOrNull()?.let { petak(it) } ?: return null)
        for (r in 1..JARI_KOMPUTER) for (dy in -r..r) for (dx in -r..r) {
            if (maxOf(abs(dx), abs(dy)) != r || peta.sumberDi(cx + dx, cy + dy) != jenis) continue
            for (ty in -1..1) for (tx in -1..1) {
                val x = cx + dx + tx
                val y = cy + dy + ty
                if (peta.bisaDilalui(x, y) && pencari.nomorDaratan(y * peta.lebar + x) == nomor) return cx + dx to cy + dy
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
        internal const val JARI_CARI = 8
        const val DETIK_BERSIH_TUNGGUL = 5f
        const val DETIK_BERSIH_SEMAK = 3f
        const val DETIK_BERSIH_PUING = 8f
        internal const val JARI_BERSIH = 2
        internal const val JARAK_BANTU_GIRING = 14f
        /** Harga pasar per [PAKET_PASAR] sumber daya, dalam emas. */
        const val PAKET_PASAR = 100
        const val JUAL_PASAR = 60
        const val BELI_PASAR = 100
        /** Sedekat ini gembala sudah bisa menghalau seekor hewan. */
        internal const val JARAK_GIRING = 1.3f
        internal const val KODE_KESULITAN = 1000
        const val VERSI_SIMPAN = 7
        internal const val SELANG_PALU = 0.7f
        internal const val JARI_KOMPUTER = 60
        const val DETIK_PERINGATAN = 5f
        const val DETIK_KEDIP = 0.2f
        internal const val AWAL_SERANG = 0.35f
        internal const val JEDA_KEJAR = 0.35f
        internal const val JANGKAUAN_LEPAS = 2f
        const val WARGA_LAWAN = 5
        const val PRAJURIT_LAWAN = 4
        const val JEDA_SERANG = 1f
        const val LAJU_DI_JALAN = 1.8f
        /** Nyawa bangunan yang dipulihkan satu warga per detik (naik bersama zaman). */
        const val PULIH_PER_DETIK = 4f
        const val TUKANG_PERBAIKAN = 3
        /** Petak kosong di antara penanda bangunan dan gunung. */
        const val JARAK_GUNUNG = 1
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
        /** Lama warga menganggur boleh berdiri di pasar. */
        const val DETIK_DI_PASAR = 4f
        private const val TUKANG_PINDAH = 2
        /** Menganggur selama ini sebelum pemain diberi tahu. */
        const val DETIK_KABAR_DIAM = 5f
        /** Lama tukang menyapu satu petak alun-alun. */
        const val DETIK_SAPU = 5f
        const val DETIK_BERSIH_SUMUR = 6f
        /** Lama warga mengobrol sepulang kerja sebelum tidur. */
        const val DETIK_NGOBROL_MALAM = 6f
        const val JARI_TUNGGU_TEMAN = 8f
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
        internal const val TANDA_JALAN = -1f
        internal const val TANDA_PEGAWAI = -2f
        internal const val TANDA_SUMUR = -3f
        internal const val TANDA_TUKANG = -4f
        internal const val TANDA_PUING_BERSIH = -5f
        /** Titik kumpul barak: nilainya TANDA_KUMPUL dikurangi nomor bangunan pemain. */
        internal const val TANDA_KUMPUL = -1000f
        private const val TANDA_PUING = -100000f
        const val DETIK_PETANG = 15f
        /** Sekitar pukul 17.40 di jam permainan. */
        const val DETIK_OBOR = 4f
        /** Bangunan sejauh ini dari candi dijaga, dan lawan sedekat ini darinya dihadang. */
        const val JARI_WILAYAH = 12f
        const val JARI_JAGA_PEGAWAI = 5f
        internal const val JARAK_PAJAK = 1.6f
        internal const val JANGKAUAN = 1.5f
        internal const val JARAK_JAGA = 5f
        internal const val JARAK_BANTU = 8f
        internal const val JARAK_KEJAR = 14f
    }
}
