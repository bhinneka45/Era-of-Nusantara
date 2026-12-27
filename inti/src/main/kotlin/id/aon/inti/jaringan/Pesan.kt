package id.aon.inti.jaringan

import id.aon.inti.DaftarKerajaan
import id.aon.inti.Persiapan

/** Satu baris di daftar room. */
class RingkasRuang(
    val kode: String, val nama: String, val bermain: Boolean, val versi: Int, val tuan: String,
    val kursi: Int, val pemain: Int, val terbuka: Int, val bot: Int, val penonton: Int, val menit: Int,
)

/** Kerajaan di room; [orang] = id pemain yang mendudukinya, 0 bila masih kosong atau bot. */
data class Kursi(val kerajaan: String, val bot: Boolean = false, val tingkat: Int = 0, val orang: Int = 0)

class Orang(val id: Int, val nama: String, val penonton: Boolean, val siap: Boolean, val hadir: Boolean)

/** Keadaan room yang sedang diikuti; [saya] dan [tuan] menunjuk [Orang.id]. */
class IsiRuang(
    val kode: String, val nama: String, val bermain: Boolean, val versi: Int, val tuan: Int, val saya: Int,
    val kursi: List<Kursi>, val orang: List<Orang>,
) {
    val aku get() = orang.firstOrNull { it.id == saya }
    val akuTuan get() = saya == tuan
    val kursiku get() = kursi.firstOrNull { it.orang == saya }
    fun orangDi(k: Kursi) = orang.firstOrNull { it.id == k.orang }

    /** null bila permainan bisa dimulai; selain itu alasannya. Aturannya sama dengan di server. */
    fun alasanTidakBisaMulai(): String? {
        val belum = orang.filter { it.hadir && !it.penonton && it.id != tuan && !it.siap }
        return when {
            !akuTuan -> "Menunggu pembuat room memulai"
            kursi.none { it.orang != 0 } -> "Belum ada pemain yang memilih kerajaan"
            kursi.count { it.bot || it.orang != 0 } < 2 -> "Tunggu pemain lain atau tambahkan bot"
            belum.isNotEmpty() -> "Menunggu siap: ${belum.joinToString { it.nama }}"
            else -> null
        }
    }
}

/** Yang perlu diketahui sebelum mulai: kerajaan yang tidak bisa mendatangi siapa pun. null bila tidak ada. */
fun IsiRuang.peringatan(): String? {
    val ikut = kursi.filter { it.bot || it.orang != 0 }.map { it.kerajaan }
    val sendirian = ikut.filter { k -> Persiapan.sepulau(k).none { it in ikut } }
    return when {
        ikut.size < 2 || sendirian.isEmpty() -> null
        sendirian.size == ikut.size -> "Semua kerajaan berada di pulau berbeda. Kapal belum ada, jadi belum bisa saling menyerang."
        else -> "${sendirian.joinToString { DaftarKerajaan.nama(it) }} sendirian di pulaunya. Kapal belum ada, jadi belum bisa menyerang atau diserang."
    }
}

/** Peserta permainan menurut urutan nomor pihaknya; [nama] kosong untuk bot. */
class PesertaRuang(val kerajaan: String, val bot: Boolean, val tingkat: Int, val nama: String)

/** Perintah semua pemain dan pergantian kendali yang berlaku di giliran [n]. */
class IsiGiliran(val n: Int, val perintah: List<Pair<Int, String>>, val kendali: List<Pair<Int, Boolean>>)

enum class Keadaan { MENYAMBUNG, TERSAMBUNG, TERPUTUS, BERHENTI }

/** Semua yang datang dari server, ditambah perubahan keadaan sambungannya. */
sealed class Pesan {
    class Sambungan(val keadaan: Keadaan, val keterangan: String = "") : Pesan()
    class Daftar(val ruang: List<RingkasRuang>, val online: Int) : Pesan()
    class Ruang(val isi: IsiRuang) : Pesan()
    /** Tidak lagi di room mana pun. */
    object Keluar : Pesan()
    class Galat(val pesan: String) : Pesan()

