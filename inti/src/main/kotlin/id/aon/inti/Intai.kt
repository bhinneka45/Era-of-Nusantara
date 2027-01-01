package id.aon.inti

/** Seberapa dekat lawan harus berada supaya seorang Telik Sandi ketahuan, dalam petak. */
object Intai {
    const val MAKS = 3
    internal const val BERGERAK = 2.5f
    internal const val DIAM = 1.6f
    /** Diam di hutan: nyaris harus terinjak. */
    internal const val DI_HUTAN = 0.9f
    internal const val MENYERANG = 5f
    internal const val DEKAT_MENARA = 4f
    internal const val DEKAT_GEDUNG = 2f
}

/** Tentukan pihak mana saja yang sedang mengetahui tiap Telik Sandi. */
internal fun Permainan.segarkanIntai() {
    for (s in pihak) for (w in s.unit) {
        if (w.jenis != JenisUnit.TELIK) continue
        val jari = when {
            w.menyerang -> Intai.MENYERANG
            w.berjalan -> Intai.BERGERAK
            peta.medan(w.x.toInt(), w.y.toInt()) == Medan.HUTAN -> Intai.DI_HUTAN
            else -> Intai.DIAM
        }
        var bit = 0
        for (l in pihak) {
            if (l === s || l.kalah) continue
            val orang = l.unit.any { it.nyawa > 0 && !it.tidur && it.diKapal == null && hypot(it.x - w.x, it.y - w.y) <= jari }
            val gedung = !orang && l.gedung.any { b ->
                if (b.runtuh || !b.selesai) false else {
                    val tinggi = b.jenis == JenisBangunan.MENARA || b.jenis == JenisBangunan.CANDI
                    val batas = if (tinggi) Intai.DEKAT_MENARA else Intai.DEKAT_GEDUNG
                    hypot(b.x + 0.5f - w.x, b.y + 0.5f - w.y) <= batas
                }
            }
            if (orang || gedung) bit = bit or (1 shl l.nomor)
        }
        w.ketahuan = bit
    }
}
