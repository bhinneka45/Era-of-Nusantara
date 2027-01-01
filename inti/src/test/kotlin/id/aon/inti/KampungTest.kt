package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KampungTest {
    private val peta = Nusantara.buat()

    private fun semua() = Susunan(DaftarKerajaan.semua.map { Peserta(it.kode, Kendali.KOMPUTER, Kesulitan.SULIT) }, -1)

    @Test fun semuaKampungMendapatTempat() {
        assertEquals(
            listOf("pasemah", "bengkulu", "muarojambi", "kerinci", "lampung", "muaratakus", "barus", "banten", "dieng", "blambangan", "sambas", "pasir", "mandar", "bantaeng", "dompu", "masohi"),
            peta.kampung.map { it.kode },
        )
    }

    @Test fun kampungJauhDariKotaDanSatuSamaLain() {
        for (a in peta.kampung) {
            for (k in peta.kerajaan) assertTrue(hypot(k.x - a.x, k.y - a.y) >= 20f, "${a.nama} terlalu dekat ${k.nama}")
            for (b in peta.kampung) if (a !== b) assertTrue(hypot((b.x - a.x).toFloat(), (b.y - a.y).toFloat()) >= 16f, "${a.nama} dan ${b.nama}")
        }
    }

    @Test fun kampungTersambungLewatDaratDenganKerajaanGayanya() {
        for (a in peta.kampung) {
            val k = peta.kerajaan.first { it.kode == a.gaya }
            // Petak di bawah rumah kepala kampung tertutup, jadi diperiksa petak di sebelahnya.
            val diKampung = peta.pulau((a.y + 2) * peta.lebar + a.x)
            assertEquals(peta.pulau(k.y.toInt() * peta.lebar + k.x.toInt()), diKampung, a.nama)
        }
    }

    @Test fun tanahKampungTidakBisaDibangun() {
        val p = Permainan(Nusantara.buat(), semua())
        for (a in p.peta.kampung) {
            assertTrue(!p.peta.bisaDilalui(a.x, a.y), a.nama)
            for (j in listOf(JenisBangunan.RUMAH, JenisBangunan.PAGAR)) assertTrue(!p.bisaBangun(j, a.x + 2, a.y + 2, 0), a.nama)
        }
    }

    @Test fun simpananMempertahankanKampung() {
        val p = Permainan(Nusantara.buat(), semua())
        val byte = p.simpan()
        val q = Permainan(Nusantara.buat(), semua())
        assertTrue(q.pulihkan(byte))
        assertEquals(p.peta.kampung.map { it.kode }, q.peta.kampung.map { it.kode })
    }
}
