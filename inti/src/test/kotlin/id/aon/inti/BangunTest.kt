package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BangunTest {
    private fun baru(kayu: Int = 1000, makanan: Int = 1000) =
        Permainan(Sumatera.buat(), modalKayu = kayu, modalMakanan = makanan)

    private fun maju(p: Permainan, detik: Int) = repeat(detik * 20) {
        p.perbarui(0.05f)
        for (w in p.warga) assertTrue(p.peta.bisaDilalui(w.x.toInt(), w.y.toInt()), "menembus ${w.x},${w.y}")
    }

    /** Letak sah terdekat dengan candi. */
    private fun letak(p: Permainan, jenis: JenisBangunan): Pair<Int, Int> =
        (-15..15).flatMap { dx -> (-15..15).map { p.candi.x + dx to p.candi.y + it } }
            .filter { p.bisaBangun(jenis, it.first, it.second) }
            .minByOrNull { kotlin.math.hypot(it.first - p.candi.x + 0f, it.second - p.candi.y + 0f) }!!

    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        p.pilihSemua()
        val (x, y) = letak(p, jenis)
        val b = p.bangun(jenis, x, y)!!
        maju(p, 60)
        assertTrue(b.selesai, "$jenis belum selesai: ${b.kemajuan}")
        return b
    }

    @Test fun rumahMenambahKapasitasDanDibayar() {
        val p = baru()
        assertEquals(10, p.kapasitas)
        val b = dirikan(p, JenisBangunan.RUMAH)
        assertEquals(15, p.kapasitas)
        assertEquals(970, p.stok(Sumber.KAYU))
        assertTrue(!p.peta.bisaDilalui(b.x, b.y) && !p.adaKegiatan)
        assertTrue(!p.bisaBangun(JenisBangunan.RUMAH, b.x, b.y))
        assertEquals(b, p.bangunanDi(b.x + 1, b.y - 1))
    }

    @Test fun tidakBisaTanpaBiayaAtauWarga() {
        val p = baru(kayu = 10)
        val (x, y) = letak(p, JenisBangunan.RUMAH)
        assertEquals("Pilih warga dulu", p.alasanTidakBisaBangun(JenisBangunan.RUMAH))
        p.pilihSemua()
        assertEquals(null, p.bangun(JenisBangunan.RUMAH, x, y))
        assertEquals(10, p.stok(Sumber.KAYU))
        assertTrue(p.peta.bisaDilalui(x, y))
    }

    @Test fun hanyaBisaMembangunDiKawasanKota() {
        val p = baru().also { it.pihak[PEMAIN].zaman = Zaman.KEMAHARAJAAN; it.pihak[PEMAIN].stok.fill(5000) }
        p.pilihSemua()
        val lawan = p.bangunanMusuh.first()
        for (jenis in JenisBangunan.values().filter { it != JenisBangunan.CANDI }) {
            // Seluruh peta, termasuk di tengah kota lawan: yang sah hanya di sekitar candi sendiri.
            for (y in 2 until p.peta.tinggi - 2) for (x in 2 until p.peta.lebar - 2) {
                val jauh = kotlin.math.hypot(x - p.candi.x + 0f, y - p.candi.y + 0f)
                if (jauh > p.jariKawasan(jenis)) assertTrue(!p.bisaBangun(jenis, x, y), "$jenis boleh sejauh $jauh")
            }
        }
        assertEquals("Terlalu jauh dari pusat kota", p.alasanLetak(JenisBangunan.MENARA, lawan.x + 5, lawan.y + 5))
        assertEquals(null, p.bangun(JenisBangunan.MENARA, lawan.x + 5, lawan.y + 5))
        val garis = p.rencanaPagar(JenisBangunan.PAGAR, lawan.x + 5, lawan.y - 3, lawan.x + 5, lawan.y + 3)
        assertEquals("Terlalu jauh dari pusat kota", p.alasanTidakBisaPagar(garis))
        assertTrue(!p.bangunPagar(garis))
        assertEquals(5000, p.stok(Sumber.KAYU))
        // Cheat bangun gratis tetap mengikuti batasnya.
        p.bangunGratis = true
        assertEquals(null, p.bangun(JenisBangunan.RUMAH, lawan.x + 6, lawan.y + 6))
        // Letak usulan selalu sah, walau pemain sedang melihat kota lawan.
        val (x, y) = p.letakTerdekat(JenisBangunan.RUMAH, lawan.x, lawan.y)!!
        assertEquals(null, p.alasanLetak(JenisBangunan.RUMAH, x, y))
    }

    @Test fun kawasanKeduaKotaCukupLuasDanTidakBeririsan() {
        for (pilihan in 0..1) {
            val p = Permainan(Sumatera.buat(), pilihan = pilihan)
            val c = p.candi
            val letak = ArrayList<Pair<Int, Int>>()
            val r = Permainan.JARI_KAWASAN.toInt()
            for ((x, y) in (-r..r).flatMap { dy -> (-r..r).map { c.x + it to c.y + dy } }
                .sortedBy { (x, y) -> kotlin.math.hypot(x - c.x + 0f, y - c.y + 0f) }) {
                // Sedikitnya satu petak lorong di antara dua bangunan.
                if (letak.none { maxOf(kotlin.math.abs(it.first - x), kotlin.math.abs(it.second - y)) < 4 } && p.bisaBangun(JenisBangunan.RUMAH, x, y)) letak.add(x to y)
            }
            assertTrue(letak.size >= 24, "${p.kerajaan.nama} hanya muat ${letak.size} bangunan")
            val d = p.bangunanMusuh.first()
            assertTrue(kotlin.math.hypot(d.x - c.x + 0f, d.y - c.y + 0f) > 2 * p.jariKawasan(JenisBangunan.MENARA))
        }
    }

    @Test fun pagarMelewatiBatasDipotong() {
        val p = baru().also { it.pihak[PEMAIN].stok.fill(5000) }
        p.pilihSemua()
        val c = p.candi
        val r = p.rencanaPagar(JenisBangunan.PAGAR, c.x - 40, c.y + 7, c.x - 5, c.y + 7)
        assertTrue(r.terpotong && r.ruas.isNotEmpty())
        assertEquals(null, p.alasanTidakBisaPagar(r))
        assertTrue(r.ruas.all { p.diKawasan(JenisBangunan.PAGAR, it.x, it.y) })
    }

    @Test fun melatihWargaSampaiBatasPenduduk() {
        val p = baru()
        repeat(4) { assertTrue(p.latih(p.candi)) }
        assertEquals("Penduduk penuh, bangun rumah", p.alasanTidakBisaLatih(p.candi))
        maju(p, 41)
        assertEquals(10, p.warga.size)
        assertEquals(800, p.stok(Sumber.MAKANAN))
        assertEquals(10, p.warga.map { it.x to it.y }.toSet().size)
    }

    @Test fun barakMelatihPrajuritYangTidakBisaBekerja() {
        val p = baru()
        // Batu dan emas dikumpulkan dulu.
        for (jenis in listOf(Sumber.BATU, Sumber.EMAS)) {
            p.pilihSemua()
            val t = (0 until p.peta.lebar).flatMap { x -> (0 until p.peta.tinggi).map { x to it } }
                .filter { p.peta.sumberDi(it.first, it.second) == jenis }
                .minByOrNull { kotlin.math.hypot(it.first - p.candi.x + 0f, it.second - p.candi.y + 0f) }!!
            p.kumpulkan(t.first, t.second)
            maju(p, 120)
        }
        p.batalPilih()
        p.pilihSemua()
        p.perintahkan(p.candi.x + 4f, p.candi.y + 4f)
        maju(p, 30)
        val barak = dirikan(p, JenisBangunan.BARAK)
        assertTrue(p.latih(barak))
        maju(p, 16)
        val prajurit = p.warga.single { it.prajurit }
        p.pilih(prajurit)
        assertEquals(0, p.lanjutkanBangun(barak))
        assertEquals(0, p.kumpulkan(p.candi.x - 5, p.candi.y - 2))
        assertEquals(1, p.perintahkan(prajurit.x + 3, prajurit.y))
    }

    @Test fun hasilDiantarKeLumbungTerdekat() {
        val p = baru(kayu = 100)
        val lumbung = dirikan(p, JenisBangunan.LUMBUNG)
        p.pilih(p.warga[0])
        val awal = p.stok(Sumber.MAKANAN)
        p.kumpulkan(p.candi.x - 5, p.candi.y - 2)
        var n = 0
        while (p.warga[0].lamaTaruh == 0f && n++ < 4000) p.perbarui(0.05f)
        val w = p.warga[0]
        val keLumbung = kotlin.math.hypot(w.x - lumbung.x - 0.5f, w.y - lumbung.y - 0.5f)
        val keCandi = kotlin.math.hypot(w.x - p.candi.x - 0.5f, w.y - p.candi.y - 0.5f)
        assertTrue(minOf(keLumbung, keCandi) < 3f)
        maju(p, 2)
        assertEquals(awal + 10, p.stok(Sumber.MAKANAN))
    }

    @Test fun jalurDialihkanSaatBangunanMenghalangi() {
        val p = baru()
        p.pilih(p.warga[0])
        val w = p.warga[0]
        p.perintahkan(w.x + 14, w.y)
        maju(p, 1)
        val rombongan = p.warga.toList()
        p.pilihYang { it !== w }
        val t = (4..11).map { w.x.toInt() + it to w.y.toInt() }
            .firstOrNull { p.bisaBangun(JenisBangunan.RUMAH, it.first, it.second) }
        if (t != null) p.bangun(JenisBangunan.RUMAH, t.first, t.second)
        maju(p, 40)
        assertEquals(rombongan.size, p.warga.size)
        assertTrue(!w.berjalan)
    }

    @Test fun simpanDanPulihkanBangunanDanAntrean() {
        val p = baru()
        p.pilihSemua()
        val (x, y) = letak(p, JenisBangunan.RUMAH)
        p.bangun(JenisBangunan.RUMAH, x, y)
        p.latih(p.candi)
        maju(p, 4)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(p.bangunan.map { it.jenis to it.kemajuan }, q.bangunan.map { it.jenis to it.kemajuan })
        assertEquals(1, q.candi.antrean)
        assertTrue(!q.peta.bisaDilalui(x, y))
        maju(q, 60)
        assertTrue(q.bangunan[1].selesai)
        assertEquals(7, q.warga.size)
    }
}
