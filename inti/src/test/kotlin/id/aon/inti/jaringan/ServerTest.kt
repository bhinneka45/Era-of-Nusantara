package id.aon.inti.jaringan

import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Sambungan sungguhan ke `server/server.js`; dilewati bila Node tidak terpasang. */
class ServerTest {
    /** Satu HP: pesan dari utas jaringan dijalankan di utas uji, seperti di utas layar. */
    private class Hp(val nama: String, port: Int, versi: Int = 1) {
        val masuk = LinkedBlockingQueue<Pesan>()
        val riwayat = ArrayList<Pesan>()
        var saluran: Saluran? = null
        val sambungan = Sambungan(nama, nama.repeat(20).take(20), versi, AlamatServer("127.0.0.1", port), { SoketWeb.buka(it).also { s -> saluran = s } }) { masuk.add(it) }
        val main = MainBersama(sambungan) { m, p, jadi -> jadi(DuniaTiruan.buat(m, p)) }
        val dunia get() = main.dunia as DuniaTiruan
        var ruang: IsiRuang? = null
        private var tadi = System.nanoTime()

        init { sambungan.mulai() }

        fun bingkai() {
            while (true) {
                val p = masuk.poll() ?: break
                riwayat.add(p)
                if (p is Pesan.Ruang) ruang = p.isi
                if (p === Pesan.Keluar) ruang = null
                main.terima(p)
            }
            val kini = System.nanoTime()
            main.majukan((kini - tadi) / 1e9f)
            tadi = kini
        }
    }

    private fun tunggu(vararg hp: Hp, apa: String, syarat: () -> Boolean) {
        val batas = System.nanoTime() + 15_000_000_000
        while (!syarat()) {
            assertTrue(System.nanoTime() < batas, "terlalu lama: $apa")
            hp.forEach { it.bingkai() }
            Thread.sleep(8)
        }
    }

    private fun denganServer(uji: (Int) -> Unit) {
        val berkas = listOf(File("server/server.js"), File("../server/server.js")).firstOrNull { it.exists() } ?: return
        val proses = try {
            ProcessBuilder("node", berkas.path).redirectErrorStream(true).also { it.environment()["PORT"] = "0" }.start()
        } catch (e: java.io.IOException) {
            return
        }
        try {
            uji(proses.inputStream.bufferedReader().readLine().substringAfterLast(' ').toInt())
        } finally {
            proses.destroy()
        }
    }

    private val susunan = listOf(Kursi("sriwijaya"), Kursi("melayu"), Kursi("kutai", bot = true, tingkat = 2))

    @Test fun bermainMenontonTerputusLaluKembali() = denganServer { port ->
        val a = Hp("Ayu", port)
        val b = Hp("Bima", port)
        tunggu(a, b, apa = "tersambung") { a.riwayat.any { it is Pesan.Daftar } && b.riwayat.any { it is Pesan.Daftar } }
        a.sambungan.buat("Room Ayu", susunan, slot = 2, kerajaan = "sriwijaya")
        tunggu(a, b, apa = "room tampak di daftar") { (b.riwayat.last { it is Pesan.Daftar } as Pesan.Daftar).ruang.any { it.nama == "Room Ayu" } }
        b.sambungan.masuk(a.ruang!!.kode, penonton = false)
        tunggu(a, b, apa = "Bima masuk") { b.ruang?.aku != null }
        assertEquals(null, b.ruang!!.kursiku)
        b.sambungan.ucapkan("Halo, aku pakai Melayu")
        b.sambungan.pilihKerajaan("melayu")
        b.sambungan.siap(true)
        // Ayu bisa saja belum menerima kabar Bima masuk; sendirian pun room-nya sudah boleh dimulai.
        tunggu(a, b, apa = "siap") { a.ruang?.orang?.size == 2 && a.ruang?.alasanTidakBisaMulai() == null }
        assertEquals("Halo, aku pakai Melayu", (a.riwayat.last { it is Pesan.Obrolan } as Pesan.Obrolan).ucapan.isi)
        a.sambungan.mulaiMain()
        tunggu(a, b, apa = "mulai") { a.main.n > 3 && b.main.n > 3 }
        assertEquals(listOf(false, false, true), a.main.mulai!!.peserta.map { it.bot })
        a.sambungan.perintah("dari a")
        b.sambungan.perintah("dari b")
        tunggu(a, b, apa = "perintah") { a.dunia.riwayat.size == 2 && b.dunia.riwayat.size == 2 }
        assertEquals(a.dunia.riwayat, b.dunia.riwayat)

        val c = Hp("Citra", port)
        tunggu(a, b, c, apa = "Citra tersambung") { c.riwayat.any { it is Pesan.Daftar } }
        c.sambungan.masuk(a.ruang!!.kode, penonton = true)
        tunggu(a, b, c, apa = "Citra menonton") { c.main.n > 5 }
        assertEquals(-1, c.main.mulai!!.saya)
        assertEquals(a.dunia.riwayat, c.dunia.riwayat)

        b.saluran!!.tutup()
        tunggu(a, b, c, apa = "Bima terlihat terputus") { a.ruang!!.orang.any { it.nama == "Bima" && !it.hadir } }
        tunggu(a, b, c, apa = "Bima kembali") { a.ruang!!.orang.all { it.hadir } && b.main.mulai!!.sesi > 1 && b.main.n > a.main.n - 5 }
        b.sambungan.perintah("menang")
        tunggu(a, b, c, apa = "tamat") { listOf(a, b, c).all { h -> h.riwayat.any { it is Pesan.Tamat } } }
        assertEquals(1, (c.riwayat.last { it is Pesan.Tamat } as Pesan.Tamat).pemenang)
        assertTrue(listOf(a, b, c).none { h -> h.riwayat.any { it is Pesan.Selisih } })
        listOf(a, b, c).forEach { it.sambungan.tutup() }
    }

