package id.aon.inti

import kotlin.math.abs

/** Ruang kerja A*, dipakai bersama semua pihak supaya tiap pencarian tidak membuat larik besar baru. */
internal class RuangJalur(n: Int) {
    val biaya = FloatArray(n)
    val asal = IntArray(n)
    val cap = IntArray(n)
    var pencarian = 0
    val antre = IntArray(n)
}

/**
 * Pencarian jalur A* delapan arah, tanpa memotong sudut laut atau gunung, untuk orang [pihak]:
 * gerbangnya sendiri bisa dilewati, gerbang lawan tidak.
 */
class Jalur internal constructor(
    private val peta: Peta, private val pihak: Int, private val daratan: Daratan, private val ruang: RuangJalur,
) {
    constructor(peta: Peta, pihak: Int = PEMAIN) : this(peta, pihak, Daratan(peta), RuangJalur(peta.lebar * peta.tinggi))

    private val biaya = ruang.biaya
    private val asal = ruang.asal
    private val cap = ruang.cap
    private var tumpukan = IntArray(1024)
    private var kunci = FloatArray(1024)
    private var isi = 0

    private fun bisa(x: Int, y: Int) = peta.bisaDilalui(x, y, pihak)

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

    /** Nomor daratan [petak] bagi pihak ini; petak bernomor sama bisa saling dicapai. -1 = tidak bisa dilalui. */
    fun nomorDaratan(petak: Int) = daratan.nomor(petak, pihak)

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

    /** [jumlah] petak berbeda yang terdekat dengan (x, y), berada di daratan [nomor], dan memenuhi [boleh]. */
    fun tujuanSekitar(x: Int, y: Int, nomor: Int, jumlah: Int, boleh: (Int) -> Boolean = { true }): List<Int> {
        val awal = y.coerceIn(0, peta.tinggi - 1) * peta.lebar + x.coerceIn(0, peta.lebar - 1)
        val hasil = ArrayList<Int>(jumlah)
        if (nomor < 0) return hasil
        val dilihat = ++ruang.pencarian
        val antre = ruang.antre
        var depan = 0
        var belakang = 0
        antre[belakang++] = awal
        cap[awal] = dilihat
        while (depan < belakang && hasil.size < jumlah) {
            val p = antre[depan++]
            if (nomorDaratan(p) == nomor && boleh(p)) hasil.add(p)
            val px = p % peta.lebar
            val py = p / peta.lebar
            for (i in ARAH_X.indices) {
                val nx = px + ARAH_X[i]
                val ny = py + ARAH_Y[i]
                if (nx < 0 || ny < 0 || nx >= peta.lebar || ny >= peta.tinggi) continue
                val t = ny * peta.lebar + nx
                if (cap[t] != dilihat) { cap[t] = dilihat; antre[belakang++] = t }
            }
        }
        return hasil
    }

    /**
     * Daftar petak dari [awal] (tidak termasuk) sampai [tujuan]; kosong bila tidak ada jalan.
     * [tanpaSungai] = tidak boleh masuk sungai, dan tidak memutar lebih jauh dari [batas].
     */
    fun cari(awal: Int, tujuan: Int, tanpaSungai: Boolean = false, batas: Float = Float.MAX_VALUE): List<Int> {
        val nomor = nomorDaratan(awal)
        if (awal == tujuan || nomor < 0 || nomor != nomorDaratan(tujuan)) return emptyList()
        val pencarian = ++ruang.pencarian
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
        private val ARAH_X = intArrayOf(1, -1, 0, 0, 1, -1, 1, -1)
        private val ARAH_Y = intArrayOf(0, 0, 1, -1, 1, -1, -1, 1)
    }
}
