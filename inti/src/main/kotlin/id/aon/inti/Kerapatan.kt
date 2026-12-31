package id.aon.inti

import kotlin.math.abs

/**
 * Ruang gerak orang: yang berhenti tidak berdiri di titik yang sama. Yang sedang berjalan boleh
 * berpapasan. Gajah dan kapal besar perlu ruang lebih lapang.
 */
internal class Kerapatan(private val peta: Peta) {
    // Larik bertanda nomor pencatatan, supaya tidak perlu dikosongkan tiap kali dipakai.
    private val untukOrang = IntArray(peta.lebar * peta.tinggi)
    private val untukGajah = IntArray(peta.lebar * peta.tinggi)
    private var catatan = 0

    /** Mulai mencatat petak yang terpakai: letak orang semua [pihak], atau tujuan bagi yang sedang berjalan. */
    inline fun catat(pihak: List<Pihak>, kecuali: (Warga) -> Boolean = { false }) {
        catatan++
        for (s in pihak) for (w in s.unit) if (!w.tidur && w.nyawa > 0 && !kecuali(w)) pakai(petakAkhir(w), w.jenis)
    }

    fun petakAkhir(w: Warga): Int {
        val t = w.jalur.lastOrNull()
        return (t?.second ?: w.y).toInt() * peta.lebar + (t?.first ?: w.x).toInt()
    }

    fun pakai(t: Int, jenis: JenisUnit) {
        untukOrang[t] = catatan
        untukGajah[t] = catatan
        if (!jenis.besar) return
        val x = t % peta.lebar
        if (jenis.laut) {
            // Kapal juga tidak bersebelahan serong.
            for (dy in -1..1) for (dx in -1..1) {
                val p = t + dy * peta.lebar + dx
                if (x + dx in 0 until peta.lebar && p in untukGajah.indices) untukGajah[p] = catatan
            }
            return
        }
        if (x > 0) untukGajah[t - 1] = catatan
        if (x < peta.lebar - 1) untukGajah[t + 1] = catatan
        if (t >= peta.lebar) untukGajah[t - peta.lebar] = catatan
        if (t + peta.lebar < untukGajah.size) untukGajah[t + peta.lebar] = catatan
    }

    fun lapang(t: Int, jenis: JenisUnit) = (if (jenis.besar) untukGajah else untukOrang)[t] != catatan

    /** Bagikan petak di sekitar (x, y) kepada [regu] tanpa ada yang menumpuk, terdekat dulu. */
    fun bagikan(regu: List<Warga>, pencari: Pencari, x: Int, y: Int, nomor: Int): List<Pair<Warga, Int>> {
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

    // Urutan orang di tiap petak: [kepala] = yang terakhir dicatat, [sebelum] = sambungannya.
    private val kepala = IntArray(peta.lebar * peta.tinggi)
    private val capKepala = IntArray(peta.lebar * peta.tinggi)
    private var hitungan = 0
    private var sebelum = IntArray(256)

    /** Pasangan yang berhenti terlalu rapat, untuk dipisahkan. [aksi] juga mendapat nomor urut yang kedua. */
    fun tumpukan(diam: List<Warga>, aksi: (Warga, Warga, Int) -> Unit) {
        hitungan++
        if (sebelum.size < diam.size) sebelum = IntArray(diam.size * 2)
        for (i in diam.indices) {
            val t = petakAkhir(diam[i])
            sebelum[i] = if (capKepala[t] == hitungan) kepala[t] else -1
            capKepala[t] = hitungan
            kepala[t] = i
        }
        val dekat = ArrayList<Int>()
        for (i in diam.indices) {
            val a = diam[i]
            // Hanya sesama gajah atau kapal yang bisa terlalu rapat dari dua petak jauhnya.
            val r = if (a.jenis.besar) 2 else 1
            val t = petakAkhir(a)
            val x = t % peta.lebar
            val y = t / peta.lebar
            for (b in maxOf(0, y - r)..minOf(peta.tinggi - 1, y + r)) for (c in maxOf(0, x - r)..minOf(peta.lebar - 1, x + r)) {
                val p = b * peta.lebar + c
                if (capKepala[p] != hitungan) continue
                var j = kepala[p]
                while (j >= 0) { if (j > i) dekat.add(j); j = sebelum[j] }
            }
            if (dekat.isEmpty()) continue
            dekat.sort()
            for (j in dekat) if (terlaluRapat(a, diam[j])) aksi(a, diam[j], j)
            dekat.clear()
        }
    }

    fun terlaluRapat(a: Warga, b: Warga) = terlaluRapat(a.x, a.y, a.jenis, b)

    fun terlaluRapat(x: Float, y: Float, jenis: JenisUnit, b: Warga) = hypot(x - b.x, y - b.y) < jarak(jenis, b.jenis)

    private fun jarak(a: JenisUnit, b: JenisUnit) = when {
        a.laut != b.laut -> 0f
        a.laut -> if (a.besar && b.besar) JARAK_KAPAL else JARAK_PERAHU
        a.golongan == JenisUnit.GAJAH && b.golongan == JenisUnit.GAJAH -> JARAK_GAJAH
        a.golongan == JenisUnit.GAJAH || b.golongan == JenisUnit.GAJAH -> JARAK_ORANG_GAJAH
        else -> JARAK_ORANG
    }

    /** Arah menjauh [a] dari [b]; yang tepat setitik dipisahkan ke arah tetap menurut [kunci]. */
    fun arahJauh(a: Warga, b: Warga, kunci: Int): Pair<Float, Float> {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val d = hypot(dx, dy)
        return if (d > 0.01f) dx / d to dy / d else ACAK_ARAH[kunci % ACAK_ARAH.size]
    }

    companion object {
        /** Arah tetap yang tersebar merata, untuk memisahkan yang tepat setitik. */
        private val ACAK_ARAH = listOf(1f to 0f, -0.74f to 0.68f, 0.09f to -1f, 0.61f to 0.79f, -0.98f to -0.17f, 0.84f to -0.54f, -0.26f to 0.97f)
        /** Jarak terdekat dua orang yang sama-sama berhenti, dalam petak. */
        const val JARAK_ORANG = 0.7f
        const val JARAK_ORANG_GAJAH = 0.95f
        const val JARAK_GAJAH = 1.35f
        /**
         * Untuk kapal harus di bawah jarak tempat yang dibagikan [pakai] (2 petak antar kapal besar,
         * 1 petak lainnya). Bila di atasnya, armada yang sudah sampai terus saling menyingkir.
         */
        const val JARAK_KAPAL = 1.95f
        const val JARAK_PERAHU = 0.95f
        /** Sedekat ini dianggap menumpuk: yang datang belakangan mencari tempat lain untuk berhenti. */
        const val JARAK_TUMPUK = 0.4f
        const val JARAK_TUMPUK_KAPAL = 1f
        /** Petak per detik saat yang sedang bekerja atau bertarung bergeser memberi ruang. */
        const val LAJU_GESER = 0.9f
    }
}
