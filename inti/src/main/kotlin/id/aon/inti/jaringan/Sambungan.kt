package id.aon.inti.jaringan

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.LinkedBlockingQueue
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream

/** Keadaan server di mata HP ini, untuk ditampilkan di menu main bersama. */
enum class StatusServer {
    MEMERIKSA, ONLINE, OFFLINE;

    companion object {
        /** [keterangan] = sebab kegagalan terakhir; tetap terbawa selama mencoba lagi. */
        fun dari(keadaan: Keadaan, keterangan: String) = when {
            keadaan == Keadaan.TERSAMBUNG -> ONLINE
            keterangan == Sambungan.TIDAK_BISA_DIHUBUNGI -> OFFLINE
            else -> MEMERIKSA
        }
    }
}

/** Yang dibutuhkan permainan bersama dari sambungannya. */
interface Pengirim {
    fun perintah(isi: String)
    fun maju(n: Int, sesi: Int)
    fun cap(n: Int, sesi: Int, cap: String)
    fun potret(n: Int, sesi: Int, data: ByteArray)
    fun usai(pemenang: Int)
}

/**
 * Sambungan ke server room, menyambung lagi sendiri bila terputus. [kunci] adalah tanda pengenal
 * rahasia HP ini: dengannya server mengembalikan pemain ke room dan kerajaannya.
 *
 * [terima] dipanggil dari utas jaringan, berurutan; layar harus memindahkannya ke utasnya sendiri.
 */
