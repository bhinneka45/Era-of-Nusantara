package id.aon.inti

import id.aon.inti.Permainan.Companion.DETIK_BERSIH_PUING
import id.aon.inti.Permainan.Companion.DETIK_BERSIH_SEMAK
import id.aon.inti.Permainan.Companion.DETIK_BERSIH_TUNGGUL
import id.aon.inti.Permainan.Companion.DETIK_PER_SATUAN
import id.aon.inti.Permainan.Companion.JARI_BERSIH
import id.aon.inti.Permainan.Companion.MUATAN_MAKS
import id.aon.inti.Permainan.Companion.MUATAN_PERAHU
import id.aon.inti.Permainan.Companion.TUKANG_PERBAIKAN

internal fun Permainan.suruhIsi(calon: List<Warga>, b: Bangunan): Int {
    if (b.jenis != JenisBangunan.MENARA || !b.selesai || b.runtuh) return 0
    val muat = b.jenis.tampung - b.orangDalam.size - pihak[b.pihak].unit.count { it.masukKe === b }
    val regu = calon.filter { it.pihak == b.pihak && it.jenis.muatMenara && it.diKapal == null && it.didalam !== b }
        .sortedBy { hypot(it.x - b.x, it.y - b.y) }.sortedByDescending { it.jenis.jarakJauh }.take(maxOf(0, muat))
    for (w in regu) {
        w.berhenti()
        w.jalur.clear()
        w.masukKe = b
    }
    return regu.size
}

internal fun Permainan.kentongan(s: Pihak, nyala: Boolean) {
    if (s.berlindung == nyala) return
    pertahanan.kentongan(s, nyala)
    catat(if (nyala) Bunyi.KENTONGAN else Bunyi.KENTONGAN_AMAN, s.candi.x.toFloat(), s.candi.y.toFloat(), s.nomor)
}

internal fun Permainan.suruhLanjutkan(regu: List<Warga>, b: Bangunan): Int {
    if (b.runtuh || b.selesai && !b.rusak) return 0
    var berangkat = 0
    var tukang = pihak[b.pihak].unit.count { it.proyek === b }
    for (w in regu) if (!w.prajurit) {
        // Perbaikan dibatasi supaya gempuran beberapa prajurit tetap bisa merobohkan.
        if (b.rusak && w.proyek !== b && tukang++ >= TUKANG_PERBAIKAN) break
        // Disuruh membangun: pekerjaannya diingat. Yang sedang membangun membawa ingatan lamanya.
        val tugas = w.tugas ?: w.semulaTugas
        val sasaran = if (w.tugas != null) w.sasaran else w.semulaSasaran
        val ladang = if (w.tugas != null) w.ladang else w.semulaLadang
        w.berhenti()
        // Komputer membagi ulang sendiri warganya yang menganggur, jadi tidak diingatkan.
        if (pihak[b.pihak].manusia) {
            w.semulaTugas = tugas
            w.semulaSasaran = sasaran
            w.semulaLadang = ladang
        }
        w.proyek = b
        w.jalur.clear()
        val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY)
        if (t == null) { w.proyek = null; w.alasanDiam = AlasanDiam.TIDAK_TERJANGKAU } else { tuju(w, t); berangkat++ }
    }
    return berangkat
}

internal fun Permainan.suruhSerang(calon: List<Warga>, unit: Warga?, gedung: Bangunan?): Int {
    val regu = calon.filter { w ->
        if (w.jenis.daya == 0) false
        else if (unit != null) w.jenis.laut == unit.jenis.laut || bisaMelawan(w, unit)
        else !w.jenis.laut || bisaDiserbu(w, gedung!!)
    }
    for (w in regu) {
        w.berhenti()
        w.jalur.clear()
        w.incaran = unit
        w.incaranGedung = gedung
    }
    return regu.size
}

internal fun Permainan.suruhTurun(regu: List<Warga>) = regu.count { it.jenis.muat > 0 && pelayaran.turun(it) }

internal fun Permainan.suruhBersihkan(calon: List<Warga>, x: Int, y: Int): Int {
    if (peta.tunasDi(x, y) == null) return puingDekat(x, y)?.let { (px, py) -> suruhPungut(calon, py * peta.lebar + px) } ?: 0
    val sasaran = (-JARI_BERSIH..JARI_BERSIH).flatMap { dy -> (-JARI_BERSIH..JARI_BERSIH).map { dx -> dx to dy } }
        .filter { (dx, dy) -> peta.tunasDi(x + dx, y + dy) != null && !peta.adaBangunan(x + dx, y + dy) }
        .sortedBy { (dx, dy) -> hypot(dx.toFloat(), dy.toFloat()) }
    val regu = ArrayDeque(calon.filter { !it.prajurit })
    var berangkat = 0
    for ((dx, dy) in sasaran) {
        val w = regu.firstOrNull() ?: break
        val t = tempatBerdiri(w, x + dx, y + dy, 0, 0) ?: continue
        regu.removeFirst()
        w.berhenti()
        w.lamaKerja = 0f
        w.bersihkan = (y + dy) * peta.lebar + x + dx
        tuju(w, t)
        berangkat++
    }
    return berangkat
}

internal fun Permainan.bersihkanOleh(w: Warga, detik: Float) {
    val x = w.bersihkan % peta.lebar
    val y = w.bersihkan / peta.lebar
    val jenis = peta.tunasDi(x, y)
    val puing = jenis == null && w.bersihkan in petakPuing()
    // Terputus di tengah jalan, mis. sesudah berlindung.
    if ((jenis != null || puing) && !bersebelahan(w, x, y, 0, 0)) {
        val t = tempatBerdiri(w, x, y, 0, 0)
        if (t != null && pergiKe(w, t)) return
    }
    // Sudah dibersihkan orang lain, tumbuh lagi, atau tidak terjangkau.
    if (jenis == null && !puing || !bersebelahan(w, x, y, 0, 0)) {
        w.bersihkan = -1
        w.bekerja = false
        w.alasanDiam = AlasanDiam.SELESAI_BERSIH
        return
    }
    w.bekerja = true
    w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik * pihak[w.pihak].lajuKerja
    val kayu = jenis == Sumber.KAYU
    ketukan(w, tadi, DETIK_PER_SATUAN, if (puing) Bunyi.BANGUN else if (kayu) Bunyi.TEBANG else Bunyi.PETIK)
    if (w.lamaKerja >= if (puing) DETIK_BERSIH_PUING else if (kayu) DETIK_BERSIH_TUNGGUL else DETIK_BERSIH_SEMAK) {
        if (puing) bersihkanPuing(w.bersihkan) else peta.bersihkan(w.bersihkan)
        w.bersihkan = -1
        w.alasanDiam = AlasanDiam.SELESAI_BERSIH
        w.bekerja = false
    }
}

internal fun Permainan.suruhKumpul(regu: List<Warga>, x: Int, y: Int): Int {
    val jenis = peta.sumberDi(x, y) ?: return 0
    val ikan = peta.ikanDi(x, y)
    var berangkat = 0
    for (w in regu.filter { if (ikan) it.jenis == JenisUnit.PERAHU else !it.prajurit }) {
        w.berhenti()
        if (w.jenisMuatan != jenis) { w.muatan = 0; w.jenisMuatan = null }
        w.tugas = jenis
        w.sasaran = y * peta.lebar + x
        w.mengantar = false
        w.jalur.clear()
        if (w.muatan >= if (ikan) MUATAN_PERAHU else MUATAN_MAKS) { antar(w); berangkat++ }
        else if (datangi(w, jenis, w.sasaran)) berangkat++
    }
    return berangkat
}
