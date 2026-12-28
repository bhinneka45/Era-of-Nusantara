package id.aon.inti

import id.aon.inti.Permainan.Companion.JARAK_GUNUNG
import kotlin.math.abs
import kotlin.math.floor

// Letak bangunan: syarat tapak, pendirian, dan jalur yang terhalang.

/** Tempat untuk komputer, yang menata kotanya longgar. */
internal fun Permainan.bisaBangunLonggar(jenis: JenisBangunan, x: Int, y: Int): Boolean =
    muat(jenis, x, y, jenis.setengah, jenis.setengah, rapat = false)

/**
 * Benar bila ada gunung dalam [JARAK_GUNUNG] petak dari penanda bangunan. Penanda rumah
 * 1 x 3, bangunan lain minimal 3 x 3.
 */
internal fun Permainan.dekatGunung(jenis: JenisBangunan, x: Int, y: Int, sx: Int, sy: Int): Boolean {
    val jx = maxOf(sx, 1) + JARAK_GUNUNG
    val jy = maxOf(sy, jenis.penandaY) + JARAK_GUNUNG
    return (-jy..jy).any { dy -> (-jx..jx).any { dx -> peta.medan(x + dx, y + dy) == Medan.GUNUNG } }
}

/** Apakah tapak selebar (2 [sx] + 1) x (2 [sy] + 1) bisa ditempati; rumah awal tapaknya melebar. */
internal fun Permainan.muat(
    jenis: JenisBangunan, x: Int, y: Int, sx: Int, sy: Int, rapat: Boolean, diabaikan: Bangunan? = null,
): Boolean {
    val r = jenis.setengah
    // Tapak bangunan yang sedang dipindahkan dianggap sudah kosong.
    fun bekas(tx: Int, ty: Int) = diabaikan?.menempati(tx, ty) == true
    for (dy in -sy..sy) for (dx in -sx..sx) {
        val tx = x + dx
        val ty = y + dy
        if (peta.adaBangunan(tx, ty) && !bekas(tx, ty) || peta.diAlun(tx, ty)) return false
        val m = peta.medan(tx, ty)
        // Petak hutan yang tidak berpohon cuma semak rendah: dianggap tanah kosong.
        val kosong = m == Medan.DATARAN || m == Medan.PANTAI || m == Medan.HUTAN && !peta.adaPohon(tx, ty)
        if (!kosong || !peta.bisaDilalui(tx, ty) && !bekas(tx, ty)) return false
    }
    if (dekatGunung(jenis, x, y, sx, sy)) return false
    // Jarak milik pemain sama untuk semua jenis: ujung penanda searah x boleh bersentuhan, dan
    // antarderet (searah y) disisakan 1 petak sebagai gang.
    val hx = maxOf(sx, 1)
    val hy = maxOf(sy, jenis.penandaY)
    for (p in pihak) for (g in p.gedung) {
        if (g.runtuh || g === diabaikan) continue
        // Komputer menata kotanya lebih longgar.
        val dekat = if (rapat) abs(g.x - x) < hx + maxOf(g.setengahX, 1) + 1 &&
            abs(g.y - y) < hy + maxOf(g.setengahY, g.jenis.penandaY) + 2
        else maxOf(abs(g.x - x), abs(g.y - y)) < if (r == 0 && g.setengahX == 0) 2 else 3
        if (dekat) return false
        // Pintu tetangga, dan pintu bangunan yang baru, tidak boleh tertutup.
        if (rapat && (abs(g.x + g.setengahX + 1 - x) <= sx && abs(g.y - y) <= sy ||
                abs(x + sx + 1 - g.x) <= g.setengahX && abs(y - g.y) <= g.setengahY)) return false
        if (g.jenis.berpagar && abs(g.x + g.setengahX + 1 - x) <= r && abs(g.y - y) <= r) return false
    }
    // Pintu pagar harus menghadap petak yang bisa dilalui.
    if (jenis.berpagar && !peta.bisaDilalui(x + r + 1, y) && !bekas(x + r + 1, y)) return false
    fun menempati(w: Warga) = abs(floor(w.x).toInt() - x) <= r && abs(floor(w.y).toInt() - y) <= r
    return pihak.all { it.unit.none(::menempati) }
}

internal fun Permainan.suruhBangun(s: Pihak, jenis: JenisBangunan, x: Int, y: Int, regu: List<Warga>): Bangunan? {
    if (jenis == JenisBangunan.CANDI || alasanBiaya(s, jenis) != null ||
        !muat(jenis, x, y, jenis.setengah, jenis.setengah, rapat = s === saya)
    ) return null
    if (s !== saya || !bangunGratis) {
        bayar(s, Sumber.KAYU, jenis.kayu)
        bayar(s, Sumber.BATU, jenis.batu)
    }
    val b = Bangunan(jenis, x, y, s.nomor).also { it.kemajuan = 0f }
    dirikan(b)
    alihkanJalur()
    suruhLanjutkan(regu, b)
    return b
}

internal fun Permainan.dirikan(b: Bangunan) {
    pihak[b.pihak].gedung.add(b)
    tempati(b)
    pencari.hitungDaratan()
}

internal fun Permainan.tempati(b: Bangunan) {
    for (dy in -b.setengahY..b.setengahY) for (dx in -b.setengahX..b.setengahX) peta.bersihkanSemak(b.x + dx, b.y + dy)
    if (b.jenis.panen > 0f) {
        peta.tandaiLahan(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
        if (b.jenis.berpagar) {
            peta.sisakanPintu(b.x, b.y, b.jenis.setengah)
            // Selama masih dibangun pagarnya belum ada.
            if (b.selesai) peta.pagari(b.x, b.y, b.jenis.setengah, b.jenis.setengah)
        }
    } else if (b.jenis == JenisBangunan.PASAR) peta.tandaiLahan(b.x, b.y, b.setengahX, b.setengahY) // bisa dimasuki
    else peta.tutup(b.x, b.y, b.setengahX, b.setengahY)
}

/** Jalur yang kini terhalang bangunan baru dicari ulang. */
internal fun Permainan.alihkanJalur() {
    for (w in saya.unit + dia.unit) {
        var lx = floor(w.x).toInt()
        var ly = floor(w.y).toInt()
        val aman = w.jalur.all { (x, y) ->
            val boleh = peta.bisaDilalui(x.toInt(), y.toInt()) && peta.tembusPagar(lx, ly, x.toInt(), y.toInt())
            lx = x.toInt(); ly = y.toInt()
            boleh
        }
        if (aman) continue
        val (x, y) = w.jalur.last()
        val t = pencari.tujuanSekitar(x.toInt(), y.toInt(), pencari.nomorDaratan(petak(w)), 1).firstOrNull()
        if (t == null) w.jalur.clear() else tuju(w, t)
    }
}

internal fun Permainan.geser(b: Bangunan, x: Int, y: Int) {
    b.x = x
    b.y = y
    b.gambar?.let { peta.geserBenda(it, x, y) }
}
