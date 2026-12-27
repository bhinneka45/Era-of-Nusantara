package id.aon.inti
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

import id.aon.inti.Permainan.Companion.MUATAN_MAKS
import id.aon.inti.Permainan.Companion.DETIK_PER_SATUAN
import id.aon.inti.Permainan.Companion.DETIK_TARUH
import id.aon.inti.Permainan.Companion.JARI_CARI
import id.aon.inti.Permainan.Companion.DETIK_BERSIH_TUNGGUL
import id.aon.inti.Permainan.Companion.DETIK_BERSIH_SEMAK
import id.aon.inti.Permainan.Companion.SELANG_PALU
import id.aon.inti.Permainan.Companion.PULIH_PER_DETIK
import id.aon.inti.Permainan.Companion.DETIK_TUMBUH
import id.aon.inti.Permainan.Companion.DETIK_DIAM
import id.aon.inti.Permainan.Companion.DETIK_DI_PASAR
import id.aon.inti.Permainan.Companion.DETIK_KABAR_DIAM
import id.aon.inti.Permainan.Companion.JARI_BANTU

// Pekerjaan warga: kumpul, antar, bangun, perbaiki, ladang.

internal fun Permainan.bersihkanOleh(w: Warga, detik: Float) {
    val x = w.bersihkan % peta.lebar
    val y = w.bersihkan / peta.lebar
    if (w.bersihkan in petakPuing()) return pungutPuing(w, x, y, detik)
    val jenis = peta.tunasDi(x, y)
    // Sudah dibersihkan orang lain, tumbuh lagi, atau tidak terjangkau.
    if (jenis == null || !bersebelahan(w, x, y, 0, 0)) {
        w.bersihkan = -1
        w.bekerja = false
        return
    }
    w.bekerja = true
    w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik * pihak[w.pihak].lajuKerja
    val kayu = jenis == Sumber.KAYU
    ketukan(w, tadi, DETIK_PER_SATUAN, if (kayu) Bunyi.TEBANG else Bunyi.PETIK)
    if (w.lamaKerja >= if (kayu) DETIK_BERSIH_TUNGGUL else DETIK_BERSIH_SEMAK) {
        peta.bersihkan(w.bersihkan)
        w.bersihkan = -1
        w.alasanDiam = AlasanDiam.SELESAI_BERSIH
        w.bekerja = false
    }
}

private fun Permainan.pungutPuing(w: Warga, x: Int, y: Int, detik: Float) {
    if (!bersebelahan(w, x, y, 0, 0)) {
        w.bersihkan = -1
        w.bekerja = false
        return
    }
    w.bekerja = true
    w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik * pihak[w.pihak].lajuKerja
    ketukan(w, tadi, DETIK_PER_SATUAN, Bunyi.BANGUN)
    if (w.lamaKerja >= Permainan.DETIK_BERSIH_PUING) {
        bersihkanPuing(w.bersihkan)
        w.bersihkan = -1
        w.lamaKerja = 0f
        w.alasanDiam = AlasanDiam.SELESAI_BERSIH
        w.bekerja = false
    }
}

/** Cari sumber [jenis] terdekat dengan petak [asal] yang masih punya tempat berdiri, lalu berangkat. */
internal fun Permainan.datangi(w: Warga, jenis: Sumber, asal: Int): Boolean {
    val ax = asal % peta.lebar
    val ay = asal / peta.lebar
    for (r in 0..JARI_CARI) {
        var pilihan: Pair<Int, Int>? = null // sumber, tempat berdiri
        var nilai = Float.MAX_VALUE
        for (dy in -r..r) for (dx in -r..r) {
            if (maxOf(abs(dx), abs(dy)) != r || peta.sumberDi(ax + dx, ay + dy) != jenis) continue
            val t = tempatBerdiri(w, ax + dx, ay + dy, 0, 0) ?: continue
            val jarak = hypot(t % peta.lebar + 0.5f - w.x, t / peta.lebar + 0.5f - w.y)
            if (jarak < nilai) { nilai = jarak; pilihan = (ay + dy) * peta.lebar + ax + dx to t }
        }
        val (sumber, berdiri) = pilihan ?: continue
        w.sasaran = sumber
        tuju(w, berdiri)
        return true
    }
    w.tugas = null
    w.alasanDiam = AlasanDiam.SUMBER_HABIS
    return false
}

