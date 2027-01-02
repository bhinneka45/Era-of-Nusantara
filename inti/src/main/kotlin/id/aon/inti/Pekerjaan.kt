package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import id.aon.inti.Permainan.Companion.DETIK_DIAM
import id.aon.inti.Permainan.Companion.DETIK_PER_SATUAN
import id.aon.inti.Permainan.Companion.DETIK_TARUH
import id.aon.inti.Permainan.Companion.JARI_BANTU
import id.aon.inti.Permainan.Companion.JARI_CARI
import id.aon.inti.Permainan.Companion.JARI_MELAUT
import id.aon.inti.Permainan.Companion.MUATAN_MAKS
import id.aon.inti.Permainan.Companion.MUATAN_PERAHU
import id.aon.inti.Permainan.Companion.PULIH_PER_DETIK
import id.aon.inti.Permainan.Companion.PULIH_TENANG
import id.aon.inti.Permainan.Companion.SELANG_PALU

internal fun Permainan.suruhGarap(regu: List<Warga>, b: Bangunan): Int {
    if (!b.selesai || b.runtuh || b.jenis.panen <= 0f) return 0
    var berangkat = 0
    for (w in regu) if (!w.prajurit) {
        w.berhenti()
        w.jalur.clear()
        if (mulaiGarap(w, b)) berangkat++
    }
    return berangkat
}

internal fun Permainan.mulaiGarap(w: Warga, b: Bangunan): Boolean {
    if (w.jenisMuatan != Sumber.MAKANAN) { w.muatan = 0; w.jenisMuatan = null }
    w.ladang = b
    w.tugas = Sumber.MAKANAN
    w.mengantar = false
    if (w.muatan >= MUATAN_MAKS) antar(w) else keLadang(w, b)
    return w.tugas != null
}

internal fun Permainan.keLadang(w: Warga, b: Bangunan) = tuju(w, petakGarapan(w, b))

/** Petak di dalam ladang: yang belum dipakai penggarap lain, terdekat dulu. */
internal fun Permainan.petakGarapan(w: Warga, b: Bangunan): Int {
    val dipakai = pihak[w.pihak].unit.filter { it !== w && it.ladang === b }.map { o ->
        val t = o.jalur.lastOrNull()
        if (t == null) petak(o) else t.second.toInt() * peta.lebar + t.first.toInt()
    }
    var terbaik = b.y * peta.lebar + b.x
    var nilai = Float.MAX_VALUE
    for (dy in -b.setengahY..b.setengahY) for (dx in -b.setengahX..b.setengahX) {
        // Sudut belakang kandang ditempati teduhan.
        if (b.jenis.ternak != null && dx < 0 && dy < 0) continue
        val t = (b.y + dy) * peta.lebar + b.x + dx
        val jarak = hypot(b.x + dx + 0.5f - w.x, b.y + dy + 0.5f - w.y) + dipakai.count { it == t } * 100f
        if (jarak < nilai) { nilai = jarak; terbaik = t }
    }
    return terbaik
}

internal fun Permainan.diDalam(w: Warga, b: Bangunan) =
    abs(floor(w.x).toInt() - b.x) <= b.setengahX && abs(floor(w.y).toInt() - b.y) <= b.setengahY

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
    if (w.jenis.laut && melaut(w)) return true
    w.tugas = null
    w.alasanDiam = AlasanDiam.SUMBER_HABIS
    return false
}

/** Gerombolan ikan terdekat bagi perahu [w], dalam jarak yang masih wajar dari dermaganya. */
internal fun Permainan.melaut(w: Warga): Boolean {
    val b = pihak[w.pihak].gedung.filter { it.jenis.pesisir && it.selesai && !it.runtuh }.minByOrNull { hypot(it.x - w.x, it.y - w.y) } ?: return false
    val ikan = ArrayList<Int>()
    for (y in b.y - JARI_MELAUT..b.y + JARI_MELAUT) for (x in b.x - JARI_MELAUT..b.x + JARI_MELAUT) if (peta.ikanDi(x, y)) ikan.add(y * peta.lebar + x)
    fun jauh(t: Int) = hypot(t % peta.lebar + 0.5f - w.x, t / peta.lebar + 0.5f - w.y) + hypot((t % peta.lebar - b.x).toFloat(), (t / peta.lebar - b.y).toFloat())
    for (t in ikan.sortedWith(compareBy<Int> { jauh(it) }.thenBy { it })) {
        val berdiri = tempatBerdiri(w, t % peta.lebar, t / peta.lebar, 0, 0) ?: continue
        w.tugas = Sumber.MAKANAN
        w.sasaran = t
        tuju(w, berdiri)
        return true
    }
    return false
}

