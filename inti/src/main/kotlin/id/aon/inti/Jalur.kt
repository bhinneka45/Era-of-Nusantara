package id.aon.inti

import kotlin.math.abs

/**
 * Pencarian jalur A* delapan arah, tanpa memotong sudut laut atau gunung, untuk orang [pihak]:
 * gerbangnya sendiri bisa dilewati, gerbang lawan tidak.
 */
class Jalur(private val peta: Peta, private val pihak: Int = PEMAIN) {
    private val n = peta.lebar * peta.tinggi

    /** Nomor daratan tiap petak; petak bernomor sama bisa saling dicapai. -1 = tidak bisa dilalui. */
    private val daratan = IntArray(n) { -1 }

    // Ruang kerja A* dipakai ulang, supaya tiap pencarian tidak membuat larik besar baru.
    private val biaya = FloatArray(n)
    private val asal = IntArray(n)
    private val cap = IntArray(n)
    private var pencarian = 0
    private var tumpukan = IntArray(1024)
    private var kunci = FloatArray(1024)
    private var isi = 0

    init { hitungDaratan() }

    private fun bisa(x: Int, y: Int) = peta.bisaDilalui(x, y, pihak)

    /** Hitung ulang daratan, mis. setelah bangunan baru menutup petak. */
    fun hitungDaratan() {
        daratan.fill(-1)
        val antre = IntArray(n)
        var berikut = 0
        for (awal in 0 until n) {
            if (daratan[awal] >= 0 || !bisa(awal % peta.lebar, awal / peta.lebar)) continue
            var depan = 0
            var belakang = 0
            antre[belakang++] = awal
            daratan[awal] = berikut
            while (depan < belakang) {
                tetangga(antre[depan++]) { t, _ ->
                    if (daratan[t] < 0) { daratan[t] = berikut; antre[belakang++] = t }
                }
            }
            berikut++
        }
    }

    private fun masukkan(p: Int, k: Float) {
        if (isi == tumpukan.size) {
            tumpukan = tumpukan.copyOf(isi * 2)
            kunci = kunci.copyOf(isi * 2)
        }
        var i = isi++
        while (i > 0 && kunci[(i - 1) / 2] > k) {
            val induk = (i - 1) / 2
            tumpukan[i] = tumpukan[induk]; kunci[i] = kunci[induk]
            i = induk
        }
        tumpukan[i] = p; kunci[i] = k
    }

    private fun ambil(): Int {
        val hasil = tumpukan[0]
        val p = tumpukan[--isi]
        val k = kunci[isi]
        var i = 0
        while (2 * i + 1 < isi) {
            var anak = 2 * i + 1
            if (anak + 1 < isi && kunci[anak + 1] < kunci[anak]) anak++
            if (kunci[anak] >= k) break
            tumpukan[i] = tumpukan[anak]; kunci[i] = kunci[anak]
            i = anak
        }
        tumpukan[i] = p; kunci[i] = k
        return hasil
    }

    fun nomorDaratan(petak: Int) = daratan[petak]

    /**
     * Masukkan petak yang baru terbuka (sumber habis) ke daratan tetangganya. Bila petak itu
     * menghubungkan dua daratan (mis. menembus gunung), keduanya disatukan.
     */
    fun buka(petak: Int) {
        if (daratan[petak] >= 0 || !bisa(petak % peta.lebar, petak / peta.lebar)) return
        val sekitar = mutableSetOf<Int>()
        tetangga(petak) { t, _ -> if (daratan[t] >= 0) sekitar.add(daratan[t]) }
        val nomor = sekitar.minOrNull() ?: return
        daratan[petak] = nomor
        if (sekitar.size > 1) for (i in 0 until n) if (daratan[i] in sekitar) daratan[i] = nomor
    }

    private inline fun tetangga(p: Int, aksi: (Int, Float) -> Unit) {
        val x = p % peta.lebar
        val y = p / peta.lebar
        for (dy in -1..1) for (dx in -1..1) {
            if (dx == 0 && dy == 0 || !bisa(x + dx, y + dy)) continue
            if (!peta.tembusPagar(x, y, x + dx, y + dy)) continue
            val serong = dx != 0 && dy != 0
            if (serong && (!bisa(x + dx, y) || !bisa(x, y + dy))) continue
            aksi((y + dy) * peta.lebar + x + dx, if (serong) 1.414f else 1f)
        }
    }