internal fun Permainan.antar(w: Warga) {
    w.mengantar = true
    w.bekerja = false
    w.lamaTaruh = 0f
    // Candi atau lumbung terdekat yang bisa dicapai; sisi depan (arah +x) diutamakan.
    val tujuan = pihak[w.pihak].gedung
        .filter { it.selesai && !it.runtuh && (it.jenis == JenisBangunan.CANDI || it.jenis == JenisBangunan.LUMBUNG) }
        .sortedBy { hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) }
    for (b in tujuan) {
        val r = b.setengahX
        val t = tempatBerdiri(w, b.x, b.y, r, b.setengahY) { dx, _ -> if (dx == r + 1) 0f else 6f } ?: continue
        w.depot = b
        tuju(w, t)
        return
    }
    w.tugas = null
    w.alasanDiam = AlasanDiam.TIDAK_ADA_SETORAN
}

internal fun Permainan.dirikanOleh(w: Warga, detik: Float) {
    val b = w.proyek ?: return
    if (b.runtuh) { w.proyek = null; w.membangun = false; w.alasanDiam = AlasanDiam.BANGUNAN_ROBOH; return }
    if (b.selesai && !b.rusak) {
        w.proyek = null
        w.alasanDiam = AlasanDiam.SELESAI_BANGUN
        w.membangun = false
        if (b.jenis.panen > 0f) mulaiGarap(w, b)
        return
    }
    if (!bersebelahan(w, b)) {
        val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY)
        if (t == null) { w.proyek = null; w.alasanDiam = AlasanDiam.TIDAK_TERJANGKAU } else tuju(w, t)
        return
    }
    w.membangun = true
    w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
    val kerja = detik * pihak[w.pihak].lajuKerja
    val tadi = w.lamaKerja
    w.lamaKerja += kerja
    ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
    if (b.selesai) return perbaiki(w, b, kerja)
    b.kemajuan = minOf(b.jenis.lamaBangun, b.kemajuan + kerja)
    if (b.selesai) {
        if (b.jenis.berpagar) {
            // Pagar berdiri: daratan dan jalur yang sedang ditempuh dihitung ulang.
            tempati(b)
            pencari.hitungDaratan()
            alihkanJalur()
        }
        catat(Bunyi.BANGUNAN_SELESAI, b.x.toFloat(), b.y.toFloat(), b.pihak)
        w.proyek = null
        w.alasanDiam = AlasanDiam.SELESAI_BANGUN
        w.membangun = false
        // Pembangun kebun, sawah, atau peternakan langsung menggarapnya.
        if (b.jenis.panen > 0f) mulaiGarap(w, b)
    }
}

internal fun Permainan.perbaiki(w: Warga, b: Bangunan, kerja: Float) {
    b.sisaPerbaikan += kerja * PULIH_PER_DETIK
    val pulih = b.sisaPerbaikan.toInt()
    b.sisaPerbaikan -= pulih
    b.nyawa = minOf(b.jenis.nyawa, b.nyawa + pulih)
    if (b.rusak) return
    w.proyek = null
    w.alasanDiam = AlasanDiam.SELESAI_BANGUN
    w.membangun = false
    if (b.jenis.panen > 0f) mulaiGarap(w, b)
}

/**
 * Warga yang menganggur beberapa saat membantu bangunan belum jadi yang terdekat; bila tidak
 * ada, mengumpulkan sumber daya terdekat. Jeda memberi pemain waktu memberi perintah sendiri.
 */

internal fun Permainan.bantu(detik: Float) {
    if (malam) return
    for (w in saya.unit) {
        val diam = !w.prajurit && !w.pegawai && w.tugas == null && w.proyek == null && w.ladang == null &&
            w.urusPintu == null && w.bersihkan < 0 && w.jalur.isEmpty() && !w.bertempur && !w.meronda && !w.tidur
        if (!diam) { w.lamaDiam = 0f; w.lamaDiPasar = 0f; continue }
        w.lamaDiam += detik
        // Di pasar hanya sebentar, supaya tidak menumpuk di sana.
        if (diPasar(w.x, w.y)) {
            w.lamaDiPasar += detik
            if (w.lamaDiPasar >= DETIK_DI_PASAR) {
                w.lamaDiPasar = 0f
                keluarPasar(w)
                continue
            }
        } else w.lamaDiPasar = 0f
        if (w.lamaDiam < DETIK_DIAM) continue
        w.lamaDiam = 0f
        val proyek = saya.gedung.filter { !it.runtuh && (!it.selesai || it.rusak) }
            .sortedWith(compareBy<Bangunan> { it.selesai }.thenBy { hypot(it.x - w.x, it.y - w.y) })
        if (proyek.any { suruhLanjutkan(listOf(w), it) > 0 }) continue
        kumpulkanTerdekat(w)
    }
}

