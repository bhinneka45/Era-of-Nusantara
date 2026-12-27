package id.aon.inti.jaringan

/**
 * Satu ucapan di room. [no] naik terus selama room ada; [dari] = [Orang.id], atau 0 untuk kabar dari
 * room sendiri (mis. siapa yang masuk). [kerajaan] kosong bila pengirimnya belum memilih atau menonton.
 */
data class Ucapan(val no: Int, val dari: Int, val nama: String, val penonton: Boolean, val kerajaan: String, val isi: String) {
    val kabar get() = dari == 0
}

/** Obrolan room yang sedang diikuti, dan berapa yang belum dibaca. Tidak pernah memengaruhi permainan. */
class Obrolan {
    private val daftar = ArrayList<Ucapan>()
    val isi: List<Ucapan> get() = daftar
    private var dibacaSampai = 0

    /** Ucapan orang lain yang belum dibaca; kabar dari room tidak dihitung. */
    fun belumDibaca(saya: Int) = daftar.count { it.no > dibacaSampai && !it.kabar && it.dari != saya }

    fun tambah(u: Ucapan) {
        if (daftar.isNotEmpty() && u.no <= daftar.last().no) return
        daftar.add(u)
        if (daftar.size > MAKS) daftar.removeAt(0)
    }

    /** Riwayat dari server saat masuk atau tersambung lagi. */
    fun ganti(riwayat: List<Ucapan>) {
        daftar.clear()
        daftar.addAll(riwayat.takeLast(MAKS))
    }

    fun dibaca() { dibacaSampai = daftar.lastOrNull()?.no ?: dibacaSampai }

    /** Sudah tidak di room itu. */
    fun kosongkan() {
        daftar.clear()
        dibacaSampai = 0
    }

    companion object {
        const val MAKS = 100
        /** Panjang satu ucapan; server memotong yang lebih panjang. */
        const val PANJANG = 200
        /** Sekali ketuk, sebab mengetik di tengah permainan memakan waktu. */
        val CEPAT = listOf("Halo!", "Siap!", "Tunggu sebentar", "Serang bersama!", "Tolong bantu!", "Bagus!", "Terima kasih")
    }
}
