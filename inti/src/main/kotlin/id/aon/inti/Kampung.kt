package id.aon.inti

import kotlin.math.abs

/** Satu bangunan milik kampung di petak (x, y). */
class BangunanKampung(val jenis: JenisBangunan, val ragam: Int, val x: Int, val y: Int, val setengahX: Int, val setengahY: Int)

/**
 * Perkampungan merdeka: tidak dimiliki kerajaan mana pun dan tidak tumbuh. [hasil] = yang dihasilkannya,
 * [gaya] = kode kerajaan yang gaya bangunannya dipakai, (x, y) = letak rumah kepala kampung.
 */
class Kampung(val kode: String, val nama: String, val hasil: Sumber, val gaya: String, val x: Int, val y: Int) {
    private val daftar = TATA.mapTo(ArrayList()) { (j, ragam, d) -> BangunanKampung(j, ragam, x + d[0], y + d[1], d[2], d[3]) }
    /** Bangunan asal, disusul rumah yang didirikan selama wilayahnya berkembang. */
    val bangunan: List<BangunanKampung> get() = daftar
    val rumahBaru: List<BangunanKampung> get() = daftar.subList(TATA.size, daftar.size)

    internal fun dirikanRumah(x: Int, y: Int) { daftar.add(BangunanKampung(JenisBangunan.RUMAH, daftar.size % 2, x, y, 1, 0)) }
    internal fun lupakanRumahBaru() { while (daftar.size > TATA.size) daftar.removeAt(daftar.size - 1) }

    /** Tanah kampung, ditambah [lebih] petak di tiap sisi. */
    fun berisi(tx: Int, ty: Int, lebih: Int = 0) = abs(tx - x) <= JARI + lebih && abs(ty - y) <= JARI + lebih

    fun bangunanDi(tx: Int, ty: Int) = bangunan.firstOrNull { abs(tx - it.x) <= it.setengahX && abs(ty - it.y) <= it.setengahY }

    companion object {
        const val JARI = 5

        /** Jenis, ragam gambar, lalu dx, dy, setengahX, setengahY. */
        private val TATA = listOf(
            Triple(JenisBangunan.ISTANA, 0, intArrayOf(0, 0, 1, 1)),
            Triple(JenisBangunan.RUMAH, 0, intArrayOf(-3, -2, 1, 0)),
            Triple(JenisBangunan.RUMAH, 1, intArrayOf(-3, 2, 1, 0)),
            Triple(JenisBangunan.RUMAH, 0, intArrayOf(3, -2, 1, 0)),
            Triple(JenisBangunan.LUMBUNG, 0, intArrayOf(0, 4, 0, 0)),
        )
    }
}
