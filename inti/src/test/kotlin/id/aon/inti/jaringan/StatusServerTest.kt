package id.aon.inti.jaringan

import kotlin.test.Test
import kotlin.test.assertEquals

class StatusServerTest {
    @Test
    fun statusMengikutiKeadaanSambungan() {
        assertEquals(StatusServer.ONLINE, StatusServer.dari(Keadaan.TERSAMBUNG, ""))
        assertEquals(StatusServer.MEMERIKSA, StatusServer.dari(Keadaan.MENYAMBUNG, ""))
        // Sambungan yang putus di tengah belum tentu servernya mati.
        assertEquals(StatusServer.MEMERIKSA, StatusServer.dari(Keadaan.TERPUTUS, "Sambungan terputus"))
        // Gagal dihubungi tetap terbaca offline selama mencoba lagi.
        assertEquals(StatusServer.OFFLINE, StatusServer.dari(Keadaan.TERPUTUS, Sambungan.TIDAK_BISA_DIHUBUNGI))
        assertEquals(StatusServer.OFFLINE, StatusServer.dari(Keadaan.MENYAMBUNG, Sambungan.TIDAK_BISA_DIHUBUNGI))
    }
}
