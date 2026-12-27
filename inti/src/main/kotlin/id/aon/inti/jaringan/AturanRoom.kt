package id.aon.inti.jaringan

import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kesulitan
import id.aon.inti.Persiapan

/** Yang ditentukan pemilik room untuk satu kerajaan. [kode] dipakai dalam pesan ke server. */
enum class Izin(val kode: String, val nama: String) {
    TERBUKA("terbuka", "Boleh dipilih"),
    BOT("bot", "Bot"),
    TUTUP("tutup", "Tidak ikut"),
}

/** Satu perubahan dari pemilik room; kerajaan yang tidak disebut tetap seperti semula. */
data class Ubahan(val kerajaan: String, val izin: Izin, val tingkat: Int = 0)

/** Susunan kerajaan di room: keadaan awalnya, dan perubahan sekaligus banyak yang bisa ditekan pemilik room. */
object AturanRoom {
    const val SLOT_AWAL = 4

    /** Kerajaan yang dibuka di room baru: yang sepulau dengan [saya], atau semuanya bila ia sendirian di pulaunya. */
    fun kursiAwal(saya: String): List<Kursi> {
        val sepulau = Persiapan.sepulau(saya).toSet() + saya
        return DaftarKerajaan.semua.filter { sepulau.size < 2 || it.kode in sepulau }.map { Kursi(it.kode) }
    }

    fun izin(kursi: List<Kursi>, kode: String): Izin {
        val k = kursi.firstOrNull { it.kerajaan == kode } ?: return Izin.TUTUP
        return if (k.bot) Izin.BOT else Izin.TERBUKA
    }

    /** Buka hanya [boleh] bagi pemain. Yang sudah dipilih orang dan yang dimainkan bot dibiarkan. */
    fun bukaHanya(kursi: List<Kursi>, boleh: Set<String>): List<Ubahan> = DaftarKerajaan.semua.mapNotNull { p ->
        val k = kursi.firstOrNull { it.kerajaan == p.kode }
        when {
            k == null -> Ubahan(p.kode, Izin.TERBUKA).takeIf { p.kode in boleh }
            k.bot || k.orang != 0 || p.kode in boleh -> null
            else -> Ubahan(p.kode, Izin.TUTUP)
        }
    }

    /** Semua kerajaan yang tidak ikut dimainkan bot [tingkat]. */
    fun sisanyaBot(kursi: List<Kursi>, tingkat: Kesulitan): List<Ubahan> =
        DaftarKerajaan.semua.filter { p -> kursi.none { it.kerajaan == p.kode } }.map { Ubahan(it.kode, Izin.BOT, tingkat.kode) }

    fun tanpaBot(kursi: List<Kursi>): List<Ubahan> = kursi.filter { it.bot }.map { Ubahan(it.kerajaan, Izin.TUTUP) }

    fun tingkatSemuaBot(kursi: List<Kursi>, tingkat: Kesulitan): List<Ubahan> =
        kursi.filter { it.bot }.map { Ubahan(it.kerajaan, Izin.BOT, tingkat.kode) }

    fun tingkat(kode: Int) = Kesulitan.values().firstOrNull { it.kode == kode } ?: Kesulitan.SEDANG
}
