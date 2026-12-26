package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IstanaTest {
    private fun permainan() = Permainan(Sumatera.buat(), modalKayu = 1000).also {
        it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 500
        it.pilihSemua()
    }

    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        for (r in 3..14) for (dy in -r..r) for (dx in -r..r) {
            val b = p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)
            if (b != null) return b
        }
        error("tidak ada tempat")
    }

    @Test fun istanaMemberiBuffSetelahJadiDanHanyaSatu() {
        val p = permainan()
        val s = p.pihak[PEMAIN]
        val kapasitas = s.kapasitas
        val laju = s.lajuKerja
        val b = dirikan(p, JenisBangunan.ISTANA)
        assertEquals(kapasitas, s.kapasitas)
        assertEquals("Istana hanya boleh satu", p.alasanTidakBisaBangun(JenisBangunan.ISTANA))
        b.kemajuan = b.jenis.lamaBangun
        assertEquals(kapasitas + Zaman.WANUA.pendudukIstana, s.kapasitas)
        assertTrue(s.lajuKerja > laju)
        s.zaman = Zaman.KEMAHARAJAAN
        assertEquals(kapasitas + 9, s.kapasitas)
    }

    private fun jalankan(p: Permainan, detik: Float) = repeat((detik / 0.05f).toInt()) { p.perbarui(0.05f) }

    private fun berIstana(): Permainan {
        val p = permainan()
        dirikan(p, JenisBangunan.RUMAH).let { it.kemajuan = it.jenis.lamaBangun }
        p.pilihSemua()
        dirikan(p, JenisBangunan.ISTANA).let { it.kemajuan = it.jenis.lamaBangun }
        p.batalPilih()
        p.lengkapiPegawai()
        return p
    }

    @Test fun pegawaiDatangTanpaMemakanTempatDanMenarikPajak() {
        val p = berIstana()
        val terisi = p.pihak[PEMAIN].terisi
        val emas = p.pihak[PEMAIN].stok[Sumber.EMAS.ordinal]
        jalankan(p, 60f)
        assertEquals(Zaman.WANUA.pegawai, p.warga.count { it.pegawai })
        assertEquals(terisi, p.pihak[PEMAIN].terisi)
        assertTrue(p.pihak[PEMAIN].stok[Sumber.EMAS.ordinal] >= emas + Zaman.WANUA.pajak)
        p.pilihSemua()
        assertTrue(p.warga.none { it.pegawai && it.terpilih })
    }

    @Test fun malamHariPegawaiMenyalakanOborDanWargaTidakMeronda() {
        val p = berIstana()
        jalankan(p, Permainan.DETIK_SIANG + 40f)
        assertTrue(p.warga.none { !it.pegawai && it.meronda })
        assertTrue(p.obor.any { it.pihak == PEMAIN && it.nyala })
        assertTrue(p.warga.none { it.pegawai && it.tidur })
    }

    @Test fun pegawaiMenghadangLawanDiSekitarCandiDanTidakDisimpan() {
        val p = berIstana()
        jalankan(p, 40f)
        val pegawai = p.warga.first { it.pegawai }
        val lawan = Warga(pegawai.x, pegawai.y, false, MUSUH)
        p.tambah(lawan)
        jalankan(p, 20f)
        assertTrue(lawan.nyawa < lawan.nyawaPenuh)
        val q = permainan()
        q.pulihkan(p.simpan())
        assertEquals(p.warga.size, q.warga.size)
    }

    @Test fun jalanDibuatPegawaiDanIkutDisimpan() {
        val p = berIstana()
        assertTrue(p.jalanTanah.isEmpty())
        jalankan(p, 100f)
        assertTrue(p.jalanTanah.isNotEmpty(), "pegawai belum membuat jalan")
        val q = permainan()
        q.pulihkan(p.simpan())
        assertEquals(p.jalanTanah, q.jalanTanah)
    }

    @Test fun pajakHanyaDuaSampaiTigaRumahSehari() {
        val p = berIstana()
        val emas = p.pihak[PEMAIN].stok[Sumber.EMAS.ordinal]
        jalankan(p, Permainan.DETIK_SIANG)
        val dapat = p.pihak[PEMAIN].stok[Sumber.EMAS.ordinal] - emas
        assertTrue(dapat in Zaman.WANUA.pajak..Zaman.WANUA.pajak * 3, "pajak sehari $dapat")
    }

    @Test fun penggantiPegawaiDatangSesudahSemenitDanBangunanDiperbaiki() {
        val p = berIstana()
        jalankan(p, 40f)
        val istana = p.pihak[PEMAIN].istana!!
        istana.nyawa -= 40
        p.warga.first { it.pegawai }.nyawa = 0
        jalankan(p, 30f)
        assertEquals(Zaman.WANUA.pegawai - 1, p.warga.count { it.pegawai })
        assertTrue(istana.nyawa > istana.jenis.nyawa - 40, "tidak diperbaiki")
        jalankan(p, 40f)
        assertEquals(Zaman.WANUA.pegawai, p.warga.count { it.pegawai })
    }

    @Test fun pegawaiDatangSatuSatuTiapMenit() {
        val p = permainan()
        dirikan(p, JenisBangunan.ISTANA).let { it.kemajuan = it.jenis.lamaBangun }
        fun banyak() = p.warga.count { it.pegawai }
        jalankan(p, 55f)
        assertEquals(0, banyak())
        jalankan(p, 10f)
        assertEquals(1, banyak())
        jalankan(p, 60f)
        assertEquals(2, banyak())
    }

    @Test fun pegawaiSedikitLebihLemahDariPrajurit() {
        for (tingkat in 0..2) {
            val pegawai = Warga(0f, 0f, pegawai = true).also { it.tingkat = tingkat }
            val prajurit = Warga(0f, 0f, prajurit = true).also { it.tingkat = tingkat }
            assertTrue(pegawai.daya < prajurit.daya && pegawai.nyawaPenuh < prajurit.nyawaPenuh)
        }
    }

    @Test fun jembatanDilewatiTanpaBerenang() {
        val peta = Sumatera.buat()
        val jalur = Jalur(peta)
        val w = peta.lebar
        var diuji = 0
        for (y in 1 until peta.tinggi - 1) for (x in 2 until w - 2) {
            val t = y * w + x
            if (diuji >= 10 || peta.medan(x, y) != Medan.SUNGAI || peta.medan(x - 1, y) == Medan.SUNGAI || peta.medan(x + 1, y) == Medan.SUNGAI || jalur.nomorDaratan(t - 1) < 0 ||
                jalur.nomorDaratan(t - 1) != jalur.nomorDaratan(t + 1) || jalur.nomorDaratan(t - 1) != jalur.nomorDaratan(t)
            ) continue
            diuji++
            peta.jalanTanah[t] = true
            peta.adaJalanTanah = true
            assertTrue(t in jalur.cari(t - 1, t + 1, tanpaSungai = true, batas = 30f), "jembatan tidak dipakai")
            peta.jalanTanah[t] = false
        }
        assertTrue(diuji > 0)
    }
}
