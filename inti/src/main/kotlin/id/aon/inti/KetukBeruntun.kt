package id.aon.inti

/** Menghitung ketukan beruntun pada unit sejenis; ketukan ketiga memilih semua yang sejenis. */
class KetukBeruntun(private val jeda: Long = 450L) {
    private var jenis: Any? = null
    private var terakhir = 0L
    private var banyak = 0

    /** Catat satu ketukan pada unit [jenisUnit] di waktu [waktu] (milidetik). true pada yang ketiga. */
    fun ketuk(jenisUnit: Any, waktu: Long): Boolean {
        banyak = if (jenisUnit == jenis && waktu - terakhir <= jeda) banyak + 1 else 1
        jenis = jenisUnit
        terakhir = waktu
        if (banyak < 3) return false
        banyak = 0
        return true
    }

    /** Ketukan di tempat lain memutus deretnya. */
    fun putus() { banyak = 0 }
}
