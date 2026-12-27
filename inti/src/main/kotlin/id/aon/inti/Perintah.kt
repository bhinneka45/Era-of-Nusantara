package id.aon.inti

import id.aon.inti.Permainan.Companion.MUATAN_MAKS
import id.aon.inti.Permainan.Companion.TUKANG_PERBAIKAN
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

// Pelaksanaan perintah: kumpul, garap, serang, puing, latihan, titik kumpul.

internal fun Permainan.suruhLanjutkan(regu: List<Warga>, b: Bangunan): Int {
    if (b.runtuh || b.selesai && !b.rusak) return 0
    var berangkat = 0
    var tukang = pihak[b.pihak].unit.count { it.proyek === b }
    for (w in regu) if (!w.prajurit) {
        // Perbaikan dibatasi supaya gempuran beberapa prajurit tetap bisa merobohkan.
        if (b.rusak && w.proyek !== b && tukang++ >= TUKANG_PERBAIKAN) break
        w.berhenti()
        w.proyek = b
        w.jalur.clear()
        val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY)
        if (t == null) { w.proyek = null; w.alasanDiam = AlasanDiam.TIDAK_TERJANGKAU } else { tuju(w, t); berangkat++ }
    }
    return berangkat
}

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

/** Apakah [w] bisa berjalan sampai ke samping [b]. */
internal fun Permainan.bisaDidatangi(w: Warga, b: Bangunan) =
    bersebelahan(w, b) || tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY) != null

internal fun Permainan.suruhSerang(regu: List<Warga>, unit: Warga?, gedung: Bangunan?): Int {
    for (w in regu) {
        w.berhenti()
        w.jalur.clear()
        w.incaran = unit
        w.incaranGedung = gedung
    }
    return regu.size
}

internal fun Permainan.majukanLatihan(detik: Float) {
    for (s in pihak) for (b in s.gedung) {
        val l = b.latihan ?: continue
        if (b.antrean == 0 || b.runtuh) continue
        b.lamaLatih = minOf(l.lama, b.lamaLatih + detik)
        if (b.lamaLatih < l.lama) continue
        val t = petakKeluar(b) ?: continue // terkepung: tunggu
        val w = Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, l == Latihan.PRAJURIT, s.nomor)
        w.baru = s.nomor == PEMAIN && !w.prajurit
        s.unit.add(w)
        if (!w.prajurit) kumpulDiAlun(w) else if (b.titikKumpul >= 0) keTitikKumpul(w, b.titikKumpul)
        b.antrean--
        b.lamaLatih = 0f
        catat(Bunyi.UNIT_JADI, b.x.toFloat(), b.y.toFloat(), s.nomor)
    }
}

/** Prajurit baru berjalan ke titik kumpul baraknya, ke petak di sekitarnya yang belum ditempati. */
internal fun Permainan.keTitikKumpul(w: Warga, titik: Int) {
    val dipakai = pihak[w.pihak].unit.filter { it !== w }
        .mapTo(HashSet()) { o -> o.jalur.lastOrNull()?.let { it.second.toInt() * peta.lebar + it.first.toInt() } ?: petak(o) }
    val tujuan = pencari.tujuanSekitar(titik % peta.lebar, titik / peta.lebar, pencari.nomorDaratan(petak(w)), dipakai.size + 1)
    tujuan.firstOrNull { it !in dipakai }?.let { tuju(w, it) }
}

/** Warga baru berjalan ke petak alun-alun yang belum ditempati; tengah dan sudutnya untuk hiasan. */
internal fun Permainan.kumpulDiAlun(w: Warga) {
    val a = alun.firstOrNull { it.pihak == w.pihak } ?: return
    val dipakai = pihak[w.pihak].unit.filter { it !== w }
        .mapTo(HashSet()) { o -> o.jalur.lastOrNull()?.let { it.second.toInt() * peta.lebar + it.first.toInt() } ?: petak(o) }
    for (y in a.y until a.y + a.tinggi) for (x in a.x until a.x + a.lebar) {
        val t = y * peta.lebar + x
        // Hanya warga pemain: urutan kumpul komputer jangan berubah (keseimbangannya peka).
        val sudut = w.pihak == PEMAIN && (x == a.x || x == a.x + a.lebar - 1) && (y == a.y || y == a.y + a.tinggi - 1)
        if (sudut || x == a.x + a.lebar / 2 && y == a.y + a.tinggi / 2 || t in dipakai || !peta.bisaDilalui(x, y)) continue
        tuju(w, t)
        return
    }
}

/** Petak kosong di sekeliling bangunan, sisi depan diutamakan. */
internal fun Permainan.petakKeluar(b: Bangunan): Int? {
    val dipakai = (saya.unit + dia.unit).mapTo(HashSet()) { petak(it) }
    for (r in b.jenis.setengah + 1..b.jenis.setengah + 3) {
        for (dx in r downTo -r) for (dy in r downTo -r) {
            if (maxOf(abs(dx), abs(dy)) != r || !peta.bisaDilalui(b.x + dx, b.y + dy)) continue
            val t = (b.y + dy) * peta.lebar + b.x + dx
            if (t !in dipakai) return t
        }
    }
    return null
}

/** Petak puing yang masih tampak: bangunan runtuh, dan tempat lama bangunan yang dipindahkan. */
internal fun Permainan.petakPuing(): List<Int> = if (pihak.none { s ->
        s.gedung.any { it.runtuh && !it.puingBersih || !it.runtuh && !it.selesai && it.puingDi >= 0 }
    }) emptyList() else buildList {
    // Dipanggil tiap langkah: daftar baru hanya dibuat bila memang ada puing.
    for (s in pihak) for (b in s.gedung) {
        if (b.runtuh && !b.puingBersih && bangunanDi(b.x, b.y) == null && bangunanMusuhDi(b.x, b.y) == null) {
            add(b.y * peta.lebar + b.x)
        }
    }
    for ((x, y) in puingPindah()) add(y * peta.lebar + x)
}

internal fun Permainan.bersihkanPuing(p: Int) {
    for (s in pihak) for (b in s.gedung) {
        if (b.runtuh && b.y * peta.lebar + b.x == p) b.puingBersih = true
        if (b.puingDi == p) b.puingDi = -1
    }
}

/** Suruh semua warga terpilih memungut puing di petak [p]. */
internal fun Permainan.suruhPungut(p: Int): Int {
    var berangkat = 0
    for (w in saya.unit.filter { it.terpilih && !it.prajurit }) {
        val t = tempatBerdiri(w, p % peta.lebar, p / peta.lebar, 0, 0) ?: continue
        w.berhenti()
        w.lamaKerja = 0f
        w.bersihkan = p
        tuju(w, t)
        berangkat++
    }
    return berangkat
}

internal fun Permainan.suruhKumpul(regu: List<Warga>, x: Int, y: Int): Int {
    val jenis = peta.sumberDi(x, y) ?: return 0
    var berangkat = 0
    for (w in regu.filter { !it.prajurit }) {
        w.berhenti()
        if (w.jenisMuatan != jenis) { w.muatan = 0; w.jenisMuatan = null }
        w.tugas = jenis
        w.sasaran = y * peta.lebar + x
        w.mengantar = false
        w.jalur.clear()
        if (w.muatan >= MUATAN_MAKS) { antar(w); berangkat++ }
        else if (datangi(w, jenis, w.sasaran)) berangkat++
    }
    return berangkat
}
