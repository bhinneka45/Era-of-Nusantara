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

    @Test fun kekuatanSetaraDiAwalDanNaikBersamaPrajurit() {
        val p = Permainan(Sumatera.buat(), cerdas = true)
        val awal = p.kekuatan(PEMAIN)
        assertTrue(awal > 0)
        val lawan = p.kekuatan(MUSUH)
        p.tambahPasukan(true, 5)
        // Prajurit zaman pertama: (60 nyawa + 8 daya x 5) / 5 = 20.
        assertEquals(awal + 100, p.kekuatan(PEMAIN))
        assertEquals(lawan, p.kekuatan(MUSUH))
    }
}
