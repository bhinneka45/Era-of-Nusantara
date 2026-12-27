package id.aon.inti

import kotlin.math.abs

/**
 * Laut yang bisa dilayari kapal, sama bagi semua kerajaan. Medannya tidak pernah berubah; hanya
 * dermaga yang menutup beberapa petak. Kapal menjauhi karang di tepi pantai, dan di laut lepas
 * berlayar lurus ke tujuannya, bukan zig-zag dari petak ke petak.
 */
internal class Perairan(peta: Peta, ruang: RuangJalur) : Pencari(peta, ruang) {
    private val lebar = peta.lebar
    private val n = peta.lebar * peta.tinggi
    private val nomor = IntArray(n) { -1 }
    /** Jarak ke pantai atau dermaga terdekat: 1 = bersebelahan, 2, atau [LEPAS] = lebih jauh. */
    private val lega = ByteArray(n)
    private val tumpukan = Tumpukan()
    private var berikut = NOMOR_PERTAMA
    /** Nomor perairan terluas, yaitu laut yang menyambung semua pulau. */
    var utama = -1
        private set

    /** Petak laut yang bersebelahan dengan daratan, tempat kapal bisa merapat. */
    val tepi: IntArray

    init {
        hitung()
        val hasil = ArrayList<Int>()
        for (p in 0 until n) if (nomor[p] == utama && adaDarat(p)) hasil.add(p)
        tepi = hasil.toIntArray()
    }

    private fun adaDarat(p: Int): Boolean {
        for (dy in -1..1) for (dx in -1..1) {
            val x = p % lebar + dx
            val y = p / lebar + dy
            if (x in 0 until lebar && y in 0 until peta.tinggi && peta.medan(x, y).let { it != Medan.LAUT && it != Medan.GUNUNG }) return true
        }
        return false
    }

    override fun bisa(x: Int, y: Int) = peta.bisaDilayari(x, y)

    override fun nomorDaratan(petak: Int) = nomor[petak]

    /** Tidak bersebelahan dengan pantai: cukup lega untuk berlayar lurus. */
    fun lepasPantai(p: Int) = lega[p] >= 2

    private inline fun tetangga(p: Int, aksi: (Int, Float) -> Unit) {
        val x = p % lebar
        val y = p / lebar
        for (dy in -1..1) for (dx in -1..1) {
            if (dx == 0 && dy == 0 || !bisa(x + dx, y + dy)) continue
            val serong = dx != 0 && dy != 0
            if (serong && (!bisa(x + dx, y) || !bisa(x, y + dy))) continue
            aksi((y + dy) * lebar + x + dx, if (serong) 1.414f else 1f)
        }
    }

    /** Hitung semuanya dari awal. */
    fun hitung() {
        nomor.fill(-1)
        berikut = NOMOR_PERTAMA
        var terluas = 0
        utama = -1
        for (awal in 0 until n) {
            if (nomor[awal] >= 0 || !bisa(awal % lebar, awal / lebar)) continue
            val luas = isi(awal)
            if (luas > terluas) { terluas = luas; utama = nomor[awal] }
        }
        hitungLega(0, 0, lebar - 1, peta.tinggi - 1)
    }

    /** Beri nomor baru kepada semua petak yang tersambung dengan [awal]; mengembalikan luasnya. */
    private fun isi(awal: Int): Int {
        val baru = berikut++
        val antre = ruang.antre
        var depan = 0
        var belakang = 0
        antre[belakang++] = awal
        nomor[awal] = baru
        while (depan < belakang) tetangga(antre[depan++]) { t, _ ->
            if (nomor[t] != baru) { nomor[t] = baru; antre[belakang++] = t }
        }
        return belakang
    }

    private fun hitungLega(x0: Int, y0: Int, x1: Int, y1: Int) {
        for (y in maxOf(0, y0)..minOf(peta.tinggi - 1, y1)) for (x in maxOf(0, x0)..minOf(lebar - 1, x1)) {
            val p = y * lebar + x
            lega[p] = 0
            if (!bisa(x, y)) continue
            var jarak = LEPAS
            for (dy in -2..2) for (dx in -2..2) {
                val tx = x + dx
                val ty = y + dy
                // Tepi peta bukan karang.
                if (tx !in 0 until lebar || ty !in 0 until peta.tinggi || bisa(tx, ty)) continue
                jarak = minOf(jarak, maxOf(abs(dx), abs(dy)))
            }
            lega[p] = jarak.toByte()
        }
    }

