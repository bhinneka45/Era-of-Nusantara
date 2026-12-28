package id.aon.inti.jaringan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Dunia tiruan: keadaannya bergantung pada urutan dan saat tiap perintah dijalankan. */
internal class DuniaTiruan(var keadaan: Long, var umur: Int = 0) : Dunia {
    val riwayat = ArrayList<String>()
    /** Keadaan pada tiap umur, supaya dua HP yang tidak seiring tetap bisa dibandingkan. */
    val jejak = HashMap<Int, Long>()
    override var pemenang: Int? = null

    override fun langkah() {
        umur++
        keadaan = keadaan * 6364136223846793005L + 1442695040888963407L
        jejak[umur] = keadaan
    }

    override fun perintah(pihak: Int, isi: String) {
        riwayat.add("$umur:$pihak:$isi")
        keadaan = keadaan xor (pihak * 31L + isi.hashCode())
        if (isi == "menang") pemenang = pihak
    }

    override fun kendali(pihak: Int, bot: Boolean) { riwayat.add("$umur:$pihak:${if (bot) "bot" else "orang"}") }
    override fun cap() = keadaan.toString(16)
    override fun potret() = "$keadaan $umur".toByteArray()

    companion object {
        fun buat(m: Pesan.Mulai, potret: ByteArray?): DuniaTiruan {
            if (potret == null) return DuniaTiruan(m.benih.toLong())
            val (k, u) = String(potret).split(' ')
            return DuniaTiruan(k.toLong(), u.toInt())
        }
    }
}

class JaringanTest {
    private class Catatan : Pengirim {
        val isi = ArrayList<String>()
        val potret = ArrayList<Pair<Int, ByteArray>>()
        override fun perintah(isi: String) { this.isi.add("p $isi") }
        override fun maju(n: Int, sesi: Int) { isi.add("maju $n $sesi") }
        override fun cap(n: Int, sesi: Int, cap: String) { isi.add("cap $n $sesi $cap") }
        override fun potret(n: Int, sesi: Int, data: ByteArray) { potret.add(n to data) }
        override fun usai(pemenang: Int) { isi.add("usai $pemenang") }
    }

    private var waktu = 0L
    private val kirim = Catatan()
    private val main = MainBersama(kirim, { waktu }) { m, p, jadi -> jadi(DuniaTiruan.buat(m, p)) }
    private val dunia get() = main.dunia as DuniaTiruan

    private fun mulai(potret: Int = 0, sesi: Int = 1) = main.terima(Pesan.Mulai(sesi, 9, emptyList(), 0, 100, 6, 50, potret))
    private fun giliran(n: Int, vararg p: Pair<Int, String>) = main.terima(Pesan.Giliran(IsiGiliran(n, p.toList(), emptyList())))
    private fun bingkai(banyak: Int, detik: Float = 1f / 60): Int {
        var langkah = 0
        repeat(banyak) { waktu += (detik * 1e9).toLong(); langkah += main.majukan(detik) }
        return langkah
    }

    @Test fun jsonBolakBalik() {
        val v = mapOf("a" to listOf(1L, -2L, null, true), "b" to "kata \"x\" \\ \n é 🛶", "c" to emptyMap<String, Any?>())
        assertEquals<Any?>(v, Json.baca(Json.tulis(v)))
        assertEquals<Any?>(1.5, Json.baca(" 1.5 "))
        assertEquals<Any?>("A/", Json.baca("\"\\u0041\\/\""))
    }

    @Test fun jsonRusakDitolak() {
        for (s in listOf("", "{", "[1,]", "{\"a\" 1}", "tru", "\"abc", "1 2", "[".repeat(100), "\"\\u00\"")) {
            val gagal = try { Json.baca(s); false } catch (e: Json.Rusak) { true }
            assertTrue(gagal, "seharusnya ditolak: $s")
        }
    }

