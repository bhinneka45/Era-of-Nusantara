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

    /**
     * Semua kerajaan yang tidak dimainkan orang menjadi bot [tingkat]. Yang terbuka disisakan secukupnya
     * untuk [slot] pemain, mendahulukan yang sepulau dengan [acuan].
     */
    fun sisanyaBot(kursi: List<Kursi>, slot: Int, acuan: String, tingkat: Kesulitan): List<Ubahan> {
        val sepulau = Persiapan.sepulau(acuan).toSet() + acuan
        val tetap = kursi.filter { !it.bot && it.orang == 0 }
            .sortedBy { it.kerajaan !in sepulau }
            .take(maxOf(0, slot - kursi.count { it.orang != 0 }))
            .map { it.kerajaan }
        return DaftarKerajaan.semua.filter { p ->
            val k = kursi.firstOrNull { it.kerajaan == p.kode }
            k == null || !k.bot && k.orang == 0 && p.kode !in tetap
        }.map { Ubahan(it.kode, Izin.BOT, tingkat.kode) }
    }

    fun tanpaBot(kursi: List<Kursi>): List<Ubahan> = kursi.filter { it.bot }.map { Ubahan(it.kerajaan, Izin.TUTUP) }

    fun tingkatSemuaBot(kursi: List<Kursi>, tingkat: Kesulitan): List<Ubahan> =
        kursi.filter { it.bot }.map { Ubahan(it.kerajaan, Izin.BOT, tingkat.kode) }

    fun tingkat(kode: Int) = Kesulitan.values().firstOrNull { it.kode == kode } ?: Kesulitan.SEDANG
}
