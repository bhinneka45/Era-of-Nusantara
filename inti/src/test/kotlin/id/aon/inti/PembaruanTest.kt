package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PembaruanTest {
    @Test fun membacaNomorBuild() {
        assertEquals(12, Pembaruan.nomor("12\n"))
        for (isi in listOf("", "Not Found", "-3", "1.5")) assertEquals(null, Pembaruan.nomor(isi), isi)
    }

    @Test fun hanyaYangLebihBaru() {
        assertTrue(Pembaruan.adaBaru(11L, 12))
        assertTrue(!Pembaruan.adaBaru(12L, 12) && !Pembaruan.adaBaru(13L, 12))
    }

    @Test
    fun `tiga saluran dengan tag rilis yang tetap`() {
        assertEquals(listOf("stabil", "uji", "alpha"), Saluran.values().map { it.tag })
    }
}