    @Test fun pesanRoomTerbaca() {
        val p = Pesan.baca(
            """{"t":"ruang","kode":"AB2C","nama":"Uji","status":"menunggu","versi":3,"tuan":1,"saya":1,
            "kursi":[{"kerajaan":"sriwijaya","bot":false,"tingkat":0,"orang":1},{"kerajaan":"kutai","bot":false,"tingkat":0,"orang":2}],
            "orang":[{"id":1,"nama":"Ayu","peran":"pemain","siap":false,"hadir":true},{"id":2,"nama":"Bima","peran":"pemain","siap":false,"hadir":true}]}""",
        ) as Pesan.Ruang
        assertEquals("sriwijaya", p.isi.kursiku?.kerajaan)
        assertEquals("Menunggu siap: Bima", p.isi.alasanTidakBisaMulai())
        assertEquals(null, Pesan.baca("""{"t":"pesan_baru"}"""))
    }

    @Test fun alasanBelumBisaMulai() {
        fun orang(id: Int, siap: Boolean = false, penonton: Boolean = false, hadir: Boolean = true) = Orang(id, "O$id", penonton, siap, hadir)
        fun alasan(kursi: List<Kursi>, vararg o: Orang, saya: Int = 1) = IsiRuang("AB2C", "Uji", false, 1, 1, saya, kursi, o.toList(), 4).alasanTidakBisaMulai()
        val dua = listOf(Kursi("sriwijaya", orang = 1), Kursi("melayu", orang = 2))
        assertEquals("Menunggu pemilik room memulai", alasan(dua, orang(1), orang(2), saya = 2))
        assertEquals("Pilih kerajaanmu dulu", alasan(listOf(Kursi("sriwijaya"), Kursi("bali", bot = true)), orang(1)))
        assertEquals("Belum ada pemain yang memilih kerajaan", alasan(listOf(Kursi("bali", bot = true)), orang(1, penonton = true)))
        assertEquals("Tunggu pemain lain atau tambahkan bot", alasan(listOf(Kursi("sriwijaya", orang = 1), Kursi("melayu")), orang(1)))
        // Pemain yang terputus tidak ikut dihitung sebagai lawan.
        assertEquals("Tunggu pemain lain atau tambahkan bot", alasan(dua, orang(1), orang(2, siap = true, hadir = false)))
        assertEquals("Menunggu siap: O2", alasan(dua, orang(1), orang(2)))
        assertEquals(null, alasan(dua, orang(1), orang(2, siap = true)))
    }

    @Test fun roomMengingatkanKerajaanYangSendirianDiPulaunya() {
        fun ruang(vararg k: Kursi) = IsiRuang("AB2C", "Uji", false, 1, 1, 1, k.toList(), emptyList()).peringatan()
        val sriwijaya = Kursi("sriwijaya", orang = 1)
        assertEquals(null, ruang(sriwijaya, Kursi("melayu", bot = true)))
        assertTrue("pulau berbeda" in ruang(sriwijaya, Kursi("bali", bot = true))!!)
        assertTrue(ruang(sriwijaya, Kursi("melayu", bot = true), Kursi("bali", bot = true))!!.startsWith("Bali sendirian"))
        // Kursi yang masih kosong tidak ikut bermain.
        assertEquals(null, ruang(sriwijaya, Kursi("melayu", bot = true), Kursi("bali")))
    }

    @Test fun duniaYangDimuatSesudahKeluarTidakDipakai() {
        val jadi = ArrayList<(Dunia) -> Unit>()
        val m = MainBersama(Catatan(), { 0L }) { _, _, j -> jadi.add(j) }
        m.terima(Pesan.Mulai(1, 9, emptyList(), 0, 100, 6, 50, 0))
        m.terima(Pesan.Keluar)
        jadi[0](DuniaTiruan(1))
        assertTrue(m.dunia == null && !m.siap)
        // Dimulai lagi dua kali: hanya yang terakhir yang dipakai.
        m.terima(Pesan.Mulai(2, 9, emptyList(), 0, 100, 6, 50, 0))
        m.terima(Pesan.Mulai(3, 9, emptyList(), 0, 100, 6, 50, 0))
        val baru = DuniaTiruan(3)
        jadi[2](baru)
        jadi[1](DuniaTiruan(2))
        assertTrue(m.dunia === baru && m.siap)
    }

    @Test fun berjalanHanyaSejauhGiliranYangDatang() {
        mulai()
        assertEquals(0, bingkai(30))
        giliran(1)
        giliran(2)
        assertEquals(12, bingkai(60))
        assertEquals(2, main.n)
        assertEquals(0, bingkai(10))
    }

