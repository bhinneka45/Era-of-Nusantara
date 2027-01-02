package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KabutTest {
    private fun baru() = Permainan(Sumatera.buat())

    private fun maju(p: Permainan, detik: Float) = repeat((detik * 20).toInt()) { p.perbarui(0.05f) }

    @Test fun awalnyaHanyaSekitarKotaSendiriYangTampak() {
        val p = baru()
        val lawan = p.bangunanMusuh.first()
        assertTrue(p.terpantau(p.candi.x, p.candi.y))
        assertTrue(!p.dijelajahi(lawan.x, lawan.y))
        assertTrue(!p.tampak(lawan))
        assertTrue(p.musuh.none { p.tampak(it) })
    }

    @Test fun yangPernahDilihatTetapTercatatSesudahDitinggal() {
        val p = baru()
        val lawan = p.bangunanMusuh.first()
        val pengintai = Warga(lawan.x + 0.5f, lawan.y + 4.5f, true).also { p.tambah(it) }
        maju(p, 0.6f)
        assertTrue(p.terpantau(lawan.x, lawan.y))
        assertTrue(p.tampak(lawan))
        pengintai.nyawa = 0
        maju(p, 0.6f)
        assertTrue(!p.terpantau(lawan.x, lawan.y))
        assertTrue(p.dijelajahi(lawan.x, lawan.y))
        assertTrue(p.tampak(lawan))
    }

    @Test fun jelajahIkutTersimpan() {
        val p = baru()
        val lawan = p.bangunanMusuh.first()
        val pengintai = Warga(lawan.x + 0.5f, lawan.y + 4.5f, true).also { p.tambah(it) }
        maju(p, 0.6f)
        pengintai.nyawa = 0
        maju(p, 0.6f)
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        assertTrue(q.dijelajahi(lawan.x, lawan.y))
        assertTrue(!q.terpantau(lawan.x, lawan.y))
        assertEquals(p.cap(), q.cap())
    }
}
