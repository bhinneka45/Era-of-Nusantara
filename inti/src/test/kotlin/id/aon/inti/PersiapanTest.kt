package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PersiapanTest {
    @Test fun `memainkan kerajaan lawan menukar tempatnya`() {
        val p = Persiapan("sriwijaya", mapOf("melayu" to Kesulitan.SULIT, "pasai" to Kesulitan.MUDAH))
        p.mainkan("melayu")
        assertEquals("melayu", p.saya)
        assertEquals(Kesulitan.SULIT, p.lawan["sriwijaya"])
        assertTrue(!("melayu" in p.lawan))
        p.mainkan("tidak ada")
        assertEquals("melayu", p.saya)
    }

    @Test fun `lawan baru memakai tingkat terakhir`() {
        val p = Persiapan()
        p.aturTingkat("melayu", Kesulitan.SULIT)
        p.tambahLawan("pasai")
        p.tambahLawan("sriwijaya") // kerajaan sendiri diabaikan
        assertEquals(mapOf("melayu" to Kesulitan.SULIT, "pasai" to Kesulitan.SULIT), p.lawan)
        p.aturSemuaTingkat(Kesulitan.MUDAH)
        assertTrue(p.lawan.values.all { it == Kesulitan.MUDAH })
    }

    @Test fun `pilihan cepat dan peringatannya`() {
        val p = Persiapan("majapahit", emptyMap())
        assertTrue("Sandbox" in p.peringatan()!!)
        p.tambahLawan("gowa")
        assertTrue("Jawa" in p.peringatan()!!)
        p.semuaSepulau()
        assertEquals(setOf("pajajaran", "mataram"), p.lawan.keys)
        assertEquals(null, p.peringatan())
        p.semuaKerajaan()
        assertEquals(DaftarKerajaan.semua.size - 1, p.lawan.size)
        assertTrue(p.peringatan() != null)
        assertEquals("majapahit", p.susunan().peserta[0].kerajaan)
        assertEquals(DaftarKerajaan.semua.size, p.susunan().peserta.size)
        p.tanpaLawan()
        assertEquals(1, p.susunan().peserta.size)
    }

    @Test fun `ditulis dan dibaca lagi`() {
        val p = Persiapan("gowa", mapOf("luwu" to Kesulitan.SANGAT_SULIT, "bali" to Kesulitan.SEDANG))
        val q = Persiapan.dari(p.tulis())
        assertEquals("gowa", q.saya)
        assertEquals(p.lawan, q.lawan)
        assertEquals("sriwijaya", Persiapan.dari(null).saya)
        assertEquals("sriwijaya", Persiapan.dari("entah:3,,x").saya)
        assertEquals(0, Persiapan.dari("gowa,gowa:1,hilang:2,bali:99").lawan.size)
    }

    @Test fun `pulau yang tertulis sama dengan daratan di peta`() {
        val peta = Nusantara.buat()
        fun pulau(k: Kerajaan): Int {
            for (r in 0..12) for (dy in -r..r) for (dx in -r..r) {
                val p = (k.y.toInt() + dy) * peta.lebar + k.x.toInt() + dx
                if (peta.pulau(p) >= 0) return peta.pulau(p)
            }
            return -1
        }
        for (a in peta.kerajaan) for (b in peta.kerajaan) assertEquals(
            DaftarKerajaan.dari(a.kode)!!.pulau == DaftarKerajaan.dari(b.kode)!!.pulau, pulau(a) == pulau(b), "${a.nama} dan ${b.nama}",
        )
    }
}
