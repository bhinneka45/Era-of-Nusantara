package id.aon.inti

import kotlin.math.floor

/* Pekerjaan pegawai dan tukang istana selain pajak, sumur, dan jalan: obor, ternak, puing, sumur kotor, dan sapu. */

/** Menjelang malam pegawai dan tukang ikut menghalau ternak yang masih di luar kandang. */
internal fun Permainan.bantuGiring(s: Pihak, w: Warga): Boolean {
    for (b in s.gedung) {
        val k = b.kawanan ?: continue
        if (b.runtuh || k.pintu != Pintu.PULANG) continue
        val cx = b.x + 0.5f
        val cy = b.y + 0.5f
        val h = k.ekor.filter { it.diLuar && !it.pulang }.minByOrNull { hypot(cx + it.dx - w.x, cy + it.dy - w.y) } ?: continue
        val hx = cx + h.dx
        val hy = cy + h.dy
        if (hypot(hx - w.x, hy - w.y) > JARAK_BANTU_GIRING) continue
        w.lelap = false
        w.bekerja = false
        w.membangun = false
        w.menyapu = false
        w.arah = arahKe(hx - w.x, hy - w.y)
        if (hypot(hx - w.x, hy - w.y) <= Permainan.JARAK_GIRING || !dekati(w, b, hx, hy)) k.giring(h)
        return true
    }
    return false
}

/** Berjalan ke obor terdekat yang belum menyala dan belum didatangi orang lain. */
internal fun Permainan.datangiObor(s: Pihak, w: Warga): Boolean {
    val gelap = kota.oborMilik(s).filter { !it.nyala && !it.dipesan }.sortedBy { hypot(it.x - w.x, it.y - w.y) }
    for (o in gelap) {
        o.dipesan = true
        if (pergiKe(w, floor(o.y).toInt() * peta.lebar + floor(o.x).toInt())) return true
    }
    return false
}

/** Tukang memungut puing bangunan kerajaannya sendiri tanpa disuruh. */
internal fun Permainan.pungutPuingSendiri(s: Pihak, w: Warga, detik: Float): Boolean {
    val puing = puingMilik(s)
    if (puing.isEmpty()) return false
    for (p in puing.sortedBy { hypot(it % peta.lebar + 0.5f - w.x, it / peta.lebar + 0.5f - w.y) }) {
        if (s.unit.any { it !== w && it.bersihkan == p }) continue
        if (!datangiPetak(w, p)) continue
        if (w.bersihkan != p) { w.bersihkan = p; w.lamaKerja = 0f }
        if (w.jalur.isNotEmpty()) return true
        if (kerjaTukang(w, p, detik, Permainan.DETIK_BERSIH_PUING)) {
            bersihkanPuing(p)
            w.bersihkan = -1
        }
        return true
    }
    return false
}

/** Tukang menguras sumur kotor yang terdekat. */
internal fun Permainan.kurasSumur(s: Pihak, w: Warga, detik: Float): Boolean {
    val lama = w.bersihSumur?.takeIf { it.kotor && it in kota.sumur }
    val u = lama ?: kota.sumur.filter { u -> u.pihak == s.nomor && u.kotor && s.unit.none { it !== w && it.bersihSumur === u } }
        .minByOrNull { hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) }
    w.bersihSumur = null
    if (u == null || !datangiPetak(w, u.y * peta.lebar + u.x)) return false
    if (u !== lama) w.lamaKerja = 0f
    w.bersihSumur = u
    if (w.jalur.isNotEmpty()) return true
    w.menyapu = true
    w.arah = arahKe(u.x + 0.5f - w.x, u.y + 0.5f - w.y)
    w.lamaKerja += detik
    if (w.lamaKerja >= Permainan.DETIK_KURAS) {
        u.lamaKotor = 0f
        w.bersihSumur = null
        w.lamaKerja = 0f
    }
    return true
}

/** Sudah di sebelah petak [p], atau berangkat ke sana. */
private fun Permainan.datangiPetak(w: Warga, p: Int): Boolean {
    val x = p % peta.lebar
    val y = p / peta.lebar
    if (bersebelahan(w, x, y, 0, 0)) return true
    val t = tempatBerdiri(w, x, y, 0, 0) ?: return false
    return pergiKe(w, t)
}

/** true bila pekerjaan di petak [p] sudah genap [lama] detik. */
private fun Permainan.kerjaTukang(w: Warga, p: Int, detik: Float, lama: Float): Boolean {
    w.membangun = true
    w.arah = arahKe(p % peta.lebar + 0.5f - w.x, p / peta.lebar + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik
    ketukan(w, tadi, Permainan.SELANG_PALU, Bunyi.BANGUN)
    if (w.lamaKerja < lama) return false
    w.lamaKerja = 0f
    return true
}

/** Tukang yang senggang menyapu alun-alun petak demi petak. */
internal fun Permainan.sapuAlun(s: Pihak, w: Warga, detik: Float): Boolean {
    val a = alun(s.nomor) ?: return false
    if (a.berisi(floor(w.x).toInt(), floor(w.y).toInt()) && w.lamaSapu < Permainan.DETIK_SAPU) {
        w.menyapu = true
        w.lamaSapu += detik
        return true
    }
    w.lamaSapu = 0f
    repeat(6) {
        val x = a.x + acakPintu.nextInt(a.lebar)
        val y = a.y + acakPintu.nextInt(a.tinggi)
        if (pergiKe(w, y * peta.lebar + x)) return true
    }
    return false
}

/** Berjalan masuk ke antara lapak pasar. */
internal fun Permainan.keLorong(s: Pihak, w: Warga): Boolean {
    val (x, y) = kota.titikPasar(s) ?: return false
    if (!pergiKe(w, floor(y).toInt() * peta.lebar + floor(x).toInt())) return false
    w.jalur.add(x to y)
    return true
}

private const val JARAK_BANTU_GIRING = 14f
