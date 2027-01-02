package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor

/* Menata kota: membongkar dan memindahkan bangunan, memungut puing, mengirim warga ke bangunan, dan alun-alun. */

// ---------- membongkar dan memindahkan ----------

/** Kayu dan batu yang kembali bila [b] dibongkar: separuhnya menurut keutuhannya, atau semuanya bila belum mulai dikerjakan. */
fun Permainan.hasilBongkar(b: Bangunan): Pair<Int, Int> {
    if (gratis(pihak[b.pihak])) return 0 to 0
    // Yang baru dipindahkan sudah pernah dipakai: tidak dihitung baru.
    val bagian = if (b.kemajuan <= 0f && b.puingDi < 0) 1f else 0.5f * b.nyawa / b.nyawaPenuh
    return (b.jenis.kayu * bagian).toInt() to (b.jenis.batu * bagian).toInt()
}

/** Kayu dan batu untuk memindahkan [jenis]: 30% lebih murah daripada mendirikannya. */
fun Permainan.biayaPindah(jenis: JenisBangunan, nomor: Int = sudut): Pair<Int, Int> =
    if (gratis(pihak[nomor])) 0 to 0 else jenis.kayu * 7 / 10 to jenis.batu * 7 / 10

/** null bila [b] bisa dipindahkan; selain itu alasannya. */
fun Permainan.alasanTidakBisaPindah(b: Bangunan): String? {
    val s = pihak[b.pihak]
    val (kayu, batu) = biayaPindah(b.jenis, b.pihak)
    return when {
        b.jenis == JenisBangunan.CANDI || b.jenis.longgar -> "${nama(b)} tidak bisa dipindahkan"
        b.runtuh -> "Sudah runtuh"
        !b.selesai -> "Belum selesai dibangun"
        punya(s, Sumber.KAYU) < kayu -> "Kayu kurang (perlu $kayu)"
        punya(s, Sumber.BATU) < batu -> "Batu kurang (perlu $batu)"
        else -> null
    }
}

/**
 * Pindahkan [b] ke (x, y). Di tempat baru ia dibangun ulang oleh dua warga terdekat; di tempat lama
 * tertinggal puing sampai pembangunannya selesai.
 */
internal fun Permainan.suruhPindah(s: Pihak, b: Bangunan, x: Int, y: Int): Boolean {
    if (b.pihak != s.nomor || alasanTidakBisaPindah(b) != null || !bisaBangun(b.jenis, x, y, s.nomor, kecuali = b)) return false
    val (kayu, batu) = biayaPindah(b.jenis, s.nomor)
    bayar(s, Sumber.KAYU, kayu)
    bayar(s, Sumber.BATU, batu)
    for (w in s.unit) if (w.ladang === b || w.proyek === b || w.urusPintu === b) { batalkan(w); w.jalur.clear() }
    singkirkan(b)
    b.puingDi = b.y * peta.lebar + b.x
    b.x = x
    b.y = y
    b.gambar?.let { peta.geserBenda(it, x, y) }
    b.kemajuan = 0f
    b.sedangDiisi = false
    b.kawanan = null
    tempati(b)
    daratanBerubah(b)
    alihkanJalur()
    kota.segarkan(s)
    // Yang menganggur lebih dulu.
    val regu = s.unit.filter { !it.prajurit && !it.pegawai && !it.tidur && !it.lindung && bisaDidatangi(it, b) }
        .sortedWith(compareBy<Warga> { !bebas(it) }.thenBy { hypot(x - it.x, y - it.y) })
    suruhLanjutkan(regu.take(TUKANG_PINDAH), b)
    return true
}

private const val TUKANG_PINDAH = 2

// ---------- puing ----------

/** Petak puing yang masih tampak: bangunan runtuh, dan tempat lama bangunan yang sedang dipindahkan. */
fun Permainan.petakPuing(): List<Int> = pihak.flatMap(::puingMilik)

internal fun Permainan.puingMilik(s: Pihak): List<Int> = s.gedung.mapNotNull { b ->
    if (b.runtuh && !b.puingBersih && !b.jenis.dinding) b.y * peta.lebar + b.x else b.puingDi.takeIf { it >= 0 && !b.selesai && !b.runtuh }
}.filter { !peta.adaBangunan(it % peta.lebar, it / peta.lebar) }

/** Puing di petak (x, y) atau tepat di sebelahnya, yang paling dekat. */
fun Permainan.puingDekat(x: Int, y: Int): Pair<Int, Int>? = petakPuing().map { it % peta.lebar to it / peta.lebar }
    .filter { (px, py) -> abs(px - x) <= 1 && abs(py - y) <= 1 }
    .minByOrNull { (px, py) -> abs(px - x) + abs(py - y) }

internal fun Permainan.bersihkanPuing(p: Int) {
    for (s in pihak) for (b in s.gedung) {
        if (b.runtuh && b.y * peta.lebar + b.x == p) b.puingBersih = true
        if (b.puingDi == p) b.puingDi = -1
    }
}

/** Suruh warga di antara [calon] memungut puing di petak [p] bersama-sama. */
internal fun Permainan.suruhPungut(calon: List<Warga>, p: Int): Int {
    var berangkat = 0
    for (w in calon.filter { !it.prajurit }) {
        val t = tempatBerdiri(w, p % peta.lebar, p / peta.lebar, 0, 0) ?: continue
        batalkan(w)
        w.lamaKerja = 0f
        w.bersihkan = p
        tuju(w, t)
        berangkat++
    }
    return berangkat
}

// ---------- mengirim warga ke bangunan ----------

