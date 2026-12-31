package id.aon.inti

import id.aon.inti.Permainan.Companion.JANGKAUAN
import id.aon.inti.Permainan.Companion.JARAK_JAGA
import id.aon.inti.Permainan.Companion.JARAK_SERGAP

/**
 * Sikap pasukan terhadap lawan yang tidak diperintahkan untuk diserang. Perintah serang dari
 * pemain selalu dituruti apa pun sikapnya. Urutannya ikut tersimpan dan dikirim antar HP.
 */
enum class Sikap(val nama: String, val keterangan: String) {
    NETRAL("Netral", "lawan di dekatnya diserang dan dikejar"),
    SANGAT_AGRESIF("Sangat agresif", "melihat jauh, memburu orang lalu bangunan lawan"),
    AGRESIF_UNIT("Agresif orang", "melihat jauh, memburu orang dan kapal lawan"),
    AGRESIF_BANGUNAN("Agresif bangunan", "mendahulukan merobohkan bangunan lawan"),
    DEFENSIF("Defensif", "mengejar sebentar, lalu kembali ke tempatnya"),
    SANGAT_DEFENSIF("Sangat defensif", "tidak beranjak; hanya yang terjangkau senjata"),
}

private const val PANDANG_AGRESIF = 12f
private const val KEJAR_DEFENSIF = 4f

/** Sejauh ini [w] memperhatikan lawan menurut sikapnya. */
internal fun Permainan.pandang(w: Warga) = when (w.sikap) {
    Sikap.SANGAT_AGRESIF, Sikap.AGRESIF_UNIT -> maxOf(PANDANG_AGRESIF, w.jenis.jangkau + 1f)
    Sikap.SANGAT_DEFENSIF -> maxOf(w.jenis.jangkau, JANGKAUAN)
    else -> maxOf(JARAK_JAGA, w.jenis.jangkau + 1f)
}

/** Sejauh ini [w] boleh terpancing dari tempatnya saat melawan atas kemauannya sendiri. */
internal fun batasKejar(w: Warga) = if (w.sikap == Sikap.DEFENSIF) KEJAR_DEFENSIF else JARAK_SERGAP

internal val Warga.bertahan get() = sikap == Sikap.DEFENSIF || sikap == Sikap.SANGAT_DEFENSIF

/** Tandai sasaran yang dipilih [w] sendiri, supaya yang bertahan tahu harus kembali ke mana. */
internal fun tandaiTempat(w: Warga) {
    if (w.bertahan && w.sergapX.isNaN()) {
        w.sergapX = w.x
        w.sergapY = w.y
    }
}

/** Bangunan lawan terdekat yang dilihat [w] dan bisa diserangnya; pagar dilewati. */
internal fun Permainan.gedungDekat(w: Warga): Bangunan? {
    var pilihan: Bangunan? = null
    var nilai = PANDANG_AGRESIF
    for (s in pihak) if (s.nomor != w.pihak && !s.kalah) for (b in s.gedung) {
        if (b.runtuh || b.jenis.dinding) continue
        val jarak = jarakKe(w, b)
        if (jarak < nilai) { nilai = jarak; pilihan = b }
    }
    return pilihan?.takeIf { bisaDiserbu(w, it) }
}

/** Pasukan [regu] berganti sikap; yang sedang melawan atas kemauannya sendiri menilai ulang. */
internal fun Permainan.aturSikap(regu: List<Warga>, sikap: Sikap): Int {
    val tempur = regu.filter { it.tempur }
    for (w in tempur) {
        if (w.sikap == sikap) continue
        w.sikap = sikap
        if (!w.sergapX.isNaN()) { w.lepasSasaran(); w.jalur.clear() }
    }
    return tempur.size
}
