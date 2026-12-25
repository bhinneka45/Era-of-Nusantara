package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SumberTest {
    private fun baru() = Permainan(Sumatera.buat(), modalKayu = 0, modalMakanan = 0)

    private fun maju(p: Permainan, detik: Int) = repeat(detik * 20) {
        p.perbarui(0.05f)
        for (w in p.warga) assertTrue(p.peta.bisaDilalui(w.x.toInt(), w.y.toInt()), "menembus ${w.x},${w.y}")
    }

    /** Petak sumber [jenis] terdekat dengan ibu kota ke-[kota]. */
    private fun terdekat(p: Permainan, jenis: Sumber, kota: Int = 0): Pair<Int, Int> {
        val k = p.peta.kerajaan[kota]
        return (0 until p.peta.lebar).flatMap { x -> (0 until p.peta.tinggi).map { x to it } }
            .filter { p.peta.sumberDi(it.first, it.second) == jenis }
            .minByOrNull { kotlin.math.hypot(it.first - k.x, it.second - k.y) }!!
    }

    @Test fun tiapIbuKotaPunyaSemuaSumberDiDekatnya() {
        val p = baru()
        for (kota in 0..1) for (jenis in Sumber.values()) {
            val (x, y) = terdekat(p, jenis, kota)
            val k = p.peta.kerajaan[kota]
            assertTrue(kotlin.math.hypot(x - k.x, y - k.y) < 14f, "$jenis jauh dari ${k.nama}")
        }
    }

    @Test fun keempatSumberBisaDikumpulkanDanDiantar() {
        for (jenis in Sumber.values()) {
            val p = baru()
            p.pilihSemua()
            val (x, y) = terdekat(p, jenis)
            assertEquals(6, p.kumpulkan(x, y), "$jenis")
            maju(p, 90)
            assertTrue(p.stok(jenis) >= 60, "$jenis hanya ${p.stok(jenis)}")
            assertTrue(Sumber.values().all { it == jenis || p.stok(it) == 0 })
        }
    }

    @Test fun sumberHabisDibukaDanTidakAdaYangHilang() {
        val p = baru()
        p.pilihSemua()
        val (x, y) = terdekat(p, Sumber.MAKANAN)
        p.kumpulkan(x, y)
        maju(p, 330) // siang hari kedua: belum ada yang meronda
        // Empat semak di ibu kota: semuanya habis dan masuk stok.
        assertEquals(4 * Sumber.MAKANAN.isi, p.stok(Sumber.MAKANAN))
        assertEquals(null, p.peta.sumberDi(x, y))
        assertTrue(p.peta.bisaDilalui(x, y) && !p.adaKegiatan)
        // Petak bekas endapan bisa didatangi.
        p.pilih(p.warga[0])
        p.perintahkan(x + 0.5f, y + 0.5f)
        maju(p, 30)
        assertEquals(x to y, p.warga[0].x.toInt() to p.warga[0].y.toInt())
    }

    @Test fun pohonHabisMenjadiDataran() {
        val p = baru()
        val (x, y) = terdekat(p, Sumber.KAYU)
        repeat(Sumber.KAYU.isi) { assertTrue(p.peta.ambil(x, y)) }
        assertTrue(!p.peta.ambil(x, y))
        assertEquals(Medan.DATARAN, p.peta.medan(x, y))
    }

    @Test fun perintahJalanMenghentikanKerjaDanMuatanDibawa() {
        val p = baru()
        p.pilih(p.warga[0])
        val (x, y) = terdekat(p, Sumber.EMAS)
        p.kumpulkan(x, y)
        maju(p, 6)
        val w = p.warga[0]
        val bawa = w.muatan
        assertTrue(w.bekerja && bawa > 0)
        p.perintahkan(w.x, w.y + 2)
        maju(p, 10)
        assertTrue(w.tugas == null && w.muatan == bawa && !p.adaKegiatan)
        val (bx, by) = terdekat(p, Sumber.BATU)
        p.kumpulkan(bx, by)
        assertEquals(0, w.muatan)
    }

    @Test fun simpanDanPulihkan() {
        val p = baru()
        p.pilihSemua()
        val (x, y) = terdekat(p, Sumber.MAKANAN)
        p.kumpulkan(x, y)
        maju(p, 120)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(p.stok(Sumber.MAKANAN), q.stok(Sumber.MAKANAN))
        assertEquals(p.peta.sisaDi(x, y), q.peta.sisaDi(x, y))
        assertEquals(p.warga.map { it.muatan }, q.warga.map { it.muatan })
        maju(p, 300)
        maju(q, 300)
        assertEquals(p.stok(Sumber.MAKANAN), q.stok(Sumber.MAKANAN))
    }

    @Test fun ibuKotaBerjauhan() {
        val (a, b) = Sumatera.KERAJAAN
        assertTrue(kotlin.math.hypot(a.x - b.x, a.y - b.y) > 45f)
    }

    @Test fun gunungBisaDitambangDanTerbuka() {
        val p = baru()
        val peta = p.peta
        // Petak gunung yang punya tetangga terbuka.
        val (x, y) = (1 until peta.lebar - 1).flatMap { x -> (1 until peta.tinggi - 1).map { x to it } }
            .first { (x, y) -> peta.medan(x, y) == Medan.GUNUNG && peta.bisaDilalui(x - 1, y) }
        val jenis = peta.sumberDi(x, y)!!
        assertTrue(jenis == Sumber.BATU || jenis == Sumber.EMAS)
        assertEquals(2500, peta.sisaDi(x, y))
        repeat(2499) { peta.ambil(x, y) }
        assertTrue(!peta.bisaDilalui(x, y))
        peta.ambil(x, y)
        assertTrue(peta.bisaDilalui(x, y))
        assertEquals(Medan.DATARAN, peta.medan(x, y))
    }

    @Test fun menaruhButuhWaktuSebelumMasukStok() {
        val p = baru()
        p.pilih(p.warga[0])
        val (x, y) = terdekat(p, Sumber.MAKANAN)
        p.kumpulkan(x, y)
        var n = 0
        while (p.warga[0].lamaTaruh == 0f && n++ < 2000) p.perbarui(0.05f)
        assertEquals(0, p.stok(Sumber.MAKANAN))
        assertEquals(Permainan.MUATAN_MAKS, p.warga[0].muatan)
        maju(p, 2)
        assertEquals(Permainan.MUATAN_MAKS, p.stok(Sumber.MAKANAN))
    }

    @Test fun wargaMenganggurMenungguSemenit() {
        val p = Permainan(Sumatera.buat(), modalKayu = 0, modalMakanan = 0, bantuOtomatis = true)
        maju(p, 55)
        assertTrue(p.warga.all { it.tugas == null && !it.berjalan }, "terlalu cepat membantu")
        maju(p, 10)
        assertTrue(p.warga.any { it.tugas != null || it.proyek != null })
    }

    @Test fun tunggulDibersihkanTidakTumbuhLagi() {
        val p = baru()
        val (x, y) = terdekat(p, Sumber.KAYU)
        while (p.peta.sisaDi(x, y) > 0) p.peta.ambil(x, y)
        assertEquals(Sumber.KAYU, p.peta.tunasDi(x, y))
        p.pilih(p.warga[0])
        assertEquals(1, p.suruhBersihkan(x, y))
        var n = 0
        while (p.peta.tunasDi(x, y) != null && n++ < 2000) p.perbarui(0.05f)
        assertEquals(null, p.peta.tunasDi(x, y))
        assertEquals(-1, p.warga[0].bersihkan)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(null, q.peta.tunasDi(x, y))
        q.tumbuh(10_000f)
        assertEquals(null, q.peta.sumberDi(x, y))
    }
}
