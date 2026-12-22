package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Bangunan yang bisa berdiri di permainan. [setengah] 1 = menutup 3 x 3 petak. */
enum class JenisBangunan(val nama: String, val kayu: Int, val batu: Int, val lamaBangun: Float) {
    CANDI("Candi", 0, 0, 0f),
    RUMAH("Rumah", 30, 0, 20f),
    LUMBUNG("Lumbung", 60, 0, 25f),
    BARAK("Barak", 100, 50, 40f);

    val setengah get() = 1
}

/** Unit yang bisa dilatih, di bangunan [tempat]. */
enum class Latihan(val nama: String, val tempat: JenisBangunan, val makanan: Int, val emas: Int, val lama: Float) {
    WARGA("warga", JenisBangunan.CANDI, 50, 0, 10f),
    PRAJURIT("prajurit", JenisBangunan.BARAK, 60, 20, 15f),
}

class Bangunan(val jenis: JenisBangunan, val x: Int, val y: Int) {
    var kemajuan = jenis.lamaBangun
        internal set
    val selesai get() = kemajuan >= jenis.lamaBangun
    var antrean = 0
        internal set
    var lamaLatih = 0f
        internal set
    val latihan get() = Latihan.values().firstOrNull { it.tempat == jenis }
}

class Warga(var x: Float, var y: Float, val prajurit: Boolean = false) {
    /** Bangunan yang sedang didirikan warga ini. */
    var proyek: Bangunan? = null
        internal set
    var membangun = false
        internal set
    internal var depot: Bangunan? = null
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

    /** Warga kerajaan lain: hanya tampak, belum bisa dipilih atau diperintah. */
    val penduduk: List<Pair<Kerajaan, Warga>> = peta.kerajaan.drop(1).flatMap { kota ->
        val x = kota.x.toInt()
        val y = kota.y.toInt() + 2
        pencari.tujuanSekitar(x, y, pencari.nomorDaratan(y * peta.lebar + x), 5)
            .map { kota to Warga(it % peta.lebar + 0.5f, it / peta.lebar + 0.5f) }
    }

    private val stok = IntArray(Sumber.values().size).also {
        it[Sumber.KAYU.ordinal] = modalKayu
        it[Sumber.MAKANAN.ordinal] = modalMakanan
    }
    fun stok(s: Sumber) = stok[s.ordinal]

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

    val adaKegiatan get() = unit.any { it.berjalan || it.tugas != null || it.proyek != null } ||
        gedung.any { it.antrean > 0 }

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

