package id.aon.inti.jaringan

import id.aon.inti.Bangunan
import id.aon.inti.Ilmu
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.Kendali
import id.aon.inti.Latihan
import id.aon.inti.Permainan
import id.aon.inti.Peta
import id.aon.inti.Sumatera
import id.aon.inti.Sumber
import id.aon.inti.Warga
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Permainan sungguhan yang dijalankan bersama: semua HP harus tetap sama persis. */
class DuniaPermainanTest {
    private fun mulai(saya: Int, bot: Boolean = false, potret: Int = 0) = Pesan.Mulai(
        1, 9, listOf(PesertaRuang("sriwijaya", false, 0, "Ayu"), PesertaRuang("melayu", bot, 3, if (bot) "" else "Bima")), saya, 100, 6, 50, potret,
    )

    private fun dunia(saya: Int, bot: Boolean = false, potret: ByteArray? = null, peta: Peta = Sumatera.buat()) =
        DuniaPermainan.buat(mulai(saya, bot), potret, peta)

    private fun DuniaPermainan.modal() = apply { for (s in permainan.pihak) s.stok.fill(5000) }
    private fun DuniaPermainan.jalan(detik: Int) = apply { repeat(detik * 60) { langkah() } }
    private fun DuniaPermainan.suruh(pihak: Int, p: Perintah) = perintah(pihak, p.tulis())
    private fun Permainan.orang(nomor: Int) = pihak[nomor].unit.filter { !it.pegawai }

    /** Perintah asal-asalan, sebagian tidak masuk akal, seperti dari HP yang terlambat atau curang. */
    private fun sembarang(p: Permainan, nomor: Int, r: Random): String {
        val jenis = Perintah.Jenis.values().random(r)
        val milik = if (r.nextInt(10) == 0) p.pihak.random(r) else p.pihak[nomor]
        val unit = milik.unit.filter { r.nextInt(3) == 0 }.map { it.id } + if (r.nextInt(20) == 0) listOf(-5, 999999) else emptyList()
        val candi = milik.candi
        fun x() = if (r.nextInt(25) == 0) r.nextInt(-1000, 5000) else candi.x + r.nextInt(-22, 23)
        fun y() = if (r.nextInt(25) == 0) r.nextInt(-1000, 5000) else candi.y + r.nextInt(-22, 23)
        fun gedung() = (if (r.nextInt(8) == 0) p.pihak.random(r) else milik).gedung.random(r).id
        fun urut(n: Int) = if (r.nextInt(25) == 0) r.nextInt(-3, 60) else r.nextInt(n)
        val angka = when (jenis) {
            Perintah.Jenis.JALAN, Perintah.Jenis.KUMPULKAN, Perintah.Jenis.BERSIHKAN -> listOf(x(), y())
            Perintah.Jenis.SERANG_UNIT -> listOf(p.pihak[1 - nomor].unit.randomOrNull(r)?.id ?: 0)
            Perintah.Jenis.SERANG_GEDUNG -> listOf(p.pihak[1 - nomor].gedung.random(r).id)
            Perintah.Jenis.BANGUN -> listOf(urut(JenisBangunan.values().size), x(), y())
            Perintah.Jenis.PAGAR -> listOf(urut(JenisBangunan.values().size), x(), y(), x(), y())
            Perintah.Jenis.LATIH -> listOf(gedung(), urut(Latihan.values().size))
            Perintah.Jenis.TITIK_KUMPUL -> listOf(gedung(), x(), y())
            Perintah.Jenis.TEMPA -> listOf(urut(Ilmu.values().size))
            Perintah.Jenis.NAIK_ZAMAN -> emptyList()
            Perintah.Jenis.KENTONGAN -> listOf(if (r.nextInt(6) == 0) 1 else 0)
            else -> listOf(gedung())
        }
        return Perintah(jenis, unit, *angka.toIntArray()).tulis()
    }

    @Test fun perintahSembarangSamaDiSemuaHp() {
        for (benih in 1..3) {
            val r = Random(benih)
            val a = dunia(0)!!.modal()
            val hp = arrayListOf(a, dunia(1)!!.modal(), dunia(-1)!!.modal())
            for (giliran in 1..2400) {
                val isi = List(if (r.nextInt(3) == 0) 1 + r.nextInt(2) else 0) { r.nextInt(2) }.map { it to sembarang(a.permainan, it, r) }
                // Seorang pemain terputus, digantikan komputer, lalu kembali.
                val kendali = when (giliran) { 900 -> true; 1300 -> false; else -> null }
                for (d in hp) {
                    if (kendali != null) d.kendali(1, kendali)
                    for ((pihak, p) in isi) d.perintah(pihak, p)
                    repeat(6) { d.langkah() }
                }
                // Penonton yang datang di tengah permainan memuat potret pemain lain.
                if (giliran == 1000) hp.add(dunia(-1, potret = hp[1].potret())!!)
                if (giliran % 50 == 0) assertEquals(1, hp.map { it.cap() }.toSet().size, "benih $benih berbeda di giliran $giliran")
            }
            val jenis = a.permainan.pihak.flatMap { s -> s.gedung.map { it.jenis } }.toSet()
            assertTrue(jenis.size >= 5, "perintahnya tidak menghasilkan apa-apa: $jenis")
        }
    }

