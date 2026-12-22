package id.aon.inti

import java.util.PriorityQueue
import kotlin.math.abs

/** Pencarian jalur A* delapan arah, tanpa memotong sudut laut atau gunung. */
class Jalur(private val peta: Peta) {
    private val n = peta.lebar * peta.tinggi

    /** Nomor daratan tiap petak; petak bernomor sama bisa saling dicapai. -1 = tidak bisa dilalui. */
    private val daratan = IntArray(n) { -1 }.also { nomor ->
        var berikut = 0
        for (awal in 0 until n) {
            if (nomor[awal] >= 0 || !peta.bisaDilalui(awal % peta.lebar, awal / peta.lebar)) continue
            val antre = ArrayDeque(listOf(awal))
            nomor[awal] = berikut
            while (antre.isNotEmpty()) {
                tetangga(antre.removeFirst()) { t, _ ->
                    if (nomor[t] < 0) { nomor[t] = berikut; antre.add(t) }
                }
            }
            berikut++
        }
    }

    fun nomorDaratan(petak: Int) = daratan[petak]

    /**
     * Masukkan petak yang baru terbuka (sumber habis) ke daratan tetangganya. Bila petak itu
     * menghubungkan dua daratan (mis. menembus gunung), keduanya disatukan.
     */
    fun buka(petak: Int) {
        if (daratan[petak] >= 0 || !peta.bisaDilalui(petak % peta.lebar, petak / peta.lebar)) return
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
            if (dx == 0 && dy == 0 || !peta.bisaDilalui(x + dx, y + dy)) continue
            val serong = dx != 0 && dy != 0
            if (serong && (!peta.bisaDilalui(x + dx, y) || !peta.bisaDilalui(x, y + dy))) continue
            aksi((y + dy) * peta.lebar + x + dx, if (serong) 1.414f else 1f)
        }
    }

    /** [jumlah] petak berbeda yang terdekat dengan (x, y) dan berada di daratan [nomor]. */
    fun tujuanSekitar(x: Int, y: Int, nomor: Int, jumlah: Int): List<Int> {
        val awal = y.coerceIn(0, peta.tinggi - 1) * peta.lebar + x.coerceIn(0, peta.lebar - 1)
        val dilihat = BooleanArray(n).also { it[awal] = true }
        val antre = ArrayDeque(listOf(awal))
        val hasil = mutableListOf<Int>()
        while (antre.isNotEmpty() && hasil.size < jumlah) {
            val p = antre.removeFirst()
            if (daratan[p] == nomor) hasil.add(p)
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

    /** Daftar petak dari [awal] (tidak termasuk) sampai [tujuan]; kosong bila tidak ada jalan. */
    fun cari(awal: Int, tujuan: Int): List<Int> {
        if (awal == tujuan || daratan[awal] < 0 || daratan[awal] != daratan[tujuan]) return emptyList()
        val biaya = FloatArray(n) { Float.MAX_VALUE }
        val asal = IntArray(n) { -1 }
        val antre = PriorityQueue<Pair<Float, Int>>(compareBy { it.first })
        biaya[awal] = 0f
        antre.add(0f to awal)
        while (antre.isNotEmpty()) {
            val p = antre.poll().second
            if (p == tujuan) break
            tetangga(p) { t, jarak ->
                val baru = biaya[p] + jarak
                if (baru < biaya[t]) {
                    biaya[t] = baru
                    asal[t] = p
                    val dx = abs(t % peta.lebar - tujuan % peta.lebar)
                    val dy = abs(t / peta.lebar - tujuan / peta.lebar)
                    antre.add(baru + maxOf(dx, dy) + 0.414f * minOf(dx, dy) to t)
                }
            }
        }
        return generateSequence(tujuan) { asal[it].takeIf { a -> a >= 0 } }
            .takeWhile { it != awal }.toList().asReversed()
    }

    private companion object {
        val ARAH = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, -1 to -1, 1 to -1, -1 to 1)
    }
}