internal fun Permainan.kabariYangDiam(detik: Float) {
    var kabar: ArrayList<AlasanDiam>? = null
    if (!malam && !petang) for (w in saya.unit) {
        if (!menganggur(w)) {
            w.lamaNganggur = 0f
            // Kembali bekerja atau berjalan: kalau berhenti lagi, dikabarkan lagi.
            w.sudahDikabari = false
            continue
        }
        w.lamaNganggur += detik
        if (w.sudahDikabari || w.lamaNganggur < DETIK_KABAR_DIAM) continue
        w.sudahDikabari = true
        (kabar ?: ArrayList<AlasanDiam>().also { kabar = it }).add(w.alasanDiam)
    }
    kabarDiam = kabar ?: emptyList()
}

internal fun Permainan.kumpulkanTerdekat(w: Warga) {
    val wx = floor(w.x).toInt()
    val wy = floor(w.y).toInt()
    val dekat = ArrayList<Pair<Int, Int>>()
    for (y in wy - JARI_BANTU..wy + JARI_BANTU) for (x in wx - JARI_BANTU..wx + JARI_BANTU) {
        if (x in 0 until peta.lebar && y in 0 until peta.tinggi && peta.sumberDi(x, y) != null) dekat.add(x to y)
    }
    dekat.sortBy { (x, y) -> hypot(x + 0.5f - w.x, y + 0.5f - w.y) }
    for ((x, y) in dekat.take(12)) {
        if (suruhKumpul(listOf(w), x, y) > 0) return
    }
}

/** Tiap [DETIK_TUMBUH] seorang anak tumbuh menjadi warga, selama masih ada tempat tinggal. */
internal fun Permainan.tumbuhDewasa() {
    for (s in pihak) {
        if (s.gedung.isEmpty() || s.candi.runtuh || s.terisi >= s.kapasitas) continue
        val anak = kota.insan.firstOrNull { it.pihak == s.nomor && it.jenis == Jiwa.ANAK } ?: continue
        val t = petakKeluar(s.candi)
        val wx = if (t != null) t % peta.lebar + 0.5f else anak.x
        val wy = if (t != null) t / peta.lebar + 0.5f else anak.y
        kota.insan.remove(anak)
        val w = Warga(wx, wy, false, s.nomor)
        w.tingkat = s.zaman.ordinal
        w.nyawa = w.nyawaPenuh
        w.baru = s.nomor == PEMAIN
        s.unit.add(w)
        kumpulDiAlun(w)
        catat(Bunyi.DEWASA, w.x, w.y, s.nomor)
    }
}

