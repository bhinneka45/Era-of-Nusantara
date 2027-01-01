package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PedagangTest {
    private fun baru() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0),
    ).also {
        it.sumberTakTerbatas = false
        it.pihak[0].kabut = null
        for (s in Sumber.values()) it.pihak[0].stok[s.ordinal] = 2000
    }

    private fun jalankan(p: Permainan, detik: Float) { repeat((detik * 10).toInt()) { p.perbarui(0.1f) } }

    private fun bangun(p: Permainan, jenis: JenisBangunan, letak: Pair<Int, Int>): Bangunan {
        val b = Bangunan(jenis, letak.first, letak.second, 0)
        p.pihak[0].gedung.add(b)
        return b
    }

    private fun pasar(p: Permainan): Bangunan {
        val c = p.pihak[0].candi
        for (j in 5..20) for (dy in -j..j) for (dx in -j..j) {
            if (p.bisaBangun(JenisBangunan.PASAR, c.x + dx, c.y + dy, 0)) return bangun(p, JenisBangunan.PASAR, c.x + dx to c.y + dy)
        }
        error("tidak ada letak pasar")
    }

    private fun vasal(p: Permainan, seberang: Boolean) = p.peta.kampung.indices.first { p.vasalSeberang(it, 0) == seberang }
        .also { p.statusKampung(it).tuan = 0 }

    @Test fun pedagangPulangPergiMembawaEmas() {
        val p = baru()
        val b = pasar(p)
        assertTrue(p.alasanTidakBisaPedagang(b) != null)
        vasal(p, false)
        val terisi = p.pihak[0].terisi
        assertTrue(p.buatPedagang(b))
        assertEquals(terisi, p.pihak[0].terisi)
        assertEquals(2000 - Dagang.PEDAGANG_EMAS, p.pihak[0].stok[Sumber.EMAS.ordinal])
        jalankan(p, 20f)
        assertTrue(!p.semuaPedagang.single().diRumah)
        val sebelum = p.pihak[0].stok[Sumber.EMAS.ordinal]
        var detik = 0
        while (p.pihak[0].stok[Sumber.EMAS.ordinal] == sebelum && detik < 600) { jalankan(p, 1f); detik++ }
        val dapat = p.pihak[0].stok[Sumber.EMAS.ordinal] - sebelum
        assertTrue(dapat >= Dagang.UPAH_MIN, "dapat $dapat sesudah $detik detik")
    }

    @Test fun satuPedagangPerVasal() {
        val p = baru()
        val b = pasar(p)
        vasal(p, false)
        assertTrue(p.buatPedagang(b))
        assertTrue(!p.buatPedagang(b))
        p.peta.kampung.indices.first { !p.vasalSeberang(it, 0) && p.statusKampung(it).tuan != 0 }.also { p.statusKampung(it).tuan = 0 }
        assertTrue(p.buatPedagang(b))
        assertTrue(!p.buatPedagang(b))
        jalankan(p, 20f)
        assertEquals(2, p.semuaPedagang.map { it.tujuan }.filter { it >= 0 }.toSet().size)
    }

    @Test fun pedagangDirampokLawan() {
        val p = baru()
        val b = pasar(p)
        vasal(p, false)
        assertTrue(p.buatPedagang(b))
        jalankan(p, 20f)
        val d = p.semuaPedagang.single()
        p.tambah(Warga(d.x, d.y, JenisUnit.PRAJURIT, 1))
        jalankan(p, 0.2f)
        assertTrue(p.semuaPedagang.isEmpty())
    }

    @Test fun kapalDagangKeVasalSeberangLaut() {
        val p = baru()
        val letak = p.letakDermaga(0) ?: error("tidak ada letak dermaga")
        val b = bangun(p, JenisBangunan.DERMAGA, letak)
        vasal(p, true)
        assertTrue(p.buatPedagang(b))
        jalankan(p, 20f)
        assertTrue(!p.semuaPedagang.single().diRumah, "kapal belum berangkat")
        val sebelum = p.pihak[0].stok[Sumber.EMAS.ordinal]
        var detik = 0
        while (p.pihak[0].stok[Sumber.EMAS.ordinal] == sebelum && detik < 900) { jalankan(p, 1f); detik++ }
        assertTrue(p.pihak[0].stok[Sumber.EMAS.ordinal] > sebelum, "belum pulang sesudah $detik detik")
    }

    @Test fun pedagangIkutTersimpan() {
        val p = baru()
        val b = pasar(p)
        vasal(p, false)
        assertTrue(p.buatPedagang(b))
        jalankan(p, 25f)
        val d = p.semuaPedagang.single()
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        val e = q.semuaPedagang.single()
        assertEquals(d.x, e.x)
        assertEquals(d.tujuan, e.tujuan)
        assertEquals(d.upah, e.upah)
    }
}
