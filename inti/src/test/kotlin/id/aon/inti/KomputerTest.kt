package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KomputerTest {
    private fun baru(pilihan: Int = 0) = Permainan(Sumatera.buat(), pilihan = pilihan, cerdas = true)

    private fun maju(p: Permainan, detik: Int) = repeat(detik * 10) { p.perbarui(0.1f) }

    private fun komputerMenang(pilihan: Int) {
        val p = baru(pilihan)
        maju(p, 419)
        val rincian = "${p.bangunanMusuh.map { it.jenis }}, ${p.musuh.size} unit"
        assertTrue(p.bangunanMusuh.any { it.jenis == JenisBangunan.BARAK && it.selesai }, "tanpa barak: $rincian")
        assertTrue(p.bangunanMusuh.any { it.jenis == JenisBangunan.KEBUN && it.selesai }, "tanpa kebun: $rincian")
        assertTrue(p.musuh.count { it.prajurit } >= 5, "prajurit hanya ${p.musuh.count { it.prajurit }}: $rincian")
        assertEquals(null, p.hasil)
        var n = 0
        while (p.hasil == null && n++ < 90) maju(p, 10)
        assertEquals(MUSUH, p.hasil, "pemain diam tidak dikalahkan sampai ${p.waktu}")
        assertTrue(p.candi.runtuh && !p.adaKegiatan)
    }

    @Test
    fun sangatMudahBaruMenyerangSesudahDuaPuluhLimaMenit() {
        assertEquals(25 * 60f, Kesulitan.SANGAT_MUDAH.seranganPertama)
        assertEquals(Kesulitan.SANGAT_MUDAH, Kesulitan.values().minBy { it.gelombangTerbesar })
        // Kode dipakai simpanan dan main bersama: tidak boleh ada yang kembar.
        assertEquals(Kesulitan.values().size, Kesulitan.values().map { it.kode }.toSet().size)
    }

    @Test fun komputerMelayuMembangunLaluMenang() = komputerMenang(0)

    @Test fun komputerSriwijayaMembangunLaluMenang() = komputerMenang(1)

    @Test fun komputerTidakMenimbunKayuSaatMakananKurang() {
        val p = baru()
        // Bertahan cukup lama: pemain dijaga pasukan supaya permainan tidak keburu selesai.
        p.tambahPasukan(JenisUnit.PRAJURIT, 50)
        val s = p.pihak[MUSUH]
        while (p.waktu < 900f && p.hasil == null) p.perbarui(0.1f)
        assertTrue(s.stok[Sumber.KAYU.ordinal] < 700, "kayu menumpuk ${s.stok.toList()}")
        // Makanan belum tentu kurang sepanjang permainan di atas, jadi keadaannya dibuat di sini.
        var langkah = 0
        while (langkah++ < 1500 && s.gedung.none { it.jenis == JenisBangunan.SAWAH }) {
            s.stok[Sumber.KAYU.ordinal] = 600
            s.stok[Sumber.MAKANAN.ordinal] = 0
            p.perbarui(0.1f)
        }
        assertTrue(s.gedung.any { it.jenis == JenisBangunan.SAWAH }, "kelebihan kayu tidak dijadikan sawah")
        assertTrue(s.unit.any { it.prajurit })
    }

    @Test fun komputerMudahPunNaikZaman() {
        val p = Permainan(Sumatera.buat(), cerdas = true, kesulitan = Kesulitan.MUDAH)
        p.tambahPasukan(JenisUnit.PRAJURIT, 50)
        while (p.waktu < 1500f && p.zamanLawan == Zaman.WANUA && p.hasil == null) p.perbarui(0.1f)
        assertTrue(p.zamanLawan != Zaman.WANUA, "lawan Mudah tidak pernah naik zaman")
    }

    @Test fun pemainBisaMemilihMelayu() {
        val p = baru(1)
        assertEquals("Melayu", p.kerajaan.nama)
        assertEquals("candi_melayu", p.candi.gambar)
        assertEquals("Sriwijaya", p.kerajaanDari(MUSUH).nama)
        assertEquals(6, p.musuh.size)
    }

    @Test fun merobohkanCandiLawanBerartiMenang() {
        val p = Permainan(Sumatera.buat())
        val c = p.bangunanMusuh.first()
        (-6..6).flatMap { dx -> (3..9).map { c.x + dx to c.y + it } }
            .filter { p.peta.bisaDilalui(it.first, it.second) }.take(25)
            .forEach { (x, y) -> p.tambah(Warga(x + 0.5f, y + 0.5f, true)) }
        p.pilihYang { it.prajurit }
        p.serang(c)
        maju(p, 120)
        assertEquals(PEMAIN, p.hasil, "candi sisa ${c.nyawa}")
    }

    @Test fun simpanDanPulihkanPermainanKomputer() {
        val p = baru()
        maju(p, 300)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(p.waktu, q.waktu)
        assertEquals(p.musuh.map { it.prajurit to it.nyawa }, q.musuh.map { it.prajurit to it.nyawa })
        assertEquals(p.bangunanMusuh.map { it.jenis to it.kemajuan }, q.bangunanMusuh.map { it.jenis to it.kemajuan })
        maju(q, 30)
    }

    private fun tingkat(k: Kesulitan) = Permainan(Sumatera.buat(), cerdas = true, kesulitan = k)

    /** Detik permainan saat pemain yang diam pertama kali diserang. */
    private fun saatDiserang(k: Kesulitan): Float {
        val p = tingkat(k)
        var n = 0
        while (p.diserang <= 0f && n++ < 1800 * 10) p.perbarui(0.1f)
        return p.waktu
    }

    @Test fun makinSulitMakinCepatMenyerang() {
        val waktu = listOf(Kesulitan.BRUTAL, Kesulitan.SANGAT_SULIT, Kesulitan.SULIT, Kesulitan.SEDANG, Kesulitan.MUDAH).map { it to saatDiserang(it) }
        for ((k, w) in waktu) assertTrue(w >= k.seranganPertama && w < 1500f, "${k.nama} menyerang pada $w")
        assertTrue(// Sulit dan Sangat Sulit berekonomi sama, jadi waktunya boleh berdekatan; selisihnya
            // juga bergeser oleh acak kota (letak anak saat tumbuh menjadi warga).
            waktu.zipWithNext().all { (a, b) -> a.second < b.second + 45f }, "$waktu")
    }

    @Test fun bermainSendiriTanpaLawan() {
        val p = Permainan(Sumatera.buat(), Susunan(listOf(Peserta("sriwijaya", Kendali.MANUSIA))))
        maju(p, 900)
        assertTrue(p.musuh.isEmpty() && p.diserang <= 0f && p.hasil == null)
        assertTrue(p.insan.all { it.pihak == PEMAIN })
        assertTrue(p.bangunanMusuh.isEmpty() && p.peta.benda.none { "melayu" in it.gambar })
    }

    @Test fun komputerMembangunHanyaDiKawasannya() {
        val p = tingkat(Kesulitan.SULIT)
        while (p.waktu < 900f && p.hasil == null) p.perbarui(0.1f)
        assertTrue(p.bangunanMusuh.size >= 12, "hanya ${p.bangunanMusuh.size} bangunan")
        for (b in p.bangunanMusuh.drop(3)) assertTrue(p.diKawasan(b.jenis, b.x, b.y, MUSUH), "${b.jenis} di ${b.x},${b.y}")
    }

    @Test fun komputerMeluaskanKotaSaatTanahIntinyaPenuh() {
        val p = tingkat(Kesulitan.SULIT)
        val c = p.bangunanMusuh.first()
        // Tanah inti dipadati lumbung; yang di tepi membuka tanah baru.
        for (r in 4..19) for (dy in -r..r) for (dx in -r..r) if (maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) == r &&
            p.bisaBangun(JenisBangunan.LUMBUNG, c.x + dx, c.y + dy, MUSUH) && hypot(dx + 0f, dy + 0f) <= Permainan.JARI_KAWASAN
        ) p.dirikan(Bangunan(JenisBangunan.LUMBUNG, c.x + dx, c.y + dy, MUSUH))
        val lama = p.bangunanMusuh.size
        while (p.waktu < 240f) p.perbarui(0.1f)
        val baru = p.bangunanMusuh.drop(lama)
        assertTrue(baru.any { hypot(it.x - c.x + 0f, it.y - c.y + 0f) > Permainan.JARI_KAWASAN }, "tidak ada bangunan di luar tanah inti")
    }

    @Test fun modalSemuaTingkatSama() {
        val modal = Kesulitan.values()
            .map { k -> Sumber.values().map { tingkat(k).pihak[MUSUH].stok[it.ordinal] } }
        assertEquals(1, modal.toSet().size, "$modal")
    }

    @Test fun semuaTingkatAkhirnyaMerobohkanCandi() {
        for (k in Kesulitan.values()) {
            val p = tingkat(k)
            var n = 0
            while (p.hasil == null && n++ < 3600 * 10) p.perbarui(0.1f)
            assertEquals(MUSUH, p.hasil, "${k.nama} belum menang pada ${p.waktu}")
        }
    }

    @Test fun wargaMemperbaikiBangunanRusak() {
        val p = Permainan(Sumatera.buat())
        for (b in p.bangunan.filter { it.jenis != JenisBangunan.LUMBUNG }.take(2)) {
            b.nyawa = b.jenis.nyawa / 2
            p.warga.forEach { p.pilih(it) }
            assertTrue(p.lanjutkanBangun(b) > 0)
            assertTrue(p.warga.count { it.proyek === b } <= Permainan.TUKANG_PERBAIKAN)
            var n = 0
            while (b.rusak && n++ < 3000) p.perbarui(0.1f)
            assertEquals(b.jenis.nyawa, b.nyawa, b.jenis.nama)
        }
    }

    @Test fun perbaikanLebihLambatSaatDiserang() {
        fun pulih(terancam: Boolean): Int {
            val p = Permainan(Sumatera.buat())
            p.candi.nyawa = 1000
            p.warga.forEach { p.pilih(it) }
            p.lanjutkanBangun(p.candi)
            maju(p, 10)
            val awal = p.candi.nyawa
            repeat(200) { if (terancam) p.pihak[PEMAIN].terancam = 5f; p.perbarui(0.1f) }
            return p.candi.nyawa - awal
        }
        val aman = pulih(false)
        val diserang = pulih(true)
        assertTrue(diserang > 0 && aman > 2 * diserang, "aman $aman, diserang $diserang")
        // Tandanya reda sendiri, juga sebelum ada istana.
        val p = Permainan(Sumatera.buat())
        p.gempur(p.candi, Warga(3f, 3f, JenisUnit.PRAJURIT, MUSUH).also { p.tambah(it) })
        assertTrue(p.pihak[PEMAIN].terancam > 0f)
        maju(p, 12)
        assertEquals(0f, p.pihak[PEMAIN].terancam)
    }

    @Test fun kebunBerpagarBisaDiperbaiki() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500)
        val c = p.candi
        val (x, y) = (-12..12).flatMap { dy -> (-12..12).map { c.x + it to c.y + dy } }
            .first { (x, y) -> p.bisaBangun(JenisBangunan.KEBUN, x, y) }
        p.suruhBangun(p.pihak[PEMAIN], JenisBangunan.KEBUN, x, y, p.warga.take(2))
        maju(p, 90)
        val kebun = p.bangunan.first { it.jenis == JenisBangunan.KEBUN }
        assertTrue(kebun.selesai)
        kebun.nyawa = 20
        p.pilih(p.warga.last())
        assertTrue(p.lanjutkanBangun(kebun) > 0)
        maju(p, 60)
        assertEquals(kebun.jenis.nyawa, kebun.nyawa)
    }

    @Test fun kesulitanIkutTersimpan() {
        for (k in Kesulitan.values()) {
            val p = tingkat(k)
            maju(p, 5)
            val q = tingkat(Kesulitan.SEDANG)
            q.pulihkan(p.simpan())
            assertEquals(k, q.kesulitan)
            assertEquals(k, Simpanan.baca(Simpanan.tulis(FloatArray(3), q))!!.susunan.peserta[MUSUH].kesulitan)
        }
    }

    @Test fun mengejarTidakPernahMundur() {
        val p = Permainan(Sumatera.buat())
        val c = p.candi
        val w = Warga(c.x + 0.5f, c.y + 6.5f, true).also { p.tambah(it) }
        p.pilih(w)
        p.perintahkan(w.x + 8, w.y)
        maju(p, 1)
        var sebelum = w.x
        // Perintah ulang di tengah jalan tidak boleh membuat unit melangkah balik.
        repeat(20) {
            p.perintahkan(c.x + 8.5f, c.y + 6.5f)
            p.perbarui(0.05f)
            assertTrue(w.x >= sebelum - 0.001f, "mundur dari $sebelum ke ${w.x}")
            sebelum = w.x
        }
    }
}
