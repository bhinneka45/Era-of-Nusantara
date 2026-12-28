package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals

class TapakKecilTest {
    @Test
    fun `rumah lumbung barak bertapak satu petak seperti di main`() {
        for (j in listOf(JenisBangunan.RUMAH, JenisBangunan.LUMBUNG, JenisBangunan.BARAK)) assertEquals(0, j.setengah, j.nama)
        assertEquals(1, JenisBangunan.PASAR.setengah)
        assertEquals(0, JenisBangunan.RUMAH.penandaY)
    }

    @Test
    fun `rumah pemain bisa berderet rapat`() {
        val p = Permainan(Sumatera.buat())
        p.bangunGratis = true
        p.pilihSemua()
        val c = p.candi
        val (x, y) = (-12..12).flatMap { dy -> (-12..12).map { dx -> c.x + dx to c.y + dy } }
            .first { (x, y) -> (0..1).all { p.bisaBangun(JenisBangunan.RUMAH, x + it * 3, y) } }
        p.bangun(JenisBangunan.RUMAH, x, y)!!
        assertEquals(true, p.bisaBangun(JenisBangunan.RUMAH, x + 3, y))
        assertEquals(false, p.bisaBangun(JenisBangunan.RUMAH, x, y + 1))
    }
}
