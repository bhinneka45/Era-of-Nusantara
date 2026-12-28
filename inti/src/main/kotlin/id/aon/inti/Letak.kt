package id.aon.inti

import id.aon.inti.Permainan.Companion.JARAK_GUNUNG

/**
 * Ada gunung dalam [JARAK_GUNUNG] petak dari penanda bangunan. Penanda rumah 1 x 3, bangunan
 * lain minimal 3 x 3.
 */
internal fun Permainan.dekatGunung(jenis: JenisBangunan, x: Int, y: Int): Boolean {
    val jx = maxOf(jenis.setengah, 1) + JARAK_GUNUNG
    val jy = maxOf(jenis.setengah, jenis.penandaY) + JARAK_GUNUNG
    return (-jy..jy).any { dy -> (-jx..jx).any { dx -> peta.medan(x + dx, y + dy) == Medan.GUNUNG } }
}

/** Sumur boleh ditimpa bangunan. */
internal fun Permainan.bisaDitimpa(x: Int, y: Int) = peta.bisaDilalui(x, y) || peta.adaSumur(x, y)

internal fun Permainan.alasanBiaya(s: Pihak, jenis: JenisBangunan): String? = when {
    s.zaman < jenis.zaman -> "Perlu Zaman ${jenis.zaman.nama}"
    jenis == JenisBangunan.ISTANA && s.gedung.any { it.jenis == jenis && !it.runtuh } -> "Istana hanya boleh satu"
    gratis(s) -> null
    punya(s, Sumber.KAYU) < jenis.kayu -> "Kayu kurang (perlu ${jenis.kayu})"
    punya(s, Sumber.BATU) < jenis.batu -> "Batu kurang (perlu ${jenis.batu})"
    else -> null
}

internal fun Permainan.suruhBangun(s: Pihak, jenis: JenisBangunan, x: Int, y: Int, regu: List<Warga>): Bangunan? {
    if (jenis == JenisBangunan.CANDI || jenis.dinding || alasanBiaya(s, jenis) != null || !bisaBangun(jenis, x, y, s.nomor)) return null
    if (!gratis(s)) {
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
    daftarkan(b)
    tempati(b)
    // Fondasi pagar dan menara masih bisa dilewati.
    if (!b.jenis.pertahanan || b.selesai) daratanBerubah(b)
}

/** Petak [b] tertutup, dipagari, atau terbuka lagi. */
internal fun Permainan.daratanBerubah(b: Bangunan) {
    daratan.ubah(b.x - b.setengahX, b.y - b.setengahY, b.x + b.setengahX, b.y + b.setengahY)
    if (b.jenis.pesisir) perairan.ubah(b.x - b.setengahX, b.y - b.setengahY, b.x + b.setengahX, b.y + b.setengahY)
}

/** Pagar atau benteng pihak [s] dari titik ke titik, dikerjakan [regu]. */
internal fun Permainan.suruhPagar(s: Pihak, jenis: JenisBangunan, x0: Int, y0: Int, x1: Int, y1: Int, regu: List<Warga>) =
    jenis.dinding && pertahanan.bangun(s, pertahanan.rencana(s, jenis, x0, y0, x1, y1), regu)

internal fun Permainan.alasanTidakBisaGerbang(s: Pihak, b: Bangunan): String? {
    val g = b.jenis.versiGerbang
    return when {
        b.pihak != s.nomor || b.runtuh || !b.selesai || !b.jenis.dinding || b.jenis.gerbang -> "Bukan ruas pagar"
        gratis(s) -> null
        punya(s, Sumber.KAYU) < g.kayu - b.jenis.kayu -> "Kayu kurang (perlu ${g.kayu - b.jenis.kayu})"
        punya(s, Sumber.BATU) < g.batu - b.jenis.batu -> "Batu kurang (perlu ${g.batu - b.jenis.batu})"
        else -> null
    }
}

internal fun Permainan.suruhGerbang(s: Pihak, b: Bangunan): Bangunan? {
    if (alasanTidakBisaGerbang(s, b) != null) return null
    val g = Bangunan(b.jenis.versiGerbang, b.x, b.y, b.pihak)
    if (!gratis(s)) {
        bayar(s, Sumber.KAYU, g.jenis.kayu - b.jenis.kayu)
        bayar(s, Sumber.BATU, g.jenis.batu - b.jenis.batu)
    }
    daftarkan(g)
    g.nyawa = maxOf(1, g.nyawaPenuh * b.nyawa / b.nyawaPenuh)
    gantikan(b)
    jadikan(g)
    catat(Bunyi.BANGUNAN_SELESAI, g.x.toFloat(), g.y.toFloat(), g.pihak)
    return g
}

internal fun Permainan.suruhBongkar(s: Pihak, b: Bangunan): Boolean {
    if (b.pihak != s.nomor || b.runtuh || b.jenis == JenisBangunan.CANDI) return false
    // Yang masih menunggu dilatih di sini dikembalikan biayanya.
    for (l in b.daftarLatih) {
        bayar(s, Sumber.MAKANAN, -l.makanan)
        bayar(s, Sumber.KAYU, -l.kayu)
        bayar(s, Sumber.EMAS, -l.emas)
    }
    val (kayu, batu) = hasilBongkar(b)
    s.stok[Sumber.KAYU.ordinal] += kayu
    s.stok[Sumber.BATU.ordinal] += batu
    b.nyawa = 0
    if (!b.jenis.pertahanan) {
        runtuhkan(b)
        return true
    }
    catat(Bunyi.BANGUN, b.x.toFloat(), b.y.toFloat(), b.pihak)
    singkirkan(b)
    // Tidak meninggalkan puing.
    s.gedung.remove(b)
    return true
}

/** Pagar lama hilang tanpa suara karena penggantinya sudah jadi. */
internal fun Permainan.gantikan(b: Bangunan) {
    b.nyawa = 0
    pertahanan.kosongkan(b)
    pihak[b.pihak].gedung.remove(b)
}

/** Pagar, gerbang, atau menara selesai: petaknya tertutup, kecuali gerbang bagi pemiliknya. */
internal fun Permainan.jadikan(b: Bangunan) {
    pertahanan.sepetak(b)?.let(::gantikan)
    // Tidak ada pohon yang tumbuh menembus pagar.
    val t = b.y * peta.lebar + b.x
    if (peta.medan(b.x, b.y) == Medan.HUTAN) peta.tebang(t)
    peta.bersihkan(t)
    tempati(b)
    daratanBerubah(b)
    alihkanJalur()
}

/** Petak bekas [b] terbuka lagi; fondasi pengganti yang masih ada tetap menempatinya. */
internal fun Permainan.singkirkan(b: Bangunan) {
    pertahanan.kosongkan(b)
    if (b.jenis == JenisBangunan.RUMAH) keluarDariRumah(b)
    peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
    if (b.jenis.pertahanan) pertahanan.sepetak(b)?.let(::tempati)
    daratanBerubah(b)
}

/** Rumah roboh atau dipindahkan: yang tidur di dalamnya keluar hidup-hidup, lalu mencari tempat lain. */
internal fun Permainan.keluarDariRumah(b: Bangunan) {
    val t = kota.pintu(b) ?: return
    val x = t % peta.lebar + 0.5f
    val y = t / peta.lebar + 0.5f
    for (w in pihak[b.pihak].unit) if (w.lelap && !w.pegawai && hypot(w.x - x, w.y - y) < 1.5f) {
        w.lelap = false
        w.pulangTidur = false
        w.meronda = false
        w.singgahan.clear()
    }
    kota.bangunkan(b, x, y)
}