    @Test fun perintahDariLayarSamaSajaLangsungAtauLewatJaringan() {
        val sendiri = dunia(0)!!.modal()
        val bersama = dunia(0)!!.modal()
        val terkirim = ArrayList<String>()
        val langsung = Penyuruh(sendiri.permainan)
        val jauh = Penyuruh(bersama.permainan) { terkirim.add(it) }

        fun keduanya(apa: String, siap: (Permainan) -> Unit = {}, suruh: Penyuruh.(Permainan) -> Any) {
            siap(sendiri.permainan); siap(bersama.permainan)
            val awal = bersama.cap()
            val hasil = langsung.suruh(sendiri.permainan)
            val perkiraan = jauh.suruh(bersama.permainan)
            assertEquals(hasil, perkiraan, apa)
            assertEquals(1, terkirim.size, "$apa tidak terkirim sekali")
            assertEquals(awal, bersama.cap(), "$apa terjadi sebelum gilirannya")
            bersama.perintah(0, terkirim.removeAt(0))
            assertEquals(sendiri.cap(), bersama.cap(), apa)
            sendiri.jalan(1); bersama.jalan(1)
            assertEquals(sendiri.cap(), bersama.cap(), "sesudah $apa")
        }
        fun Permainan.letak(j: JenisBangunan) = letakTerdekat(j, candi.x + 5, candi.y + 5)!!
        val semua: (Permainan) -> Unit = { it.pilihSemua() }

        keduanya("jalan", semua) { jalan(it.candi.x + 4, it.candi.y + 4) }
        keduanya("bangun", semua) { p -> p.letak(JenisBangunan.BARAK).let { (x, y) -> bangun(JenisBangunan.BARAK, x, y) } }
        sendiri.jalan(60); bersama.jalan(60)
        keduanya("latih") { p -> latih(p.candi, Latihan.WARGA) }
        keduanya("titik kumpul") { p -> titikKumpul(p.candi, p.candi.x + 5, p.candi.y + 5) }
        keduanya("kentongan") { kentongan() }
        keduanya("kentongan lagi") { kentongan() }
        keduanya("naik zaman") { naikZaman() }
        keduanya("serang", { it.pilihSemua() }) { p -> serang(p.bangunanMusuh.first()) }
        val barak: (Permainan) -> Bangunan = { p -> p.bangunan.first { it.jenis == JenisBangunan.BARAK } }
        assertTrue(barak(sendiri.permainan).selesai)
        keduanya("latih prajurit") { p -> latih(barak(p), Latihan.values().first { it.unit == JenisUnit.PRAJURIT }) }
    }

    @Test fun yangTidakBerlakuDiabaikan() {
        val d = dunia(0)!!.modal()
        val p = d.permainan
        val warga = p.orang(0).map { it.id }
        val lawan = p.orang(1).map { it.id }
        val awal = d.cap()
        d.suruh(0, Perintah(Perintah.Jenis.JALAN, lawan, p.candi.x + 3, p.candi.y + 3))
        d.suruh(0, Perintah(Perintah.Jenis.LATIH, emptyList(), p.pihak[1].candi.id, 0))
        d.suruh(0, Perintah(Perintah.Jenis.JALAN, warga, -1, 5))
        d.suruh(0, Perintah(Perintah.Jenis.BANGUN, warga, 99, p.candi.x + 5, p.candi.y + 5))
        d.suruh(0, Perintah(Perintah.Jenis.SERANG_GEDUNG, warga, p.candi.id))
        d.suruh(7, Perintah(Perintah.Jenis.NAIK_ZAMAN))
        d.suruh(-1, Perintah(Perintah.Jenis.NAIK_ZAMAN))
        d.perintah(0, "bukan perintah")
        d.kendali(9, true)
        assertEquals(awal, d.cap())
    }

    @Test fun penontonTidakBisaMenyuruh() {
        val d = dunia(-1)!!.modal()
        val terkirim = ArrayList<String>()
        for (s in listOf(Penyuruh(d.permainan), Penyuruh(d.permainan) { terkirim.add(it) })) {
            d.permainan.pilihSemua()
            val awal = d.cap()
            assertEquals(0, s.jalan(d.permainan.candi.x + 3, d.permainan.candi.y + 3))
            assertTrue(!s.naikZaman() && !s.kentongan() && !s.latih(d.permainan.candi, Latihan.WARGA))
            assertEquals(awal, d.cap())
        }
        assertTrue(terkirim.isEmpty())
    }

