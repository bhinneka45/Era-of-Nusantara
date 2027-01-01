package id.aon.inti

enum class Medan { LAUT, PANTAI, DATARAN, HUTAN, GUNUNG, SUNGAI }

/** Sumber daya; [isi] = jumlah awal di satu petak, [tumbuh] = detik untuk tumbuh lagi (0 = tidak). */
enum class Sumber(val nama: String, val isi: Int, val tumbuh: Float = 0f) {
    KAYU("Kayu", 60, 420f), MAKANAN("Makanan", 150, 420f), EMAS("Emas", 400), BATU("Batu", 300)
}

/** Gunung berurat emas berkelompok; gunung lain berisi batu. */
fun gunungEmas(x: Int, y: Int) = Peta.acak(x / 3 + 91, y / 3 + 17) % 100 < 25

/** Kota sebuah kerajaan di peta. [kode] menunjuk ke [DaftarKerajaan] dan nama gambarnya. */
data class Kerajaan(val nama: String, val x: Float, val y: Float, val kode: String = nama.lowercase())

/** Bangunan di petak (x, y) yang menutup petak di sekitarnya sejauh setengahX dan setengahY. */
data class Benda(val gambar: String, val x: Int, val y: Int, val setengahX: Int, val setengahY: Int)

/** Lapangan di dekat bangunan pusat kerajaan [kode]: tempat warga baru berkumpul, tidak bisa dibangun atau dijadikan jalan. */
data class Alun(val x: Int, val y: Int, val lebar: Int, val tinggi: Int, val kode: String) {
    fun berisi(tx: Int, ty: Int) = tx in x until x + lebar && ty in y until y + tinggi
}

