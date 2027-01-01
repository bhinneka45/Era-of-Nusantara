package id.aon.inti

import kotlin.math.abs

/** Satu bangunan milik kampung di petak (x, y). */
class BangunanKampung(val jenis: JenisBangunan, val ragam: Int, val x: Int, val y: Int, val setengahX: Int, val setengahY: Int)

/**
 * Perkampungan merdeka: tidak dimiliki kerajaan mana pun dan tidak tumbuh. [hasil] = yang dihasilkannya,
 * [gaya] = kode kerajaan yang gaya bangunannya dipakai, (x, y) = letak rumah kepala kampung.
 */
class Kampung(val kode: String, val nama: String, val hasil: Sumber, val gaya: String, val x: Int, val y: Int) {
    val bangunan: List<BangunanKampung> = TATA.map { (j, ragam, d) -> BangunanKampung(j, ragam, x + d[0], y + d[1], d[2], d[3]) }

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
            Triple(JenisBangunan.MENARA, 0, intArrayOf(3, 3, 0, 0)),
        )
    }
}
