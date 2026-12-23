package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Bangunan yang bisa berdiri di permainan. [setengah] 1 = menutup 3 x 3 petak. */
enum class JenisBangunan(val nama: String, val kayu: Int, val batu: Int, val lamaBangun: Float, val nyawa: Int) {
    CANDI("Candi", 0, 0, 0f, 600),
    RUMAH("Rumah", 30, 0, 20f, 150),
    LUMBUNG("Lumbung", 60, 0, 25f, 150),
    BARAK("Barak", 100, 50, 40f, 250),
    KEBUN("Kebun", 40, 0, 15f, 100),
    SAWAH("Sawah", 70, 0, 25f, 100),
    PETERNAKAN("Peternakan", 100, 20, 30f, 150);

    val setengah get() = 1
    /** Makanan yang bisa dipanen sebelum ladang harus diisi ulang. */
    val isi get() = when (this) { KEBUN -> 200; SAWAH -> 350; PETERNAKAN -> 500; else -> 0 }
    val lamaIsiUlang get() = when (this) { KEBUN -> 20f; SAWAH -> 25f; PETERNAKAN -> 30f; else -> 0f }
    /** Kecepatan panen dibanding memetik semak; 0 = bukan penghasil makanan. */
    val panen get() = when (this) { KEBUN -> 1f; SAWAH -> 1.4f; PETERNAKAN -> 1.8f; else -> 0f }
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
    var antrean = 0
        internal set
    /** Sisa makanan di ladang. */
    var isi = jenis.isi
        internal set
    var sedangDiisi = false
        internal set
    var kemajuanIsi = 0f
        internal set
    val kosong get() = jenis.panen > 0f && isi <= 0
    /** Ada warga yang sedang mengurus isi ulang pada bingkai ini. */
    internal var diurus = false
    var lamaLatih = 0f
        internal set
    val latihan get() = Latihan.values().firstOrNull { it.tempat == jenis }
}

/** Unit yang gugur, tampak sebentar lalu hilang. */
class Jenazah(val x: Float, val y: Float, val pihak: Int, val arah: Int) {
    var sisa = Permainan.DETIK_JENAZAH
        internal set
}

class Warga(var x: Float, var y: Float, val prajurit: Boolean = false, val pihak: Int = PEMAIN) {
    val nyawaPenuh get() = if (prajurit) 60 else 25
    val daya get() = if (prajurit) 8 else 2
    var nyawa = nyawaPenuh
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

/** Keadaan permainan di satu wilayah. Semua koordinat dalam satuan petak. */
class Permainan(val peta: Peta, jumlahWarga: Int = 6, modalKayu: Int = 100, modalMakanan: Int = 100) {
    private val pencari = Jalur(peta)

    private val unit = ArrayList<Warga>()
    /** Semua unit milik pemain: warga dan prajurit. */
    val warga: List<Warga> get() = unit

    private fun unitAwal(jumlahWarga: Int) = peta.kerajaan.first().let { kota ->
        val x = kota.x.toInt()
        val y = kota.y.toInt() + 2
        val nomor = pencari.nomorDaratan(y * peta.lebar + x)
        pencari.tujuanSekitar(x, y, nomor, jumlahWarga)
            .map { Warga(it % peta.lebar + 0.5f, it / peta.lebar + 0.5f) }
    }

    private val lawan = ArrayList<Warga>(peta.kerajaan.drop(1).flatMap { kota ->
        val x = kota.x.toInt()
        val y = kota.y.toInt() + 2
        pencari.tujuanSekitar(x, y, pencari.nomorDaratan(y * peta.lebar + x), WARGA_LAWAN + PRAJURIT_LAWAN)
            .mapIndexed { i, t -> Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, i >= WARGA_LAWAN, MUSUH) }
    })
    /** Unit kerajaan lawan: tidak bisa diperintah; hanya bertahan. */
    val musuh: List<Warga> get() = lawan

