package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AsalMainTempatkanTest {
    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        p.pilihSemua()
        for (r in 3..14) for (dy in -r..r) for (dx in -r..r) {
            p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)?.let { return it }
        }
        error("tidak ada tempat")
    }

    private fun berhenti(p: Permainan) {
        p.pilihSemua()
        p.perintahkan(p.candi.x + 4f, p.candi.y + 4f)
    }

    @Test fun wargaMenganggurDanBertugasBisaDitempatkanSatuSatu() {
        val p = Permainan(Sumatera.buat())
        p.sumberTakTerbatas = true
        p.bangunGratis = true
        val kebun = dirikan(p, JenisBangunan.KEBUN)
        val rumah = dirikan(p, JenisBangunan.RUMAH)
        berhenti(p)
        val semua = p.warga.count { !it.prajurit }
        assertEquals(semua, p.calonPekerja(rumah, menganggur = true).size)
        assertEquals(0, p.calonPekerja(rumah, menganggur = false).size)

        assertTrue(p.tempatkan(rumah, menganggur = true))
        assertEquals(1, p.pekerjaDi(rumah))
        assertEquals(semua - 1, p.calonPekerja(kebun, menganggur = true).size)

        // Yang sedang bertugas dipindahkan.
        kebun.kemajuan = kebun.jenis.lamaBangun
        assertTrue(p.tempatkan(kebun, menganggur = false))
        assertEquals(1, p.pekerjaDi(kebun))
        assertEquals(0, p.pekerjaDi(rumah))
    }

    @Test fun bangunanTanpaPekerjaanTidakBisaDiisi() {
        val p = Permainan(Sumatera.buat())
        assertTrue(!p.butuhPekerja(p.candi))
        assertTrue(!p.tempatkan(p.candi, menganggur = true))
    }
}
