package id.aon.inti

import kotlin.math.roundToInt

class Warga(
    var x: Float, var y: Float, val jenis: JenisUnit = JenisUnit.WARGA, val pihak: Int = PEMAIN,
    /** Pegawai istana: bekerja sendiri, tidak bisa diperintah, tidak memakan tempat tinggal. */
    val pegawai: Boolean = false,
    /** Pegawai tukang: hanya membuat jalan, jembatan, dan sumur; tidak bertarung. */
    val tukang: Boolean = false,
) {
    constructor(x: Float, y: Float, prajurit: Boolean, pihak: Int = PEMAIN) :
        this(x, y, if (prajurit) JenisUnit.PRAJURIT else JenisUnit.WARGA, pihak)

    /** Nomor tetap sepanjang permainan, tidak pernah dipakai dua kali. */
    var id = 0
        internal set
    /** Kelebihan kerajaannya. */
    internal var sifat = Kelebihan.BIASA
    /** Bukan warga: pasukan darat dan semua kapal. Tidak membangun dan tidak tidur. */
    val prajurit get() = jenis != JenisUnit.WARGA
    /** Bit ke-n menyala bila pihak ke-n sedang mengetahui pengintai ini. Dihitung ulang tiap langkah. */
    internal var ketahuan = 0
    /** Selain Telik dan penyusup, semua orang tampak bagi siapa pun. */
    fun dilihat(nomor: Int) = (jenis != JenisUnit.TELIK && jenis != JenisUnit.PENYUSUP) || pihak == nomor || ketahuan and (1 shl nomor) != 0
    /** Bersenjata: pasukan darat dan kapal perang. */
    val tempur get() = jenis.tempur
    /** Banyak lawan bersenjata yang sudah dikalahkan; menentukan [pangkat]. */
    var kalahkan = 0
        internal set
    val pangkat get() = if (prajurit) Pangkat.dari(kalahkan) else Pangkat.BIASA
    /** Regu simpanan pemain (1..3); 0 = tidak masuk regu. */
    var regu = 0
        internal set
    /** Kampung (nomor di peta) yang sedang diserbunya; -1 = tidak. */
    internal var serbuKampung = -1
    /** Penjaga wilayah vasal yang dikunci untuk diserang; -1 = yang terdekat. */
    var incarPenjaga = -1
        internal set
    /** Wilayah vasal yang sedang diserang; -1 = tidak sedang. */
    val wilayahDiserbu get() = serbuKampung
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
    val siaga get() = incaran != null || serbuKampung >= 0
    /** Petak jalan yang sedang digarap pegawai; -1 bila tidak. */
    internal var garapJalan = -1
    /** Ruas jalan lama yang sedang dibongkar tukang; -1 bila tidak. */
    internal var bongkarJalan = -1
    /** Sumur yang sedang digali tukang. */
    internal var garapSumur: Sumur? = null
    /** Sumur kotor yang sedang dikuras tukang. */
    internal var bersihSumur: Sumur? = null
    /** Tukang sedang menyapu alun-alun, atau (bila [menguras]) membersihkan sumur. */
    var menyapu = false
        internal set
    val menguras get() = menyapu && bersihSumur != null
    internal var lamaSapu = 0f
    /** Mengobrol di depan rumah sebelum tidur, dan kapan ia mulai. */
    internal var mengobrol = false
    internal var mulaiNgobrol = -1f
    /** Sedang bercakap atau menawar: digambar dengan gerak tangan. */
    var berisyarat = false
        internal set
    /** Sisa waktu pegawai mencatat di bukunya sesudah menerima pajak. */
    var lamaTagih = 0f
        internal set
    /** Rumah yang sedang didatangi pegawai untuk ditarik pajaknya. */
    internal var pajakDari: Bangunan? = null
    /** Nomor zaman kerajaannya; menentukan nyawa dan daya serang. */
    internal var tingkat = 0
    val nyawaPenuh get() = if (pegawai && !tukang) 50 + 17 * tingkat
    else ((jenis.nyawa + jenis.nyawaZaman * tingkat) * (1f + pangkat.bonus) * sifat.nyawa(jenis)).roundToInt()
    /** Daya serang sebelum tempaan bengkel. */
    val daya get() = if (pegawai && !tukang) 6 + 2 * tingkat
    else ((jenis.daya + jenis.dayaZaman * tingkat) * (1f + pangkat.bonus) * sifat.daya(jenis)).roundToInt()
    /** Detik antara dua serangan. */
    val jedaSerang get() = if (pegawai && !tukang) JEDA_PEGAWAI else if (tabuh == 0) jenis.jeda
    else jenis.jeda / (1f + jenis.khas!!.giat * tabuh / Khas.TABUH_PENUH)
    /** Pengali kecepatan berjalan. */
    val laju get() = if (pegawai && !tukang) LAJU_PEGAWAI else jenis.laju * sifat.laju(jenis)
    var nyawa = nyawaPenuh
        internal set
    /** Sisa waktu kedip sesudah terkena pukulan, untuk tampilan. */
    var kena = 0f
        internal set
    /** Sisa detik terkena damak beracun, luka tiap detiknya, dan siapa yang menyumpitnya. */
    var racun = 0f
        internal set
    internal var dayaRacun = 0
    internal var racunDari: Warga? = null
    /** Sisa detik tertahan tali tempuling. */
    var tertahan = 0f
        internal set
    /** Jarak yang sudah ditempuhnya sejak terakhir berhenti atau menyerang, untuk [Khas.terjang]. */
    internal var lari = 0f
    /** Banyak serangan beruntun, untuk [Khas.giat]. */
    internal var tabuh = 0
    /** Banyak pukulan jarak dekat yang sudah datang, untuk [Khas.tangkis]. */
    internal var tangkisan = 0
    /** Unit lawan yang sedang diserang; didahulukan daripada [incaranGedung]. */
    var incaran: Warga? = null
        internal set
    var incaranGedung: Bangunan? = null
        internal set
    /** Sasaran sebenarnya selama [incaranGedung] hanya pagar yang menghalanginya. */
    internal var incaranAsal: Bangunan? = null
    /** Sedang berjalan karena rondanya sendiri, bukan karena diperintah. */
    internal var patroli = false
    /** Disuruh menjelajah peta sendiri sampai mendapat perintah lain. */
    var jelajah = false
        internal set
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
        val siap = if (jenis.golongan == JenisUnit.GAJAH) 0.15f else 0.5f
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
    /** Kapal yang sedang ditumpangi. */
    var diKapal: Warga? = null
        internal set
    /** Kapal yang akan dinaiki sesampainya di sana. */
    var naikKe: Warga? = null
        internal set
    /** Isi kapal ini, yang naik lebih dulu di depan. */
    internal val dalamKapal = ArrayList<Warga>(0)
    val penumpang: List<Warga> get() = dalamKapal
    /** Ruang kapal yang sudah terisi, dari [JenisUnit.muat]. */
    val isiKapal get() = dalamKapal.sumOf { it.jenis.tempat }
    /** Petak yang dituju penumpang sesudah kapal ini merapat, dan petak pantai tempat mereka turun; -1 = tidak mendarat. */
    internal var mendarat = -1
    internal var titikDarat = -1
    internal var lamaTurun = 0f
    val sedangMendarat get() = mendarat >= 0
    /** Tidur, di dalam bangunan, atau di kapal: tidak tampak dan tidak bisa diserang. */
    val tidur get() = lelap || didalam != null || diKapal != null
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
    /** Sebab ia berhenti bekerja, berapa lama sudah, dan apakah pemain sudah diberi tahu. */
    var alasanDiam = AlasanDiam.BELUM_DIBERI
        internal set
    internal var lamaNganggur = 0f
    internal var sudahDikabari = false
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
    /** Cara pasukan ini menanggapi lawan. */
    var sikap = Sikap.NETRAL
        internal set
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

    /** Pekerjaan yang ditinggalkan untuk membangun; ia kembali ke sana sesudah semua selesai. */
    internal var semulaTugas: Sumber? = null
    internal var semulaSasaran = 0
    internal var semulaLadang: Bangunan? = null

    private companion object {
        /** Pegawai istana berpedang: sigap berpatroli, sedikit lebih lemah daripada prajurit. */
        const val JEDA_PEGAWAI = 1f
        const val LAJU_PEGAWAI = 1.1f
        /** Lama terpanjang satu gerakan menyerang, dalam detik. */
        const val GERAK_TERLAMA = 1.5f
    }
}