    private val gedungLawan: List<Bangunan> = peta.kerajaan.drop(1).flatMap { k ->
        val nama = k.nama.lowercase()
        peta.benda.filter { it.gambar.startsWith("candi_$nama") || it.gambar.startsWith("rumah_$nama") }.map {
            val jenis = if (it.gambar.startsWith("candi")) JenisBangunan.CANDI else JenisBangunan.RUMAH
            Bangunan(jenis, it.x, it.y, MUSUH, it.setengahX, it.setengahY, it.gambar)
        }
    }
    /** Bangunan lawan, termasuk yang sudah runtuh. */
    val bangunanMusuh: List<Bangunan> get() = gedungLawan

    private val gugur = ArrayList<Jenazah>()
    val jenazah: List<Jenazah> get() = gugur

    private val stok = IntArray(Sumber.values().size).also {
        it[Sumber.KAYU.ordinal] = modalKayu
        it[Sumber.MAKANAN.ordinal] = modalMakanan
    }
    fun stok(s: Sumber) = if (sumberTakTerbatas) STOK_CHEAT else stok[s.ordinal]

    /** Cheat: semua biaya tidak memotong stok. */
    var sumberTakTerbatas = false
    /** Cheat: bangunan tanpa biaya. */
    var bangunGratis = false

    private fun bayar(s: Sumber, n: Int) { if (!sumberTakTerbatas) stok[s.ordinal] -= n }

