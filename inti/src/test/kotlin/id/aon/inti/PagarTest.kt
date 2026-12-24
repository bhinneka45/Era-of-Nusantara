package id.aon.inti

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PagarTest {
    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        p.pilihSemua()
        for (r in 3..14) for (dy in -r..r) for (dx in -r..r) {
            val b = p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)
            if (b != null) return b
        }
        error("tidak ada tempat")
    }

    @Test fun pagarHanyaBisaDilewatiLewatPintu() {
        val peta = Sumatera.buat()
        peta.pagari(20, 20, 1, 1)
        assertTrue(peta.tembusPagar(21, 20, 22, 20))
        assertTrue(peta.tembusPagar(22, 20, 21, 20))
        assertTrue(peta.tembusPagar(20, 20, 21, 21))
        assertTrue(!peta.tembusPagar(21, 21, 22, 21))
        assertTrue(!peta.tembusPagar(19, 20, 18, 20))
        assertTrue(!peta.tembusPagar(20, 21, 20, 22))
        assertTrue(!peta.tembusPagar(21, 20, 22, 21))
        assertTrue(!peta.tembusPagar(22, 22, 21, 21))
        peta.lepas(20, 20, 1, 1)
        assertTrue(peta.tembusPagar(21, 21, 22, 21))
    }

    @Test fun wargaKeluarMasukLewatPintu() {
        for (jenis in JenisBangunan.values().filter { it.berpagar }) {
            val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 100 }
            val b = dirikan(p, jenis)
            fun dalam(x: Int, y: Int) = abs(x - b.x) <= 1 && abs(y - b.y) <= 1
            val sebelum = HashMap<Warga, Pair<Int, Int>>()
            var lewat = 0
            repeat(6000) {
                p.perbarui(0.05f)
                for (w in p.warga) {
                    val kini = w.x.toInt() to w.y.toInt()
                    val lalu = sebelum.put(w, kini) ?: continue
                    if (b.selesai && dalam(lalu.first, lalu.second) != dalam(kini.first, kini.second)) {
                        assertEquals(b.y, lalu.second, "${jenis.nama}: menembus pagar $lalu -> $kini")
                        assertEquals(b.y, kini.second, "${jenis.nama}: menembus pagar $lalu -> $kini")
                        assertEquals(b.x + 1, minOf(lalu.first, kini.first))
                        lewat++
                    }
                }
            }
            assertTrue(lewat > 0, "${jenis.nama}: tidak ada yang lewat pintu")
        }
    }

    @Test fun ternakTetapDiDalamKandangDanTidakMelompat() {
        for (hewan in Ternak.values()) for (ekor in 0 until hewan.banyak) {
            var lalu = hewan.keadaan(ekor, 0f, 5)
            var berjalan = false
            for (i in 1..2000) {
                val k = hewan.keadaan(ekor, i * 0.05f, 5)
                assertTrue(abs(k.dx) <= 0.85f && abs(k.dy) <= 0.85f)
                assertTrue(k.dx > -0.2f || k.dy > -0.2f, "$hewan menembus teduhan")
                assertTrue(hypot(k.dx - lalu.dx, k.dy - lalu.dy) < 0.05f)
                berjalan = berjalan || k.berjalan
                lalu = k
            }
            assertTrue(berjalan)
        }
    }

    @Test fun tiapKandangPunyaBunyiSendiri() {
        val bunyi = JenisBangunan.values().mapNotNull { it.ternak?.bunyi }
        assertEquals(3, bunyi.toSet().size)
    }
}
