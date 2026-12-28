package id.aon.inti

/** Jalur unduhan; [tag] adalah tag rilisnya di GitHub. */
enum class Saluran(val label: String, val tag: String, val keterangan: String) {
    STABIL("Stabil", "stabil", "Rilis yang sudah matang."),
    BETA("Beta", "uji", "Build terbaru yang sedang diuji."),
    ALPHA("Alpha", "alpha", "Percobaan khusus penguji, bisa rusak."),
}

/** Aturan pembaruan aplikasi: rilis menyertakan versi.txt berisi nomor build. */
object Pembaruan {
    /** Nomor build dari isi versi.txt; null bila isinya bukan angka positif. */
    fun nomor(isi: String): Int? = isi.trim().toIntOrNull()?.takeIf { it > 0 }

    fun adaBaru(terpasang: Long, rilis: Int) = rilis > terpasang
}
