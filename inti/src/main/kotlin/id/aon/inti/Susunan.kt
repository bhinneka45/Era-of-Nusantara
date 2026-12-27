package id.aon.inti

/** Siapa yang memberi perintah. PENJAGA hanya bertahan di kotanya, untuk latihan dan uji. */
enum class Kendali { MANUSIA, KOMPUTER, PENJAGA }

/** Satu kerajaan yang ikut bermain. [kerajaan] = kode di [DaftarKerajaan]; [kesulitan] hanya untuk komputer. */
data class Peserta(val kerajaan: String, val kendali: Kendali, val kesulitan: Kesulitan = Kesulitan.SEDANG)

/**
 * Siapa saja yang bermain. Nomor pihak = urutan di [peserta]. [saya] = pihak yang dimainkan di HP
 * ini, -1 bila hanya menonton; nilainya tidak boleh memengaruhi hitungan permainan.
 */
class Susunan(
    val peserta: List<Peserta>,
    val saya: Int = 0,
    /** Warga manusia yang lama menganggur bekerja sendiri. */
    val bantuOtomatis: Boolean = true,
) {
    init {
        require(peserta.isNotEmpty()) { "Tidak ada peserta" }
        require(peserta.map { it.kerajaan }.toSet().size == peserta.size) { "Kerajaan dipilih dua kali" }
    }

    companion object {
        /** Dua kerajaan pertama di [peta]: [pilihan] milik pemain, satunya lawan. */
        internal fun berdua(peta: Peta, pilihan: Int, cerdas: Boolean, kesulitan: Kesulitan, bantuOtomatis: Boolean): Susunan {
            val saya = Peserta(peta.kerajaan[pilihan].kode, Kendali.MANUSIA)
            val lawan = Peserta(peta.kerajaan[1 - pilihan].kode, if (cerdas) Kendali.KOMPUTER else Kendali.PENJAGA, kesulitan)
            return Susunan(listOf(saya, lawan), 0, bantuOtomatis)
        }
    }
}