    /**
     * Petak yang baru tertutup dikeluarkan dari daratannya. Bila tetangganya masih saling
     * terhubung di sekitar situ, daratan lain tidak berubah; selain itu semuanya dihitung ulang.
     */
    fun tutup(petak: Int) {
        val nomor = daratan[petak]
        if (nomor < 0 || bisa(petak % peta.lebar, petak / peta.lebar)) return
        daratan[petak] = -1
        val x = petak % peta.lebar
        val y = petak / peta.lebar
        val sisa = HashSet<Int>()
        for (dy in -1..1) for (dx in -1..1) {
            if (x + dx in 0 until peta.lebar && y + dy in 0 until peta.tinggi && daratan[(y + dy) * peta.lebar + x + dx] == nomor) {
                sisa.add((y + dy) * peta.lebar + x + dx)
            }
        }
        val antre = ArrayDeque<Int>()
        val dilihat = HashSet<Int>()
        sisa.firstOrNull()?.let { antre.add(it); dilihat.add(it) }
        while (antre.isNotEmpty()) {
            val p = antre.removeFirst()
            sisa.remove(p)
            if (sisa.isEmpty()) return
            tetangga(p) { t, _ ->
                if (abs(t % peta.lebar - x) <= 3 && abs(t / peta.lebar - y) <= 3 && dilihat.add(t)) antre.add(t)
            }
        }
        if (sisa.isNotEmpty()) hitungDaratan()
    }

    /** [jumlah] petak berbeda yang terdekat dengan (x, y), berada di daratan [nomor], dan memenuhi [boleh]. */
    fun tujuanSekitar(x: Int, y: Int, nomor: Int, jumlah: Int, boleh: (Int) -> Boolean = { true }): List<Int> {
        val awal = y.coerceIn(0, peta.tinggi - 1) * peta.lebar + x.coerceIn(0, peta.lebar - 1)
        val dilihat = BooleanArray(n).also { it[awal] = true }
        val antre = ArrayDeque(listOf(awal))
        val hasil = mutableListOf<Int>()
        while (antre.isNotEmpty() && hasil.size < jumlah) {
            val p = antre.removeFirst()
            if (daratan[p] == nomor && boleh(p)) hasil.add(p)
            val px = p % peta.lebar
            val py = p / peta.lebar
            for ((dx, dy) in ARAH) {
                val nx = px + dx
                val ny = py + dy
                if (nx !in 0 until peta.lebar || ny !in 0 until peta.tinggi) continue
                val t = ny * peta.lebar + nx
                if (!dilihat[t]) { dilihat[t] = true; antre.add(t) }
            }
        }
        return hasil
    }

    /**
     * Daftar petak dari [awal] (tidak termasuk) sampai [tujuan]; kosong bila tidak ada jalan.
     * [tanpaSungai] = tidak boleh masuk sungai, dan tidak memutar lebih jauh dari [batas].
     */
    fun cari(awal: Int, tujuan: Int, tanpaSungai: Boolean = false, batas: Float = Float.MAX_VALUE): List<Int> {
        if (awal == tujuan || daratan[awal] < 0 || daratan[awal] != daratan[tujuan]) return emptyList()
        pencarian++
        isi = 0
        cap[awal] = pencarian
        biaya[awal] = 0f
        asal[awal] = -1
        masukkan(awal, 0f)
        while (isi > 0) {
            val p = ambil()
            if (p == tujuan) break
            tetangga(p) { t, jarak ->
                val sungai = peta.medan(t % peta.lebar, t / peta.lebar) == Medan.SUNGAI
                // Lewat jalan lebih murah, sebanding dengan lebih cepatnya berjalan di sana.
                // Berenang dihitung jauh lebih mahal: jalan dan jembatan lebih dipilih.
                val baru = biaya[p] + if (peta.jalanTanah[t]) jarak / LAJU_JALAN else if (sungai) jarak * BIAYA_RENANG else jarak
                // Tanpa berenang, langkah serong juga tidak boleh memotong sudut petak sungai.
                fun basah(q: Int) = !peta.jalanTanah[q] && peta.medan(q % peta.lebar, q / peta.lebar) == Medan.SUNGAI
                val dilarang = tanpaSungai && (sungai && !peta.jalanTanah[t] ||
                    basah(p / peta.lebar * peta.lebar + t % peta.lebar) || basah(t / peta.lebar * peta.lebar + p % peta.lebar))
                if (!dilarang && baru <= batas && (cap[t] != pencarian || baru < biaya[t])) {
                    cap[t] = pencarian
                    biaya[t] = baru
                    asal[t] = p
                    val dx = abs(t % peta.lebar - tujuan % peta.lebar)
                    val dy = abs(t / peta.lebar - tujuan / peta.lebar)
                    val sisaJarak = maxOf(dx, dy) + 0.414f * minOf(dx, dy)
                    masukkan(t, baru + if (peta.adaJalanTanah) sisaJarak / LAJU_JALAN else sisaJarak)
                }
            }
        }
        if (cap[tujuan] != pencarian) return emptyList()
        return generateSequence(tujuan) { asal[it].takeIf { a -> a >= 0 } }
            .takeWhile { it != awal }.toList().asReversed()
    }

    companion object {
        /** Berjalan di jalan tanah sekian kali lebih cepat daripada di tanah biasa. */
        const val LAJU_JALAN = 1.5f
        /** Seberapa enggan orang berenang: memutar lewat jembatan sejauh sekian kali masih dipilih. */
        const val BIAYA_RENANG = 4f
        private val ARAH = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, -1 to -1, 1 to -1, -1 to 1)
    }
}