/** Peta petak. Dipakai untuk peta Nusantara maupun peta wilayah. */
class Peta(
    val lebar: Int,
    val tinggi: Int,
    private val petak: Array<Medan>,
    val kerajaan: List<Kerajaan>,
    benda: List<Benda> = emptyList(),
    /** Endapan selain kayu (semak, tambang, dan ikan di laut), menurut nomor petak. */
    endapan: Map<Int, Sumber> = emptyMap(),
    alun: List<Alun> = emptyList(),
    kampung: List<Kampung> = emptyList(),
) {
    // Larik (bukan HashMap/Set) karena diperiksa ribuan kali tiap bingkai.
    private val endapan = arrayOfNulls<Sumber>(lebar * tinggi).also { for ((p, s) in endapan) it[p] = s }
    /** Petak yang jenis medannya berubah sejak terakhir diambil, untuk menggambar ulang tanah. */
    val berubah = ArrayList<Int>()
    /** Sisa isi petak sumber yang sudah pernah diambil. */
    private val sisa = LinkedHashMap<Int, Int>()
    /** Pohon dan semak yang habis, dan [sisa] detik sampai tumbuh lagi. */
    private class Tunas(val jenis: Sumber, var sisa: Float)
    private val tunas = LinkedHashMap<Int, Tunas>()
    val adaTunas get() = tunas.isNotEmpty()
    /** Jenis yang sedang tumbuh di petak itu, atau null. */
    fun tunasDi(x: Int, y: Int): Sumber? =
        if (x in 0 until lebar && y in 0 until tinggi) tunas[y * lebar + x]?.jenis else null
    /** Tunggul dan bekas semak yang sudah dibersihkan warga: tidak tumbuh lagi. */
    private val dibersihkan = LinkedHashSet<Int>()

    internal fun bersihkan(p: Int) {
        if (tunas.remove(p) != null) dibersihkan.add(p)
    }

    private val tertutup = BooleanArray(lebar * tinggi)
    /** Petak jalan tanah: langkah di atasnya lebih cepat. */
    internal val jalanTanah = BooleanArray(lebar * tinggi)
    internal var adaJalanTanah = false
    /** Kebun, sawah, peternakan: tidak bisa ditimpa bangunan, tetapi bisa dimasuki. */
    private val lahan = BooleanArray(lebar * tinggi)

    /** Nomor kandang (ladang berpagar) tiap petak; 0 = di luar pagar. */
    private val kandang = IntArray(lebar * tinggi)
    /** Petak di depan pintu pagar: semak dan tambang tidak boleh tumbuh di sana. */
    private val depanPintu = HashSet<Int>()

    /** Dirikan pagar keliling ladang berpusat (x, y). Pintunya di tengah sisi +x. */
    internal fun pagari(x: Int, y: Int, setengahX: Int, setengahY: Int) {
        for (dy in -setengahY..setengahY) for (dx in -setengahX..setengahX)
            kandang[(y + dy) * lebar + x + dx] = y * lebar + x + 1
    }

    internal fun sisakanPintu(x: Int, y: Int, setengahX: Int) { depanPintu.add(y * lebar + x + setengahX + 1) }

    /**
     * Apakah unit boleh melangkah dari petak (x, y) ke petak tetangganya (nx, ny) menurut pagar.
     * Pagar hanya bisa dilewati lurus lewat pintu.
     */
    fun tembusPagar(x: Int, y: Int, nx: Int, ny: Int): Boolean {
        val a = kandangDi(x, y)
        val b = kandangDi(nx, ny)
        if (x != nx && y != ny) return a == b && a == kandangDi(nx, y) && a == kandangDi(x, ny)
        if (a == b) return true
        if (y != ny) return false
        // Pintu: petak dalam paling kanan pada baris pusat, ke petak di kanannya.
        val dalam = minOf(x, nx)
        val k = kandangDi(dalam, y)
        return k != 0 && kandangDi(dalam + 1, y) == 0 && (k - 1) / lebar == y
    }

    private fun kandangDi(x: Int, y: Int) =
        if (x in 0 until lebar && y in 0 until tinggi) kandang[y * lebar + x] else 0

    internal fun tandaiLahan(x: Int, y: Int, setengahX: Int, setengahY: Int) {
        for (dy in -setengahY..setengahY) for (dx in -setengahX..setengahX) lahan[(y + dy) * lebar + x + dx] = true
    }

    /** Pemilik gerbang yang sudah berdiri di tiap petak, ditambah satu; 0 = tidak ada, -1 = masih dibangun. */
    private val gerbang = IntArray(lebar * tinggi)
    private val gerbangBerdiri = LinkedHashSet<Int>()
    internal val daftarGerbang: Collection<Int> get() = gerbangBerdiri
    internal val adaGerbangBerdiri get() = gerbangBerdiri.isNotEmpty()
    /** Pihak pemilik gerbang yang sudah berdiri di petak itu, atau -1. */
    internal fun pemilikGerbang(p: Int) = if (gerbang[p] > 0) gerbang[p] - 1 else -1

    private fun aturGerbang(p: Int, nilai: Int) {
        gerbang[p] = nilai
        if (nilai > 0) gerbangBerdiri.add(p) else gerbangBerdiri.remove(p)
    }
    /** Pagar, benteng, gerbang, dan menara, termasuk yang masih dibangun: boleh berdampingan dengan bangunan lain. */
    private val pertahanan = BooleanArray(lebar * tinggi)

    fun adaGerbang(x: Int, y: Int) = x in 0 until lebar && y in 0 until tinggi && gerbang[y * lebar + x] != 0

    fun adaPertahanan(x: Int, y: Int) = x in 0 until lebar && y in 0 until tinggi && pertahanan[y * lebar + x]

    /** Pertahanan satu petak. Fondasinya masih bisa dilewati. [gerbang] seperti isi larik di atas. */
    internal fun pasangPertahanan(x: Int, y: Int, tertutup: Boolean, gerbang: Int) {
        val i = y * lebar + x
        lahan[i] = true
        pertahanan[i] = true
        this.tertutup[i] = tertutup
        aturGerbang(i, gerbang)
    }

    internal fun depanPintuPagar(x: Int, y: Int) = y * lebar + x in depanPintu

    var benda = benda
        private set

    /** Buang benda peta (mis. kota kerajaan yang tidak ikut bermain). */
    internal fun singkirkan(b: Benda) { benda = benda - b }

    /** Rumah yang sudah berdiri sejak awal dipindahkan ke (x, y). */
    internal fun geserBenda(gambar: String, x: Int, y: Int) {
        benda = benda.map { if (it.gambar == gambar) it.copy(x = x, y = y) else it }
    }

    var alun = alun
        private set
    private val lapangan = BooleanArray(lebar * tinggi)

    fun diAlun(x: Int, y: Int) = x in 0 until lebar && y in 0 until tinggi && lapangan[y * lebar + x]

    private fun aturAlun(baru: List<Alun>) {
        alun = baru
        lapangan.fill(false)
        for (a in baru) for (y in a.y until a.y + a.tinggi) for (x in a.x until a.x + a.lebar) lapangan[y * lebar + x] = true
    }

    internal fun singkirkanAlun(kode: String) = aturAlun(alun.filter { it.kode != kode })

    /** Petak bersumur tidak bisa dilewati, tetapi masih boleh ditimpa bangunan. */
    private val bersumur = BooleanArray(lebar * tinggi)

    fun adaSumur(x: Int, y: Int) = x in 0 until lebar && y in 0 until tinggi && bersumur[y * lebar + x]
    internal fun aturSumur(x: Int, y: Int, ada: Boolean) { bersumur[y * lebar + x] = ada }
    internal fun tanpaSumur() = bersumur.fill(false)

    /** Perkampungan merdeka yang berdiri di peta ini. */
    var kampung: List<Kampung> = kampung
        private set

    fun diKampung(x: Int, y: Int, lebih: Int = 0) = kampung.any { it.berisi(x, y, lebih) }

    init {
        for (b in benda) tutup(b.x, b.y, b.setengahX, b.setengahY)
        for (k in kampung) for (b in k.bangunan) tutup(b.x, b.y, b.setengahX, b.setengahY)
        aturAlun(alun)
    }

    /** Nomor pulau tiap petak menurut medan saat peta dibuat, tanpa menghitung bangunan; -1 = laut atau gunung. */
    private val nomorPulau = IntArray(lebar * tinggi) { -1 }.also { nomor ->
        val antre = IntArray(lebar * tinggi)
        var berikut = 0
        fun darat(i: Int) = petak[i] != Medan.LAUT && petak[i] != Medan.GUNUNG
        for (awal in nomor.indices) {
            if (nomor[awal] >= 0 || !darat(awal)) continue
            var depan = 0
            var belakang = 0
            antre[belakang++] = awal
            nomor[awal] = berikut
            while (depan < belakang) {
                val p = antre[depan++]
                val x = p % lebar
                for (d in intArrayOf(-1, 1, -lebar, lebar)) {
                    val t = p + d
                    if (t !in nomor.indices || d == -1 && x == 0 || d == 1 && x == lebar - 1 || nomor[t] >= 0 || !darat(t)) continue
                    nomor[t] = berikut
                    antre[belakang++] = t
                }
            }
            berikut++
        }
    }

    fun pulau(p: Int) = nomorPulau[p]

    /** Tandai petak-petak yang ditempati bangunan. */
    internal fun tutup(x: Int, y: Int, setengahX: Int, setengahY: Int) {
        for (dy in -setengahY..setengahY) for (dx in -setengahX..setengahX) tertutup[(y + dy) * lebar + x + dx] = true
    }

    /** Buka kembali petak bekas bangunan yang runtuh. */
    internal fun lepas(x: Int, y: Int, setengahX: Int, setengahY: Int) {
        for (dy in -setengahY..setengahY) for (dx in -setengahX..setengahX) {
            tertutup[(y + dy) * lebar + x + dx] = false
            lahan[(y + dy) * lebar + x + dx] = false
            kandang[(y + dy) * lebar + x + dx] = 0
            aturGerbang((y + dy) * lebar + x + dx, 0)
            pertahanan[(y + dy) * lebar + x + dx] = false
        }
        depanPintu.remove(y * lebar + x + setengahX + 1)
    }

    fun adaBangunan(x: Int, y: Int) = x in 0 until lebar && y in 0 until tinggi &&
        (tertutup[y * lebar + x] || lahan[y * lebar + x])

    fun medan(x: Int, y: Int): Medan =
        if (x in 0 until lebar && y in 0 until tinggi) petak[y * lebar + x] else Medan.LAUT

    fun bisaDilalui(x: Int, y: Int): Boolean {
        if (x !in 0 until lebar || y !in 0 until tinggi) return false
        val m = medan(x, y)
        val i = y * lebar + x
        return m != Medan.LAUT && m != Medan.GUNUNG && !tertutup[i] && endapan[i] == null && !bersumur[i]
    }

    /** Seperti di atas, tetapi gerbang yang sudah berdiri hanya terbuka untuk pemiliknya. */
    fun bisaDilalui(x: Int, y: Int, pihak: Int): Boolean =
        bisaDilalui(x, y) && gerbang[y * lebar + x].let { it <= 0 || it == pihak + 1 }

    /** Bisa dilalui siapa pun: gerbang yang sudah berdiri dianggap tertutup. */
    internal fun bisaDilaluiSemua(x: Int, y: Int) = bisaDilalui(x, y) && gerbang[y * lebar + x] <= 0

    /** Laut yang tidak tertutup dermaga; gerombolan ikan tidak menghalangi kapal. */
    fun bisaDilayari(x: Int, y: Int) =
        x in 0 until lebar && y in 0 until tinggi && petak[y * lebar + x] == Medan.LAUT && !tertutup[y * lebar + x]

    /** Gerombolan ikan, hanya bisa diambil perahu nelayan. */
    fun ikanDi(x: Int, y: Int) = medan(x, y) == Medan.LAUT && sumberDi(x, y) == Sumber.MAKANAN

    /** Petak hutan yang benar-benar berpohon (yang lain semak rendah tanpa kayu). */
    fun adaPohon(x: Int, y: Int) = medan(x, y) == Medan.HUTAN && acak(x + 7, y + 13) % 100 < 70

    /** Petak hutan tanpa pohon yang dibangun menjadi dataran. */
    internal fun bersihkanSemak(x: Int, y: Int) {
        if (medan(x, y) != Medan.HUTAN || adaPohon(x, y)) return
        petak[y * lebar + x] = Medan.DATARAN
        dibersihkan.add(y * lebar + x) // supaya ikut tersimpan
        berubah.add(y * lebar + x)
    }

    fun sumberDi(x: Int, y: Int): Sumber? {
        if (x !in 0 until lebar || y !in 0 until tinggi) return null
        endapan[y * lebar + x]?.let { return it }
        if (tertutup[y * lebar + x]) return null
        return when {
            medan(x, y) == Medan.GUNUNG -> if (gunungEmas(x, y)) Sumber.EMAS else Sumber.BATU
            adaPohon(x, y) -> Sumber.KAYU
            else -> null
        }
    }

    fun sisaDi(x: Int, y: Int): Int {
        val s = sumberDi(x, y) ?: return 0
        val i = y * lebar + x
        // Urat di gunung jauh lebih banyak isinya daripada tambang di tanah datar.
        return sisa[i] ?: if (petak[i] == Medan.GUNUNG && endapan[i] == null) ISI_GUNUNG else s.isi
    }

    /** Tebang habis pohon di petak [p], mis. untuk jalan. */
    internal fun tebang(p: Int) = aturSisa(p, 0)

    /** Ambil satu satuan. Petak yang habis menjadi tanah kosong. */
    fun ambil(x: Int, y: Int): Boolean {
        val n = sisaDi(x, y)
        if (n <= 0) return false
        aturSisa(y * lebar + x, n - 1)
        return true
    }

    internal fun aturSisa(p: Int, n: Int) {
        if (p !in petak.indices) return
        sisa[p] = n
        if (n > 0) return
        val jenis = endapan[p] ?: if (petak[p] == Medan.HUTAN) Sumber.KAYU else null
        if (jenis != null && jenis.tumbuh > 0f) tunas[p] = Tunas(jenis, jenis.tumbuh)
        if (endapan[p] != null) endapan[p] = null
        else if (petak[p] == Medan.HUTAN || petak[p] == Medan.GUNUNG) {
            petak[p] = Medan.DATARAN
            berubah.add(p)
        }
    }

    /**
     * Majukan tunas. Yang sudah waktunya tumbuh bila [lapang] mengizinkan, selain itu dicoba
     * lagi nanti. [saatTumbuh] dipanggil untuk tiap petak yang baru tertutup.
     */
    internal fun tumbuhkan(detik: Float, lapang: (Int, Int) -> Boolean, saatTumbuh: (Int, Int) -> Unit = { _, _ -> }): Boolean {
        if (tunas.isEmpty()) return false
        var tumbuh = false
        val iter = tunas.entries.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            val t = e.value
            if (t.sisa > detik) { t.sisa -= detik; continue }
            val jenis = t.jenis
            val p = e.key
            val x = p % lebar
            val y = p / lebar
            when {
                adaBangunan(x, y) || p in depanPintu || !lapang(x, y) -> t.sisa = JEDA_TUNAS
                else -> {
                    iter.remove()
                    sisa.remove(p)
                    if (jenis == Sumber.KAYU) { petak[p] = Medan.HUTAN; berubah.add(p) } else endapan[p] = jenis
                    saatTumbuh(x, y)
                    tumbuh = true
                }
            }
        }
        return tumbuh
    }

    /**
     * Semua yang berubah sejak peta dibuat, untuk simpanan dan sidik jari. Gunung, pohon, dan endapan
     * mengikuti [sisa] dan [tunas]; tanda bangunan ditulis per petak.
     */
    /**
     * Simpanan dari sebelum ada kampung tidak menandai petaknya. Kampung yang tanahnya sudah dipakai pemain
     * ditiadakan; yang lain ditutup lagi.
     */
    private fun pulihkanKampung() {
        fun petakBangunan(k: Kampung) = k.bangunan.flatMap { b ->
            (b.y - b.setengahY..b.y + b.setengahY).flatMap { y -> (b.x - b.setengahX..b.x + b.setengahX).map { x -> y * lebar + x } }
        }
        kampung = kampung.filter { k ->
            val petak = petakBangunan(k)
            if (petak.all { tertutup[it] }) {
                // Simpanan dari waktu wilayahnya masih bermenara jaga.
                tertutup[(k.y + 3) * lebar + k.x + 3] = false
                return@filter true
            }
            val dipakai = petak.any { tertutup[it] || lahan[it] || pertahanan[it] || kandang[it] != 0 || gerbang[it] != 0 }
            if (!dipakai) for (i in petak) tertutup[i] = true
            !dipakai
        }
    }

    internal fun tulis(k: Penulis) {
        k.bulat(sisa.size)
        for ((p, n) in sisa) { k.bulat(p); k.bulat(n) }
        k.bulat(tunas.size)
        for ((p, t) in tunas) { k.bulat(p); k.pecahan(t.sisa) }
        k.bulat(dibersihkan.size)
        for (p in dibersihkan) k.bulat(p)
        var tadi = 0
        for (i in 0 until lebar * tinggi) {
            val tanda = (if (tertutup[i]) 1 else 0) + (if (lahan[i]) 2 else 0) + (if (pertahanan[i]) 4 else 0) +
                (if (kandang[i] != 0) 8 else 0) + (if (gerbang[i] != 0) 16 else 0)
            if (tanda == 0) continue
            k.bulat(i - tadi + 1)
            tadi = i
            k.bulat(tanda)
            if (kandang[i] != 0) k.bulat(kandang[i])
            if (gerbang[i] != 0) k.bulat(gerbang[i])
        }
        k.bulat(0)
        val pintu = depanPintu.sorted()
        k.bulat(pintu.size)
        for (p in pintu) k.bulat(p)
        k.bulat(alun.size)
        for (a in alun) k.teks(a.kode)
    }

    /** Hanya untuk peta yang baru dibuat. [adaAlun] = simpanannya mencatat alun-alun. */
    internal fun baca(k: Pembaca, adaAlun: Boolean) {
        repeat(k.bulat()) { val p = k.bulat(); aturSisa(p, k.bulat()) }
        // Yang sudah tumbuh lagi tidak punya sisa; tunas yang tersisa memakai waktu simpanannya.
        val waktu = LinkedHashMap<Int, Float>()
        repeat(k.bulat()) { val p = k.bulat(); waktu[p] = k.pecahan() }
        val lama = LinkedHashMap(tunas)
        tunas.clear()
        for ((p, t) in waktu) lama[p]?.let { it.sisa = t; tunas[p] = it }
        repeat(k.bulat()) { dibersihkan.add(k.bulat()) }
        for (p in dibersihkan) bersihkanSemak(p % lebar, p / lebar)
        tertutup.fill(false); lahan.fill(false); pertahanan.fill(false); kandang.fill(0); gerbang.fill(0)
        gerbangBerdiri.clear()
        var i = 0
        while (true) {
            val d = k.bulat()
            if (d == 0) break
            i += d - 1
            val tanda = k.bulat()
            tertutup[i] = tanda and 1 != 0
            lahan[i] = tanda and 2 != 0
            pertahanan[i] = tanda and 4 != 0
            if (tanda and 8 != 0) kandang[i] = k.bulat()
            if (tanda and 16 != 0) aturGerbang(i, k.bulat())
        }
        pulihkanKampung()
        depanPintu.clear()
        repeat(k.bulat()) { depanPintu.add(k.bulat()) }
        if (adaAlun) {
            val kode = List(k.bulat()) { k.teks() }
            aturAlun(alun.filter { it.kode in kode })
        }
        berubah.clear()
    }

    companion object {
        private const val JEDA_TUNAS = 5f
        const val ISI_GUNUNG = 2500
        private const val BARAT = 94f
        private const val UTARA = 7f
        private const val DERAJAT_PER_PETAK = 0.25f
        const val LEBAR = 192 // 94 BT sampai 142 BT
        const val TINGGI = 74 // 7 LU sampai 11,5 LS

        fun keX(bujur: Float) = (bujur - BARAT) / DERAJAT_PER_PETAK
        fun keY(lintang: Float) = (UTARA - lintang) / DERAJAT_PER_PETAK

        val KERAJAAN = listOf(
            kerajaan("Samudera Pasai", 97.2f, 5.0f),
            kerajaan("Sriwijaya", 104.7f, -3.0f),
            kerajaan("Pajajaran", 106.8f, -6.6f),
            kerajaan("Majapahit", 112.4f, -7.6f),
            kerajaan("Kutai", 116.9f, -0.4f),
            kerajaan("Gowa", 119.6f, -5.2f),
            kerajaan("Ternate", 127.6f, 0.9f),
        )

        private fun kerajaan(nama: String, bujur: Float, lintang: Float) =
            Kerajaan(nama, keX(bujur), keY(lintang))

        fun nusantara(): Peta {
            val daratan = BooleanArray(LEBAR * TINGGI)
            for (pulau in PULAU) isiPoligon(daratan, LEBAR, TINGGI, pulau, ::keX, ::keY)
            val petak = Array(LEBAR * TINGGI) { i ->
                val x = i % LEBAR
                val y = i / LEBAR
                fun darat(dx: Int, dy: Int): Boolean {
                    val nx = x + dx
                    val ny = y + dy
                    return nx !in 0 until LEBAR || ny !in 0 until TINGGI || daratan[ny * LEBAR + nx]
                }
                when {
                    !daratan[i] -> Medan.LAUT
                    diPegunungan(x, y) -> Medan.GUNUNG
                    !darat(1, 0) || !darat(-1, 0) || !darat(0, 1) || !darat(0, -1) -> Medan.PANTAI
                    acak(x / 3, y / 3) % 100 < 55 -> Medan.HUTAN
                    else -> Medan.DATARAN
                }
            }
            // Ibu kota selalu berada di tanah lapang.
            for (k in KERAJAAN) for (dy in -1..1) for (dx in -1..1) {
                val x = k.x.toInt() + dx
                val y = k.y.toInt() + dy
                if (x in 0 until LEBAR && y in 0 until TINGGI) petak[y * LEBAR + x] = Medan.DATARAN
            }
            return Peta(LEBAR, TINGGI, petak, KERAJAAN)
        }

        /** Angka semu-acak yang selalu sama untuk petak yang sama. */
        fun acak(x: Int, y: Int): Int {
            var h = x * 374761393 + y * 668265263
            h = (h xor (h ushr 13)) * 1274126177
            return (h xor (h ushr 16)) and 0x7fffffff
        }

        internal fun isiPoligon(
            daratan: BooleanArray, lebar: Int, tinggi: Int, titik: FloatArray,
            keX: (Float) -> Float, keY: (Float) -> Float,
        ) {
            val n = titik.size / 2
            val px = FloatArray(n) { keX(titik[it * 2]) }
            val py = FloatArray(n) { keY(titik[it * 2 + 1]) }
            val baris = maxOf(0, py.min().toInt())..minOf(tinggi - 1, py.max().toInt() + 1)
            val lajur = maxOf(0, px.min().toInt())..minOf(lebar - 1, px.max().toInt() + 1)
            for (y in baris) for (x in lajur) {
                val cx = x + 0.5f
                val cy = y + 0.5f
                var dalam = false
                var j = n - 1
                for (i in 0 until n) {
                    if ((py[i] > cy) != (py[j] > cy) &&
                        cx < (px[j] - px[i]) * (cy - py[i]) / (py[j] - py[i]) + px[i]
                    ) dalam = !dalam
                    j = i
                }
                if (dalam) daratan[y * lebar + x] = true
            }
        }

        private fun diPegunungan(x: Int, y: Int): Boolean {
            val cx = x + 0.5f
            val cy = y + 0.5f
            return PEGUNUNGAN.any { g ->
                val ax = keX(g[0]); val ay = keY(g[1])
                val dx = keX(g[2]) - ax; val dy = keY(g[3]) - ay
                val t = (((cx - ax) * dx + (cy - ay) * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f)
                val jx = cx - ax - t * dx
                val jy = cy - ay - t * dy
                jx * jx + jy * jy < 1f && acak(x, y) % 100 < 70
            }
        }

        private fun p(vararg t: Float) = t

        private val PEGUNUNGAN = listOf(
            p(96f, 4.6f, 99f, 2f), p(99f, 1.5f, 104f, -4.8f),  // Bukit Barisan
            p(106.8f, -6.9f, 108.5f, -7.2f), p(110f, -7.4f, 114f, -8f),  // Jawa
            p(113.5f, 0.5f, 116f, 2.5f),  // Kalimantan
            p(120f, -1.2f, 120.3f, -3.2f),  // Sulawesi
            p(134.5f, -3.5f, 141.5f, -4.8f),  // Jayawijaya
        )

        private val PULAU = listOf(
            // Sumatra
            p(95.2f,5.6f, 97.5f,5.3f, 100f,2.8f, 103.3f,0.6f, 104.5f,-1f, 106f,-3f, 106f,-5.8f, 104.6f,-5.9f, 102.3f,-4f, 100.3f,-1f, 98.7f,1.7f, 96.5f,3.5f),
            // Jawa dan Madura
            p(105.2f,-6.7f, 106f,-5.9f, 108.5f,-6.3f, 110.5f,-6.5f, 112.6f,-6.9f, 114.5f,-7.8f, 114.4f,-8.7f, 111f,-8.3f, 108f,-7.8f, 106.4f,-7.4f),
            p(112.7f,-6.9f, 114.1f,-6.9f, 113.9f,-7.3f, 112.7f,-7.2f),
            // Kalimantan
            p(109f,1.5f, 111.3f,2.7f, 113f,3.2f, 115.5f,5.5f, 117f,7f, 119.2f,5.2f, 117.7f,3.5f, 118.9f,1f, 117.5f,0f, 116.5f,-2f, 116f,-3.8f, 114.6f,-4.2f, 111.5f,-3f, 110.2f,-2.8f, 109f,-0.3f),
            // Sulawesi
            p(119.4f,-5.6f, 120.4f,-5.5f, 120.4f,-3.5f, 121f,-2.7f, 122f,-4.2f, 122f,-5f, 123.2f,-4.5f, 122.3f,-3f, 121.6f,-2f, 123.3f,-0.9f, 121.5f,-0.9f, 120.7f,-1.3f, 120.2f,0.3f, 121f,0.6f, 124f,0.6f, 125.2f,1.7f, 124.6f,1.3f, 123f,1f, 120.8f,1.3f, 119.7f,0f, 118.8f,-2.7f, 119.6f,-3.6f),
            // Bali sampai Timor
            p(114.5f,-8.1f, 115.7f,-8.3f, 115.2f,-8.9f),
            p(115.9f,-8.3f, 116.8f,-8.3f, 116.6f,-8.9f, 115.9f,-8.8f),
            p(116.9f,-8.4f, 119.1f,-8.3f, 119f,-8.9f, 117f,-9.1f),
            p(119.8f,-8.3f, 123f,-8.1f, 122.8f,-8.7f, 120f,-9f),
            p(119f,-9.3f, 120.8f,-9.7f, 120.4f,-10.3f, 119f,-9.8f),
            p(123.4f,-10.4f, 124f,-9.3f, 127.3f,-8.3f, 126f,-9.2f, 124f,-10.4f),
            // Maluku
            p(127.4f,2.2f, 128.2f,1.5f, 128.9f,0.3f, 127.9f,0.7f, 128.4f,-0.8f, 127.6f,0.2f, 127.4f,1f),
            p(127.9f,-3f, 129.5f,-2.8f, 130.9f,-3.6f, 129f,-3.4f, 128f,-3.5f),
            p(126f,-3.1f, 127.2f,-3.2f, 126.9f,-3.8f, 126f,-3.6f),
            // Papua
            p(131f,-1.3f, 132.5f,-0.4f, 134f,-0.8f, 135f,-3.3f, 137f,-1.8f, 141f,-2.6f, 143f,-3.4f, 143f,-9f, 141f,-9.1f, 139f,-8f, 138f,-5.5f, 135f,-4.4f, 133f,-4f, 133.7f,-2.8f, 132f,-2.8f),
            // Semenanjung Malaya
            p(99.7f,7f, 101.5f,7f, 103.4f,5f, 104.3f,1.4f, 103.4f,1.3f, 101.3f,2.8f, 100.3f,5.5f),
            // Bangka, Belitung, Nias
            p(105.2f,-1.6f, 106.1f,-1.6f, 106.8f,-3.1f, 105.8f,-2.8f),
            p(107.6f,-2.6f, 108.3f,-2.6f, 108.2f,-3.2f, 107.6f,-3.2f),
            p(97.1f,1.5f, 97.9f,1.3f, 97.9f,0.6f, 97.5f,0.6f),
        )
    }
}