    /** Dermaga di kotak ini baru dibangun atau hilang. */
    fun ubah(x0: Int, y0: Int, x1: Int, y1: Int) {
        hitungLega(x0 - 2, y0 - 2, x1 + 2, y1 + 2)
        for (y in y0..y1) for (x in x0..x1) if (x in 0 until lebar && y in 0 until peta.tinggi) {
            val p = y * lebar + x
            if (!bisa(x, y)) nomor[p] = -1
        }
        // Yang terbuka lagi mengikuti laut di sebelahnya.
        repeat(maxOf(x1 - x0, y1 - y0) + 1) {
            for (y in y0..y1) for (x in x0..x1) {
                val p = y * lebar + x
                if (bisa(x, y) && nomor[p] < 0) tetangga(p) { t, _ -> if (nomor[p] < 0) nomor[p] = nomor[t] }
            }
        }
        // Bila air di sekitarnya masih saling tersambung lewat dekat, sisanya pasti juga.
        val batas = 6
        val sekitar = ArrayList<Int>()
        for (y in y0 - 1..y1 + 1) for (x in x0 - 1..x1 + 1) if (bisa(x, y)) sekitar.add(y * lebar + x)
        if (sekitar.isEmpty()) return
        val dilihat = HashSet<Int>()
        val tunggu = ArrayDeque<Int>()
        tunggu.add(sekitar[0])
        dilihat.add(sekitar[0])
        while (tunggu.isNotEmpty()) tetangga(tunggu.removeFirst()) { t, _ ->
            if (t % lebar in x0 - batas..x1 + batas && t / lebar in y0 - batas..y1 + batas && dilihat.add(t)) tunggu.add(t)
        }
        if (sekitar.any { it !in dilihat || nomor[it] != nomor[sekitar[0]] }) hitung()
    }

    override fun rute(awal: Int, tujuan: Int): List<Int> {
        val asalNomor = nomor[awal]
        if (awal == tujuan || asalNomor < 0 || asalNomor != nomor[tujuan]) return emptyList()
        if (lurus(awal, tujuan)) return listOf(tujuan)
        val cap = ruang.cap
        val biaya = ruang.biaya
        val asal = ruang.asal
        val pencarian = ++ruang.pencarian
        tumpukan.kosongkan()
        cap[awal] = pencarian
        biaya[awal] = 0f
        asal[awal] = -1
        tumpukan.masukkan(awal, 0f)
        val tx = tujuan % lebar
        val ty = tujuan / lebar
        while (!tumpukan.kosong) {
            val p = tumpukan.ambil()
            if (p == tujuan) break
            tetangga(p) { t, jarak ->
                val baru = biaya[p] + jarak * when (lega[t].toInt()) { 1 -> BIAYA_KARANG; 2 -> BIAYA_TEPI; else -> 1f }
                if (cap[t] != pencarian || baru < biaya[t]) {
                    cap[t] = pencarian
                    biaya[t] = baru
                    asal[t] = p
                    val dx = abs(t % lebar - tx)
                    val dy = abs(t / lebar - ty)
                    tumpukan.masukkan(t, baru + TERGESA * (maxOf(dx, dy) + 0.414f * minOf(dx, dy)))
                }
            }
        }
        if (cap[tujuan] != pencarian) return emptyList()
        val petak = generateSequence(tujuan) { asal[it].takeIf { a -> a >= 0 } }.takeWhile { it != awal }.toList().asReversed()
        return luruskan(awal, petak)
    }

    /** Lewati titik-titik di antara dua petak yang bisa dilayari lurus. */
    private fun luruskan(awal: Int, petak: List<Int>): List<Int> {
        val hasil = ArrayList<Int>()
        var pangkal = awal
        var i = 0
        while (i < petak.size) {
            while (i + 1 < petak.size && lurus(pangkal, petak[i + 1])) i++
            pangkal = petak[i++]
            hasil.add(pangkal)
        }
        return hasil
    }

    /** Garis dari pusat petak [a] ke pusat [b] seluruhnya di air yang lega; hanya kedua ujungnya boleh di tepi pantai. */
    fun lurus(a: Int, b: Int): Boolean {
        val ax = a % lebar
        val ay = a / lebar
        val dx = b % lebar - ax
        val dy = b / lebar - ay
        val langkah = maxOf(abs(dx), abs(dy)) * 2
        for (i in 0..langkah) {
            // Pembulatan ke petak terdekat dengan bilangan bulat, supaya sama di semua HP.
            val x = ax + Math.floorDiv(2 * dx * i + langkah, 2 * langkah.coerceAtLeast(1))
            val y = ay + Math.floorDiv(2 * dy * i + langkah, 2 * langkah.coerceAtLeast(1))
            val p = y * lebar + x
            if (lega[p] < 2 && (p != a && p != b || langkah <= 2)) return false
        }
        return true
    }

    companion object {
        private const val LEPAS = 3
        /** Jauh di atas nomor daratan mana pun, jadi daratan dan perairan tidak pernah dianggap sama. */
        const val NOMOR_PERTAMA = 1 shl 28
        private const val BIAYA_KARANG = 2.5f
        private const val BIAYA_TEPI = 1.4f
        /** Sisa jarak dihitung sedikit lebih mahal: rute panjang jauh lebih cepat ditemukan, dan hampir sama pendeknya. */
        private const val TERGESA = 1.25f
    }
}
