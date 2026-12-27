package id.aon.inti
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

import id.aon.inti.Permainan.Companion.JARAK_GIRING

// Pintu kandang dan kawanan ternak.

/** [otomatis] = pergantian hari; tidak mengganggu warga yang sedang disuruh berjalan. */
internal fun Permainan.kirimKePintu(b: Bangunan, k: Kawanan, otomatis: Boolean): Boolean {
    val tujuan = b.y * peta.lebar + b.x + b.setengahX + 1
    val daratan = pencari.nomorDaratan(tujuan)
    val regu = pihak[b.pihak].unit
    val calon = regu
        .filter { !it.prajurit && !it.pegawai && it.proyek == null && !it.bertempur &&
            (!otomatis || !it.tidur && it.urusPintu == null && !(it.tugas == null && it.berjalan && !it.meronda)) && pencari.nomorDaratan(petak(it)) == daratan }
        .sortedWith(
            compareBy<Warga>({ it.baru }, { if (it.ladang === b) 0 else if (it.tugas == null) 1 else 2 })
                .thenBy { hypot(it.x - b.x, it.y - b.y) },
        )
    val w = regu.firstOrNull { it.urusPintu === b } ?: calon.firstOrNull() ?: return false
    if (!otomatis) w.bangunkan()
    // Peronda yang dipanggil menggiring meletakkan obornya dulu.
    w.meronda = false
    w.pulangTidur = false
    w.singgahan.clear()
    w.baru = false
    w.urusPintu = b
    w.inginBuka = k.pintu != Pintu.TERBUKA
    w.bekerja = false
    w.membangun = false
    // Membuka: ke pintu dulu. Memasukkan ternak: langsung ke hewannya.
    if (w.inginBuka || k.semuaDiDalam) tuju(w, tujuan) else w.jalur.clear()
    return true
}

/** Di depan pintu: membukanya. Untuk menutup: menggiring semua hewan masuk dulu. */
internal fun Permainan.urusPintuKandang(w: Warga) {
    val b = w.urusPintu!!
    val k = b.kawanan
    if (k == null || b.runtuh) {
        w.urusPintu = null
        return
    }
    w.bekerja = false
    w.membangun = false
    val diPintu = hypot(w.x - (b.x + b.setengahX + 1.5f), w.y - (b.y + 0.5f)) <= 1.2f
    if (w.inginBuka) {
        w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
        if (diPintu) k.buka()
        w.urusPintu = null
        return
    }
    k.tutup()
    if (!k.semuaDiDalam) return giringTernak(w, b, k)
    if (!diPintu) {
        tuju(w, b.y * peta.lebar + b.x + b.setengahX + 1)
        if (w.jalur.isEmpty()) w.urusPintu = null
        return
    }
    w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
    if (k.pintu == Pintu.TERTUTUP || k.rapatkan()) w.urusPintu = null
}

/** Datangi seekor hewan di luar, suruh pulang, lalu ikuti di belakangnya sampai masuk. */
internal fun Permainan.giringTernak(w: Warga, b: Bangunan, k: Kawanan) {
    val cx = b.x + 0.5f
    val cy = b.y + 0.5f
    val digiring = k.ekor.firstOrNull { it.diLuar && it.pulang }
    val h = digiring ?: k.ekor.filter { it.diLuar }.minByOrNull { hypot(cx + it.dx - w.x, cy + it.dy - w.y) } ?: return
    val hx = cx + h.dx
    val hy = cy + h.dy
    w.arah = arahKe(hx - w.x, hy - w.y)
    if (digiring == null) {
        if (hypot(hx - w.x, hy - w.y) <= JARAK_GIRING || !dekati(w, b, hx, hy)) k.giring(h)
        return
    }
    // Di belakang hewan: di sisi yang menjauhi kandang.
    val jauh = hypot(h.dx, h.dy).coerceAtLeast(0.1f)
    val bx = hx + h.dx / jauh * 0.9f
    val by = hy + h.dy / jauh * 0.9f
    if (hypot(bx - w.x, by - w.y) > 0.8f) dekati(w, b, bx, by)
}