    fun bangunanDi(x: Int, y: Int): Bangunan? =
        gedung.firstOrNull { abs(x - it.x) <= it.jenis.setengah && abs(y - it.y) <= it.jenis.setengah }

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
        return unit.none(::menempati) && penduduk.none { menempati(it.second) }
    }

    /** null bila [jenis] bisa dibayar dan ada warga terpilih; selain itu alasannya. */
    fun alasanTidakBisaBangun(jenis: JenisBangunan): String? = when {
        unit.none { it.terpilih && !it.prajurit } -> "Pilih warga dulu"
        stok(Sumber.KAYU) < jenis.kayu -> "Kayu kurang (perlu ${jenis.kayu})"
        stok(Sumber.BATU) < jenis.batu -> "Batu kurang (perlu ${jenis.batu})"
        else -> null
    }

    /** Letakkan fondasi dan kirim warga terpilih membangunnya. */
    fun bangun(jenis: JenisBangunan, x: Int, y: Int): Bangunan? {
        if (jenis == JenisBangunan.CANDI || alasanTidakBisaBangun(jenis) != null || !bisaBangun(jenis, x, y)) return null
        stok[Sumber.KAYU.ordinal] -= jenis.kayu
        stok[Sumber.BATU.ordinal] -= jenis.batu
        val b = Bangunan(jenis, x, y).also { it.kemajuan = 0f }
        dirikan(b)
        alihkanJalur()
        lanjutkanBangun(b)
        return b
    }

    private fun dirikan(b: Bangunan) {
        gedung.add(b)
        peta.tutup(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
        pencari.hitungDaratan()
    }

    /** Jalur yang kini terhalang bangunan baru dicari ulang. */
    private fun alihkanJalur() {
        for (w in unit) {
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
            val t = tempatBerdiri(w, b.x, b.y, b.jenis.setengah)
            if (t == null) w.proyek = null else { tuju(w, t); berangkat++ }
        }
        return berangkat
    }

    private fun Warga.berhenti() {
        tugas = null
        proyek = null
        bekerja = false
        membangun = false
        lamaTaruh = 0f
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
        stok[Sumber.MAKANAN.ordinal] -= l.makanan
        stok[Sumber.EMAS.ordinal] -= l.emas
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
        val dipakai = unit.mapTo(HashSet()) { petak(it) }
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

    /** Petak kosong di sekeliling persegi berpusat (x, y) berjari [r] yang bisa dicapai [w], terdekat dulu. */
    private fun tempatBerdiri(w: Warga, x: Int, y: Int, r: Int, tambahan: (Int, Int) -> Float = { _, _ -> 0f }): Int? {
        val nomor = pencari.nomorDaratan(petak(w))
        val dipakai = warga.filter { it !== w }.map { o ->
            o.jalur.lastOrNull()?.let { (tx, ty) -> ty.toInt() * peta.lebar + tx.toInt() } ?: petak(o)
        }.toSet()
        var terbaik: Int? = null
        var nilai = Float.MAX_VALUE
        for (dy in -r - 1..r + 1) for (dx in -r - 1..r + 1) {
            if (maxOf(abs(dx), abs(dy)) != r + 1 || !peta.bisaDilalui(x + dx, y + dy)) continue
            val t = (y + dy) * peta.lebar + x + dx
            if (pencari.nomorDaratan(t) != nomor || t in dipakai) continue
            val jarak = hypot(x + dx + 0.5f - w.x, y + dy + 0.5f - w.y) + tambahan(dx, dy)
            if (jarak < nilai) { nilai = jarak; terbaik = t }
        }
        return terbaik
    }

    private fun bersebelahan(w: Warga, x: Int, y: Int, r: Int) =
        maxOf(abs(floor(w.x).toInt() - x), abs(floor(w.y).toInt() - y)) <= r + 1

    /** Cari sumber [jenis] terdekat dengan petak [asal] yang masih punya tempat berdiri, lalu berangkat. */
    private fun datangi(w: Warga, jenis: Sumber, asal: Int): Boolean {
        val ax = asal % peta.lebar
        val ay = asal / peta.lebar
        for (r in 0..JARI_CARI) {
            var pilihan: Pair<Int, Int>? = null // sumber, tempat berdiri
            var nilai = Float.MAX_VALUE
            for (dy in -r..r) for (dx in -r..r) {
                if (maxOf(abs(dx), abs(dy)) != r || peta.sumberDi(ax + dx, ay + dy) != jenis) continue
                val t = tempatBerdiri(w, ax + dx, ay + dy, 0) ?: continue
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
            val r = b.jenis.setengah
            val t = tempatBerdiri(w, b.x, b.y, r) { dx, _ -> if (dx == r + 1) 0f else 6f } ?: continue
            w.depot = b
            tuju(w, t)
            return
        }
        w.tugas = null
    }

    private fun dirikanOleh(w: Warga, detik: Float) {
        val b = w.proyek ?: return
        if (b.selesai) { w.proyek = null; w.membangun = false; return }
        if (!bersebelahan(w, b.x, b.y, b.jenis.setengah)) {
            val t = tempatBerdiri(w, b.x, b.y, b.jenis.setengah)
            if (t == null) w.proyek = null else tuju(w, t)
            return
        }
        w.membangun = true
        w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
        w.lamaKerja += detik
        b.kemajuan = minOf(b.jenis.lamaBangun, b.kemajuan + detik)
        if (b.selesai) { w.proyek = null; w.membangun = false }
    }

    /** Langkah berikut untuk warga yang sedang diam tetapi punya tugas. */
    private fun kerjakan(w: Warga, detik: Float) {
        if (w.proyek != null) return dirikanOleh(w, detik)
        val jenis = w.tugas ?: return
        if (w.mengantar) {
            val d = w.depot
            if (d == null || !bersebelahan(w, d.x, d.y, d.jenis.setengah)) return antar(w)
            w.arah = arahKe(d.x + 0.5f - w.x, d.y + 0.5f - w.y)
            w.lamaTaruh += detik
            if (w.lamaTaruh < DETIK_TARUH) return
            w.lamaTaruh = 0f
            w.jenisMuatan?.let { stok[it.ordinal] += w.muatan }
            w.muatan = 0
            w.jenisMuatan = null
            w.mengantar = false
            datangi(w, jenis, w.sasaran)
            return
        }
        val x = w.sasaran % peta.lebar
        val y = w.sasaran / peta.lebar
        if (peta.sumberDi(x, y) != jenis) {
            w.bekerja = false
            if (!datangi(w, jenis, w.sasaran) && w.muatan > 0) { w.tugas = jenis; antar(w) }
            return
        }
        if (!bersebelahan(w, x, y, 0)) {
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

    private fun arahKe(dx: Float, dy: Float) = (kotlin.math.atan2(dy, dx) / (Math.PI / 4)).roundToInt().mod(8)

    fun perbarui(detik: Float) {
        for (w in unit) {
            if (w.jalur.isEmpty()) kerjakan(w, detik) else { w.bekerja = false; w.membangun = false }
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
        majukanLatihan(detik)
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
        tulis(gedung.size)
        for (b in gedung) tulis(b.jenis.ordinal, b.x, b.y, b.kemajuan, b.antrean, b.lamaLatih)
        tulis(unit.size)
        for (w in unit) tulis(
            if (w.prajurit) 1 else 0, w.x, w.y, w.muatan, w.jenisMuatan?.ordinal ?: -1,
            w.tugas?.ordinal ?: -1, w.sasaran, if (w.mengantar) 1 else 0,
            w.proyek?.let { gedung.indexOf(it) } ?: -1, w.depot?.let { gedung.indexOf(it) } ?: -1,
        )
        for ((p, n) in peta.perubahan()) tulis(p, n)
        return data.toFloatArray()
    }

    /** Hanya untuk permainan yang baru dibuat. */
    fun pulihkan(data: FloatArray) {
        var i = stok.size
        if (data.size <= i) return
        val jumlahGedung = data[i++].toInt()
        val awalGedung = i
        i += jumlahGedung * PER_BANGUNAN
        if (jumlahGedung < 1 || data.size <= i) return
        val jumlahUnit = data[i++].toInt()
        val awalUnit = i
        i += jumlahUnit * PER_WARGA
        if (jumlahUnit < 0 || data.size < i || (data.size - i) % 2 != 0) return

        for (j in i until data.size step 2) peta.aturSisa(data[j].toInt(), data[j + 1].toInt())
        for (k in stok.indices) stok[k] = data[k].toInt()
        for (k in 0 until jumlahGedung) {
            var j = awalGedung + k * PER_BANGUNAN
            val jenis = JenisBangunan.values()[data[j++].toInt()]
            val x = data[j++].toInt()
            val y = data[j++].toInt()
            val b = if (k == 0) candi else Bangunan(jenis, x, y).also {
                gedung.add(it)
                peta.tutup(x, y, jenis.setengah, jenis.setengah)
            }
            b.kemajuan = data[j++]
            b.antrean = data[j++].toInt()
            b.lamaLatih = data[j]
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
            w.depot = gedung.getOrNull(data[j].toInt())
            unit.add(w)
        }
    }

    companion object {
        const val MUATAN_MAKS = 10
        const val DETIK_PER_SATUAN = 0.6f
        const val DETIK_TARUH = 1f
        const val KAPASITAS_AWAL = 10
        const val PER_RUMAH = 5
        const val KAPASITAS_MAKS = 50
        const val ANTREAN_MAKS = 5
        private const val JARI_CARI = 8
        private const val PER_WARGA = 10
        private const val PER_BANGUNAN = 6
    }
}