    /** Cheat: munculkan unit di dekat candi tanpa biaya dan batas rumah. Mengembalikan jumlahnya. */
    fun tambahPasukan(prajurit: Boolean, jumlah: Int): Int {
        val n = minOf(jumlah, UNIT_CHEAT_MAKS - unit.size)
        if (n <= 0) return 0
        val x = candi.x
        val y = candi.y + 2
        val dipakai = (unit + lawan).mapTo(HashSet()) { petak(it) }
        val petakKosong = pencari.tujuanSekitar(x, y, pencari.nomorDaratan(y * peta.lebar + x), n + dipakai.size)
            .filter { it !in dipakai }.take(n)
        for (t in petakKosong) unit.add(Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, prajurit))
        return petakKosong.size
    }

    private val gedung = ArrayList<Bangunan>()
    /** Candi (selalu pertama) dan bangunan yang didirikan pemain. */
    val bangunan: List<Bangunan> get() = gedung
    val candi: Bangunan

    init {
        val b = peta.benda.first { it.gambar == "candi_${peta.kerajaan.first().nama.lowercase()}" }
        candi = Bangunan(JenisBangunan.CANDI, b.x, b.y)
        gedung.add(candi)
        unit.addAll(unitAwal(jumlahWarga))
    }

    val adaKegiatan get() = unit.any { it.berjalan || it.tugas != null || it.proyek != null || it.bertempur } ||
        lawan.any { it.berjalan || it.bertempur } || gugur.isNotEmpty() || gedung.any { it.antrean > 0 }

    private val Warga.bertempur get() = incaran != null || incaranGedung != null

    /** Ibu kota menampung [KAPASITAS_AWAL]; tiap rumah yang selesai menambah. */
    val kapasitas get() = minOf(
        KAPASITAS_MAKS,
        KAPASITAS_AWAL + gedung.count { it.jenis == JenisBangunan.RUMAH && it.selesai } * PER_RUMAH,
    )
    val penduduknya get() = unit.size

    val jumlahTerpilih get() = warga.count { it.terpilih }
    val adaYangBerjalan get() = warga.any { it.berjalan }

    /** Pilih hanya warga ini. */
    fun pilih(w: Warga) { warga.forEach { it.terpilih = it === w } }

    /** Pilih semua warga yang memenuhi syarat (mis. berada di dalam kotak pada layar). */
    fun pilihYang(syarat: (Warga) -> Boolean) { warga.forEach { it.terpilih = syarat(it) } }

    fun pilihSemua() { warga.forEach { it.terpilih = true } }

    fun batalPilih() { warga.forEach { it.terpilih = false } }

    /** Pilih semua warga di dalam kotak; urutan sudut bebas. */
    fun pilihKotak(x1: Float, y1: Float, x2: Float, y2: Float) {
        warga.forEach { it.terpilih = it.x in minOf(x1, x2)..maxOf(x1, x2) && it.y in minOf(y1, y2)..maxOf(y1, y2) }
    }

    fun bangunanDi(x: Int, y: Int): Bangunan? = gedung.firstOrNull { it.menempati(x, y) }

    fun bangunanMusuhDi(x: Int, y: Int): Bangunan? = gedungLawan.firstOrNull { !it.runtuh && it.menempati(x, y) }

    private fun Bangunan.menempati(tx: Int, ty: Int) = abs(tx - x) <= setengahX && abs(ty - y) <= setengahY

    /** Petak tempat bangunan harus lapang: tanah datar, tanpa sumber, unit, atau menempel bangunan lain. */
    fun bisaBangun(jenis: JenisBangunan, x: Int, y: Int): Boolean {
        val r = jenis.setengah
        for (dy in -r - 1..r + 1) for (dx in -r - 1..r + 1) {
            val tx = x + dx
            val ty = y + dy
            if (peta.adaBangunan(tx, ty)) return false
            if (abs(dx) > r || abs(dy) > r) continue
            val m = peta.medan(tx, ty)
            if (m != Medan.DATARAN && m != Medan.PANTAI || !peta.bisaDilalui(tx, ty)) return false
        }
        fun menempati(w: Warga) = abs(floor(w.x).toInt() - x) <= r && abs(floor(w.y).toInt() - y) <= r
        return unit.none(::menempati) && lawan.none(::menempati)
    }

    /** null bila [jenis] bisa dibayar dan ada warga terpilih; selain itu alasannya. */
    fun alasanTidakBisaBangun(jenis: JenisBangunan): String? = when {
        unit.none { it.terpilih && !it.prajurit } -> "Pilih warga dulu"
        bangunGratis -> null
        stok(Sumber.KAYU) < jenis.kayu -> "Kayu kurang (perlu ${jenis.kayu})"
        stok(Sumber.BATU) < jenis.batu -> "Batu kurang (perlu ${jenis.batu})"
        else -> null
    }

    /** Letakkan fondasi dan kirim warga terpilih membangunnya. */
    fun bangun(jenis: JenisBangunan, x: Int, y: Int): Bangunan? {
        if (jenis == JenisBangunan.CANDI || alasanTidakBisaBangun(jenis) != null || !bisaBangun(jenis, x, y)) return null
        if (!bangunGratis) {
            bayar(Sumber.KAYU, jenis.kayu)
            bayar(Sumber.BATU, jenis.batu)
        }
        val b = Bangunan(jenis, x, y).also { it.kemajuan = 0f }
        dirikan(b)
        alihkanJalur()
        lanjutkanBangun(b)
        return b
    }

    private fun dirikan(b: Bangunan) {
        gedung.add(b)
        tempati(b)
        pencari.hitungDaratan()
    }

    private fun tempati(b: Bangunan) {
        if (b.jenis.panen > 0f) peta.tandaiLahan(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
        else peta.tutup(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
    }

    /** Jalur yang kini terhalang bangunan baru dicari ulang. */
    private fun alihkanJalur() {
        for (w in unit + lawan) {
            if (w.jalur.all { (x, y) -> peta.bisaDilalui(x.toInt(), y.toInt()) }) continue
            val (x, y) = w.jalur.last()
            val t = pencari.tujuanSekitar(x.toInt(), y.toInt(), pencari.nomorDaratan(petak(w)), 1).firstOrNull()
            if (t == null) w.jalur.clear() else tuju(w, t)
        }
    }

    /** Suruh warga terpilih (bukan prajurit) membantu mendirikan [b]. */
    fun lanjutkanBangun(b: Bangunan): Int {
        if (b.selesai) return 0
        var berangkat = 0
        for (w in unit) if (w.terpilih && !w.prajurit) {
            w.berhenti()
            w.proyek = b
            w.jalur.clear()
            val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY)
            if (t == null) w.proyek = null else { tuju(w, t); berangkat++ }
        }
        return berangkat
    }

    private fun Warga.berhenti() {
        tugas = null
        proyek = null
        ladang = null
        bekerja = false
        membangun = false
        lamaTaruh = 0f
        lepasIncaran()
    }

    /** Suruh warga terpilih menggarap [b]. Mengembalikan jumlah yang berangkat. */
    fun garap(b: Bangunan): Int {
        if (!b.selesai || b.jenis.panen <= 0f) return 0
        var berangkat = 0
        for (w in unit) if (w.terpilih && !w.prajurit) {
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
        val dipakai = unit.filter { it !== w && it.ladang === b }.map { o ->
            val t = o.jalur.lastOrNull()
            if (t == null) petak(o) else t.second.toInt() * peta.lebar + t.first.toInt()
        }
        var terbaik = b.y * peta.lebar + b.x
        var nilai = Float.MAX_VALUE
        for (dy in -b.setengahY..b.setengahY) for (dx in -b.setengahX..b.setengahX) {
            // Sudut belakang peternakan ditempati teduhan.
            if (b.jenis == JenisBangunan.PETERNAKAN && dx < 0 && dy < 0) continue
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
        menyerang = false
        lamaSerang = 0f
        petakKejar = -1
        tunda = 0f
    }

    /** Suruh warga terpilih menyerang unit lawan. Mengembalikan jumlah yang berangkat. */
    fun serang(sasaran: Warga): Int = if (sasaran.pihak == PEMAIN) 0 else perintahSerang { it.incaran = sasaran }

    /** Suruh warga terpilih menyerang bangunan lawan. */
    fun serang(sasaran: Bangunan): Int =
        if (sasaran.pihak == PEMAIN || sasaran.runtuh) 0 else perintahSerang { it.incaranGedung = sasaran }

    private inline fun perintahSerang(atur: (Warga) -> Unit): Int {
        var berangkat = 0
        for (w in unit) if (w.terpilih) {
            w.berhenti()
            w.jalur.clear()
            atur(w)
            berangkat++
        }
        return berangkat
    }

    /** null bila [b] bisa melatih satu lagi; selain itu alasannya. */
    fun alasanTidakBisaLatih(b: Bangunan): String? {
        val l = b.latihan ?: return "Tidak bisa melatih di sini"
        return when {
            !b.selesai -> "Belum selesai dibangun"
            b.antrean >= ANTREAN_MAKS -> "Antrean penuh"
            unit.size + gedung.sumOf { it.antrean } >= kapasitas -> "Penduduk penuh, bangun rumah"
            stok(Sumber.MAKANAN) < l.makanan -> "Makanan kurang (perlu ${l.makanan})"
            stok(Sumber.EMAS) < l.emas -> "Emas kurang (perlu ${l.emas})"
            else -> null
        }
    }

    fun latih(b: Bangunan): Boolean {
        if (alasanTidakBisaLatih(b) != null) return false
        val l = b.latihan!!
        bayar(Sumber.MAKANAN, l.makanan)
        bayar(Sumber.EMAS, l.emas)
        b.antrean++
        return true
    }

    private fun majukanLatihan(detik: Float) {
        for (b in gedung) {
            val l = b.latihan ?: continue
            if (b.antrean == 0) continue
            b.lamaLatih = minOf(l.lama, b.lamaLatih + detik)
            if (b.lamaLatih < l.lama) continue
            val t = petakKeluar(b) ?: continue // terkepung: tunggu
            unit.add(Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, l == Latihan.PRAJURIT))
            b.antrean--
            b.lamaLatih = 0f
        }
    }

    /** Petak kosong di sekeliling bangunan, sisi depan diutamakan. */
    private fun petakKeluar(b: Bangunan): Int? {
        val dipakai = (unit + lawan).mapTo(HashSet()) { petak(it) }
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
    fun kumpulkan(x: Int, y: Int): Int {
        val jenis = peta.sumberDi(x, y) ?: return 0
        var berangkat = 0
        for (w in warga.filter { it.terpilih && !it.prajurit }) {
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

    private fun petak(w: Warga) = floor(w.y).toInt() * peta.lebar + floor(w.x).toInt()

    private fun tuju(w: Warga, t: Int) {
        val awal = petak(w)
        w.jalur.clear()
        // Lewati pusat petak sendiri dulu agar tidak memotong sudut.
        for (p in listOf(awal) + pencari.cari(awal, t))
            w.jalur.add(p % peta.lebar + 0.5f to p / peta.lebar + 0.5f)
    }

    /**
     * Petak kosong di sekeliling persegi panjang berpusat (x, y) berjari [rx], [ry] yang bisa
     * dicapai [w], terdekat dulu.
     */
    private fun tempatBerdiri(
        w: Warga, x: Int, y: Int, rx: Int, ry: Int, tambahan: (Int, Int) -> Float = { _, _ -> 0f },
    ): Int? {
        val nomor = pencari.nomorDaratan(petak(w))
        val dipakai = HashSet<Int>()
        for (daftar in arrayOf(unit, lawan)) for (o in daftar) if (o !== w) {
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
        val tujuan = gedung
            .filter { it.selesai && (it.jenis == JenisBangunan.CANDI || it.jenis == JenisBangunan.LUMBUNG) }
            .sortedBy { hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) }
        for (b in tujuan) {
            val r = b.setengahX
            val t = tempatBerdiri(w, b.x, b.y, r, b.setengahY) { dx, _ -> if (dx == r + 1) 0f else 6f } ?: continue
            w.depot = b
            tuju(w, t)
            return
        }
        w.tugas = null
    }

    private fun dirikanOleh(w: Warga, detik: Float) {
        val b = w.proyek ?: return
        if (b.selesai) {
            w.proyek = null
            w.membangun = false
            if (b.jenis.panen > 0f) mulaiGarap(w, b)
            return
        }
        if (!bersebelahan(w, b)) {
            val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY)
            if (t == null) w.proyek = null else tuju(w, t)
            return
        }
        w.membangun = true
        w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
        w.lamaKerja += detik
        b.kemajuan = minOf(b.jenis.lamaBangun, b.kemajuan + detik)
        if (b.selesai) {
            w.proyek = null
            w.membangun = false
            // Pembangun kebun, sawah, atau peternakan langsung menggarapnya.
            if (b.jenis.panen > 0f) mulaiGarap(w, b)
        }
    }

    /** Langkah berikut untuk warga yang sedang diam tetapi punya tugas. */
    private fun kerjakan(w: Warga, detik: Float) {
        if (w.proyek != null) return dirikanOleh(w, detik)
        val jenis = w.tugas ?: return
        if (w.mengantar) {
            val d = w.depot
            if (d == null || !bersebelahan(w, d)) return antar(w)
            w.arah = arahKe(d.x + 0.5f - w.x, d.y + 0.5f - w.y)
            w.lamaTaruh += detik
            if (w.lamaTaruh < DETIK_TARUH) return
            w.lamaTaruh = 0f
            w.jenisMuatan?.let { stok[it.ordinal] += w.muatan }
            w.muatan = 0
            w.jenisMuatan = null
            w.mengantar = false
            val l = w.ladang
            if (l != null) keLadang(w, l) else datangi(w, jenis, w.sasaran)
            return
        }
        val l = w.ladang
        if (l != null) return panen(w, l, detik)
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
        w.lamaKerja += detik
        if ((w.lamaKerja / DETIK_PER_SATUAN).toInt() > sebelum && peta.ambil(x, y)) {
            w.jenisMuatan = jenis
            w.muatan++
            if (peta.sumberDi(x, y) == null) pencari.buka(w.sasaran)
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
        w.lamaKerja += detik
        if ((w.lamaKerja / per).toInt() > sebelum) {
            w.jenisMuatan = Sumber.MAKANAN
            w.muatan++
            b.isi--
            if (w.muatan >= MUATAN_MAKS) antar(w)
        }
    }

    /** Warga mengurus ladang yang habis; lamanya tidak bergantung pada jumlah warga. */
    private fun isiUlang(w: Warga, b: Bangunan, detik: Float) {
        w.bekerja = false
        w.membangun = true
        w.lamaKerja += detik
        b.sedangDiisi = true
        b.diurus = true
    }

    private fun majukanIsiUlang(detik: Float) {
        for (b in gedung) {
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
        for (g in gugur) g.sisa -= detik
        gugur.removeAll { it.sisa <= 0f }
        for (w in unit) maju(w, detik)
        for (w in lawan) maju(w, detik)
        unit.removeAll { it.nyawa <= 0 }
        lawan.removeAll { it.nyawa <= 0 }
        majukanLatihan(detik)
        majukanIsiUlang(detik)
        tumbuh(detik)
    }

    /** Majukan hanya tunas; dipakai layar saat tidak ada kegiatan lain. */
    fun tumbuh(detik: Float) {
        if (peta.tumbuhkan(detik, ::tanpaUnit)) {
            pencari.hitungDaratan()
            alihkanJalur()
        }
    }

    /** Tidak ada unit di petak itu dan sekelilingnya, supaya tidak ada yang terkurung. */
    private fun tanpaUnit(x: Int, y: Int): Boolean {
        fun dekat(w: Warga) = abs(floor(w.x).toInt() - x) <= 1 && abs(floor(w.y).toInt() - y) <= 1
        return unit.none(::dekat) && lawan.none(::dekat)
    }

    private fun maju(w: Warga, detik: Float) {
        if (w.nyawa <= 0) return
        if (!bertarung(w, detik)) {
            if (w.jalur.isEmpty()) {
                if (w.pihak == PEMAIN) kerjakan(w, detik)
                jaga(w)
                if (w.pihak == MUSUH && !w.bertempur) pulang(w)
            }
        }
        if (w.jalur.isNotEmpty()) { w.bekerja = false; w.membangun = false }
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
    }

    /** Kejar atau pukul sasaran. false bila [w] tidak punya sasaran. */
    private fun bertarung(w: Warga, detik: Float): Boolean {
        w.incaran?.let {
            val terlaluJauh = w.pihak == MUSUH && hypot(it.x - w.posX, it.y - w.posY) > JARAK_KEJAR
            if (it.nyawa <= 0 || terlaluJauh || pencari.nomorDaratan(petak(it)) != pencari.nomorDaratan(petak(w))) {
                w.incaran = null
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
            hypot(u.x - w.x, u.y - w.y) <= JANGKAUAN ||
                w.jalur.isEmpty() && bersebelahan(w, floor(u.x).toInt(), floor(u.y).toInt(), 0, 0)
        } else bersebelahan(w, g!!)
        if (dekat) {
            w.jalur.clear()
            w.petakKejar = -1
            w.menyerang = true
            w.arah = if (u != null) arahKe(u.x - w.x, u.y - w.y) else arahKe(g!!.x + 0.5f - w.x, g.y + 0.5f - w.y)
            w.lamaSerang += detik
            if (w.lamaSerang >= JEDA_SERANG) {
                w.lamaSerang -= JEDA_SERANG
                if (u != null) lukai(u, w) else gempur(g!!, w)
            }
            return true
        }
        w.menyerang = false
        w.lamaSerang = 0f
        w.tunda -= detik
        val x = if (u != null) floor(u.x).toInt() else g!!.x
        val y = if (u != null) floor(u.y).toInt() else g!!.y
        val sasaran = y * peta.lebar + x
        if ((w.jalur.isEmpty() || sasaran != w.petakKejar) && w.tunda <= 0f) {
            val t = tempatBerdiri(w, x, y, g?.setengahX ?: 0, g?.setengahY ?: 0)
            if (t == null) w.tunda = 0.5f else { w.petakKejar = sasaran; tuju(w, t) }
        }
        return true
    }

    private fun lukai(korban: Warga, penyerang: Warga) {
        if (korban.nyawa <= 0) return
        korban.nyawa -= penyerang.daya
        if (korban.nyawa <= 0) {
            korban.jalur.clear()
            gugur.add(Jenazah(korban.x, korban.y, korban.pihak, korban.arah))
            return
        }
        // Balas: lawan selalu; unit pemain hanya bila tidak sedang diperintah mengerjakan hal lain.
        val bebas = !korban.berjalan && (korban.prajurit || korban.tugas == null && korban.proyek == null)
        if (korban.incaran == null && (korban.pihak == MUSUH || bebas)) korban.incaran = penyerang
        if (korban.pihak == MUSUH) panggil(korban.x, korban.y, penyerang)
    }

    private fun gempur(b: Bangunan, penyerang: Warga) {
        if (b.runtuh) return
        b.nyawa = maxOf(0, b.nyawa - penyerang.daya)
        panggil(b.x + 0.5f, b.y + 0.5f, penyerang)
        if (b.runtuh) runtuhkan(b)
    }

    private fun runtuhkan(b: Bangunan) {
        peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
        pencari.hitungDaratan()
    }

    /** Prajurit lawan di sekitar (x, y) datang membantu. */
    private fun panggil(x: Float, y: Float, penyerang: Warga) {
        for (o in lawan) if (o.prajurit && o.nyawa > 0 && o.incaran == null && hypot(o.x - x, o.y - y) <= JARAK_BANTU) {
            o.incaran = penyerang
            o.jalur.clear()
        }
    }

    /** Prajurit yang menganggur menyerang lawan terdekat; prajurit lawan didahulukan. */
    private fun jaga(w: Warga) {
        if (!w.prajurit || w.bertempur || w.tugas != null || w.proyek != null) return
        var pilihan: Warga? = null
        var nilai = Float.MAX_VALUE
        for (o in if (w.pihak == PEMAIN) lawan else unit) {
            val jarak = hypot(o.x - w.x, o.y - w.y)
            if (o.nyawa <= 0 || jarak > JARAK_JAGA) continue
            val n = if (o.prajurit) jarak else jarak + JARAK_JAGA
            if (n < nilai) { nilai = n; pilihan = o }
        }
        w.incaran = pilihan
    }

    private fun pulang(w: Warga) {
        if (hypot(w.posX - w.x, w.posY - w.y) < 0.8f) return
        val t = floor(w.posY).toInt() * peta.lebar + floor(w.posX).toInt()
        if (pencari.nomorDaratan(t) == pencari.nomorDaratan(petak(w))) tuju(w, t)
    }

    /** Hanya untuk uji. */
    internal fun tambah(w: Warga) {
        if (w.pihak == PEMAIN) unit.add(w) else lawan.add(w)
    }

    private fun laju(w: Warga) = when (peta.medan(w.x.toInt(), w.y.toInt())) {
        Medan.SUNGAI -> 0.8f
        Medan.HUTAN -> 1.3f
        else -> 1.8f
    }

    /** Seluruh keadaan permainan pemain, untuk saat aplikasi dihentikan sistem. */
    fun simpan(): FloatArray {
        val data = mutableListOf<Float>()
        fun tulis(vararg nilai: Number) = nilai.forEach { data.add(it.toFloat()) }
        stok.forEach { tulis(it) }
        tulis(if (sumberTakTerbatas) 1 else 0, if (bangunGratis) 1 else 0)
        tulis(gedung.size)
        for (b in gedung) tulis(b.jenis.ordinal, b.x, b.y, b.kemajuan, b.antrean, b.lamaLatih, b.isi, if (b.sedangDiisi) 1 else 0, b.kemajuanIsi)
        tulis(unit.size)
        for (w in unit) tulis(
            if (w.prajurit) 1 else 0, w.x, w.y, w.muatan, w.jenisMuatan?.ordinal ?: -1,
            w.tugas?.ordinal ?: -1, w.sasaran, if (w.mengantar) 1 else 0,
            w.proyek?.let { gedung.indexOf(it) } ?: -1, w.depot?.let { gedung.indexOf(it) } ?: -1,
            w.nyawa, lawan.indexOf(w.incaran), gedungLawan.indexOf(w.incaranGedung),
            w.ladang?.let { gedung.indexOf(it) } ?: -1,
        )
        for (b in gedungLawan) tulis(b.nyawa)
        tulis(lawan.size)
        for (w in lawan) tulis(if (w.prajurit) 1 else 0, w.x, w.y, w.nyawa, w.posX, w.posY, unit.indexOf(w.incaran))
        for ((p, n) in peta.perubahan()) tulis(p, n)
        return data.toFloatArray()
    }

    /** Hanya untuk permainan yang baru dibuat. */
    fun pulihkan(data: FloatArray) {
        var i = stok.size + 2
        if (data.size <= i) return
        val jumlahGedung = data[i++].toInt()
        val awalGedung = i
        i += jumlahGedung * PER_BANGUNAN
        if (jumlahGedung < 1 || data.size <= i) return
        val jumlahUnit = data[i++].toInt()
        val awalUnit = i
        i += jumlahUnit * PER_WARGA
        if (jumlahUnit < 0) return
        val awalRuntuh = i
        i += gedungLawan.size
        if (data.size <= i) return
        val jumlahLawan = data[i++].toInt()
        val awalLawan = i
        i += jumlahLawan * PER_LAWAN
        if (jumlahLawan < 0 || data.size < i || (data.size - i) % 2 != 0) return

        for (j in i until data.size step 2) peta.aturSisa(data[j].toInt(), data[j + 1].toInt())
        for (k in stok.indices) stok[k] = data[k].toInt()
        sumberTakTerbatas = data[stok.size] == 1f
        bangunGratis = data[stok.size + 1] == 1f
        for (k in 0 until jumlahGedung) {
            var j = awalGedung + k * PER_BANGUNAN
            val jenis = JenisBangunan.values()[data[j++].toInt()]
            val x = data[j++].toInt()
            val y = data[j++].toInt()
            val b = if (k == 0) candi else Bangunan(jenis, x, y).also {
                gedung.add(it)
                tempati(it)
            }
            b.kemajuan = data[j++]
            b.antrean = data[j++].toInt()
            b.lamaLatih = data[j++]
            b.isi = data[j++].toInt()
            b.sedangDiisi = data[j++] == 1f
            b.kemajuanIsi = data[j]
        }
        for ((k, b) in gedungLawan.withIndex()) {
            b.nyawa = data[awalRuntuh + k].toInt()
            if (b.runtuh) peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
        }
        pencari.hitungDaratan()
        val sumber = Sumber.values()
        unit.clear()
        for (k in 0 until jumlahUnit) {
            var j = awalUnit + k * PER_WARGA
            val prajurit = data[j++] == 1f
            val w = Warga(data[j++], data[j++], prajurit)
            w.muatan = data[j++].toInt()
            w.jenisMuatan = sumber.getOrNull(data[j++].toInt())
            w.tugas = sumber.getOrNull(data[j++].toInt())
            w.sasaran = data[j++].toInt()
            w.mengantar = data[j++] == 1f
            w.proyek = gedung.getOrNull(data[j++].toInt())
            w.depot = gedung.getOrNull(data[j++].toInt())
            w.nyawa = data[j].toInt()
            w.ladang = gedung.getOrNull(data[awalUnit + k * PER_WARGA + PER_WARGA - 1].toInt())
            unit.add(w)
        }
        lawan.clear()
        for (k in 0 until jumlahLawan) {
            var j = awalLawan + k * PER_LAWAN
            val prajurit = data[j++] == 1f
            val w = Warga(data[j++], data[j++], prajurit, MUSUH)
            w.nyawa = data[j++].toInt()
            w.posX = data[j++]
            w.posY = data[j++]
            w.incaran = unit.getOrNull(data[j].toInt())
            lawan.add(w)
        }
        for ((k, w) in unit.withIndex()) {
            val j = awalUnit + k * PER_WARGA + PER_WARGA - 3
            w.incaran = lawan.getOrNull(data[j].toInt())
            w.incaranGedung = gedungLawan.getOrNull(data[j + 1].toInt())
        }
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
        private const val PER_WARGA = 14
        private const val PER_LAWAN = 7
        const val WARGA_LAWAN = 5
        const val PRAJURIT_LAWAN = 4
        const val JEDA_SERANG = 1f
        const val DETIK_JENAZAH = 8f
        private const val JANGKAUAN = 1.5f
        private const val JARAK_JAGA = 5f
        private const val JARAK_BANTU = 8f
        private const val JARAK_KEJAR = 14f
        private const val PER_BANGUNAN = 9
    }
}