    @Test fun perintahDijalankanTepatDiAwalGilirannya() {
        mulai()
        giliran(1)
        giliran(2, 0 to "a", 1 to "b")
        giliran(3)
        bingkai(60)
        assertEquals(listOf("6:0:a", "6:1:b"), dunia.riwayat)
    }

    @Test fun lajuMengikutiServerWalauBingkaiTidakTeratur() {
        mulai()
        val acak = kotlin.random.Random(3)
        var detik = 0f
        var g = 0
        while (detik < 60f) {
            val d = 0.004f + acak.nextFloat() * 0.03f
            detik += d
            // Giliran datang tiap 100 ms, terlambat sampai 60 ms.
            while (g < (detik - acak.nextFloat() * 0.06f) * 10) giliran(++g)
            waktu += (d * 1e9).toLong()
            main.majukan(d)
        }
        assertTrue(g - main.n in 0..6, "tertinggal ${g - main.n} giliran")
    }

    @Test fun duaHpDenganLajuBerbedaTetapSama() {
        fun jalankan(detik: Float): String {
            val m = MainBersama(Catatan(), { 0L }) { m, p, jadi -> jadi(DuniaTiruan.buat(m, p)) }
            m.terima(Pesan.Mulai(1, 5, emptyList(), 0, 100, 6, 50, 0))
            for (n in 1..200) {
                m.terima(Pesan.Giliran(IsiGiliran(n, if (n % 7 == 0) listOf(n % 2 to "p$n") else emptyList(), emptyList())))
                repeat((0.1f / detik).toInt() + 1) { m.majukan(detik) }
            }
            repeat(500) { m.majukan(detik) }
            assertEquals(200, m.n)
            return m.dunia!!.cap()
        }
        assertEquals(jalankan(1f / 120), jalankan(1f / 24))
    }

    @Test fun sambunganYangTersendatDiketahui() {
        mulai()
        giliran(1)
        bingkai(30)
        assertTrue(!main.tersendat)
        bingkai(120)
        assertTrue(main.tersendat)
        giliran(2)
        bingkai(1)
        assertTrue(!main.tersendat)
        // Diam karena menunggu pemain lain bukan salah sambungan.
        main.terima(Pesan.Tunggu(listOf("Ayu")))
        bingkai(300)
        assertTrue(!main.tersendat)
    }

    /** Selama giliran berdatangan, putusnya harus ketahuan jauh lebih cepat daripada di room. */
    @Test fun batasDiamLebihPendekSelamaBermain() {
        val datang = java.util.concurrent.LinkedBlockingQueue<String>()
        val batas = java.util.concurrent.LinkedBlockingQueue<Int>()
        val s = Sambungan("Ayu", "kunci", 1, buka = {
            object : Saluran {
                override fun baca(): Any? = try { datang.take() } catch (_: InterruptedException) { null }
                override fun kirim(isi: String) = Unit
                override fun kirim(isi: ByteArray) = Unit
                override fun tutup() = Unit
                override fun batasDiam(milidetik: Int) { batas.add(milidetik) }
            }
        }) { }
        s.mulai()
        fun sesudah(isi: String) = datang.add(isi).let { batas.poll(5, java.util.concurrent.TimeUnit.SECONDS) }
        assertTrue(sesudah("{\"t\":\"g\",\"n\":1}")!! < 10_000)
        assertEquals(SoketWeb.DIAM_MAKS, sesudah("{\"t\":\"tunggu\",\"siapa\":[\"Bima\"]}"))
        s.tutup()
    }

    /** Layar berhenti begitu ada pemenang, jadi kabarnya harus terkirim di langkah itu juga, bukan di akhir giliran. */
    @Test fun pemenangDikabarkanDiTengahGiliran() {
        mulai()
        giliran(1, 0 to "menang")
        giliran(2)
        while (main.majukan(1f / 60) == 0) Unit
        assertEquals(0, main.n)
        assertEquals(listOf("usai 0"), kirim.isi.filter { it.startsWith("usai") })
        bingkai(30)
        assertEquals(1, kirim.isi.count { it.startsWith("usai") })
    }

