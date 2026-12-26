package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AntarmukaTest {
    @Test fun lamaMainDitulisMenitDanDetik() {
        assertEquals("0:00", lamaMain(0f))
        assertEquals("1:05", lamaMain(65.9f))
        assertEquals("59:59", lamaMain(3599f))
        assertEquals("1:02:03", lamaMain(3723f))
    }

    @Test fun jamHariMenunjukkanWaktuSiangDanMalam() {
        assertEquals("06:00", jamHari(0f))
        assertEquals("12:00", jamHari(Permainan.DETIK_SIANG / 2f))
        assertEquals("18:00", jamHari(Permainan.DETIK_SIANG))
        assertEquals("00:00", jamHari(Permainan.DETIK_SIANG + Permainan.DETIK_MALAM / 2f))
        assertEquals("04:00", jamHari(Permainan.DETIK_SIANG + Permainan.DETIK_MALAM * 10f / 12f))
        assertEquals("06:00", jamHari(Permainan.DETIK_SIANG + Permainan.DETIK_MALAM))
    }

    @Test fun kekuatanSetaraDiAwalDanNaikBersamaPrajurit() {
        val p = Permainan(Sumatera.buat(), cerdas = true)
        val awal = p.kekuatan(PEMAIN)
        assertTrue(awal > 0)
        val lawan = p.kekuatan(MUSUH)
        p.tambahPasukan(JenisUnit.PRAJURIT, 5)
        // Prajurit zaman pertama: (60 nyawa + 8 daya x 5) / 5 = 20.
        assertEquals(awal + 100, p.kekuatan(PEMAIN))
        assertEquals(lawan, p.kekuatan(MUSUH))
    }
}