/** Berjalan ke petak di luar kandang [b] yang paling dekat dengan (x, y). false bila sudah sedekat mungkin. */
internal fun Permainan.dekati(w: Warga, b: Bangunan, x: Float, y: Float): Boolean {
    val nomor = pencari.nomorDaratan(petak(w))
    var terbaik = petak(w)
    var nilai = hypot(x - w.x, y - w.y)
    for (dy in -1..1) for (dx in -1..1) {
        val tx = floor(x).toInt() + dx
        val ty = floor(y).toInt() + dy
        if (!peta.bisaDilalui(tx, ty) || abs(tx - b.x) <= b.setengahX && abs(ty - b.y) <= b.setengahY) continue
        val t = ty * peta.lebar + tx
        val n = hypot(tx + 0.5f - x, ty + 0.5f - y)
        if (n < nilai && pencari.nomorDaratan(t) == nomor) { nilai = n; terbaik = t }
    }
    if (terbaik == petak(w)) return false
    tuju(w, terbaik)
    return w.jalur.isNotEmpty()
}

/**
 * Warga yang keluar dari kandang kadang meninggalkan pintunya terbuka, kadang menutupnya.
 * Ia tidak menunggu hewan yang masih di luar. Malam hari pintu selalu dirapatkan bila bisa.
 */

internal fun Permainan.lewatPintu(w: Warga, dari: Int) {
    if (w.prajurit || w.urusPintu != null || dari == petak(w)) return
    val b = pihak[w.pihak].gedung.firstOrNull {
        it.kawanan != null && !it.runtuh &&
            abs(dari % peta.lebar - it.x) <= it.setengahX && abs(dari / peta.lebar - it.y) <= it.setengahY &&
            !diDalam(w, it)
    } ?: return
    val k = b.kawanan!!
    if (!malam && acakPintu.nextInt(4) > 0) k.buka() else k.rapatkan()
}

/**
 * Pagi: pintu dibuka bila belum ada yang membukanya hari itu. Malam: seorang warga datang
 * menggiring hewan masuk. Hanya sekali tiap paruh hari, supaya perintah pemain tidak dibatalkan.
 */

internal fun Permainan.jagaKandang(b: Bangunan, k: Kawanan, detik: Float) {
    k.tunda -= detik
    if (!malam && k.pintu != Pintu.TERTUTUP) k.hariBuka = hari
    val perlu = if (malam) k.pintu != Pintu.TERTUTUP else k.pintu == Pintu.TERTUTUP && k.hariBuka != hari
    // Perintah pemain dihormati sampai paruh hari berikutnya; lawan boleh disuruh ulang.
    val sudah = b.pihak == PEMAIN && k.fasePerintah == fase
    if (!perlu || k.tunda > 0f || sudah || pihak[b.pihak].unit.any { it.urusPintu === b }) return
    k.tunda = 3f
    if (kirimKePintu(b, k, true)) k.fasePerintah = fase
}

/**
 * Pintu kandang tampak terbuka bila memang dibuka, atau pada siang hari saat penggembalanya
 * (warga yang menggarap atau mengurus pintu kandang itu) sedang lewat. Malam hari tetap
 * tertutup walau dimasuki warga. Kebun (tanpa hewan) terbuka siang hari.
 */

internal fun Permainan.majukanKawanan(detik: Float) {
    for (s in pihak) for (b in s.gedung) {
        val jenis = b.jenis.ternak ?: continue
        if (!b.selesai || b.runtuh || b.kosong) { b.kawanan = null; continue }
        val k = b.kawanan ?: Kawanan(jenis, b.x * 31 + b.y).also { b.kawanan = it }
        // Yang hendak menutup disuruh pergi sebelum selesai: pintunya tertinggal terbuka.
        if (k.pintu == Pintu.PULANG && s.unit.none { it.urusPintu === b }) k.buka()
        jagaKandang(b, k, detik)
        k.malam = malam
        k.ditunggu = s.unit.any { it.urusPintu === b && !it.inginBuka }
        k.perbarui(detik) { x0, y0, x1, y1 -> bebasTernak(b, x0, y0, x1, y1) }
    }
}

/** Hewan lepas tidak menembus air, gunung, bangunan, atau pagar mana pun. */
internal fun Permainan.bebasTernak(b: Bangunan, x0: Float, y0: Float, x1: Float, y1: Float): Boolean {
    var lx = floor(b.x + 0.5f + x0).toInt()
    var ly = floor(b.y + 0.5f + y0).toInt()
    val n = (hypot(x1 - x0, y1 - y0) * 4).toInt() + 1
    for (i in 1..n) {
        val px = floor(b.x + 0.5f + x0 + (x1 - x0) * i / n).toInt()
        val py = floor(b.y + 0.5f + y0 + (y1 - y0) * i / n).toInt()
        if (abs(px - b.x) <= b.setengahX && abs(py - b.y) <= b.setengahY) return false
        if (!peta.bisaDilalui(px, py) || !peta.tembusPagar(lx, ly, px, py)) return false
        lx = px; ly = py
    }
    return true
}