    @Test fun pilihanMilikHpMasingMasing() {
        val a = dunia(0)!!.jalan(5)
        a.permainan.pilihSemua()
        a.permainan.simpanRegu(2)
        val b = dunia(1, potret = a.potret())!!
        assertEquals(a.cap(), b.cap())
        assertTrue(b.permainan.pihak.all { s -> s.unit.none { it.terpilih || it.regu != 0 } })
        // Dimuat ulang di HP yang sama: regunya tidak hilang.
        val lagi = dunia(0, potret = b.potret())!!
        lagi.teruskanPilihan(a.permainan)
        assertEquals(a.permainan.jumlahTerpilih, lagi.permainan.jumlahTerpilih)
        assertEquals(6, lagi.permainan.isiRegu(2).size)
    }

    @Test fun potretRusakDitolak() {
        val utuh = dunia(0)!!.jalan(3).potret()
        assertTrue(dunia(1, potret = ByteArray(0)) == null)
        assertTrue(dunia(1, potret = utuh.copyOf(utuh.size / 2)) == null)
        val r = Random(4)
        // Isinya boleh kacau, asal tidak menutup game.
        repeat(20) { dunia(1, potret = utuh.copyOf().also { b -> repeat(5) { b[r.nextInt(b.size)] = r.nextInt().toByte() } }) }
    }

    @Test fun komputerDanPemenangSampaiKeSemuaHp() {
        val d = dunia(0, bot = true)!!
        assertEquals(Kendali.KOMPUTER, d.permainan.kendali(1))
        assertEquals(3, d.permainan.kesulitan(1).kode)
        assertEquals(null, d.pemenang)
        val lawan = d.permainan.pihak[1].candi
        lawan.nyawa = 1
        val gajah = List(4) { Warga(lawan.x + 0.5f + it, lawan.y + lawan.setengahY + 1.5f, JenisUnit.GAJAH, 0) }.onEach(d.permainan::tambah)
        d.suruh(0, Perintah(Perintah.Jenis.SERANG_GEDUNG, gajah.map { it.id }, lawan.id))
        repeat(60 * 30) { if (d.pemenang == null) d.langkah() }
        assertEquals(0, d.pemenang)
        val akhir = d.cap()
        d.suruh(0, Perintah(Perintah.Jenis.LATIH, emptyList(), d.permainan.candi.id, 0))
        assertEquals(akhir, d.cap())
    }

    @Test fun duaHpLewatPengaturGiliran() {
        // Yang satu lancar, yang satu tersendat dan duniaya lama dimuat.
        val hasil = List(2) { nomor ->
            val catatan = object : Pengirim {
                val cap = HashMap<Int, String>()
                override fun perintah(isi: String) = Unit
                override fun maju(n: Int, sesi: Int) = Unit
                override fun cap(n: Int, sesi: Int, cap: String) { this.cap[n] = cap }
                override fun potret(n: Int, sesi: Int, data: ByteArray) = Unit
                override fun usai(pemenang: Int) = Unit
            }
            var nanti: (() -> Unit)? = null
            val main = MainBersama(catatan, { 0L }) { m, p, jadi -> nanti = { jadi(dunia(m.saya, potret = p)!!.modal()) } }
            main.terima(mulai(nomor))
            var warga = emptyList<Int>()
            for (n in 1..400) {
                if (n == (if (nomor == 0) 1 else 60)) { nanti!!(); assertTrue(main.siap) }
                if (n == 1) warga = dunia(0)!!.permainan.orang(0).map { it.id }
                val isi = if (n % 20 == 0) listOf(0 to Perintah(Perintah.Jenis.JALAN, warga, 60 + n / 20, 60).tulis()) else emptyList()
                main.terima(Pesan.Giliran(IsiGiliran(n, isi, emptyList())))
                repeat(if (nomor == 0) 6 else n % 13) { main.majukan(1f / 60) }
            }
            repeat(300) { main.majukan(1f / 60) }
            assertEquals(400, main.n)
            catatan.cap
        }
        assertTrue(hasil[0].size >= 7)
        for ((n, cap) in hasil[1]) assertEquals(hasil[0][n], cap, "giliran $n")
        assertTrue(hasil[1].size >= 3)
    }

    @Test fun stokTerlihatDiSidik() {
        val a = dunia(0)!!
        val awal = a.cap()
        a.permainan.pihak[0].stok[Sumber.KAYU.ordinal]++
        assertTrue(awal != a.cap())
    }
}