internal fun Permainan.antar(w: Warga) {
    w.mengantar = true
    w.bekerja = false
    w.lamaTaruh = 0f
    // Candi atau lumbung terdekat yang bisa dicapai; sisi depan (arah +x) diutamakan.
    val tujuan = pihak[w.pihak].gedung
        .filter { it.selesai && !it.runtuh && if (w.jenis.laut) it.jenis.pesisir else it.jenis == JenisBangunan.CANDI || it.jenis == JenisBangunan.LUMBUNG }
        .sortedBy { hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) }
    for (b in tujuan) {
        val r = b.setengahX
        val t = tempatBerdiri(w, b.x, b.y, r, b.setengahY, berbagi = true) { dx, _ -> if (dx == r + 1) 0f else 6f } ?: continue
        w.depot = b
        tuju(w, t)
        return
    }
    w.tugas = null
    w.alasanDiam = AlasanDiam.TIDAK_ADA_SETORAN
}

internal fun Permainan.dirikanOleh(w: Warga, detik: Float) {
    val b = w.proyek ?: return
    if (b.runtuh || b.selesai && !b.rusak) return usaiMembangun(w, b)
    if (!bersebelahan(w, b)) {
        val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY)
        if (t == null) { w.proyek = null; w.alasanDiam = AlasanDiam.TIDAK_TERJANGKAU } else tuju(w, t)
        return
    }
    w.membangun = true
    w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
    val s = pihak[w.pihak]
    val kerja = detik * s.lajuKerja * s.kelebihan.bangun
    val tadi = w.lamaKerja
    w.lamaKerja += kerja
    ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
    if (b.selesai) return perbaiki(w, b, kerja)
    b.kemajuan = minOf(b.jenis.lamaBangun, b.kemajuan + kerja)
    if (b.selesai) {
        b.puingDi = -1
        if (b.jenis.pertahanan) jadikan(b)
        else if (b.jenis.berpagar) {
            // Pagar berdiri: daratan dan jalur yang sedang ditempuh dihitung ulang.
            tempati(b)
            daratanBerubah(b)
            alihkanJalur()
        }
        // Ruas pagar banyak: tanda bunyinya hanya untuk yang terakhir.
        if (!b.jenis.dinding || pertahanan.ruasBerikut(w, b) == null) catat(Bunyi.BANGUNAN_SELESAI, b.x.toFloat(), b.y.toFloat(), b.pihak)
        usaiMembangun(w, b)
    }
}

internal fun Permainan.usaiMembangun(w: Warga, b: Bangunan) {
    // Melanjutkan kerja sendiri bukan perintah pemain: di malam hari ia tidak jadi begadang.
    val begadang = w.begadang
    lanjutSesudahMembangun(w, b)
    w.begadang = begadang
}

private fun Permainan.lanjutSesudahMembangun(w: Warga, b: Bangunan) {
    w.proyek = null
    w.membangun = false
    w.alasanDiam = if (b.runtuh) AlasanDiam.BANGUNAN_ROBOH else AlasanDiam.SELESAI_BANGUN
    if (b.jenis.dinding) {
        val lain = pertahanan.ruasBerikut(w, b)
        if (lain != null) {
            suruhLanjutkan(listOf(w), lain)
            return
        }
    }
    // Yang tadinya mengumpulkan menuntaskan dulu bangunan lain yang belum jadi.
    if (w.semulaTugas != null && !b.runtuh) {
        val lain = pihak[w.pihak].gedung.filter { it !== b && !it.runtuh && !it.selesai }.sortedBy { hypot(it.x - w.x, it.y - w.y) }
        if (lain.any { suruhLanjutkan(listOf(w), it) > 0 }) return
    }
    if (!b.runtuh && b.jenis.panen > 0f) { // pembangun ladang langsung menggarapnya
        w.semulaTugas = null
        w.semulaLadang = null
        mulaiGarap(w, b)
    } else kembaliBekerja(w)
}

