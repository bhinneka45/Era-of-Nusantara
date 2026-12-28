package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Simpanan dan permainan bersama hanya benar bila keadaan yang dipulihkan berjalan sama persis. */
class KeadaanTest {
    private fun berdua(saya: Int = 0, kiri: Kendali = Kendali.KOMPUTER) = Permainan(
        Sumatera.buat(),
        Susunan(listOf(Peserta("sriwijaya", kiri, Kesulitan.SULIT), Peserta("melayu", Kendali.KOMPUTER, Kesulitan.SANGAT_SULIT)), saya),
    )

    private fun Permainan.jalan(detik: Int) = apply { repeat(detik * 20) { perbarui(0.05f) } }

    @Test fun duaPermainanYangSamaBerjalanSamaPersis() {
        val a = berdua()
        val b = berdua()
        repeat(8) {
            a.jalan(60); b.jalan(60)
            assertEquals(a.cap(), b.cap(), "berbeda pada ${a.waktu}")
        }
    }

    @Test fun yangDipulihkanBerjalanSamaPersis() {
        val a = berdua()
        // Siang, malam, membangun, menempa, sampai saling menyerang.
        for (detik in listOf(37, 200, 260, 300, 400)) {
            a.jalan(detik)
            val b = berdua()
            assertTrue(b.pulihkan(a.simpan()))
            assertEquals(a.cap(), b.cap(), "pulih berbeda pada ${a.waktu}")
            assertTrue(a.simpan().contentEquals(b.simpan()), "simpanannya berubah pada ${a.waktu}")
            a.jalan(1); b.jalan(1)
            assertEquals(a.cap(), b.cap(), "sedetik sesudah pulih pada ${a.waktu}")
            a.jalan(50); b.jalan(50)
            assertEquals(a.cap(), b.cap(), "50 detik sesudah pulih pada ${a.waktu}")
        }
    }

    @Test fun layarTidakMemengaruhiPermainan() {
        val a = berdua(0, Kendali.MANUSIA)
        val b = berdua(1, Kendali.MANUSIA)
        val c = berdua(-1, Kendali.MANUSIA)
        assertTrue(c.penonton && !a.penonton)
        for (p in listOf(a, b, c)) {
            p.jalan(5)
            p.sudut = if (p === c) 1 else p.sudut
            p.pilihSemua()
            p.simpanRegu(1)
            p.jalan(200)
        }
        assertEquals(a.cap(), b.cap())
        assertEquals(a.cap(), c.cap())
    }

    @Test fun perintahLewatNomorSamaDenganPerintahDariLayar() {
        val a = berdua(0, Kendali.MANUSIA)
        val b = berdua(1, Kendali.MANUSIA)
        val x = a.candi.x + 6
        val y = a.candi.y + 6
        a.pilihSemua()
        a.perintahkan(x + 0.5f, y + 0.5f)
        a.latih(a.candi)
        val s = b.pihak[0]
        b.berangkatkan(s.unit.filter { !it.pegawai }, x, y)
        b.latih(s.candi, Latihan.WARGA)
        a.jalan(30); b.jalan(30)
        assertEquals(a.cap(), b.cap())
    }

    @Test fun perubahanKecilTerlihatDiSidikJari() {
        val a = berdua()
        val awal = a.cap()
        a.pihak[1].stok[Sumber.EMAS.ordinal]++
        assertNotEquals(awal, a.cap())
    }

    @Test fun simpananPermainanLainDitolak() {
        val a = Permainan(Sumatera.buat(), Susunan(listOf(Peserta("melayu", Kendali.MANUSIA))))
        assertTrue(!berdua().pulihkan(a.simpan()))
    }

    @Test fun kendaliBisaDigantiDiTengahPermainan() {
        val p = berdua(0, Kendali.MANUSIA).jalan(20)
        // Pemain yang terputus digantikan komputer, dan sebaliknya.
        p.ubahKendali(0, Kendali.KOMPUTER, Kesulitan.SULIT)
        p.jalan(300)
        assertTrue(p.bangunan(0).size > 3, "komputer belum membangun")
        p.ubahKendali(0, Kendali.MANUSIA)
        assertEquals(Kendali.MANUSIA, p.kendali(0))
        val q = berdua(0, Kendali.MANUSIA)
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(p.cap(), q.cap())
    }

    @Test fun acakBisaDilanjutkan() {
        val a = Acak(5)
        repeat(10) { a.nextInt(100) }
        val b = Acak(0).also { it.keadaan = a.keadaan }
        repeat(100) { assertEquals(a.nextInt(1000), b.nextInt(1000)) }
        repeat(1000) { assertTrue(a.nextFloat() in 0f..0.99999994f) }
        assertEquals((0..9).toSet(), (1..1000).map { a.nextInt(10) }.toSet())
    }
}
