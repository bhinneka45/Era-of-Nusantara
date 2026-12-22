package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

class Warga(var x: Float, var y: Float) {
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
class Permainan(val peta: Peta, jumlahWarga: Int = 6) {
    private val pencari = Jalur(peta)

    val warga: List<Warga> = peta.kerajaan.first().let { kota ->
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

    private val stok = IntArray(Sumber.values().size)
    fun stok(s: Sumber) = stok[s.ordinal]

    /** Tempat mengantar hasil: candi ibu kota pemain. */
    private val candi = peta.benda.first { it.gambar == "candi_${peta.kerajaan.first().nama.lowercase()}" }

    val adaKegiatan get() = warga.any { it.berjalan || it.tugas != null }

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

    /** Suruh warga terpilih berjalan ke sekitar (x, y). Mengembalikan jumlah yang berangkat. */
    fun perintahkan(x: Float, y: Float): Int {
        val terpilih = warga.filter { it.terpilih }
        if (terpilih.isEmpty()) return 0
        terpilih.forEach { it.tugas = null; it.bekerja = false; it.lamaTaruh = 0f }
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
        for (w in warga.filter { it.terpilih }) {
            if (w.jenisMuatan != jenis) { w.muatan = 0; w.jenisMuatan = null }
            w.tugas = jenis
            w.sasaran = y * peta.lebar + x
            w.mengantar = false
            w.bekerja = false
            w.lamaTaruh = 0f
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
        // Sisi depan candi (tangga, arah +x) diutamakan.
        val t = tempatBerdiri(w, candi.x, candi.y, candi.setengahX) { dx, _ -> if (dx == candi.setengahX + 1) 0f else 6f }
        if (t == null) w.tugas = null else tuju(w, t)
    }

    /** Langkah berikut untuk warga yang sedang diam tetapi punya tugas. */
    private fun kerjakan(w: Warga, detik: Float) {
        val jenis = w.tugas ?: return
        if (w.mengantar) {
            if (!bersebelahan(w, candi.x, candi.y, candi.setengahX)) return antar(w)
            w.arah = arahKe(candi.x + 0.5f - w.x, candi.y + 0.5f - w.y)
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
        for (w in warga) {
            if (w.jalur.isEmpty()) kerjakan(w, detik) else w.bekerja = false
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
    }

    private fun laju(w: Warga) = when (peta.medan(w.x.toInt(), w.y.toInt())) {
        Medan.SUNGAI -> 0.8f
        Medan.HUTAN -> 1.3f
        else -> 1.8f
    }

    /** Stok, warga beserta tugasnya, dan petak sumber yang berubah; untuk saat aplikasi dihentikan sistem. */
    fun simpan(): FloatArray {
        val data = mutableListOf<Float>()
        stok.forEach { data.add(it.toFloat()) }
        for (w in warga) {
            data.add(w.x); data.add(w.y)
            data.add(w.muatan.toFloat())
            data.add((w.jenisMuatan?.ordinal ?: -1).toFloat())
            data.add((w.tugas?.ordinal ?: -1).toFloat())
            data.add(w.sasaran.toFloat())
            data.add(if (w.mengantar) 1f else 0f)
        }
        for ((p, n) in peta.perubahan()) { data.add(p.toFloat()); data.add(n.toFloat()) }
        return data.toFloatArray()
    }

    fun pulihkan(data: FloatArray) {
        val kepala = stok.size + warga.size * PER_WARGA
        if (data.size < kepala || (data.size - kepala) % 2 != 0) return
        for (i in kepala until data.size step 2) {
            peta.aturSisa(data[i].toInt(), data[i + 1].toInt())
            if (data[i + 1].toInt() <= 0) pencari.buka(data[i].toInt())
        }
        for (i in stok.indices) stok[i] = data[i].toInt()
        val jenis = Sumber.values()
        warga.forEachIndexed { i, w ->
            var j = stok.size + i * PER_WARGA
            w.x = data[j++]; w.y = data[j++]
            w.muatan = data[j++].toInt()
            w.jenisMuatan = jenis.getOrNull(data[j++].toInt())
            w.tugas = jenis.getOrNull(data[j++].toInt())
            w.sasaran = data[j++].toInt()
            w.mengantar = data[j] == 1f
            w.bekerja = false
            w.lamaTaruh = 0f
            w.jalur.clear()
        }
    }

    companion object {
        const val MUATAN_MAKS = 10
        const val DETIK_PER_SATUAN = 0.6f
        const val DETIK_TARUH = 1f
        private const val JARI_CARI = 8
        private const val PER_WARGA = 7
    }
}