    /** HP lambat: menggambar satu bingkai butuh satu detik dan satu langkah 5 milidetik. */
    @Test fun hpLambatTetapBisaMenyusul() {
        var jam = 0L
        val lambat = MainBersama(Catatan(), { jam }) { m, p, jadi ->
            val asli = DuniaTiruan.buat(m, p)
            jadi(object : Dunia by asli { override fun langkah() { jam += 5_000_000; asli.langkah() } })
        }
        lambat.terima(Pesan.Mulai(1, 9, emptyList(), 0, 100, 6, 50, 0))
        var n = 0
        fun datang(banyak: Int) = repeat(banyak) { lambat.terima(Pesan.Giliran(IsiGiliran(++n, emptyList(), emptyList()))) }
        datang(300)
        repeat(60) { datang(10); jam += 1_000_000_000; lambat.majukan(1f) }
        assertTrue(n - lambat.n <= 25, "tertinggal ${n - lambat.n} giliran")
    }

    @Test fun penontonMengejarDariPotret() {
        mulai(potret = 100, sesi = 2)
        assertEquals(null, main.dunia)
        main.terima(Pesan.Potret(100, 1, ByteArray(3))) // sesi lama
        main.terima(Pesan.Potret(100, 2, "77 600".toByteArray()))
        main.terima(Pesan.Susul(400, listOf(IsiGiliran(90, listOf(0 to "lama"), emptyList()), IsiGiliran(250, listOf(0 to "x"), listOf(1 to true)))))
        assertTrue(main.mengejar)
        bingkai(2)
        assertTrue(main.n >= 398, "baru ${main.n}")
        assertEquals(listOf("1494:1:bot", "1494:0:x"), dunia.riwayat)
        bingkai(60)
        assertEquals(400, main.n)
        assertTrue(!main.mengejar)
    }

    @Test fun capPotretMajuDanUsaiDilaporkan() {
        mulai()
        for (n in 1..60) giliran(n, *(if (n == 55) arrayOf(1 to "menang") else emptyArray()))
        main.terima(Pesan.MintaPotret)
        bingkai(120)
        assertEquals(1, kirim.potret.size)
        assertEquals(1, kirim.potret[0].first)
        assertEquals(1, kirim.isi.count { it.startsWith("cap 50 1 ") })
        assertEquals("maju 60 1", kirim.isi.last { it.startsWith("maju") })
        assertEquals(listOf("usai 1"), kirim.isi.filter { it.startsWith("usai") })
    }

    @Test fun yangBerselisihDiamSampaiDimuatUlang() {
        mulai()
        for (n in 1..5) giliran(n)
        bingkai(30)
        main.terima(Pesan.Selisih)
        giliran(6)
        assertEquals(0, bingkai(30))
        mulai(potret = 4, sesi = 2)
        main.terima(Pesan.Potret(4, 2, "1 24".toByteArray()))
        main.terima(Pesan.Susul(6, emptyList()))
        bingkai(60)
        assertEquals(36, dunia.umur)
    }

    @Test fun potretDimampatkanUtuh() {
        val data = ByteArray(200_000) { (it / 100).toByte() }
        val kecil = Sambungan.mampatkan(data)
        assertTrue(kecil.size < 20_000)
        assertEquals(data.toList(), Sambungan.kembangkan(ByteArray(8) + kecil, 8).toList())
    }

    @Test fun perintahBolakBalik() {
        val p = Perintah.baca(Perintah(Perintah.Jenis.BANGUN, listOf(4, 9, 4), 2, 30, -1).tulis())!!
        assertEquals(Perintah.Jenis.BANGUN, p.jenis)
        assertEquals(listOf(4, 9), p.unit)
        assertEquals(listOf(2, 30, -1), p.angka.toList())
        assertEquals("z;;", Perintah(Perintah.Jenis.NAIK_ZAMAN).tulis())
        assertEquals(Perintah.Jenis.values().size, Perintah.Jenis.values().map { it.kode }.toSet().size)
    }

    @Test fun perintahRusakDitolak() {
        for (s in listOf("", "z", "zz;;", "j;;1,2", "j;1;2", "j;1;2,x", "j;1,;2,3", "j;1;2,3;4", "z;;1", "j;99999999999;1,2")) {
            assertEquals(null, Perintah.baca(s), "seharusnya ditolak: $s")
        }
    }
}
