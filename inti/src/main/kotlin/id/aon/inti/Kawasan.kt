package id.aon.inti

/** Tanah berbentuk bulat di sekitar satu bangunan: petak yang tengahnya sejauh paling banyak [jari] dari petak (x, y). */
class Bulatan(val x: Int, val y: Int, val jari: Float) {
    internal fun memuat(tx: Int, ty: Int): Boolean {
        val dx = tx - x
        val dy = ty - y
        return dx * dx + dy * dy <= jari * jari
    }
}

/**
 * Kawasan bangun satu kerajaan, untuk digambar: seluruh [inti], ditambah semua [luas] kecuali bagian
 * yang masuk tanah kerajaan [lain].
 */
class Kawasan internal constructor(val inti: Bulatan, val luas: List<Bulatan>, val lain: List<Bulatan>)

/**
 * Aturan tempat mendirikan bangunan. Tanah inti di sekitar pusat kota selalu milik kerajaannya. Tiap
 * bangunan yang sudah jadi menambah tanah di sekelilingnya, jadi kota meluas setapak demi setapak,
 * tetapi tidak bisa masuk ke tanah kerajaan lain yang masih berdiri.
 */
internal class TanahKota(private val pihak: List<Pihak>) {
    /** Pagar dan menara tidak meluaskan kota, supaya tidak bisa dijulurkan ke arah lawan. */
    private fun meluaskan(b: Bangunan) = b.selesai && !b.runtuh && !b.jenis.pertahanan

    /** Pagar dan menara boleh mengelilingi bangunan yang paling tepi, dan dermaga boleh menjorok ke laut. */
    private fun lebih(jenis: JenisBangunan) = if (jenis.longgar) Permainan.LEBIH_PAGAR else 0f

    private fun dekat(b: Bangunan, x: Int, y: Int, jari: Float): Boolean {
        val dx = x - b.x
        val dy = y - b.y
        return dx * dx + dy * dy <= jari * jari
    }

    private fun petakMilik(s: Pihak, x: Int, y: Int, lebih: Float, kecuali: Bangunan? = null) =
        dekat(s.candi, x, y, Permainan.JARI_KAWASAN + lebih) ||
            s.gedung.any { it !== kecuali && meluaskan(it) && dekat(it, x, y, Permainan.JARI_LUAS + lebih) } && !petakLain(s, x, y)

    /** Petak (x, y) termasuk tanah kerajaan selain [s] yang belum kalah. */
    private fun petakLain(s: Pihak, x: Int, y: Int) = pihak.any { o ->
        o !== s && !o.kalah && o.gedung.isNotEmpty() &&
            (dekat(o.candi, x, y, Permainan.JARI_KAWASAN) || o.gedung.any { meluaskan(it) && dekat(it, x, y, Permainan.JARI_LUAS) })
    }

    private inline fun tapak(jenis: JenisBangunan, x: Int, y: Int, syarat: (Int, Int) -> Boolean): Boolean {
        val r = jenis.setengah
        for (ty in y - r..y + r) for (tx in x - r..x + r) if (!syarat(tx, ty)) return false
        return true
    }

    /**
     * Seluruh tapak [jenis] di (x, y) berada di tanah [s]. Yang [JenisBangunan.longgar] boleh sedikit di luarnya.
     * Tanah di sekitar bangunan [kecuali], yang hendak dipindahkan, tidak dihitung.
     */
    fun muat(s: Pihak, jenis: JenisBangunan, x: Int, y: Int, kecuali: Bangunan? = null): Boolean {
        if (s.gedung.isEmpty()) return false
        val lebih = lebih(jenis)
        return tapak(jenis, x, y) { tx, ty -> petakMilik(s, tx, ty, lebih, kecuali) }
    }

    /** null bila [muat]; selain itu alasannya untuk pemain. */
    fun alasan(s: Pihak, jenis: JenisBangunan, x: Int, y: Int, kecuali: Bangunan? = null): String? = when {
        muat(s, jenis, x, y, kecuali) -> null
        !tapak(jenis, x, y) { tx, ty -> !petakLain(s, tx, ty) } -> TANAH_LAIN
        else -> TERLALU_JAUH
    }

    fun bentuk(s: Pihak, jenis: JenisBangunan): Kawasan {
        val lebih = lebih(jenis)
        val inti = Bulatan(s.candi.x, s.candi.y, Permainan.JARI_KAWASAN + lebih)
        // Yang seluruhnya di dalam tanah inti tidak menambah apa-apa.
        val luas = s.gedung.filter { meluaskan(it) && !dekat(it, inti.x, inti.y, Permainan.JARI_KAWASAN - Permainan.JARI_LUAS) }
            .map { Bulatan(it.x, it.y, Permainan.JARI_LUAS + lebih) }
        val lain = ArrayList<Bulatan>()
        fun tambah(b: Bangunan, jari: Float) {
            if (luas.any { dekat(b, it.x, it.y, jari + it.jari + 1f) }) lain.add(Bulatan(b.x, b.y, jari))
        }
        if (luas.isNotEmpty()) for (o in pihak) if (o !== s && !o.kalah && o.gedung.isNotEmpty()) {
            tambah(o.candi, Permainan.JARI_KAWASAN)
            for (b in o.gedung) if (meluaskan(b)) tambah(b, Permainan.JARI_LUAS)
        }
        return Kawasan(inti, luas, lain)
    }

    /** Berubah setiap kali bentuk kawasan mungkin berubah. */
    fun cap(): Int {
        var h = 17
        for (s in pihak) {
            h = h * 31 + if (s.kalah) 1 else 0
            for (b in s.gedung) if (meluaskan(b)) h = (h * 31 + b.id) * 31 + b.y * 1024 + b.x
        }
        return h
    }

    /** Jarak dari pusat kota yang mencakup semua bangunan [s] yang masih berdiri. */
    fun jangkauan(s: Pihak): Float {
        var jauh = Permainan.JARI_KAWASAN + Permainan.LEBIH_PAGAR
        for (b in s.gedung) if (!b.runtuh) jauh = maxOf(jauh, hypot(b.x - s.candi.x + 0f, b.y - s.candi.y + 0f))
        return jauh
    }

    companion object {
        const val TERLALU_JAUH = "Terlalu jauh dari bangunanmu"
        const val TANAH_LAIN = "Ini tanah kerajaan lain"
    }
}