class Sambungan(
    private val nama: String,
    private val kunci: String,
    private val versi: Int,
    private val alamat: AlamatServer = AlamatServer.RESMI,
    private val buka: (AlamatServer) -> Saluran = SoketWeb::buka,
    private val terima: (Pesan) -> Unit,
) : Pengirim {
    @Volatile private var berhenti = false
    @Volatile private var saluran: Saluran? = null
    /** Isi: String (JSON), atau fungsi yang membuat potret di utas pengirim. */
    private val antre = LinkedBlockingQueue<Any>()

    private val pembaca = Thread(::jalan, "nusantara-baca").apply { isDaemon = true }
    private val penulis = Thread(::tulis, "nusantara-tulis").apply { isDaemon = true }

    fun mulai() {
        pembaca.start()
        penulis.start()
    }

    /** Putuskan untuk seterusnya; server menganggapnya terputus, bukan keluar. */
    fun tutup() {
        berhenti = true
        // Menutup soket menyentuh jaringan, yang dilarang di utas layar Android.
        Thread { saluran?.tutup() }.start()
        pembaca.interrupt()
        penulis.interrupt()
    }

    // ---- Room ----

    /** Room baru dengan [slot] pemain; [kerajaan] = yang langsung dipilih pembuatnya. */
    fun buat(nama: String, kursi: List<Kursi>, slot: Int, kerajaan: String?) =
        kirim("buat", "nama" to nama, "kursi" to susunan(kursi), "slot" to slot, "kerajaan" to kerajaan)
    fun masuk(kode: String, penonton: Boolean) = kirim("masuk", "kode" to kode, "peran" to peran(penonton))
    fun keluar() = kirim("keluar")
    fun gantiPeran(penonton: Boolean) = kirim("peran", "peran" to peran(penonton))
    fun pilihKerajaan(kode: String) = kirim("kerajaan", "kerajaan" to kode)
    /** Hanya pemilik room: mana yang boleh dipilih pemain, mana yang dimainkan bot, dan mana yang tidak ikut. */
    fun ubah(kerajaan: List<Ubahan>) {
        if (kerajaan.isNotEmpty()) kirim("ubah", "kerajaan" to kerajaan.map { mapOf("kerajaan" to it.kerajaan, "izin" to it.izin.kode, "tingkat" to it.tingkat) })
    }
    fun aturSlot(slot: Int) = kirim("ubah", "slot" to slot)
    fun keluarkan(orang: Int) = kirim("keluarkan", "id" to orang)
    fun siap(siap: Boolean) = kirim("siap", "siap" to siap)
    fun mulaiMain() = kirim("mulai")
    fun ucapkan(isi: String) = kirim("obrolan", "isi" to isi)

    private fun peran(penonton: Boolean) = if (penonton) "penonton" else "pemain"
    private fun susunan(kursi: List<Kursi>) = kursi.map { mapOf("kerajaan" to it.kerajaan, "bot" to it.bot, "tingkat" to it.tingkat) }

    // ---- Permainan ----

    override fun perintah(isi: String) = kirim("p", "isi" to isi)
    override fun maju(n: Int, sesi: Int) = kirim("maju", "n" to n, "s" to sesi)
    override fun cap(n: Int, sesi: Int, cap: String) = kirim("cap", "n" to n, "s" to sesi, "cap" to cap)
    override fun usai(pemenang: Int) = kirim("usai", "pemenang" to pemenang)
    override fun potret(n: Int, sesi: Int, data: ByteArray) {
        // Dimampatkan di utas pengirim supaya layar tidak tersendat.
        antre.add { ByteBuffer.allocate(8).putInt(n).putInt(sesi).array() + mampatkan(data) }
    }

    /** Hanya saat tersambung: pesan lama tidak berarti lagi sesudah menyambung ulang. */
    private fun kirim(jenis: String, vararg isi: Pair<String, Any?>) {
        if (saluran != null) antre.add(Json.tulis(mapOf("t" to jenis) + isi))
    }

    // ---- Utas jaringan ----

    private fun jalan() {
        var gagal = 0
        var batas = SoketWeb.DIAM_MAKS
        while (!berhenti) {
            terima(Pesan.Sambungan(Keadaan.MENYAMBUNG))
            var sebab = "Sambungan terputus"
            try {
                val s = buka(alamat)
                antre.clear()
                s.kirim(Json.tulis(mapOf("t" to "halo", "protokol" to PROTOKOL, "nama" to nama, "kunci" to kunci, "versi" to versi)))
                saluran = s
                batas = SoketWeb.DIAM_MAKS
                while (true) {
                    val isi = s.baca() ?: break
                    // Selama bermain, giliran datang sepuluh kali sedetik, jadi putusnya bisa diketahui lebih cepat.
                    val baru = if (isi is String && isi.startsWith(GILIRAN)) DIAM_BERMAIN else SoketWeb.DIAM_MAKS
                    if (baru != batas) { batas = baru; s.batasDiam(baru) }
                    gagal = 0
                    if (olah(isi)) { berhenti = true; break }
                }
            } catch (e: IOException) {
                if (saluran == null) sebab = TIDAK_BISA_DIHUBUNGI
            } catch (e: RuntimeException) {
                sebab = "Jawaban server tidak dimengerti"
            }
            saluran?.tutup()
            saluran = null
            if (berhenti) break
            terima(Pesan.Sambungan(Keadaan.TERPUTUS, sebab))
            try {
                Thread.sleep(JEDA[minOf(gagal++, JEDA.size - 1)])
            } catch (_: InterruptedException) { }
        }
        terima(Pesan.Sambungan(Keadaan.BERHENTI))
    }

    /** true bila server menolak versi game ini, sehingga percuma menyambung lagi. */
    private fun olah(isi: Any): Boolean {
        if (isi is ByteArray) {
            val b = ByteBuffer.wrap(isi)
            terima(Pesan.Potret(b.getInt(), b.getInt(), kembangkan(isi, 8)))
            return false
        }
        val teks = isi as String
        if (teks.startsWith("{\"t\":\"halo\"")) terima(Pesan.Sambungan(Keadaan.TERSAMBUNG))
        val p = Pesan.baca(teks) ?: return false
        terima(p)
        return p is Pesan.Galat && (Json.baca(teks) as Map<*, *>).teks("kode") == "versi"
    }

    private fun tulis() {
        while (!berhenti) try {
            val isi = antre.take()
            val s = saluran ?: continue
            if (isi is String) s.kirim(isi) else @Suppress("UNCHECKED_CAST") s.kirim((isi as () -> ByteArray)())
        } catch (_: InterruptedException) {
        } catch (_: IOException) {
            // Utas pembaca yang melaporkannya dan menyambung lagi.
            saluran?.tutup()
        }
    }

    companion object {
        const val PROTOKOL = 2
        const val TIDAK_BISA_DIHUBUNGI = "Server tidak bisa dihubungi"
        private val JEDA = longArrayOf(500, 1000, 2000, 4000, 8000)
        /** Awal pesan giliran; bila sesudahnya diam selama DIAM_BERMAIN (milidetik), sambungannya dianggap putus. */
        private const val GILIRAN = "{\"t\":\"g\""
        private const val DIAM_BERMAIN = 6_000

        internal fun mampatkan(data: ByteArray): ByteArray {
            val hasil = ByteArrayOutputStream(data.size / 3 + 64)
            val d = Deflater(Deflater.BEST_SPEED)
            DeflaterOutputStream(hasil, d).use { it.write(data) }
            d.end()
            return hasil.toByteArray()
        }

        internal fun kembangkan(data: ByteArray, awal: Int): ByteArray =
            InflaterInputStream(data.inputStream(awal, data.size - awal)).readBytes()
    }
}