/** Kembali ke pekerjaan yang ditinggalkan untuk membangun, bila ada. */
internal fun Permainan.kembaliBekerja(w: Warga) {
    val jenis = w.semulaTugas ?: return
    val ladang = w.semulaLadang
    val sasaran = w.semulaSasaran
    w.berhenti()
    w.jalur.clear()
    if (ladang != null) {
        if (!ladang.runtuh && ladang in pihak[w.pihak].gedung) mulaiGarap(w, ladang)
        else w.alasanDiam = AlasanDiam.BANGUNAN_ROBOH
        return
    }
    if (w.jenisMuatan != jenis) { w.muatan = 0; w.jenisMuatan = null }
    w.tugas = jenis
    w.sasaran = sasaran
    w.mengantar = false
    if (w.muatan >= MUATAN_MAKS) antar(w) else datangi(w, jenis, sasaran)
}

/** Selagi kotanya diserang perbaikan lebih lambat, supaya gempuran beberapa prajurit tidak tertutup olehnya. */
internal fun Permainan.lajuPerbaikan(b: Bangunan) = if (pihak[b.pihak].terancam > 0f) PULIH_PER_DETIK else PULIH_TENANG

internal fun Permainan.perbaiki(w: Warga, b: Bangunan, kerja: Float) {
    b.sisaPerbaikan += kerja * lajuPerbaikan(b)
    val pulih = b.sisaPerbaikan.toInt()
    b.sisaPerbaikan -= pulih
    b.nyawa = minOf(b.nyawaPenuh, b.nyawa + pulih)
    if (!b.rusak) usaiMembangun(w, b)
}

/**
 * Warga yang menganggur beberapa saat membantu bangunan belum jadi yang terdekat; bila tidak
 * ada, mengumpulkan sumber daya terdekat. Jeda memberi pemain waktu memberi perintah sendiri.
 */
internal fun Permainan.bantu(detik: Float) {
    if (malam) return
    for (s in pihak) if (s.manusia) for (w in s.unit) {
        if (!diam(w)) { w.lamaDiam = 0f; continue }
        w.lamaDiam += detik
        if (w.lamaDiam < DETIK_DIAM) continue
        w.lamaDiam = 0f
        val proyek = s.gedung.filter { !it.runtuh && (!it.selesai || it.rusak) }
            .sortedWith(compareBy<Bangunan> { it.selesai }.thenBy { hypot(it.x - w.x, it.y - w.y) })
        if (proyek.any { suruhLanjutkan(listOf(w), it) > 0 }) continue
        kumpulkanTerdekat(w)
    }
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

internal fun Permainan.usaiBekerja(w: Warga) =
    !w.prajurit && !w.pegawai && !w.baru && !w.bertempur && malam && w.begadang != hari

/** Muatan masuk persediaan; kebun kerajaan rempah juga menghasilkan emas. */
internal fun Permainan.setor(w: Warga) {
    val s = pihak[w.pihak]
    val jenis = w.jenisMuatan ?: return
    s.stok[jenis.ordinal] += w.muatan
    if (s.kelebihan.rempah > 0 && w.asalMuatan == JenisBangunan.KEBUN) s.stok[Sumber.EMAS.ordinal] += w.muatan * s.kelebihan.rempah / 10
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
        setor(w)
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
    w.lamaKerja += detik * pihak[w.pihak].let { it.lajuKerja * it.kelebihan.kumpul(jenis) }
    ketukan(w, tadi, DETIK_PER_SATUAN, when (jenis) {
        Sumber.KAYU -> Bunyi.TEBANG
        Sumber.MAKANAN -> if (w.jenis.laut) Bunyi.JARING else Bunyi.PETIK
        else -> Bunyi.TAMBANG
    })
    if ((w.lamaKerja / DETIK_PER_SATUAN).toInt() > sebelum && peta.ambil(x, y)) {
        w.jenisMuatan = jenis
        w.asalMuatan = null
        w.muatan++
        if (peta.sumberDi(x, y) == null) daratan.buka(w.sasaran)
        if (w.muatan >= if (w.jenis.laut) MUATAN_PERAHU else MUATAN_MAKS) antar(w)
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
    w.lamaKerja += detik * pihak[w.pihak].let { it.lajuKerja * it.kelebihan.panen(b.jenis) }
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

internal fun Permainan.bunyiLadang(b: Bangunan) =
    b.jenis.ternak?.bunyi ?: Bunyi.PETIK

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
