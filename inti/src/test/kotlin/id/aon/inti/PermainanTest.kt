package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertTrue

class PermainanTest {
    private fun baru() = Permainan(Sumatera.buat())

    private fun jalankan(p: Permainan) {
        var n = 0
        while (p.adaYangBerjalan && n++ < 20000) {
            p.perbarui(0.05f)
            for (w in p.warga) assertTrue(p.peta.bisaDilalui(w.x.toInt(), w.y.toInt()), "keluar jalur ${w.x},${w.y}")
        }
        assertTrue(!p.adaYangBerjalan, "tidak pernah sampai")
    }

    private fun tempatBerbeda(p: Permainan) =
        p.warga.map { it.x.toInt() to it.y.toInt() }.toSet().size == p.warga.size

    @Test fun wargaMulaiDiTempatBerbeda() {
        val p = baru()
        assertTrue(p.warga.size == 6 && tempatBerbeda(p))
    }

    @Test fun pilihSatuSemuaDanKotak() {
        val p = baru()
        p.pilih(p.warga[2])
        assertTrue(p.jumlahTerpilih == 1 && p.warga[2].terpilih)
        p.pilihSemua()
        assertTrue(p.jumlahTerpilih == 6)
        p.batalPilih()
        p.pilihKotak(120f, 120f, 0f, 0f)
        assertTrue(p.jumlahTerpilih == 6)
        p.pilihKotak(0f, 0f, 1f, 1f)
        assertTrue(p.jumlahTerpilih == 0)
    }

    @Test fun rombonganSampaiDiMelayu() {
        val p = baru()
        val tuju = p.peta.kerajaan[1]
        p.pilihSemua()
        assertTrue(p.perintahkan(tuju.x, tuju.y) == 6)
        jalankan(p)
        assertTrue(p.warga.all { kotlin.math.hypot(it.x - tuju.x, it.y - tuju.y) < 4f })
        assertTrue(tempatBerbeda(p))
    }

    @Test fun hanyaYangTerpilihBergerak() {
        val p = baru()
        val diam = p.warga[1].x to p.warga[1].y
        p.pilih(p.warga[0])
        p.perintahkan(p.warga[0].x - 5, p.warga[0].y)
        jalankan(p)
        assertTrue(p.warga[1].x to p.warga[1].y == diam)
    }

    @Test fun perintahKeLautBerhentiDiDarat() {
        val p = baru()
        p.pilihSemua()
        p.perintahkan(119f, 5f)
        jalankan(p)
        assertTrue(tempatBerbeda(p))
    }

    @Test fun pantaiBaratTercapaiLewatCelahPegunungan() {
        val p = baru()
        p.pilih(p.warga[0])
        p.perintahkan(Sumatera.keX(102.4f), Sumatera.keY(-3.9f))
        jalankan(p)
        assertTrue(p.warga[0].x < Sumatera.keX(102.8f), "berhenti di ${p.warga[0].x}")
    }
}

class BangunanTest {
    @Test fun bangunanTidakBisaDilalui() {
        val peta = Sumatera.buat()
        for (b in peta.benda) assertTrue(!peta.bisaDilalui(b.x, b.y), "${b.gambar} bisa ditembus")
    }
}
