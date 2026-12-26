package id.aon.inti

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Ruang gerak orang: yang berhenti tidak berdiri di titik yang sama. Yang sedang berjalan boleh
 * berpapasan. Gajah perlu ruang lebih lapang.
 */
internal class Kerapatan(private val peta: Peta) {
    // Larik bertanda nomor pencatatan, supaya tidak perlu dikosongkan tiap kali dipakai.
    private val untukOrang = IntArray(peta.lebar * peta.tinggi)
    private val untukGajah = IntArray(peta.lebar * peta.tinggi)
    private var catatan = 0

    /** Mulai mencatat petak yang terpakai: letak [penghuni], atau tujuan bagi yang sedang berjalan. */
    fun catat(vararg penghuni: List<Warga>, kecuali: (Warga) -> Boolean = { false }) {
        catatan++
        for (daftar in penghuni) for (w in daftar) if (!w.tidur && w.nyawa > 0 && !kecuali(w)) pakai(petakAkhir(w), w.jenis)
    }

    fun petakAkhir(w: Warga): Int {
        val t = w.jalur.lastOrNull()
        return (t?.second ?: w.y).toInt() * peta.lebar + (t?.first ?: w.x).toInt()
    }

    fun pakai(t: Int, jenis: JenisUnit) {
        untukOrang[t] = catatan
        untukGajah[t] = catatan
        if (jenis != JenisUnit.GAJAH) return
        val x = t % peta.lebar
        if (x > 0) untukGajah[t - 1] = catatan
        if (x < peta.lebar - 1) untukGajah[t + 1] = catatan
        if (t >= peta.lebar) untukGajah[t - peta.lebar] = catatan
        if (t + peta.lebar < untukGajah.size) untukGajah[t + peta.lebar] = catatan
    }

    fun lapang(t: Int, jenis: JenisUnit) = (if (jenis == JenisUnit.GAJAH) untukGajah else untukOrang)[t] != catatan

    /** Bagikan petak di sekitar (x, y) kepada [regu] tanpa ada yang menumpuk, terdekat dulu. */
    fun bagikan(regu: List<Warga>, pencari: Jalur, x: Int, y: Int, nomor: Int): List<Pair<Warga, Int>> {
        val sisa = regu.toMutableList()
        val hasil = ArrayList<Pair<Warga, Int>>()
        pencari.tujuanSekitar(x, y, nomor, regu.size) { t ->
            val w = if (peta.adaGerbang(t % peta.lebar, t / peta.lebar)) null else sisa.firstOrNull { lapang(t, it.jenis) }
            if (w != null) {
                sisa.remove(w)
                pakai(t, w.jenis)
                hasil.add(w to t)
            }
            w != null
        }
        return hasil
    }

    /** Pasangan yang berhenti terlalu rapat, untuk dipisahkan. */
    fun tumpukan(diam: List<Warga>, aksi: (Warga, Warga) -> Unit) {
        for (i in diam.indices) {
            val a = diam[i]
            for (j in i + 1 until diam.size) {
                val b = diam[j]
                if (abs(a.x - b.x) < JARAK_GAJAH && abs(a.y - b.y) < JARAK_GAJAH && terlaluRapat(a, b)) aksi(a, b)
            }
        }
    }

    fun terlaluRapat(a: Warga, b: Warga) = terlaluRapat(a.x, a.y, a.jenis, b)

    fun terlaluRapat(x: Float, y: Float, jenis: JenisUnit, b: Warga) = hypot(x - b.x, y - b.y) < jarak(jenis, b.jenis)

    private fun jarak(a: JenisUnit, b: JenisUnit) = when {
        a == JenisUnit.GAJAH && b == JenisUnit.GAJAH -> JARAK_GAJAH
        a == JenisUnit.GAJAH || b == JenisUnit.GAJAH -> JARAK_ORANG_GAJAH
        else -> JARAK_ORANG
    }

    /** Arah menjauh [a] dari [b]; yang tepat setitik dipisahkan ke arah tetap menurut [kunci]. */
    fun arahJauh(a: Warga, b: Warga, kunci: Int): Pair<Float, Float> {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val d = hypot(dx, dy)
        return if (d > 0.01f) dx / d to dy / d else cos(kunci * 2.4f) to sin(kunci * 2.4f)
    }

    companion object {
        /** Jarak terdekat dua orang yang sama-sama berhenti, dalam petak. */
        const val JARAK_ORANG = 0.7f
        const val JARAK_ORANG_GAJAH = 0.95f
        const val JARAK_GAJAH = 1.35f
        /** Sedekat ini dianggap menumpuk: yang datang belakangan mencari tempat lain untuk berhenti. */
        const val JARAK_TUMPUK = 0.4f
        /** Petak per detik saat yang sedang bekerja atau bertarung bergeser memberi ruang. */
        const val LAJU_GESER = 0.9f
    }
}
