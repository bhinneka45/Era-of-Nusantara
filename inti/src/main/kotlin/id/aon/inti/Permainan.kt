package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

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

    /** Puing di petak (x, y) atau tepat di sebelahnya, yang paling dekat. */
    fun puingDekat(x: Int, y: Int): Pair<Int, Int>? = petakPuing().map { it % peta.lebar to it / peta.lebar }
        .filter { (px, py) -> abs(px - x) <= 1 && abs(py - y) <= 1 }
        .minByOrNull { (px, py) -> abs(px - x) + abs(py - y) }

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
        // Jejak warga pengangkut hasil dan pekerja, bahan tukang memilih jalan baru.
        for (s in berpenghuni) for (w in s.unit) if (!w.pegawai && !w.prajurit) {
            val p = petak(w)
            if (p == w.petakJejak) continue
            if (w.petakJejak >= 0) kota.injak(s.nomor, p)
            w.petakJejak = p
        }
        kota.telaahJejak(berpenghuni, detik)
        segarkanHarga()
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
    fun puingPindah(): List<Pair<Int, Int>> = if (saya.gedung.none { it.puingDi >= 0 && !it.selesai && !it.runtuh }) emptyList()
    else saya.gedung.filter { it.puingDi >= 0 && !it.selesai && !it.runtuh }
        .map { it.puingDi % peta.lebar to it.puingDi / peta.lebar }
        .filter { (x, y) -> saya.gedung.none { !it.runtuh && it.menempati(x, y) } }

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

    /** Pasar hanya melayani di siang hari. */
    val pasarBuka get() = adaPasar && !malam

    /** Pengali harga tiap sumber: naik bila sering dibeli, turun bila sering dijual, lalu kembali tiap hari. */
    internal val hargaPasar = FloatArray(Sumber.values().size) { 1f }
    internal var hariPasar = 0

    /** Emas yang didapat dari menjual satu paket [jenis] saat ini. */
    fun hargaJual(jenis: Sumber) = (JUAL_PASAR * hargaPasar[jenis.ordinal]).roundToInt()
    /** Emas untuk membeli satu paket [jenis] saat ini. */
    fun hargaBeli(jenis: Sumber) = (BELI_PASAR * hargaPasar[jenis.ordinal]).roundToInt()

    /** Jual satu paket [jenis] menjadi emas. */
    fun jual(jenis: Sumber): Boolean {
        if (!pasarBuka || jenis == Sumber.EMAS || stok(jenis) < PAKET_PASAR) return false
        saya.stok[Sumber.EMAS.ordinal] += hargaJual(jenis)
        bayar(saya, jenis, PAKET_PASAR)
        geserHarga(jenis, -TURUN_HARGA)
        return true
    }

    /** Beli satu paket [jenis] dengan emas. */
    fun beli(jenis: Sumber): Boolean {
        if (!pasarBuka || jenis == Sumber.EMAS || stok(Sumber.EMAS) < hargaBeli(jenis)) return false
        bayar(saya, Sumber.EMAS, hargaBeli(jenis))
        saya.stok[jenis.ordinal] += PAKET_PASAR
        geserHarga(jenis, NAIK_HARGA)
        return true
    }

    private fun geserHarga(jenis: Sumber, d: Float) {
        hargaPasar[jenis.ordinal] = (hargaPasar[jenis.ordinal] + d).coerceIn(HARGA_TERENDAH, HARGA_TERTINGGI)
    }

    /** Pergantian hari: harga mendekati wajar lagi, dengan naik turun kecil. */
    internal fun segarkanHarga() {
        if (hari == hariPasar) return
        hariPasar = hari
        for (i in hargaPasar.indices) {
            val goyang = kotlin.random.Random(hari * 31 + i).nextFloat() * 0.3f - 0.15f
            hargaPasar[i] = (1f + (hargaPasar[i] - 1f) * 0.6f + goyang).coerceIn(HARGA_TERENDAH, HARGA_TERTINGGI)
        }
    }

    /** Hanya untuk uji: semua jalan yang direncanakan langsung jadi. */
    internal fun selesaikanJalan() {
        kota.majukan(berpenghuni, 0f, malam, petang)
        for (s in berpenghuni) while (true) kota.aspal(kota.petakJalanBerikut(s) ?: break)
        for (s in berpenghuni) while (true) kota.bongkar(kota.petakJalanUsang(s, berpenghuni) ?: break)
        for (s in berpenghuni) while (true) kota.bangunSumur(kota.rencanaSumur(s) ?: break)
        kota.majukan(berpenghuni, 0f, malam, petang)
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
        private const val TURUN_HARGA = 0.08f
        private const val NAIK_HARGA = 0.1f
        const val HARGA_TERENDAH = 0.5f
        const val HARGA_TERTINGGI = 1.7f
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
        internal const val TANDA_JALUR = -6f
        internal const val TANDA_HARGA = -7f
        /** Titik kumpul barak: nilainya TANDA_KUMPUL dikurangi nomor bangunan pemain. */
        internal const val TANDA_KUMPUL = -1000f
        internal const val TANDA_PUING = -100000f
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
