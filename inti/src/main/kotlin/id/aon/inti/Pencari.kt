package id.aon.inti

/** Ruang kerja A*, dipakai bersama semua pencari supaya tiap pencarian tidak membuat larik besar baru. */
internal class RuangJalur(n: Int) {
    val biaya = FloatArray(n)
    val asal = IntArray(n)
    val cap = IntArray(n)
    var pencarian = 0
    val antre = IntArray(n)
}

/** Antrean petak menurut nilainya, yang terkecil lebih dulu. */
internal class Tumpukan {
    private var petak = IntArray(1024)
    private var kunci = FloatArray(1024)
    private var isi = 0
    val kosong get() = isi == 0

    fun kosongkan() { isi = 0 }

    fun masukkan(p: Int, k: Float) {
        if (isi == petak.size) {
            petak = petak.copyOf(isi * 2)
            kunci = kunci.copyOf(isi * 2)
        }
        var i = isi++
        while (i > 0 && kunci[(i - 1) / 2] > k) {
            val induk = (i - 1) / 2
            petak[i] = petak[induk]; kunci[i] = kunci[induk]
            i = induk
        }
        petak[i] = p; kunci[i] = k
    }

    fun ambil(): Int {
        val hasil = petak[0]
        val p = petak[--isi]
        val k = kunci[isi]
        var i = 0
        while (2 * i + 1 < isi) {
            var anak = 2 * i + 1
            if (anak + 1 < isi && kunci[anak + 1] < kunci[anak]) anak++
            if (kunci[anak] >= k) break
            petak[i] = petak[anak]; kunci[i] = kunci[anak]
            i = anak
        }
        petak[i] = p; kunci[i] = k
        return hasil
    }
}

/** Pencari jalan: [Jalur] untuk orang di darat, [Perairan] untuk kapal. */
abstract class Pencari internal constructor(internal val peta: Peta, internal val ruang: RuangJalur) {
    /** Nomor daratan atau perairan [petak]; petak bernomor sama bisa saling dicapai. -1 = tidak bisa dilalui. */
    abstract fun nomorDaratan(petak: Int): Int

    /** Bolehkah berada di petak (x, y). */
    abstract fun bisa(x: Int, y: Int): Boolean

    /** Petak yang dilewati dari [awal] (tidak termasuk) sampai [tujuan]; kosong bila tidak ada jalan. */
    abstract fun rute(awal: Int, tujuan: Int): List<Int>

    /** [jumlah] petak berbeda yang terdekat dengan (x, y), berada di daratan [nomor], dan memenuhi [boleh]. */
    fun tujuanSekitar(x: Int, y: Int, nomor: Int, jumlah: Int, boleh: (Int) -> Boolean = { true }): List<Int> {
        val awal = y.coerceIn(0, peta.tinggi - 1) * peta.lebar + x.coerceIn(0, peta.lebar - 1)
        val hasil = ArrayList<Int>(jumlah)
        if (nomor < 0) return hasil
        val cap = ruang.cap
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

    private companion object {
        val ARAH_X = intArrayOf(1, -1, 0, 0, 1, -1, 1, -1)
        val ARAH_Y = intArrayOf(0, 0, 1, -1, 1, -1, -1, 1)
    }
}
