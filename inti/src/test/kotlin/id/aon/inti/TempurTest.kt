package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TempurTest {
    private fun baru() = Permainan(Sumatera.buat())

    private fun maju(p: Permainan, detik: Int) = repeat(detik * 20) {
        p.perbarui(0.05f)
        for (w in p.warga + p.musuh) assertTrue(p.peta.bisaDilalui(w.x.toInt(), w.y.toInt()), "menembus ${w.x},${w.y}")
    }

    /** Taruh [n] prajurit pemain di petak terbuka sejauh [jauh] di selatan candi lawan. */
    private fun pasukan(p: Permainan, n: Int, jauh: Int = 6): List<Warga> {
        val candi = p.bangunanMusuh.first()
        val petak = (jauh..jauh + 8).flatMap { dy -> (-4..4).map { candi.x + it to candi.y + dy } }
            .filter { p.peta.bisaDilalui(it.first, it.second) }.take(n)
        return petak.map { (x, y) -> Warga(x + 0.5f, y + 0.5f, true).also { p.tambah(it) } }
    }

    @Test fun lawanPunyaPendudukDanBangunan() {
        val p = baru()
        assertEquals(5, p.musuh.count { !it.prajurit })
        assertEquals(4, p.musuh.count { it.prajurit })
        assertEquals(3, p.bangunanMusuh.size)
        assertTrue(!p.adaKegiatan)
        maju(p, 5)
        assertTrue(!p.adaKegiatan, "lawan tidak boleh bergerak sendiri")
    }

    @Test fun wargaTidakBisaMenyerangPihakSendiri() {
        val p = baru()
        p.pilihSemua()
        assertEquals(0, p.serang(p.warga[0]))
        assertEquals(0, p.serang(p.candi))
    }

    @Test fun seranganMelukaiDanDibalas() {
        val p = baru()
        val regu = pasukan(p, 1, 12)
        val sasaran = p.musuh.filter { it.prajurit }.minByOrNull { kotlin.math.hypot(it.x - regu[0].x, it.y - regu[0].y) }!!
        p.pilih(regu[0])
        assertEquals(1, p.serang(sasaran))
        var n = 0
        while (sasaran.nyawa == sasaran.nyawaPenuh && n++ < 600) p.perbarui(0.05f)
        assertTrue(sasaran.nyawa < sasaran.nyawaPenuh, "tidak terluka")
        maju(p, 3)
        assertTrue(regu[0].nyawa < regu[0].nyawaPenuh, "tidak dibalas")
    }

    @Test fun musikPerangSaatMenyerangLaluRedaSesudahTenang() {
        val p = baru()
        val regu = pasukan(p, 1, 12)
        assertEquals(0f, p.perang)
        val sasaran = p.musuh.first { !it.prajurit }
        p.lukaiUntukUji(sasaran, regu[0])
        assertEquals(Permainan.DETIK_PERANG, p.perang)
        assertTrue(p.diserang <= 0f, "menyerang bukan berarti diserang")
        val tenang = baru()
        tenang.lukaiUntukUji(tenang.warga[0], tenang.musuh.first { it.prajurit })
        assertTrue(tenang.perang > 0f && tenang.diserang > 0f)
        val reda = baru()
        val penyerang = pasukan(reda, 1, 12)[0]
        reda.lukaiUntukUji(reda.musuh.first { !it.prajurit }, penyerang)
        penyerang.nyawa = 0 // supaya tidak meneruskan pertempuran
        repeat((Permainan.DETIK_PERANG * 20).toInt() + 40) { reda.perbarui(0.05f) }
        assertEquals(0f, reda.perang)
    }

    @Test fun pasukanBesarMenghabisiLawanDanJenazahHilang() {
        val p = baru()
        p.pilihSemua()
        val regu = pasukan(p, 20)
        p.pilihYang { it in regu }
        p.serang(p.musuh.first { it.prajurit })
        maju(p, 90)
        assertTrue(p.musuh.none { it.prajurit }, "masih ada ${p.musuh.count { it.prajurit }}")
        maju(p, 30)
        assertTrue(p.jenazah.isEmpty())
    }

    @Test fun prajuritMenganggurMenyerangSendiri() {
        val p = baru()
        val regu = pasukan(p, 1, 4)
        p.perbarui(0.05f)
        assertTrue(regu[0].incaran != null || p.musuh.any { it.incaran === regu[0] })
    }

    @Test fun bangunanRuntuhMembukaJalan() {
        val p = baru()
        val regu = pasukan(p, 20)
        val rumah = p.bangunanMusuh[1]
        p.pilihYang { it in regu }
        assertEquals(20, p.serang(rumah))
        assertTrue(!p.peta.bisaDilalui(rumah.x, rumah.y))
        maju(p, 90)
        assertTrue(rumah.runtuh, "sisa ${rumah.nyawa}")
        assertTrue(p.peta.bisaDilalui(rumah.x, rumah.y))
        assertEquals(null, p.bangunanMusuhDi(rumah.x, rumah.y))
    }

    @Test fun perintahJalanMenghentikanSerangan() {
        val p = baru()
        val regu = pasukan(p, 1, 12)
        p.pilih(regu[0])
        p.serang(p.bangunanMusuh.first())
        maju(p, 1)
        p.perintahkan(regu[0].x, regu[0].y + 3)
        assertTrue(regu[0].incaranGedung == null && regu[0].incaran == null)
    }

    @Test fun simpanDanPulihkanPertempuran() {
        val p = baru()
        val rumah = p.bangunanMusuh[1]
        p.pilihSemua()
        p.serang(rumah)
        maju(p, 60)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(p.warga.map { it.nyawa }, q.warga.map { it.nyawa })
        assertEquals(p.musuh.map { it.nyawa to it.prajurit }, q.musuh.map { it.nyawa to it.prajurit })
        assertEquals(p.bangunanMusuh.map { it.nyawa }, q.bangunanMusuh.map { it.nyawa })
        assertEquals(p.warga.map { it.incaranGedung?.gambar }, q.warga.map { it.incaranGedung?.gambar })
    }

    @Test fun lawanYangTidurTidakBisaDiserang() {
        val p = Permainan(Sumatera.buat())
        val lawan = p.musuh.first()
        p.pilihSemua()
        lawan.lelap = true
        assertEquals(0, p.serang(lawan))
        assertTrue(p.warga.none { it.incaran != null })
        lawan.lelap = false
        assertTrue(p.serang(lawan) > 0)
    }
}
