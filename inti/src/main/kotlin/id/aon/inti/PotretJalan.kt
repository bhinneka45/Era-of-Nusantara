package id.aon.inti

/**
 * Potret jaringan jalan pada satu saat. Isinya tidak pernah berubah, jadi aman dibaca dari utas
 * lain yang sedang menggambar tanah. [ujung] = petak jalan di depan pintu dan arah ke bangunannya.
 */
class PotretJalan internal constructor(peta: Peta, jalan: Set<Int>, val ujung: List<Ujung>) {
    /** Petak ([x], [y]) di depan pintu; bangunannya di arah ([dx], [dy]). */
    class Ujung(val x: Int, val y: Int, val dx: Int, val dy: Int)

    private val lebar = peta.lebar
    private val tinggi = peta.tinggi
    private val isi = BooleanArray(lebar * tinggi).also { for (p in jalan) it[p] = true }

    /** Petak jalan di darat, dan yang di sungai (jembatan), dari yang paling belakang di layar. */
    val darat: List<Int>
    val jembatan: List<Int>

    init {
        val (air, tanah) = jalan.sortedBy { it % lebar + it / lebar }
            .partition { peta.medan(it % lebar, it / lebar) == Medan.SUNGAI }
        darat = tanah
        jembatan = air
    }

    private val petakJembatan = jembatan.toHashSet()

    fun ada(x: Int, y: Int) = x in 0 until lebar && y in 0 until tinggi && isi[y * lebar + x]
    fun jembatanDi(x: Int, y: Int) = x in 0 until lebar && y in 0 until tinggi && y * lebar + x in petakJembatan
    fun diDepanPintu(x: Int, y: Int) = ujung.any { it.x == x && it.y == y }

    /**
     * Arah (indeks [ARAH], berurutan naik) petak jalan yang tersambung ke (x, y). Serong hanya
     * bila tidak ada sambungan siku di antaranya, jadi dua arah selalu terpisah minimal 90 derajat.
     */
    fun arah(x: Int, y: Int): List<Int> = ARAH.indices.filter {
        val (dx, dy) = ARAH[it]
        ada(x + dx, y + dy) && (dx == 0 || dy == 0 || !ada(x + dx, y) && !ada(x, y + dy))
    }

    companion object {
        /** Delapan arah mulai (1, 0) memutar ke (0, 1), sama dengan urutan gambar jembatan. */
        val ARAH = listOf(1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1, 0 to -1, 1 to -1)
    }
}
