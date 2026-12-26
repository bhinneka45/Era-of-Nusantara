package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PilihTest {
    private fun sampai(p: Permainan, detik: Float) { while (p.waktu < detik) p.perbarui(0.05f) }

    private fun barak(p: Permainan): Bangunan {
        p.pilihSemua()
        for (dy in -12..12) for (dx in -12..12) {
            val b = p.bangun(JenisBangunan.BARAK, p.candi.x + dx, p.candi.y + dy)
            if (b != null) { b.kemajuan = b.jenis.lamaBangun; return b }
        }
        error("tidak ada tempat barak")
    }

    private fun petakKosong(p: Permainan, b: Bangunan): Pair<Int, Int> {
        for (r in 5..12) for (dy in -r..r) for (dx in -r..r) if (p.peta.bisaDilalui(b.x + dx, b.y + dy)) return b.x + dx to b.y + dy
        error("tidak ada petak kosong")
    }

    @Test fun pilihPerJenisDanDiLayarSaja() {
        val p = Permainan(Sumatera.buat())
        p.tambahPasukan(prajurit = true, jumlah = 3)
        p.pilihJenis(prajurit = true)
        assertEquals(3, p.jumlahTerpilih)
        assertTrue(p.warga.filter { it.terpilih }.all { it.prajurit })
        p.pilihJenis(prajurit = false)
        assertTrue(p.warga.filter { it.terpilih }.none { it.prajurit })
        val satu = p.warga.first { it.prajurit }
        p.pilihJenis(prajurit = true) { it === satu }
        assertEquals(1, p.jumlahTerpilih)
    }

    @Test fun prajuritBaruBerjalanKeTitikKumpul() {
        val p = Permainan(Sumatera.buat(), modalMakanan = 2000)
        p.sumberTakTerbatas = true
        p.bangunGratis = true
        val b = barak(p)
        val (x, y) = petakKosong(p, b)
        assertTrue(p.aturTitikKumpul(b, x, y))
        val lama = p.warga.toSet()
        assertTrue(p.latih(b))
        sampai(p, p.waktu + Latihan.PRAJURIT.lama + 25f)
        val w = p.warga.single { it !in lama && it.prajurit }
        assertTrue(kotlin.math.hypot(w.x - x - 0.5f, w.y - y - 0.5f) < 3f, "prajurit di ${w.x},${w.y}, titik $x,$y")

        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertEquals(b.titikKumpul, q.bangunan.first { it.jenis == JenisBangunan.BARAK }.titikKumpul)
        p.hapusTitikKumpul(b)
        assertEquals(-1, b.titikKumpul)
        assertTrue(!p.aturTitikKumpul(p.candi, x, y))
    }

    @Test fun ketukTigaKaliHarusBeruntunDanSejenis() {
        val k = KetukBeruntun()
        assertTrue(!k.ketuk(true, 0))
        assertTrue(!k.ketuk(true, 200))
        assertTrue(k.ketuk(true, 400))
        assertTrue(!k.ketuk(true, 500))
        assertTrue(!k.ketuk(false, 600))
        assertTrue(!k.ketuk(false, 700))
        assertTrue(!k.ketuk(false, 2000))
        assertTrue(!k.ketuk(false, 2100))
        k.putus()
        assertTrue(!k.ketuk(false, 2200))
    }
}