/** Langkah berikut untuk warga yang sedang diam tetapi punya tugas. */
internal fun Permainan.kerjakan(w: Warga, detik: Float) {
    if (w.pegawai) return tugasPegawai(w, detik)
    if (w.urusPintu != null) return urusPintuKandang(w)
    if (usaiBekerja(w)) {
        // Muatan disetor dulu, berapa pun isinya, lalu langsung mengambil obor.
        if (!w.meronda && !w.tidur && w.muatan > 0 && w.jenisMuatan != null) {
            if (setorMalam(w, detik)) return
            return ronda(w)
        }
        // Yang menganggur langsung meronda; yang masih bekerja meneruskan sampai waktunya.
        if (w.meronda || w.tidur || waktuTidur || w.tugas == null && w.proyek == null && w.bersihkan < 0) return ronda(w)
    }
    if (w.proyek != null) return dirikanOleh(w, detik)
    // Perintah lain (mengumpulkan, menggarap) mengalahkan bersih-bersih.
    if (w.tugas == null && w.bersihkan >= 0) return bersihkanOleh(w, detik)
    val jenis = w.tugas ?: return
    if (w.mengantar) {
        val d = w.depot
        if (d == null || d.runtuh || !bersebelahan(w, d)) return antar(w)
        w.arah = arahKe(d.x + 0.5f - w.x, d.y + 0.5f - w.y)
        w.lamaTaruh += detik
        if (w.lamaTaruh < DETIK_TARUH) return
        w.lamaTaruh = 0f
        w.jenisMuatan?.let { pihak[w.pihak].stok[it.ordinal] += w.muatan }
        w.muatan = 0
        w.jenisMuatan = null
        w.mengantar = false
        val l = w.ladang
        if (l != null) keLadang(w, l) else datangi(w, jenis, w.sasaran)
        return
    }
    val l = w.ladang
    if (l != null) {
        if (l.runtuh) {
            w.ladang = null; w.tugas = null; w.bekerja = false; w.membangun = false
            w.alasanDiam = AlasanDiam.BANGUNAN_ROBOH
            return
        }
        return panen(w, l, detik)
    }
    val x = w.sasaran % peta.lebar
    val y = w.sasaran / peta.lebar
    if (peta.sumberDi(x, y) != jenis) {
        w.bekerja = false
        if (!datangi(w, jenis, w.sasaran) && w.muatan > 0) { w.tugas = jenis; antar(w) }
        return
    }
    if (!bersebelahan(w, x, y, 0, 0)) {
        w.bekerja = false
        datangi(w, jenis, w.sasaran)
        return
    }
    w.bekerja = true
    w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
    val sebelum = (w.lamaKerja / DETIK_PER_SATUAN).toInt()
    val tadi = w.lamaKerja
    w.lamaKerja += detik * pihak[w.pihak].lajuKerja
    ketukan(w, tadi, DETIK_PER_SATUAN, when (jenis) {
        Sumber.KAYU -> Bunyi.TEBANG
        Sumber.MAKANAN -> Bunyi.PETIK
        else -> Bunyi.TAMBANG
    })
    if ((w.lamaKerja / DETIK_PER_SATUAN).toInt() > sebelum && peta.ambil(x, y)) {
        w.jenisMuatan = jenis
        w.asalMuatan = null
        w.muatan++
        if (peta.sumberDi(x, y) == null) pencari.buka(w.sasaran)
        if (w.muatan >= MUATAN_MAKS) antar(w)
    }
}

internal fun Permainan.panen(w: Warga, b: Bangunan, detik: Float) {
    if (!diDalam(w, b)) {
        w.bekerja = false
        w.membangun = false
        keLadang(w, b)
        return
    }
    if (b.kosong) return isiUlang(w, b, detik)
    w.membangun = false
    w.bekerja = true
    val per = DETIK_PER_SATUAN / b.jenis.panen
    val sebelum = (w.lamaKerja / per).toInt()
    val tadi = w.lamaKerja
    w.lamaKerja += detik * pihak[w.pihak].lajuKerja
    ketukan(w, tadi, per, bunyiLadang(b))
    if ((w.lamaKerja / per).toInt() > sebelum) {
        w.jenisMuatan = Sumber.MAKANAN
        w.asalMuatan = b.jenis
        w.muatan++
        b.isi--
        if (w.muatan >= MUATAN_MAKS) antar(w)
    }
}

/** Warga mengurus ladang yang habis; lamanya tidak bergantung pada jumlah warga. */
internal fun Permainan.isiUlang(w: Warga, b: Bangunan, detik: Float) {
    w.bekerja = false
    w.membangun = true
    val tadi = w.lamaKerja
    w.lamaKerja += detik
    ketukan(w, tadi, SELANG_PALU, bunyiLadang(b))
    b.sedangDiisi = true
    b.diurus = true
}

internal fun Permainan.majukanIsiUlang(detik: Float) {
    for (s in pihak) for (b in s.gedung) {
        if (!b.diurus) continue
        b.diurus = false
        b.kemajuanIsi += detik
        if (b.kemajuanIsi < b.jenis.lamaIsiUlang) continue
        b.isi = b.jenis.isi
        b.sedangDiisi = false
        b.kemajuanIsi = 0f
    }
}