/** Apakah [b] punya pekerjaan untuk warga: dibangun, diperbaiki, atau digarap. */
fun Permainan.butuhPekerja(b: Bangunan) = !b.runtuh && (!b.selesai || b.rusak || b.jenis.panen > 0f)

/** Banyak warga yang sedang ditugaskan di [b]. */
fun Permainan.pekerjaDi(b: Bangunan) = pihak[b.pihak].unit.count { it.proyek === b || it.ladang === b }

internal fun bebas(w: Warga) = w.tugas == null && w.proyek == null && w.ladang == null && w.urusPintu == null && w.bersihkan < 0

/**
 * Warga yang bisa dikirim ke [b], terdekat dulu: yang menganggur, atau (bila [menganggur] false) yang
 * sudah punya tugas di tempat lain.
 */
fun Permainan.calonPekerja(b: Bangunan, menganggur: Boolean): List<Warga> = pihak[b.pihak].unit
    .filter { !it.prajurit && !it.pegawai && it.didalam == null && it.diKapal == null && it.proyek !== b && it.ladang !== b && bebas(it) == menganggur }
    .sortedBy { hypot(b.x + 0.5f - it.x, b.y + 0.5f - it.y) }

/** Kirim seorang warga ke [b]. Yang tidak bisa sampai dilewati, supaya tugas lamanya tidak hilang. */
internal fun Permainan.tempatkan(b: Bangunan, menganggur: Boolean): Boolean {
    if (!butuhPekerja(b)) return false
    for (w in calonPekerja(b, menganggur)) {
        if (!bisaDidatangi(w, b)) continue
        if ((if (!b.selesai || b.rusak) suruhLanjutkan(listOf(w), b) else suruhGarap(listOf(w), b)) > 0) return true
    }
    return false
}

// ---------- mengerahkan warga ke sumber daya ----------

/** Tempat [nomor] mengumpulkan [jenis]: untuk makanan ladang tanpa penggarap dulu, lalu sumber terdekat candinya. */
fun Permainan.sumberKota(nomor: Int, jenis: Sumber): Pair<Int, Int>? {
    val s = pihak[nomor]
    val ladang = if (jenis != Sumber.MAKANAN) emptyList()
    else s.gedung.filter { it.selesai && !it.runtuh && it.jenis.panen > 0f }.sortedBy { hypot(it.x - s.candi.x + 0f, it.y - s.candi.y + 0f) }
    ladang.firstOrNull { b -> s.unit.none { it.ladang === b } }?.let { return it.x to it.y }
    return cariSumber(s, jenis) ?: ladang.firstOrNull()?.let { it.x to it.y }
}

/** Warga yang bisa dikerahkan ke [jenis]: yang menganggur, atau (bila [menganggur] false) yang sedang mengerjakan hal lain. */
fun Permainan.calonPengumpul(nomor: Int, jenis: Sumber, menganggur: Boolean): List<Warga> = pihak[nomor].unit.filter {
    !it.prajurit && !it.pegawai && it.didalam == null && it.diKapal == null && bebas(it) == menganggur && (menganggur || it.tugas != jenis)
}

/**
 * Kerahkan seorang warga ke sumber atau ladang di (x, y). Yang menggarap atau mengumpulkan didahulukan
 * daripada yang sedang membangun; yang tidak bisa sampai dilewati, supaya tugas lamanya tidak hilang.
 */
internal fun Permainan.kerahkan(nomor: Int, x: Int, y: Int, menganggur: Boolean): Boolean {
    val alam = peta.sumberDi(x, y)
    val ladang = if (alam != null) null else bangunanDi(x, y)?.takeIf { it.pihak == nomor && it.selesai && !it.runtuh && it.jenis.panen > 0f }
    val jenis = alam ?: if (ladang != null) Sumber.MAKANAN else return false
    if (peta.ikanDi(x, y)) return false
    val urut = calonPengumpul(nomor, jenis, menganggur)
        .sortedWith(compareBy<Warga> { it.proyek != null }.thenBy { hypot(x + 0.5f - it.x, y + 0.5f - it.y) })
    for (w in urut) {
        if (ladang != null) {
            if (bisaDidatangi(w, ladang) && suruhGarap(listOf(w), ladang) > 0) return true
        } else if ((0..3).any { tempatBerdiri(w, x, y, it, it, berbagi = true) != null } && suruhKumpul(listOf(w), x, y) > 0) return true
    }
    return false
}

// ---------- alun-alun ----------

fun Permainan.alun(nomor: Int): Alun? = pihak[nomor].kerajaan.kode.let { kode -> peta.alun.firstOrNull { it.kode == kode } }

/** Warga baru berjalan ke petak alun-alun yang masih kosong; tengah dan sudutnya ditempati hiasan. */
internal fun Permainan.kumpulDiAlun(w: Warga) {
    val a = alun(w.pihak) ?: return
    val dipakai = pihak[w.pihak].unit.filter { it !== w }
        .mapTo(HashSet()) { o -> o.jalur.lastOrNull()?.let { (x, y) -> floor(y).toInt() * peta.lebar + floor(x).toInt() } ?: petak(o) }
    for (y in a.y until a.y + a.tinggi) for (x in a.x until a.x + a.lebar) {
        val t = y * peta.lebar + x
        val sudut = (x == a.x || x == a.x + a.lebar - 1) && (y == a.y || y == a.y + a.tinggi - 1)
        if (sudut || x == a.x + a.lebar / 2 && y == a.y + a.tinggi / 2 || t in dipakai) continue
        if (pergiKe(w, t)) return
    }
}
