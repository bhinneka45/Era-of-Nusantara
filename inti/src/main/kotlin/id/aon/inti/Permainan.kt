package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Keadaan satu permainan. Semua koordinat dalam satuan petak.
 *
 * Hasil hitungannya hanya bergantung pada [susunan], perintah, dan langkah [perbarui], supaya tiap HP
 * yang bermain bersama mendapat keadaan yang sama persis. [sudut] dan yang terpilih hanya untuk layar.
 */
class Permainan(
    val peta: Peta,
    val susunan: Susunan,
    jumlahWarga: Int = 6,
    modalKayu: Int = 100,
    modalMakanan: Int = 100,
) {
    /**
     * Dua kerajaan saja: [pilihan] = nomor kerajaan pemain di peta, satunya menjadi lawan.
     * [cerdas] = lawan dijalankan komputer; bila tidak, ia hanya bertahan.
     */
    constructor(
        peta: Peta, jumlahWarga: Int = 6, modalKayu: Int = 100, modalMakanan: Int = 100,
        pilihan: Int = 0, cerdas: Boolean = false, kesulitan: Kesulitan = Kesulitan.SEDANG, bantuOtomatis: Boolean = false,
    ) : this(peta, Susunan.berdua(peta, pilihan, cerdas, kesulitan, bantuOtomatis), jumlahWarga, modalKayu, modalMakanan)

    /** Tidak dimainkan dari HP ini, hanya ditonton. */
    val penonton = susunan.saya !in susunan.peserta.indices
    /** Pihak yang ditampilkan di layar ini; penonton boleh menggantinya. */
    var sudut = if (penonton) 0 else susunan.saya

    internal val daratan = Daratan(peta)
    internal val ruang = RuangJalur(peta.lebar * peta.tinggi)
    /** Pencari jalur tiap pihak: gerbang hanya terbuka untuk pemiliknya. */
    internal val pencari: List<Jalur>
    internal val pihak: List<Pihak>
    internal val saya get() = pihak[sudut]
    internal var idBerikut = 1
    internal val kisi = Kisi(peta)
    internal val kerapatan = Kerapatan(peta)
    internal val pertahanan = Pertahanan(this)
    internal val perairan = Perairan(peta, ruang)
    internal val pelayaran = Pelayaran(this)
    internal val acakPintu = Acak(17)

    internal val kota: Kota
    val insan: List<Insan> get() = kota.insan
    val obor: List<Obor> get() = kota.obor
    val sumur: List<Sumur> get() = kota.sumur
    val jalanTanah: Set<Int> get() = kota.jalan
    /** Jaringan jalan saat ini, untuk digambar. */
    fun potretJalan() = kota.potret(pihak)

    internal val daftarVasal = LinkedHashMap<String, StatusKampung>()

    init {
        // Kota yang tidak ikut bermain dikosongkan.
        val ikut = susunan.peserta.mapTo(HashSet()) { it.kerajaan }
        for (k in peta.kerajaan) if (k.kode !in ikut) for (b in peta.benda.filter { milik(it, k) }) {
            peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
            peta.singkirkan(b)
        }
        for (a in peta.alun) if (a.kode !in ikut) peta.singkirkanAlun(a.kode)
        pihak = susunan.peserta.mapIndexed { i, o ->
            val k = peta.kerajaan.firstOrNull { it.kode == o.kerajaan }
            Pihak(i, requireNotNull(k) { "Kerajaan ${o.kerajaan} tidak ada di peta" }, o.kendali, o.kesulitan)
        }
        daratan.hitung()
        perairan.hitung()
        pencari = pihak.map { Jalur(peta, it.nomor, daratan, ruang) }
        kota = Kota(peta, pencari, daratan)
        for (s in pihak) {
            // Bangunan pusat lebih dulu, lalu rumah yang sudah berdiri sejak awal.
            for (b in peta.benda.filter { milik(it, s.kerajaan) }.sortedBy { !it.gambar.startsWith("candi") }) {
                val jenis = if (b.gambar.startsWith("candi")) JenisBangunan.CANDI else JenisBangunan.RUMAH
                daftarkan(Bangunan(jenis, b.x, b.y, s.nomor, b.setengahX, b.setengahY, b.gambar))
            }
            val penjaga = s.kendali == Kendali.PENJAGA
            val x = s.kerajaan.x.toInt()
            val y = s.kerajaan.y.toInt() + 2
            val banyak = if (penjaga) WARGA_LAWAN + PRAJURIT_LAWAN else jumlahWarga
            pencari[s.nomor].tujuanSekitar(x, y, pencari[s.nomor].nomorDaratan(y * peta.lebar + x), banyak).forEachIndexed { i, t ->
                daftarkan(Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, prajurit = penjaga && i >= WARGA_LAWAN, pihak = s.nomor))
            }
            s.stok[Sumber.KAYU.ordinal] = modalKayu
            s.stok[Sumber.MAKANAN.ordinal] = modalMakanan
        }
        for (s in pihak) aturKomputer(s)
        for (s in pihak) if (s.manusia) s.kabut = Kabut(peta.lebar, peta.tinggi)
        segarkanKabut()
    }

    internal fun milik(b: Benda, k: Kerajaan) = b.gambar == "candi_${k.kode}" || b.gambar.startsWith("rumah_${k.kode}_")

    internal fun aturKomputer(s: Pihak) {
        s.komputer = if (s.kendali == Kendali.KOMPUTER) Komputer(this, s) else null
    }

    /** Orang baru masuk permainan: mendapat nomor, sifat kerajaan, dan tingkat zamannya, dengan nyawa penuh. */
    internal fun daftarkan(w: Warga) {
        val s = pihak[w.pihak]
        w.id = idBerikut++
        val biasa = w.nyawaPenuh
        w.sifat = s.kelebihan
        w.tingkat = s.zaman.ordinal
        w.nyawa += w.nyawaPenuh - biasa
        s.unit.add(w)
        if (kisi.segar) kisi.tambah(w)
    }

    internal fun daftarkan(b: Bangunan) {
        val s = pihak[b.pihak]
        b.id = idBerikut++
        val biasa = b.nyawaPenuh
        b.nyawaPenuh = nyawaPenuh(b)
        b.nyawa += b.nyawaPenuh - biasa
        s.gedung.add(b)
    }

    internal fun nyawaPenuh(b: Bangunan) = pihak[b.pihak].let { (b.jenis.nyawa * it.zaman.kokoh * it.kelebihan.nyawa(b.jenis)).roundToInt() }

    /** Semua orang di sekitar (x, y); jaraknya masih harus diperiksa. */
    internal inline fun sekitar(x: Float, y: Float, jari: Float, aksi: (Warga) -> Unit) {
        if (!kisi.segar) kisi.susun(pihak)
        kisi.sekitar(x, y, jari, aksi)
    }

    /** Orang kerajaan lain yang hidup, tampak, dan sejauh paling banyak [jari] dari (x, y). */
    internal inline fun lawanSekitar(nomor: Int, x: Float, y: Float, jari: Float, aksi: (Warga, Float) -> Unit) = sekitar(x, y, jari) { o ->
        if (o.pihak != nomor && o.nyawa > 0 && !o.tidur && o.dilihat(nomor) && !tersamar(o, nomor)) {
            val jarak = hypot(o.x - x, o.y - y)
            if (jarak <= jari) aksi(o, jarak)
        }
    }

    val banyakPihak get() = pihak.size
    fun kerajaanDari(nomor: Int) = pihak[nomor].kerajaan
    fun profil(nomor: Int) = pihak[nomor].profil
    fun kendali(nomor: Int) = pihak[nomor].kendali
    fun kesulitan(nomor: Int) = pihak[nomor].kesulitan
    /** Tingkat lawan pertama. */
    val kesulitan get() = (pihak.firstOrNull { it !== saya } ?: saya).kesulitan
    fun zaman(nomor: Int) = pihak[nomor].zaman
    /** Bangunan pusat kerajaan itu sudah roboh. */
    fun kalah(nomor: Int) = pihak[nomor].kalah
    fun warga(nomor: Int): List<Warga> = pihak[nomor].unit
    fun bangunan(nomor: Int): List<Bangunan> = pihak[nomor].gedung
    fun penduduk(nomor: Int) = pihak[nomor].penduduk

    /** Nama bangunan [b] menurut kerajaannya; bangunan pusat tidak selalu candi. */
    fun nama(b: Bangunan) = namaBangunan(b.jenis, b.pihak)
    fun namaBangunan(jenis: JenisBangunan, nomor: Int = sudut) =
        if (jenis == JenisBangunan.CANDI) pihak[nomor].profil?.pusat ?: jenis.nama else jenis.nama

    /**
     * Ganti yang memberi perintah, mis. komputer mengambil alih kerajaan pemain yang terputus, lalu
     * mengembalikannya. Semua HP harus memanggilnya di langkah yang sama.
     */
    fun ubahKendali(nomor: Int, kendali: Kendali, kesulitan: Kesulitan = pihak[nomor].kesulitan) {
        val s = pihak[nomor]
        s.kendali = kendali
        s.kesulitan = kesulitan
        aturKomputer(s)
        for (w in s.unit) {
            w.menyerbu = false
            w.mundur = false
            // Pos jaganya di dekat kota, bukan di tempat ia dilatih dulu.
            w.posX = s.candi.x + 0.5f
            w.posY = s.candi.y + s.candi.setengahY + 1.5f
        }
    }

    /** Kota [a] dan [b] sepulau, jadi bisa saling didatangi lewat darat. */
    internal fun sedaratan(a: Pihak, b: Pihak) = pulauKota(a) == pulauKota(b)

    /** Petak (x, y) bisa didatangi dari pusat kota [s] lewat darat. */
    internal fun sekota(s: Pihak, x: Int, y: Int) = peta.pulau(y * peta.lebar + x) == pulauKota(s)

    internal fun pulauKota(s: Pihak) = peta.pulau(s.kerajaan.y.toInt() * peta.lebar + s.kerajaan.x.toInt())

    /** Nomor pihak lain yang sepulau dengan pihak [nomor], termasuk yang sudah kalah. */
    fun lawanSedaratan(nomor: Int = sudut): List<Int> = pihak.filter { it.nomor != nomor && sedaratan(it, pihak[nomor]) }.map { it.nomor }

    /** Orang atau bangunan pihak [nomor] menurut nomor tetapnya. */
    internal fun wargaBerId(nomor: Int, id: Int) = pihak[nomor].unit.firstOrNull { it.id == id }
    internal fun bangunanBerId(nomor: Int, id: Int) = pihak[nomor].gedung.firstOrNull { it.id == id }

    val kerajaan get() = saya.kerajaan

    /** Semua unit milik pemain: warga dan prajurit. */
    val warga: List<Warga> get() = saya.unit
    /** Orang semua kerajaan lain: tidak bisa diperintah pemain. */
    val musuh: List<Warga> get() = pihak.filter { it !== saya }.flatMap { it.unit }
    /** Candi (selalu pertama) dan bangunan pemain, termasuk yang sudah runtuh. */
    val bangunan: List<Bangunan> get() = saya.gedung
    /** Bangunan lawan, termasuk yang sudah runtuh. */
    val bangunanMusuh: List<Bangunan> get() = pihak.filter { it !== saya }.flatMap { it.gedung }
    val candi get() = saya.candi

    /** Lama permainan berjalan, dalam detik. */
    var waktu = 0f
        internal set
    /** Nomor pihak yang menang: satu-satunya yang bangunan pusatnya masih berdiri. null = belum ada. */
    var hasil: Int? = null
        internal set
    /** Lebih dari nol sesaat setelah unit atau bangunan pemain diserang. */
    var diserang = 0f
        internal set
    /** Lebih dari nol selagi pemain diserang atau sedang menyerang (untuk musik perang). Hanya untuk layar ini. */
    var perang = 0f
        internal set

    internal val gugur = ArrayList<Jenazah>()
    val jenazah: List<Jenazah> get() = gugur
    internal val terbang = ArrayList<Panah>()
    /** Anak panah yang sedang melayang. */
    val panah: List<Panah> get() = terbang

    fun stok(s: Sumber) = punya(saya, s)

    val zaman get() = saya.zaman
    val zamanLawan get() = pihak.filter { it !== saya }.maxOfOrNull { it.zaman } ?: Zaman.WANUA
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

    /** Unit dan bangunan mengikuti zaman kerajaannya; nyawanya bertambah sebesar kenaikan. */
    internal fun samakanTingkat() {
        for (s in pihak) {
            for (w in s.unit) if (w.tingkat != s.zaman.ordinal) {
                val lama = w.nyawaPenuh
                w.tingkat = s.zaman.ordinal
                w.nyawa += w.nyawaPenuh - lama
            }
            for (b in s.gedung) {
                val penuh = nyawaPenuh(b)
                if (b.runtuh || b.nyawaPenuh == penuh) continue
                b.nyawa = maxOf(1, b.nyawa + penuh - b.nyawaPenuh)
                b.nyawaPenuh = penuh
            }
        }
    }

    internal val baruTerjadi = ArrayList<Kejadian>()
    /** Banyaknya kejadian yang sudah tampak lewat [kejadian] sesudah langkah terakhir. */
    internal var sudahTerdengar = 0
    private var sudahDikabarkan = 0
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
        if (diserang <= 0f) catat(Bunyi.DISERANG, x, y, sudut)
        diserang = DETIK_PERINGATAN
        perang = DETIK_PERANG
    }

    /** [pihakPenyerang] melukai lawannya: bila itu pemain, pertempuran sedang berlangsung. */
    internal fun menyerbu(pihakPenyerang: Int, pihakKorban: Int) {
        if (pihakPenyerang == sudut && pihakKorban != sudut) perang = DETIK_PERANG
    }

    /** Cheat: semua biaya tidak memotong stok. */
    var sumberTakTerbatas: Boolean
        get() = saya.takTerbatas
        set(v) { saya.takTerbatas = v }
    /** Cheat: bangunan tanpa biaya. */
    var bangunGratis: Boolean
        get() = saya.bangunGratis
        set(v) { saya.bangunGratis = v }

    /** Persediaan yang boleh dipakai pihak [s]. */
    internal fun punya(s: Pihak, jenis: Sumber) = if (s.takTerbatas) STOK_CHEAT else s.stok[jenis.ordinal]

    internal fun gratis(s: Pihak) = s.bangunGratis

    internal fun bayar(s: Pihak, jenis: Sumber, n: Int) {
        if (!s.takTerbatas) s.stok[jenis.ordinal] -= n
    }

    /** Cheat: munculkan unit di dekat candi tanpa biaya dan batas rumah. Mengembalikan jumlahnya. */
    fun tambahPasukan(jenis: JenisUnit, jumlah: Int): Int {
        val n = minOf(jumlah, UNIT_CHEAT_MAKS - saya.unit.size)
        if (n <= 0) return 0
        val x = candi.x
        val y = candi.y + 2
        kerapatan.catat(pihak)
        val baru = List(n) { Warga(x + 0.5f, y + 0.5f, jenis, sudut) }
        val cari = cari(baru[0])
        val tempat = kerapatan.bagikan(baru, cari, x, y, if (jenis.laut) perairan.utama else cari.nomorDaratan(y * peta.lebar + x))
        for ((w, t) in tempat) {
            w.x = t % peta.lebar + 0.5f
            w.y = t / peta.lebar + 0.5f
            daftarkan(w)
        }
        return tempat.size
    }

    internal val jam get() = waktu.mod(DETIK_SIANG + DETIK_MALAM)
    val malam get() = jam >= DETIK_SIANG
    /** Menjelang malam dan sepanjang malam: ternak dihalau pulang dan pajak tidak ditarik lagi. */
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
        pihak.any { it.komputer != null } || gugur.isNotEmpty() || terbang.isNotEmpty() || saya.tempa != null || saya.unit.any { it.pulih } ||
            // Ternak terus bergerak.
            saya.gedung.any { it.jenis.ternak != null && it.selesai && !it.runtuh && !it.kosong } ||
            saya.unit.any { it.berjalan || it.tugas != null || it.proyek != null || it.bertempur } ||
            pihak.any { s -> s !== saya && s.unit.any { it.berjalan || it.bertempur } } || saya.gedung.any { it.antrean > 0 })

    internal val Warga.bertempur get() = incaran != null || incaranGedung != null

    /**
     * Angka kekuatan kerajaan [nomor] untuk ditampilkan: unit menurut sisa
     * nyawa dan daya serangnya tiap detik, bangunan yang sudah jadi menurut ketahanannya, dan zamannya.
     */
    fun kekuatan(nomor: Int): Int {
        val s = pihak[nomor]
        return s.unit.sumOf { ((it.nyawa.coerceAtLeast(0) + it.daya / it.jedaSerang * 5) / 5).toInt() } +
            s.gedung.filter { it.selesai && !it.runtuh && !it.jenis.dinding }.sumOf { it.nyawaPenuh / 100 } +
            s.zaman.ordinal * 50
    }

    val kapasitas get() = saya.kapasitas
    val penduduknya get() = saya.penduduk

    val jumlahTerpilih get() = warga.count { it.terpilih }
    val adaYangBerjalan get() = warga.any { it.berjalan }

    /** Pilih hanya warga ini. */
    fun pilih(w: Warga) { warga.forEach { it.terpilih = it === w && !it.pegawai } }

    /** Pilih semua warga yang memenuhi syarat (mis. berada di dalam kotak pada layar). */
    fun pilihYang(syarat: (Warga) -> Boolean) { warga.forEach { it.terpilih = !it.pegawai && it.didalam == null && it.diKapal == null && syarat(it) } }

    fun pilihSemua() { warga.forEach { it.terpilih = !it.pegawai && it.didalam == null && it.diKapal == null } }

    fun batalPilih() { warga.forEach { it.terpilih = false } }

    /** Pilih semua warga di dalam kotak; urutan sudut bebas. */
    fun pilihKotak(x1: Float, y1: Float, x2: Float, y2: Float) {
        warga.forEach { it.terpilih = !it.pegawai && it.diKapal == null && it.x in minOf(x1, x2)..maxOf(x1, x2) && it.y in minOf(y1, y2)..maxOf(y1, y2) }
    }

    /** Bila pagar sedang ditingkatkan, fondasi penggantinya didahulukan. */
    fun bangunanDi(x: Int, y: Int): Bangunan? = saya.gedung.filter { !it.runtuh && it.menempati(x, y) }.minByOrNull { it.selesai }
        // Gambar rumah kecil menjulur melewati tapaknya: ketukan di sebelahnya tetap kena.
        ?: saya.gedung.firstOrNull { !it.runtuh && !it.jenis.pertahanan && abs(x - it.x) <= 1 && abs(y - it.y) <= 1 }

    fun bangunanMusuhDi(x: Int, y: Int): Bangunan? =
        pihak.firstNotNullOfOrNull { s -> if (s === saya) null else s.gedung.firstOrNull { !it.runtuh && it.menempati(x, y) } }

    internal fun Bangunan.menempati(tx: Int, ty: Int) = abs(tx - x) <= setengahX && abs(ty - y) <= setengahY

    internal val tanah = TanahKota(pihak)

    /**
     * Apakah [jenis] di (x, y) masih di kawasan kota pihak [nomor]: paling jauh [JARI_KAWASAN] petak
     * dari candi atau [JARI_LUAS] petak dari bangunannya yang lain, dan bukan tanah kerajaan lain.
     * Pagar, menara, dan dermaga boleh [LEBIH_PAGAR] petak di luarnya, supaya bisa mengelilingi bangunan yang
     * paling tepi.
     */
    fun diKawasan(jenis: JenisBangunan, x: Int, y: Int, nomor: Int = sudut) = tanah.muat(pihak[nomor], jenis, x, y)

    /** Bentuk kawasan untuk mendirikan [jenis]; berubah hanya bila [capKawasan] berubah. */
    fun kawasan(jenis: JenisBangunan) = tanah.bentuk(saya, jenis)
    val capKawasan get() = tanah.cap()

    /** null bila [jenis] boleh berdiri di (x, y); selain itu alasannya, tanpa menghitung biaya. [kecuali] seperti pada [bisaBangun]. */
    fun alasanLetak(jenis: JenisBangunan, x: Int, y: Int, kecuali: Bangunan? = null): String? =
        tanah.alasan(saya, jenis, x, y, kecuali) ?: when {
            bisaBangun(jenis, x, y, kecuali = kecuali) -> null
            kecuali != null && x == kecuali.x && y == kecuali.y -> "Itu tempatnya yang sekarang"
            jenis.pesisir -> "Dermaga harus di air, menempel ke pantai"
            else -> "Tidak bisa dibangun di sini"
        }

    /**
     * Letak sah untuk [jenis] yang terdekat dengan (x, y), atau dengan candi bila di sekitar (x, y)
     * tidak ada; null bila kotanya sudah penuh.
     */
    fun letakTerdekat(jenis: JenisBangunan, x: Int, y: Int): Pair<Int, Int>? {
        val r = (JARI_KAWASAN + LEBIH_PAGAR).toInt()
        val geser = (-r..r).flatMap { dy -> (-r..r).map { dx -> dx to dy } }.sortedBy { (dx, dy) -> dx * dx + dy * dy }
        fun sekitar(px: Int, py: Int) = geser.firstOrNull { (dx, dy) -> bisaBangun(jenis, px + dx, py + dy) }?.let { (dx, dy) -> px + dx to py + dy }
        return sekitar(x, y) ?: sekitar(candi.x, candi.y)
    }

    /**
     * Petak tempat bangunan harus di kawasan kota [nomor] dan lapang: tanah datar, tanpa sumber,
     * unit, atau menempel bangunan lain. Pagar dan menara boleh menempel. [kecuali] = bangunan yang
     * hendak dipindahkan ke sini: tapak lamanya dianggap sudah kosong.
     */
    fun bisaBangun(jenis: JenisBangunan, x: Int, y: Int, nomor: Int = sudut, kecuali: Bangunan? = null): Boolean {
        if (!tanah.muat(pihak[nomor], jenis, x, y, kecuali) || kecuali != null && x == kecuali.x && y == kecuali.y) return false
        if (peta.diAlun(x, y)) return false
        // Tanah kampung milik kampungnya.
        if (peta.diKampung(x, y, maxOf(jenis.setengah, 0))) return false
        if (jenis.pesisir) return pelayaran.bisaDermaga(x, y, nomor)
        if (jenis.pertahanan) return !peta.adaBangunan(x, y) && !peta.depanPintuPagar(x, y) && bisaDitimpa(x, y) &&
            peta.medan(x, y).let { it == Medan.DATARAN || it == Medan.PANTAI }
        fun bekas(tx: Int, ty: Int) = kecuali?.menempati(tx, ty) == true
        val r = jenis.setengah
        for (dy in -r..r) for (dx in -r..r) {
            val tx = x + dx
            val ty = y + dy
            if (bekas(tx, ty)) continue
            if (peta.adaBangunan(tx, ty) || peta.diAlun(tx, ty)) return false
            val m = peta.medan(tx, ty)
            // Petak hutan yang tidak berpohon cuma semak rendah: dianggap tanah kosong.
            val kosong = m == Medan.DATARAN || m == Medan.PANTAI || m == Medan.HUTAN && !peta.adaPohon(tx, ty)
            if (!kosong || !bisaDitimpa(tx, ty)) return false
        }
        if (dekatGunung(jenis, x, y)) return false
        // Jarak sama untuk semua jenis dan semua kerajaan: ujung penanda searah x boleh bersentuhan,
        // dan antarderet (searah y) disisakan 1 petak sebagai gang.
        val hx = maxOf(r, 1)
        val hy = maxOf(r, jenis.penandaY)
        for (p in pihak) for (g in p.gedung) {
            if (g.runtuh || g === kecuali || g.jenis.pertahanan) continue
            if (abs(g.x - x) < hx + maxOf(g.setengahX, 1) + 1 && abs(g.y - y) < hy + maxOf(g.setengahY, g.jenis.penandaY) + 2) return false
            // Pintu tetangga, dan pintu bangunan yang baru, tidak boleh tertutup.
            if (abs(g.x + g.setengahX + 1 - x) <= r && abs(g.y - y) <= r ||
                abs(x + r + 1 - g.x) <= g.setengahX && abs(y - g.y) <= g.setengahY) return false
            if (g.jenis.berpagar && abs(g.x + g.setengahX + 1 - x) <= r && abs(g.y - y) <= r) return false
        }
        // Pintu pagar harus menghadap petak yang bisa dilalui.
        if (jenis.berpagar && !peta.bisaDilalui(x + r + 1, y) && !bekas(x + r + 1, y)) return false
        sekitar(x + 0.5f, y + 0.5f, r + 1f) { w ->
            if (abs(floor(w.x).toInt() - x) <= r && abs(floor(w.y).toInt() - y) <= r) return false
        }
        return true
    }

    /**
     * Petak mana saja di sekitar (x, y) yang bisa menjadi tengah bangunan [jenis], baris demi baris
     * selebar 2 [jari] + 1; [pindah] seperti pada [bisaBangun].
     */
    fun petakSah(jenis: JenisBangunan, x: Int, y: Int, jari: Int, pindah: Bangunan? = null): BooleanArray {
        val lebar = 2 * jari + 1
        return BooleanArray(lebar * lebar) { bisaBangun(jenis, x - jari + it % lebar, y - jari + it / lebar, sudut, pindah) }
    }

    /** null bila [jenis] bisa dibayar dan ada warga terpilih; selain itu alasannya. */
    fun alasanTidakBisaBangun(jenis: JenisBangunan): String? =
        if (saya.unit.none { it.terpilih && !it.prajurit }) "Pilih warga dulu" else alasanBiaya(saya, jenis)

    /** Letakkan fondasi dan kirim warga terpilih membangunnya. */
    fun bangun(jenis: JenisBangunan, x: Int, y: Int): Bangunan? =
        if (alasanTidakBisaBangun(jenis) != null) null
        else suruhBangun(saya, jenis, x, y, saya.unit.filter { it.terpilih })

    /** Rencana pagar atau benteng dari titik ke titik, untuk ditampilkan sebelum disetujui. */
    fun rencanaPagar(jenis: JenisBangunan, x0: Int, y0: Int, x1: Int, y1: Int) = pertahanan.rencana(saya, jenis, x0, y0, x1, y1)

    fun alasanTidakBisaPagar(r: RencanaPagar): String? =
        if (saya.unit.none { it.terpilih && !it.prajurit }) "Pilih warga dulu" else pertahanan.alasan(saya, r)

    fun bangunPagar(r: RencanaPagar): Boolean =
        alasanTidakBisaPagar(r) == null && pertahanan.bangun(saya, r, saya.unit.filter { it.terpilih })

    /** null bila ruas pagar [b] bisa dijadikan gerbang; selain itu alasannya. */
    fun alasanTidakBisaGerbang(b: Bangunan): String? =
        if (b.pihak != sudut) "Bukan ruas pagar" else alasanTidakBisaGerbang(saya, b)

    /** Ubah satu ruas pagar menjadi gerbang, langsung jadi. Mengembalikan gerbangnya. */
    fun jadikanGerbang(b: Bangunan): Bangunan? = if (b.pihak != sudut) null else suruhGerbang(saya, b)

    /** Bangunan sendiri selain pusat kota dibongkar; separuh bahannya kembali (semuanya bila belum dikerjakan). */
    fun bongkar(b: Bangunan): Boolean = b.pihak == sudut && suruhBongkar(saya, b)

    /** Suruh unit terpilih mengisi menara [b]. Mengembalikan jumlah yang berangkat. */
    fun isiMenara(b: Bangunan): Int = if (b.pihak != sudut) 0 else suruhIsi(saya.unit.filter { it.terpilih }, b)

    /** Semua yang mengisi menara [b] keluar. */
    fun kosongkanMenara(b: Bangunan) = pertahanan.kosongkan(b)

    /** Jarak panah menara [b] sekarang, atau menara kosong, dalam petak. */
    fun jangkauanMenara(b: Bangunan? = null) = pertahanan.jangkauan(b, b?.pihak ?: sudut)

    val berlindung get() = saya.berlindung

    /** Pukul kentongan: warga, perempuan, dan anak berlindung; sekali lagi semuanya kembali. */
    fun kentongan() {
        if (hasil == null) kentongan(saya, !saya.berlindung)
    }

    /** Gerbang tampak terbuka selagi ada orang sendiri yang lewat. */
    fun gerbangTerbuka(b: Bangunan): Boolean {
        fun dekat(x: Float, y: Float) = abs(x - b.x - 0.5f) < 1.2f && abs(y - b.y - 0.5f) < 1.2f
        return pihak[b.pihak].unit.any { !it.tidur && dekat(it.x, it.y) } ||
            insan.any { it.pihak == b.pihak && !it.tidur && dekat(it.x, it.y) }
    }

    /** Suruh warga terpilih (bukan prajurit) mendirikan atau memperbaiki [b]. */
    fun lanjutkanBangun(b: Bangunan): Int =
        if (b.pihak != sudut) 0 else suruhLanjutkan(saya.unit.filter { it.terpilih }, b)

    internal fun Warga.bangunkan() {
        lelap = false
        mengobrol = false
        meronda = false
        pulangTidur = false
        singgahan.clear()
        if (malam) begadang = hari
    }

    internal fun Warga.lepasSasaran() = lepasIncaran()

    internal fun Warga.berhenti() {
        jelajah = false
        patroli = false
        serbuKampung = -1
        incarPenjaga = -1
        baru = false
        alasanDiam = AlasanDiam.SUDAH_SAMPAI
        lamaNganggur = 0f
        sudahDikabari = false
        bangunkan()
        urusPintu = null
        tugas = null
        proyek = null
        ladang = null
        semulaTugas = null
        semulaLadang = null
        bersihkan = -1
        bekerja = false
        membangun = false
        lamaTaruh = 0f
        tujuanSergap = -1
        masukKe = null
        lindung = false
        naikKe = null
        mendarat = -1
        // Kapalnya mendapat perintah lain: yang hendak naik tidak menunggu lagi.
        if (jenis.muat > 0) for (o in this@Permainan.pihak[pihak].unit) if (o.naikKe === this) { o.naikKe = null; o.jalur.clear() }
        pertahanan.keluar(this)
        lepasIncaran()
    }

    /** Lupakan semua perintah sebelumnya. */
    internal fun batalkan(w: Warga) = w.berhenti()

    /**
     * Suruh seorang warga pergi ke pintu kandang [b] lalu membukanya (atau menutupnya bila
     * sedang terbuka). Didahulukan penggarap kandang itu, lalu yang menganggur, lalu yang terdekat.
     */
    fun suruhPintu(b: Bangunan): Boolean {
        val k = b.kawanan ?: return false
        if (b.runtuh) return false
        if (!kirimKePintu(b, k, false)) return false
        k.fasePerintah = fase
        return true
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

    /** Suruh warga terpilih menggarap [b]. Mengembalikan jumlah yang berangkat. */
    fun garap(b: Bangunan): Int {
        if (b.pihak != sudut) return 0
        return suruhGarap(saya.unit.filter { it.terpilih }, b)
    }

    internal fun Warga.lepasIncaran() {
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
        if (sasaran.pihak == sudut || sasaran.tidur) 0 else suruhSerang(saya.unit.filter { it.terpilih }, sasaran, null)

    /** Suruh warga terpilih menyerang bangunan lawan. */
    fun serang(sasaran: Bangunan): Int =
        if (sasaran.pihak == sudut || sasaran.runtuh) 0
        else suruhSerang(saya.unit.filter { it.terpilih }, null, sasaran)

    /** Apakah [w] bisa berjalan sampai ke samping [b]. */
    internal fun bisaDidatangi(w: Warga, b: Bangunan) =
        bersebelahan(w, b) || tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY) != null

    /** Semua yang bisa dilatih di [b]; satuan khas kerajaannya paling belakang. */
    fun latihan(b: Bangunan): List<Latihan> =
        b.latihan + listOfNotNull(Latihan.khas(pihak[b.pihak].kerajaan.kode)?.takeIf { it.tempat == b.jenis })

    /** null bila [b] bisa melatih satu lagi [l]; selain itu alasannya. */
    fun alasanTidakBisaLatih(b: Bangunan, l: Latihan? = b.latihan.firstOrNull()): String? {
        val s = pihak[b.pihak]
        if (l == null || l.tempat != b.jenis || !l.milik(s.kerajaan.kode)) return "Tidak bisa melatih di sini"
        return when {
            !b.selesai -> "Belum selesai dibangun"
            b.antrean >= ANTREAN_MAKS -> "Antrean penuh"
            l == Latihan.TELIK && s.unit.count { it.jenis == JenisUnit.TELIK } + s.gedung.sumOf { g -> g.daftarLatih.count { it == l } } >= Intai.MAKS ->
                "Paling banyak ${Intai.MAKS} Telik"
            l == Latihan.JAGABAYA && s.unit.count { it.jenis == JenisUnit.JAGABAYA } + s.gedung.sumOf { g -> g.daftarLatih.count { it == l } } >= Intai.MAKS_JAGABAYA ->
                "Paling banyak ${Intai.MAKS_JAGABAYA} Jagabaya"
            l == Latihan.PENYUSUP && s.unit.count { it.jenis == JenisUnit.PENYUSUP } + s.gedung.sumOf { g -> g.daftarLatih.count { it == l } } >= Intai.MAKS_PENYUSUP ->
                "Paling banyak ${Intai.MAKS_PENYUSUP} Penyusup"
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

    /** Detik untuk melatih satu [l] di [b]. */
    fun lamaLatih(b: Bangunan, l: Latihan) = if (b.jenis == JenisBangunan.BARAK) l.lama * pihak[b.pihak].kelebihan.lamaLatih else l.lama

    internal fun majukanLatihan(detik: Float) {
        for (s in pihak) for (b in s.gedung) {
            val l = b.dilatih ?: continue
            // Yang sedang dipindahkan menunggu bangunannya berdiri lagi.
            if (b.runtuh || !b.selesai) continue
            val lama = lamaLatih(b, l)
            b.lamaLatih = minOf(lama, b.lamaLatih + detik)
            if (b.lamaLatih < lama) continue
            val t = petakKeluar(b, l.unit) ?: continue // terkepung: tunggu
            val w = Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, l.unit, s.nomor)
            w.baru = s.manusia && !w.prajurit
            w.lindung = s.berlindung && !w.prajurit
            if (w.tempur) w.sikap = b.sikap
            daftarkan(w)
            b.daftarLatih.removeFirst()
            b.lamaLatih = 0f
            catat(Bunyi.UNIT_JADI, b.x.toFloat(), b.y.toFloat(), s.nomor)
            if (w.jenis == JenisUnit.PERAHU && b.kumpul < 0) melaut(w) else keTitikKumpul(w, b)
        }
    }

    /**
     * Atur ke mana unit yang baru dilatih di [b] pergi. Di sumber daya atau ladang, warga langsung
     * mengerjakannya. Petak bangunan itu sendiri = hapus titik kumpul. false bila tidak terjangkau.
     */
    fun aturKumpul(b: Bangunan, x: Int, y: Int): Boolean {
        if (b.runtuh || b.latihan.isEmpty()) return false
        if (b.menempati(x, y)) { b.kumpul = -1; return true }
        val keluar = petakKeluar(b, b.latihan.first().unit) ?: return false
        if (x !in 0 until peta.lebar || y !in 0 until peta.tinggi) return false
        val cari = if (b.jenis.pesisir) perairan else pencari[b.pihak]
        val nomor = cari.nomorDaratan(keluar)
        if (cari.tujuanSekitar(x, y, nomor, 1).none { hypot((it % peta.lebar - x).toFloat(), (it / peta.lebar - y).toFloat()) <= 2.5f }) return false
        b.kumpul = y * peta.lebar + x
        return true
    }

    /**
     * Suruh unit terpilih berjalan ke sekitar (x, y). Pasukan melawan musuh yang ditemui di jalan,
     * kecuali perintah itu diberikan saat ia sedang bertarung: artinya mundur.
     * Mengembalikan jumlah yang berangkat.
     */
    fun perintahkan(x: Float, y: Float): Int =
        berangkatkan(saya.unit.filter { it.terpilih }, floor(x).toInt(), floor(y).toInt())

    /** Suruh unit terpilih naik ke [kapal]. Mengembalikan jumlah yang berangkat. */
    fun naikKapal(kapal: Warga): Int = if (kapal.pihak != sudut) 0 else pelayaran.naik(saya.unit.filter { it.terpilih }, kapal)

    /** Kapal terpilih menurunkan penumpangnya di pantai terdekat. Mengembalikan banyaknya kapal. */
    fun turunkan(): Int = suruhTurun(saya.unit.filter { it.terpilih })

    /** Letak dermaga yang sah, terdekat dengan pusat kota pihak [nomor]; null bila tidak ada. */
    fun letakDermaga(nomor: Int = sudut): Pair<Int, Int>? {
        val c = pihak[nomor].candi
        val r = (JARI_KAWASAN + LEBIH_PAGAR).toInt()
        var hasil: Pair<Int, Int>? = null
        var jauh = Float.MAX_VALUE
        for (dy in -r..r) for (dx in -r..r) {
            val j = hypot(dx + 0f, dy + 0f)
            if (j < jauh && peta.medan(c.x + dx, c.y + dy) == Medan.LAUT && bisaBangun(JenisBangunan.DERMAGA, c.x + dx, c.y + dy, nomor)) {
                jauh = j
                hasil = c.x + dx to c.y + dy
            }
        }
        return hasil
    }

    /** Sisi dermaga di (x, y) yang menghadap daratan: 0 = -x, 1 = -y, 2 = +x, 3 = +y. */
    fun sisiDermaga(x: Int, y: Int): Int {
        fun darat(tx: Int, ty: Int) = if (tx in 0 until peta.lebar && ty in 0 until peta.tinggi && peta.medan(tx, ty) != Medan.LAUT) 1 else 0
        return (0..3).maxByOrNull { s ->
            (-1..1).sumOf { i ->
                (1..2).sumOf { j ->
                    j * when (s) { 0 -> darat(x - j, y + i); 1 -> darat(x + i, y - j); 2 -> darat(x + j, y + i); else -> darat(x + i, y + j) }
                }
            }
        }!!
    }

    /** Suruh warga terpilih mengumpulkan sumber di petak (x, y). Mengembalikan jumlah yang berangkat. */
    fun kumpulkan(x: Int, y: Int): Int = suruhKumpul(saya.unit.filter { it.terpilih }, x, y)

    /**
     * Suruh warga terpilih membersihkan tunggul, bekas semak, atau puing di (x, y). Tiap warga mendapat
     * satu petak; bila lebih dari seorang, yang lain mengerjakan yang di sekitarnya.
     * Mengembalikan jumlah yang berangkat.
     */
    fun suruhBersihkan(x: Int, y: Int): Int = suruhBersihkan(saya.unit.filter { it.terpilih }, x, y)

    /** Tiap [DETIK_TUMBUH] seorang anak tumbuh menjadi warga, selama masih ada tempat tinggal. */
    internal fun tumbuhDewasa() {
        for (s in pihak) {
            if (s.kalah || s.terisi >= s.kapasitas) continue
            val anak = kota.insan.firstOrNull { it.pihak == s.nomor && it.jenis == Jiwa.ANAK } ?: continue
            val t = petakKeluar(s.candi)
            val wx = if (t != null) t % peta.lebar + 0.5f else anak.x
            val wy = if (t != null) t / peta.lebar + 0.5f else anak.y
            kota.lepas(anak)
            val w = Warga(wx, wy, false, s.nomor)
            w.baru = s.manusia
            daftarkan(w)
            if (s.manusia && !s.berlindung) kumpulDiAlun(w)
            catat(Bunyi.DEWASA, w.x, w.y, s.nomor)
        }
    }

    fun perbarui(detik: Float) {
        // Yang dicatat perintah pemain di antara dua langkah belum sempat terdengar.
        baruTerjadi.subList(0, sudahTerdengar).clear()
        sudahTerdengar = 0
        // Begitu juga kabarnya: jawaban tawaran datang di antara dua langkah.
        kabarVasal.subList(0, sudahDikabarkan.coerceAtMost(kabarVasal.size)).clear()
        majukan(detik)
        sudahDikabarkan = kabarVasal.size
        sudahTerdengar = baruTerjadi.size
    }

    internal fun majukan(detik: Float) {
        if (hasil != null) return
        val kemarin = hari
        val dewasaKe = (waktu / DETIK_TUMBUH).toInt()
        val kabutKe = (waktu * 2).toInt()
        waktu += detik
        // Kokok ayam menandai pagi.
        if (hari != kemarin) {
            catat(Bunyi.KOKOK, saya.candi.x.toFloat(), saya.candi.y.toFloat(), sudut)
            segarkanHarga(hari)
            kirimPeti()
            komputerMerebut()
            for (s in pihak) if (!s.kalah) s.komputer?.kirimPenyusup()
            kirimKapalAsing()
        }
        kisi.segar = false
        segarkanIntai()
        kentonganJaga(detik)
        majukanApi(detik)
        if (!saatObor) for (s in pihak) for (w in s.unit) if (w.pegawai) w.meronda = false
        if (!malam) for (s in pihak) for (w in s.unit) if (!w.pegawai && (w.lelap || w.meronda)) {
            w.lelap = false
            w.meronda = false
            w.pulangTidur = false
            w.mengobrol = false
            w.mulaiNgobrol = -1f
            w.singgahan.clear()
            w.jalur.clear()
        }
        diserang = maxOf(0f, diserang - detik)
        perang = maxOf(0f, perang - detik)
        for (g in gugur) g.sisa -= detik
        gugur.removeAll { it.sisa <= 0f }
        aturPegawai(detik)
        for (s in pihak) for (w in s.unit) maju(w, detik)
        renggangkan(detik)
        pertahanan.majukanMenara(detik)
        terbangkanPanah(detik)
        majukanVasal(detik)
        majukanPedagang(detik)
        majukanKapalAsing(detik)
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
        kabarDiam = kabariYangDiam(detik)
        if (susunan.bantuOtomatis) bantu(detik)
        kota.majukan(pihak, detik, malam, saatObor)
        kota.telaahJejak(pihak, detik)
        nyalakanObor()
        for (u in kota.sumur) u.lamaKotor += detik
        tandaiIsyarat()
        if ((waktu / DETIK_TUMBUH).toInt() != dewasaKe) tumbuhDewasa()
        majukanZaman(detik)
        majukanTempa(detik)
        samakanTingkat()
        tumbuh(detik)
        for (s in pihak) if (!s.kalah) s.komputer?.pikir(detik)
        // Dua kali sedetik sudah cukup halus, dan sama di semua HP.
        if ((waktu * 2).toInt() != kabutKe) segarkanKabut()
        kisi.segar = false
    }

    /** Sebab warga yang baru saja cukup lama menganggur; kosong pada kebanyakan langkah. */
    var kabarDiam: List<AlasanDiam> = emptyList()
        internal set

    internal var urutanVasal = 0
    /** Petak jalan bekas vasal yang menunggu hilang. */
    internal val jalanRusak = LinkedHashSet<Int>()
    internal var lamaRusak = 0f
    internal val daftarPedagang = ArrayList<Pedagang>()
    internal var urutanPedagang = 0
    internal val daftarKapalAsing = ArrayList<KapalAsing>()
    internal var urutanKapalAsing = 0
    /** Petak laut dermaga tiap kampung (-1 = tidak ada); dihitung sekali karena medan tidak berubah. */
    internal val dermagaDiKampung = HashMap<Int, Int>()
    /** Peti, vasal baru, vasal yang lepas, dan pedagang yang dirampok pada langkah terakhir. */
    val kabarVasal = ArrayList<KabarVasal>()
    /** Tempat kerja warga wilayah vasal yang sudah dihitung (hanya untuk layar). */
    internal val ingatanKerja = HashMap<Int, Pair<Int, List<TempatKerja>>>()

    /** Majukan hanya tunas; dipakai layar saat tidak ada kegiatan lain. */
    fun tumbuh(detik: Float) {
        // Tunas tidak tumbuh di atas jalan atau sumur.
        val lapang = { x: Int, y: Int -> tanpaUnit(x, y) && y * peta.lebar + x !in jalanTanah && sumur.none { it.x == x && it.y == y } }
        if (peta.tumbuhkan(detik, lapang) { x, y -> daratan.ubah(x, y, x, y) }) alihkanJalur()
    }

    val tempa: Ilmu? get() = saya.tempa
    /** 0..1 selama bengkel menempa. */
    val kemajuanTempa get() = saya.tempa?.let { saya.lamaTempa / lamaTempa(it) } ?: 0f
    fun tingkatIlmu(i: Ilmu) = saya.ilmu[i.ordinal]

    /** null bila tingkat [i] berikutnya bisa ditempa sekarang; selain itu alasannya. */
    fun alasanTidakBisaTempa(i: Ilmu): String? = alasanTidakBisaTempa(saya, i)

    internal fun alasanTidakBisaTempa(s: Pihak, i: Ilmu): String? {
        val t = s.ilmu[i.ordinal] + 1
        val sedang = s.tempa
        val kurang = if (t > Ilmu.TINGKAT_MAKS) null else biayaTempa(i, s.nomor).firstOrNull { (jenis, n) -> punya(s, jenis) < n }
        return when {
            t > Ilmu.TINGKAT_MAKS -> "Sudah tingkat tertinggi"
            !s.berbengkel -> "Perlu bengkel"
            sedang != null -> "Sedang menempa ${sedang.nama.lowercase()}"
            s.zaman < i.zaman(t) -> "Perlu Zaman ${i.zaman(t).nama}"
            kurang != null -> "${kurang.first.nama} kurang (perlu ${kurang.second})"
            else -> null
        }
    }

    /** Biaya dan lama menempa tingkat berikutnya bagi pihak [nomor]. */
    fun biayaTempa(i: Ilmu, nomor: Int = sudut) = pihak[nomor].let { s ->
        i.biaya(s.ilmu[i.ordinal] + 1).map { (jenis, n) -> jenis to (n * s.kelebihan.tempa).roundToInt() }
    }
    fun lamaTempa(i: Ilmu, nomor: Int = sudut) = pihak[nomor].let { i.lama(it.ilmu[i.ordinal] + 1) * it.kelebihan.tempa }

    fun tempa(i: Ilmu): Boolean = tempa(saya, i)

    internal fun tempa(s: Pihak, i: Ilmu): Boolean {
        if (hasil != null || alasanTidakBisaTempa(s, i) != null) return false
        for ((jenis, n) in biayaTempa(i, s.nomor)) bayar(s, jenis, n)
        s.tempa = i
        s.lamaTempa = 0f
        return true
    }

    /** Bila bengkelnya roboh, tempaan berhenti sampai ada bengkel lagi. */
    internal fun majukanTempa(detik: Float) {
        for (s in pihak) {
            val i = s.tempa ?: continue
            if (!s.berbengkel) continue
            s.lamaTempa += detik
            if (s.lamaTempa < lamaTempa(i, s.nomor)) continue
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

    internal fun diam(w: Warga) = !w.prajurit && !w.pegawai && w.tugas == null && w.proyek == null && w.ladang == null &&
        w.urusPintu == null && w.bersihkan < 0 && w.jalur.isEmpty() && !w.bertempur && !w.meronda && !w.tidur &&
        w.masukKe == null && !w.lindung && !w.jelajah

    /** Hanya untuk uji: semua jalan yang direncanakan langsung jadi. */
    internal fun selesaikanJalan() {
        kota.majukan(pihak, 0f, malam, saatObor)
        for (s in pihak) while (true) kota.aspal(s, kota.petakJalanBerikut(s) ?: break)
        for (s in pihak) while (true) kota.bongkar(usang(s, emptySet()) ?: break)
        for (s in pihak) while (true) kota.bangunSumur(kota.rencanaSumur(s) ?: break)
        kota.majukan(pihak, 0f, malam, saatObor)
    }

    /** Hanya untuk uji. */
    internal fun tambah(w: Warga) = daftarkan(w)

    /** Hanya untuk uji. */
    internal fun lukaiUntukUji(korban: Warga, penyerang: Warga) = lukai(korban, penyerang)

    /** Petak per detik: di jalan kecepatan jalan kaki biasa, di tanah dan rumput lebih pelan. */
    // Di sungai orang berenang, kecuali di atas jembatan.
    internal fun laju(w: Warga) = lajuMedan(w) * if (w.tertahan > 0f) Khas.LAJU_TERTAHAN else 1f

    internal fun lajuMedan(w: Warga) = if (w.jenis.laut) w.laju * LAJU_LAUT else w.laju * if (peta.jalanTanah[petak(w)]) LAJU_DI_JALAN
    else LAJU_DI_JALAN / Jalur.LAJU_JALAN * when (peta.medan(w.x.toInt(), w.y.toInt())) {
        Medan.SUNGAI -> if (w.jenis.khas?.perenang == true) 1f else LAJU_RENANG * w.sifat.lajuSungai
        Medan.HUTAN -> if (w.sifat.paham) 1f else 0.7f
        else -> 1f
    }

    /** Keadaan lengkap untuk disimpan; memulihkannya melanjutkan permainan persis seperti tidak pernah berhenti. */
    fun simpan(): ByteArray = PenulisBerkas().also { Keadaan(this).tulis(it, layar = true) }.hasil()

    /** Hanya untuk permainan yang baru dibuat dengan peta dan kerajaan yang sama. false bila tidak cocok. */
    fun pulihkan(data: ByteArray): Boolean = Keadaan(this).baca(Pembaca(data)).also {
        if (it) { daratan.hitung(); perairan.hitung(); kisi.segar = false }
    }

    /** Sidik jari keadaan: sama di dua HP berarti permainannya sama persis. Yang hanya untuk layar tidak ikut. */
    fun cap(): Long = PenulisCap().also { Keadaan(this).tulis(it, layar = false) }.cap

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
        const val MUATAN_PERAHU = 15
        const val STOK_CHEAT = 99999
        const val UNIT_CHEAT_MAKS = 100
        const val DETIK_PER_SATUAN = 0.6f
        const val DETIK_TARUH = 1f
        const val KAPASITAS_AWAL = 10
        const val PER_RUMAH = 5
        const val KAPASITAS_MAKS = 50
        const val ANTREAN_MAKS = 5
        internal const val JARI_CARI = 8
        /** Sejauh ini orang yang senggang mau pindah untuk memberi ruang. */
        internal const val JARI_MENEPI = 9f
        const val DETIK_BERSIH_TUNGGUL = 5f
        const val DETIK_BERSIH_SEMAK = 3f
        const val DETIK_BERSIH_PUING = 8f
        /** Lama tukang menyapu satu petak alun-alun, dan menguras satu sumur. */
        const val DETIK_SAPU = 5f
        const val DETIK_KURAS = 6f
        internal const val JARI_BERSIH = 2
        /** Perahu nelayan yang kehabisan ikan mencari gerombolan lain sejauh ini dari dermaga. */
        const val JARI_MELAUT = 28
        /** Sedekat ini gembala sudah bisa menghalau seekor hewan. */
        internal const val JARAK_GIRING = 1.3f
        internal const val SELANG_PALU = 0.7f
        internal const val JARI_KOMPUTER = 60
        const val DETIK_PERINGATAN = 5f
        /** Lama musik perang bertahan sesudah pukulan terakhir. */
        const val DETIK_PERANG = 8f
        const val DETIK_KEDIP = 0.2f
        internal const val AWAL_SERANG = 0.35f
        internal const val JEDA_KEJAR = 0.35f
        internal const val JANGKAUAN_LEPAS = 2f
        /** Yang membidik berhenti sekian petak lebih dekat daripada jangkauannya, supaya sasaran yang bergeser tetap kena. */
        internal const val SISA_BIDIK = 0.6f
        const val WARGA_LAWAN = 5
        const val PRAJURIT_LAWAN = 4
        /** Petak per detik anak panah. */
        const val LAJU_PANAH = 11f
        /** Panah berapi dari menara lebih berbahaya bagi kapal kayu. */
        internal const val MENARA_KE_KAPAL = 1.4f
        /**
         * Tanah inti: sejauh ini dari candi selalu boleh dibangun, dan tidak pernah oleh kerajaan lain
         * (kota terdekat berjarak lebih dari 40 petak).
         */
        const val JARAK_GUNUNG = 1
        const val JARI_KAWASAN = 20f
        /** Tiap bangunan yang sudah jadi menambah tanah kota sejauh ini di sekelilingnya. */
        const val JARI_LUAS = 10f
        const val LEBIH_PAGAR = 2f
        /** Panah yang kehilangan sasarannya mengenai lawan lain sedekat ini dari titik jatuhnya. */
        const val JARI_PANAH = 0.6f
        /** Pasukan pulih sedekat ini dari candi atau istana, sekian detik sesudah pertarungan. */
        const val JARI_PULIH = 5f
        const val DETIK_TENANG = 5f
        /** Bagian nyawa yang pulih tiap detik. */
        const val PULIH_DEKAT = 0.025f
        const val PULIH_SENAPATI = 0.01f
        internal const val JEDA_ANTRE = 0.5f
        /** Isi petakKejar bila sekeliling sasaran penuh. */
        internal const val TANPA_TEMPAT = -2
        /** Yang menunggu giliran menyerang berdiri sedekat ini. */
        internal const val JARAK_ANTRE = 3f
        internal const val RUAS_DICOBA = 8
        /** Nyawa pagar yang dianggap setara dengan berjalan memutar satu petak. */
        internal const val NYAWA_SEPETAK = 100f
        /** Balai tabib: jangkauan, bagian nyawa tiap detik, dan jeda sesudah terakhir bertarung. */
        const val JARI_TABIB = 6f
        const val PULIH_TABIB = 0.05f
        const val DETIK_TABIB = 1f
        /** Sejauh ini pasukan yang sedang berjalan mau mengejar lawan yang ditemuinya. */
        internal const val JARAK_SERGAP = 9f
        const val LAJU_DI_JALAN = 1.8f
        /** Petak per detik kapal berlaju 1: di laut selalu lebih cepat daripada berjalan. */
        const val LAJU_LAUT = 1.9f
        internal const val LAJU_RENANG = 0.45f
        /** Nyawa bangunan yang dipulihkan satu warga per detik (naik bersama zaman), selagi kotanya diserang dan saat aman. */
        const val PULIH_PER_DETIK = 3f
        const val PULIH_TENANG = 8f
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
        const val DETIK_PETANG = 15f
        /** Sekian detik sebelum malam obor mulai dinyalakan. */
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