    @Test fun hpYangBerselisihDisamakanLagi() = denganServer { port ->
        val a = Hp("Ayu", port)
        val b = Hp("Bima", port)
        tunggu(a, b, apa = "tersambung") { a.riwayat.any { it is Pesan.Daftar } && b.riwayat.any { it is Pesan.Daftar } }
        a.sambungan.buat("", susunan, slot = 3, kerajaan = "kutai")
        tunggu(a, apa = "room") { a.ruang != null }
        assertEquals("Room Ayu", a.ruang!!.nama)
        // Kutai dimainkan bot, jadi pilihan itu diabaikan sampai pemiliknya membukanya.
        tunggu(a, apa = "belum memilih") { a.ruang?.alasanTidakBisaMulai() == "Pilih kerajaanmu dulu" }
        a.sambungan.ubah(listOf(Ubahan("kutai", Izin.TERBUKA), Ubahan("bali", Izin.BOT, 3), Ubahan("sriwijaya", Izin.TUTUP)))
        a.sambungan.pilihKerajaan("kutai")
        a.sambungan.aturSlot(2)
        tunggu(a, apa = "susunan baru") { a.ruang?.kursiku?.kerajaan == "kutai" && a.ruang?.slot == 2 }
        assertEquals(listOf("melayu", "kutai", "bali"), a.ruang!!.kursi.map { it.kerajaan })
        b.sambungan.masuk(a.ruang!!.kode.lowercase(), penonton = false)
        b.sambungan.pilihKerajaan("melayu")
        b.sambungan.siap(true)
        tunggu(a, b, apa = "siap") { a.ruang?.orang?.size == 2 && a.ruang?.alasanTidakBisaMulai() == null }
        a.sambungan.mulaiMain()
        tunggu(a, b, apa = "mulai") { b.main.n > 3 }
        b.dunia.keadaan++
        tunggu(a, b, apa = "selisih ditemukan") { b.riwayat.any { it is Pesan.Selisih } }
        tunggu(a, b, apa = "dimuat ulang") { b.riwayat.any { it is Pesan.Potret } && b.main.n >= 60 && a.main.n >= 60 }
        // Dibandingkan pada umur yang sama: keduanya tidak pernah persis seiring.
        val seumur = { b.dunia.jejak.filterKeys { it in a.dunia.jejak } }
        tunggu(a, b, apa = "umur sama") { seumur().size >= 30 }
        for ((umur, keadaan) in seumur()) assertEquals(a.dunia.jejak[umur], keadaan, "umur $umur")
        listOf(a, b).forEach { it.sambungan.tutup() }
    }

    @Test fun serverMatiDilaporkanLaluDicobaLagi() {
        val hp = Hp("Ayu", 1)
        tunggu(hp, apa = "gagal dua kali") { hp.riwayat.count { it is Pesan.Sambungan && it.keadaan == Keadaan.TERPUTUS } == 2 }
        assertEquals("Server tidak bisa dihubungi", hp.riwayat.filterIsInstance<Pesan.Sambungan>().last { it.keadaan == Keadaan.TERPUTUS }.keterangan)
        hp.sambungan.tutup()
    }
}
