package id.aon.inti

import kotlin.math.abs

/**
 * Pencarian jalur A* delapan arah, tanpa memotong sudut laut atau gunung, untuk orang [pihak]:
 * gerbangnya sendiri bisa dilewati, gerbang lawan tidak.
 */
class Jalur internal constructor(
    peta: Peta, private val pihak: Int, private val daratan: Daratan, ruang: RuangJalur,
) : Pencari(peta, ruang) {
    constructor(peta: Peta, pihak: Int = PEMAIN) : this(peta, pihak, Daratan(peta), RuangJalur(peta.lebar * peta.tinggi))

    private val biaya = ruang.biaya
    private val asal = ruang.asal
    private val cap = ruang.cap
    private val tumpukan = Tumpukan()

    override fun bisa(x: Int, y: Int) = peta.bisaDilalui(x, y, pihak)

    /** Nomor daratan [petak] bagi pihak ini; petak bernomor sama bisa saling dicapai. -1 = tidak bisa dilalui. */
    override fun nomorDaratan(petak: Int) = daratan.nomor(petak, pihak)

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

    override fun rute(awal: Int, tujuan: Int) = cari(awal, tujuan)

    /**
     * Daftar petak dari [awal] (tidak termasuk) sampai [tujuan]; kosong bila tidak ada jalan.
     * [tanpaSungai] = tidak boleh masuk sungai, dan tidak memutar lebih jauh dari [batas].
     */
    fun cari(awal: Int, tujuan: Int, tanpaSungai: Boolean = false, batas: Float = Float.MAX_VALUE, luar: Float = 1f): List<Int> {
        val nomor = nomorDaratan(awal)
        if (awal == tujuan || nomor < 0 || nomor != nomorDaratan(tujuan)) return emptyList()
        val pencarian = ++ruang.pencarian
        tumpukan.kosongkan()
        cap[awal] = pencarian
        biaya[awal] = 0f
        asal[awal] = -1
        tumpukan.masukkan(awal, 0f)
        while (!tumpukan.kosong) {
            val p = tumpukan.ambil()
            if (p == tujuan) break
            tetangga(p) { t, jarak ->
                val sungai = peta.medan(t % peta.lebar, t / peta.lebar) == Medan.SUNGAI
                // Lewat jalan lebih murah, sebanding dengan lebih cepatnya berjalan di sana.
                // Berenang dihitung jauh lebih mahal: jalan dan jembatan lebih dipilih.
                val baru = biaya[p] + if (peta.jalanTanah[t]) jarak / LAJU_JALAN else if (sungai) jarak * maxOf(BIAYA_RENANG, luar) else jarak * luar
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
                    tumpukan.masukkan(t, baru + if (peta.adaJalanTanah) sisaJarak / LAJU_JALAN else sisaJarak)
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
        /** Warga enggan meninggalkan jalan: tanah biasa terasa sekian kali lebih jauh. */
        const val ENGGAN_LUAR_JALAN = 2.5f
        /** Seberapa enggan orang berenang: memutar lewat jembatan sejauh sekian kali masih dipilih. */
        const val BIAYA_RENANG = 4f
    }
}