    /** Permainan dimulai atau dimuat ulang; [potret] lebih dari nol bila [Potret] menyusul. [saya] -1 = penonton. */
    class Mulai(
        val sesi: Int, val benih: Int, val peserta: List<PesertaRuang>, val saya: Int,
        val selang: Int, val langkah: Int, val selangCap: Int, val potret: Int,
    ) : Pesan()
    class Potret(val n: Int, val sesi: Int, val data: ByteArray) : Pesan()
    /** Semua giliran sampai [n] yang belum diterima; yang tidak disebut di [isi] kosong. */
    class Susul(val n: Int, val isi: List<IsiGiliran>) : Pesan()
    class Giliran(val isi: IsiGiliran) : Pesan()
    class Tunggu(val siapa: List<String>) : Pesan()
    object Lanjut : Pesan()
    object MintaPotret : Pesan()
    /** Keadaan di HP ini berbeda dari pemain lain; [Mulai] baru akan datang. */
    object Selisih : Pesan()
    class Tamat(val pemenang: Int) : Pesan()

    companion object {
        /** null bila pesannya tidak dikenal, mis. dari server yang lebih baru. */
        internal fun baca(teks: String): Pesan? {
            val p = Json.baca(teks) as? Map<*, *> ?: return null
            return when (p.teks("t")) {
                "daftar" -> Daftar(p.objek("ruang").map(::ringkas), p.angka("online"))
                "ruang" -> Ruang(ruang(p))
                "halo" -> if (p["ruang"] == null) Keluar else null
                "keluar" -> Keluar
                "galat" -> Galat(p.teks("pesan"))
                "mulai" -> Mulai(
                    p.angka("s"), p.angka("benih"),
                    p.objek("peserta").map { PesertaRuang(it.teks("kerajaan"), it.ya("bot"), it.angka("tingkat"), it.teks("nama")) },
                    p.angka("saya", -1), p.angka("selang", 100), p.angka("langkah", 6), p.angka("cap", 50), p.angka("potret"),
                )
                "susul" -> Susul(p.angka("n"), p.larik("isi").filterIsInstance<List<*>>().map {
                    giliran((it[0] as Number).toInt(), it[1] as List<*>, it[2] as List<*>)
                })
                "g" -> Giliran(giliran(p.angka("n"), p.larik("p"), p.larik("k")))
                "tunggu" -> Tunggu(p.larik("siapa").map(Any?::toString))
                "lanjut" -> Lanjut
                "minta_potret" -> MintaPotret
                "selisih" -> Selisih
                "tamat" -> Tamat(p.angka("pemenang", -1))
                else -> null
            }
        }

        private fun giliran(n: Int, perintah: List<*>, kendali: List<*>) = IsiGiliran(
            n,
            perintah.filterIsInstance<List<*>>().map { (it[0] as Number).toInt() to it[1] as String },
            kendali.filterIsInstance<List<*>>().map { (it[0] as Number).toInt() to (it[1] == true) },
        )

        private fun ringkas(p: Map<*, *>) = RingkasRuang(
            p.teks("kode"), p.teks("nama"), p.teks("status") == "bermain", p.angka("versi"), p.teks("tuan"),
            p.angka("kursi"), p.angka("pemain"), p.angka("terbuka"), p.angka("bot"), p.angka("penonton"), p.angka("menit"),
        )

        private fun ruang(p: Map<*, *>) = IsiRuang(
            p.teks("kode"), p.teks("nama"), p.teks("status") == "bermain", p.angka("versi"), p.angka("tuan"), p.angka("saya"),
            p.objek("kursi").map { Kursi(it.teks("kerajaan"), it.ya("bot"), it.angka("tingkat"), it.angka("orang")) },
            p.objek("orang").map { Orang(it.angka("id"), it.teks("nama"), it.teks("peran") == "penonton", it.ya("siap"), it.ya("hadir")) },
        )
    }
}
