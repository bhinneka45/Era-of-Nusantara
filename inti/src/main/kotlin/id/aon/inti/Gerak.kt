package id.aon.inti

import id.aon.inti.Permainan.Companion.LAJU_DI_JALAN
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

// Berjalan: mencari jalan, tempat berdiri, dan melangkah.

internal fun Permainan.petak(w: Warga) = floor(w.y).toInt() * peta.lebar + floor(w.x).toInt()

internal fun Permainan.tuju(w: Warga, t: Int) {
    val awal = petak(w)
    w.jalur.clear()
    // Lewati pusat petak sendiri dulu agar tidak memotong sudut.
    for (p in listOf(awal) + pencari.cari(awal, t, luar = if (w.prajurit) 1f else Jalur.ENGGAN_LUAR_JALAN))
        w.jalur.add(p % peta.lebar + 0.5f to p / peta.lebar + 0.5f)
    // Kecuali itu berarti mundur padahal jalan lurus ke titik berikutnya aman: tanpa ini unit
    // yang sering mencari jalur ulang (mengejar lawan) tampak tersentak-sentak.
    if (w.jalur.size > 1) {
        val (ax, ay) = w.jalur[0]
        val (bx, by) = w.jalur[1]
        if ((ax - w.x) * (bx - w.x) + (ay - w.y) * (by - w.y) < 0f && lurusAman(w.x, w.y, bx, by)) {
            w.jalur.removeFirst()
        }
    }
}

internal fun Permainan.lurusAman(x0: Float, y0: Float, x1: Float, y1: Float): Boolean {
    var lx = floor(x0).toInt()
    var ly = floor(y0).toInt()
    for (i in 1..8) {
        val x = x0 + (x1 - x0) * i / 8f
        val y = y0 + (y1 - y0) * i / 8f
        val px = floor(x).toInt()
        val py = floor(y).toInt()
        if (!peta.tembusPagar(lx, ly, px, py)) return false
        lx = px
        ly = py
        // Sedikit dilebarkan supaya tidak menyerempet sudut petak yang tertutup.
        for (dx in floatArrayOf(-0.15f, 0.15f)) for (dy in floatArrayOf(-0.15f, 0.15f)) {
            if (!peta.bisaDilalui(floor(x + dx).toInt(), floor(y + dy).toInt())) return false
        }
    }
    return true
}

/**
 * Petak kosong di sekeliling persegi panjang berpusat (x, y) berjari [rx], [ry] yang bisa
 * dicapai [w], terdekat dulu.
 */
internal fun Permainan.tempatBerdiri(
    w: Warga, x: Int, y: Int, rx: Int, ry: Int, tambahan: (Int, Int) -> Float = { _, _ -> 0f },
): Int? {
    val nomor = pencari.nomorDaratan(petak(w))
    val dipakai = HashSet<Int>()
    for (daftar in arrayOf(saya.unit, dia.unit)) for (o in daftar) if (o !== w) {
        val t = o.jalur.lastOrNull()
        dipakai.add(if (t == null) petak(o) else t.second.toInt() * peta.lebar + t.first.toInt())
    }
    var terbaik: Int? = null
    var nilai = Float.MAX_VALUE
    for (dy in -ry - 1..ry + 1) for (dx in -rx - 1..rx + 1) {
        if (abs(dx) <= rx && abs(dy) <= ry || !peta.bisaDilalui(x + dx, y + dy)) continue
        val t = (y + dy) * peta.lebar + x + dx
        if (pencari.nomorDaratan(t) != nomor || t in dipakai) continue
        val jarak = hypot(x + dx + 0.5f - w.x, y + dy + 0.5f - w.y) + tambahan(dx, dy)
        if (jarak < nilai) { nilai = jarak; terbaik = t }
    }
    return terbaik
}

internal fun Permainan.bersebelahan(w: Warga, x: Int, y: Int, rx: Int, ry: Int) =
    abs(floor(w.x).toInt() - x) <= rx + 1 && abs(floor(w.y).toInt() - y) <= ry + 1

internal fun Permainan.bersebelahan(w: Warga, b: Bangunan) = bersebelahan(w, b.x, b.y, b.setengahX, b.setengahY)

internal fun Permainan.arahKe(dx: Float, dy: Float) = (kotlin.math.atan2(dy, dx) / (Math.PI / 4)).roundToInt().mod(8)

/** Tidak ada unit di petak itu dan sekelilingnya, supaya tidak ada yang terkurung. */
internal fun Permainan.tanpaUnit(x: Int, y: Int): Boolean {
    fun dekat(w: Warga) = abs(floor(w.x).toInt() - x) <= 1 && abs(floor(w.y).toInt() - y) <= 1
    return pihak.all { it.unit.none(::dekat) }
}

internal fun Permainan.maju(w: Warga, detik: Float) {
    if (w.nyawa <= 0) return
    if (w.kena > 0f) w.kena = maxOf(0f, w.kena - detik)
    if (!bertarung(w, detik)) {
        if (w.jalur.isEmpty()) {
            kerjakan(w, detik)
            jaga(w)
            if (w.pihak == MUSUH && w.prajurit && !w.menyerbu && !w.bertempur) pulang(w)
        }
    }
    if (w.jalur.isNotEmpty()) { w.bekerja = false; w.membangun = false }
    val dari = petak(w)
    var sisa = detik * laju(w)
    while (sisa > 0f && w.jalur.isNotEmpty()) {
        val (tx, ty) = w.jalur.first()
        val jarak = hypot(tx - w.x, ty - w.y)
        if (jarak > 0.001f) {
            w.arah = arahKe(tx - w.x, ty - w.y)
            w.tempuh += minOf(jarak, sisa)
        }
        if (jarak <= sisa) {
            w.x = tx; w.y = ty
            w.jalur.removeFirst()
            sisa -= jarak
        } else {
            w.x += (tx - w.x) / jarak * sisa
            w.y += (ty - w.y) / jarak * sisa
            sisa = 0f
        }
    }
    lewatPintu(w, dari)
}

/** Hanya untuk uji. */
internal fun Permainan.hantam(b: Bangunan, penyerang: Warga) = gempur(b, penyerang)

/** Hanya untuk uji. */
internal fun Permainan.tambah(w: Warga) {
    pihak[w.pihak].unit.add(w)
}

/** Petak per detik: di jalan kecepatan jalan kaki biasa, di tanah dan rumput lebih pelan. */
// Di sungai orang berenang, kecuali di atas jembatan.
internal fun Permainan.laju(w: Warga) = if (peta.jalanTanah[petak(w)]) LAJU_DI_JALAN
else LAJU_DI_JALAN / Jalur.LAJU_JALAN * when (peta.medan(w.x.toInt(), w.y.toInt())) {
    Medan.SUNGAI -> 0.45f
    Medan.HUTAN -> 0.7f
    else -> 1f
}
