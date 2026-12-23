package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PanganTest {
    private fun baru() = Permainan(Sumatera.buat(), modalKayu = 500)

    private fun maju(p: Permainan, detik: Int) = repeat(detik * 20) { p.perbarui(0.05f) }

    private fun cari(p: Permainan, cocok: (Int, Int) -> Boolean): Pair<Int, Int> {
        for (y in 0 until p.peta.tinggi) for (x in 0 until p.peta.lebar) if (cocok(x, y)) return x to y
        error("tidak ada")
    }

    private fun habiskan(p: Permainan, x: Int, y: Int) {
        repeat(p.peta.sisaDi(x, y)) { p.peta.ambil(x, y) }
    }

    /** Bangun [jenis] di petak sah terdekat dari candi, dengan semua warga. */
    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        p.pilihSemua()
        for (r in 3..14) for (dy in -r..r) for (dx in -r..r) {
            val b = p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)
            if (b != null) return b
        }
        error("tidak ada tempat")
    }

    @Test fun semakDanPohonTumbuhLagi() {
        val p = baru()
        for (jenis in listOf(Sumber.MAKANAN, Sumber.KAYU)) {
            val (x, y) = cari(p) { x, y -> p.peta.sumberDi(x, y) == jenis }
            habiskan(p, x, y)
            assertEquals(null, p.peta.sumberDi(x, y))
            assertEquals(jenis, p.peta.tunasDi(x, y))
            p.perbarui(jenis.tumbuh + 1f)
            assertEquals(jenis, p.peta.sumberDi(x, y))
            assertEquals(jenis.isi, p.peta.sisaDi(x, y))
            assertEquals(null, p.peta.tunasDi(x, y))
        }
    }

    @Test fun tunasTidakTumbuhMenimpaUnit() {
        val p = baru()
        val (x, y) = cari(p) { x, y -> p.peta.sumberDi(x, y) == Sumber.MAKANAN }
        habiskan(p, x, y)
        p.tambah(Warga(x + 0.5f, y + 0.5f))
        p.perbarui(Sumber.MAKANAN.tumbuh + 1f)
        assertEquals(null, p.peta.sumberDi(x, y))
        assertEquals(Sumber.MAKANAN, p.peta.tunasDi(x, y))
    }

    @Test fun tunasButuhTujuhMenit() {
        assertEquals(420f, Sumber.KAYU.tumbuh)
        assertEquals(420f, Sumber.MAKANAN.tumbuh)
    }

    @Test fun ladangHabisDiisiUlangSendiri() {
        val p = baru()
        val b = dirikan(p, JenisBangunan.KEBUN)
        val kayu = p.stok(Sumber.KAYU)
        maju(p, 400)
        // Sudah melewati lebih dari satu musim, tiap isi ulang dibayar sekali.
        val panen = p.stok(Sumber.MAKANAN) - 100
        assertTrue(panen > JenisBangunan.KEBUN.isi, "tidak diisi ulang: $panen")
        val bayar = kayu - p.stok(Sumber.KAYU)
        assertTrue(bayar > 0 && bayar % 20 == 0, "bayar $bayar")
        assertTrue(bayar / 20 <= panen / JenisBangunan.KEBUN.isi + 1, "dibayar ganda")
        assertTrue(p.warga.all { it.ladang === b })
    }

    @Test fun isiUlangMenungguKayu() {
        val p = Permainan(Sumatera.buat(), modalKayu = 40)
        val b = dirikan(p, JenisBangunan.KEBUN)
        maju(p, 400)
        assertEquals(0, b.isi)
        assertEquals(100 + JenisBangunan.KEBUN.isi, p.stok(Sumber.MAKANAN))
        assertTrue(p.alasanTidakBisaIsiUlang(b) != null)
        assertTrue(p.warga.all { it.ladang === b })
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan().also { it[Sumber.KAYU.ordinal] = 20f })
        maju(q, 60)
        assertEquals(0, q.stok(Sumber.KAYU))
        assertTrue(q.stok(Sumber.MAKANAN) > p.stok(Sumber.MAKANAN))
    }

    @Test fun pembangunLangsungMenggarapLadang() {
        for (jenis in listOf(JenisBangunan.KEBUN, JenisBangunan.SAWAH, JenisBangunan.PETERNAKAN)) {
            val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.muatBatu() }
            val awal = p.stok(Sumber.MAKANAN)
            val b = dirikan(p, jenis)
            var n = 0
            while (p.stok(Sumber.MAKANAN) == awal && n++ < 90) maju(p, 1)
            assertTrue(b.selesai)
            assertTrue(p.stok(Sumber.MAKANAN) > awal, "${jenis.nama} tidak menghasilkan")
            assertTrue(p.warga.all { it.ladang === b })
        }
    }

    /** Peternakan butuh batu. */
    private fun Permainan.muatBatu() = pulihkan(simpan().also { it[Sumber.BATU.ordinal] = 100f })

    @Test fun perintahJalanMenghentikanGarapanDanBisaDisuruhLagi() {
        val p = baru()
        val b = dirikan(p, JenisBangunan.KEBUN)
        maju(p, 60)
        p.pilihSemua()
        p.perintahkan(p.candi.x + 0.5f, p.candi.y + 4.5f)
        assertTrue(p.warga.all { it.ladang == null && it.tugas == null })
        assertEquals(p.warga.size, p.garap(b))
        assertEquals(0, p.garap(p.candi))
    }

    @Test fun ladangDanTunasTersimpan() {
        val p = baru()
        val (x, y) = cari(p) { x, y -> p.peta.sumberDi(x, y) == Sumber.MAKANAN }
        habiskan(p, x, y)
        val b = dirikan(p, JenisBangunan.KEBUN)
        maju(p, 40)
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertEquals(Sumber.MAKANAN, q.peta.tunasDi(x, y))
        assertEquals(p.warga.count { it.ladang === b }, q.warga.count { it.ladang?.jenis == JenisBangunan.KEBUN })
        assertEquals(p.stok(Sumber.MAKANAN), q.stok(Sumber.MAKANAN))
    }
}
