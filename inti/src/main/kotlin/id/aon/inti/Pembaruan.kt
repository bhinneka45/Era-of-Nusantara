package id.aon.inti

/** Aturan pembaruan aplikasi: rilis menyertakan versi.txt berisi nomor build. */
object Pembaruan {
    /** Nomor build dari isi versi.txt; null bila isinya bukan angka positif. */
    fun nomor(isi: String): Int? = isi.trim().toIntOrNull()?.takeIf { it > 0 }

    fun adaBaru(terpasang: Long, rilis: Int) = rilis > terpasang
}
