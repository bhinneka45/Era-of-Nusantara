package id.aon.inti

import id.aon.inti.Permainan.Companion.DETIK_TARUH
import id.aon.inti.Permainan.Companion.JARI_RONDA

/** Antar muatan ke candi atau lumbung. false bila sudah disetor atau tidak bisa dicapai. */
internal fun Permainan.setorMalam(w: Warga, detik: Float): Boolean {
    val d = w.depot
    if (!w.mengantar || d == null || d.runtuh || !bersebelahan(w, d)) {
        val tugas = w.tugas
        antar(w)
        w.tugas = tugas
        if (w.jalur.isNotEmpty()) return true
        w.mengantar = false
        return false
    }
    w.arah = arahKe(d.x + 0.5f - w.x, d.y + 0.5f - w.y)
    w.lamaTaruh += detik
    if (w.lamaTaruh < DETIK_TARUH) return true
    w.lamaTaruh = 0f
    setor(w)
    w.muatan = 0
    w.jenisMuatan = null
    w.mengantar = false
    return false
}

/** Berkeliling di sekitar rumah sambil menyalakan obor, pulang, lalu tidur. */
internal fun Permainan.ronda(w: Warga) {
    if (w.tidur) return
    // Sudah ada istana: obor urusan pegawai, warga langsung pulang.
    if (pihak[w.pihak].istana != null) return pulangKeRumah(w)
    val rumah = kota.rumah(pihak[w.pihak])
    val milik = rumah[pihak[w.pihak].unit.indexOf(w).coerceAtLeast(0) % rumah.size]
    val daratan = daratan(w)
    fun petakDi(x: Float, y: Float) = y.toInt() * peta.lebar + x.toInt()
    if (!w.meronda) {
        w.meronda = true
        w.bekerja = false
        w.membangun = false
        w.lamaTaruh = 0f
        val dekat = kota.oborMilik(pihak[w.pihak])
            .filter { !it.nyala && !it.dipesan && hypot(it.x - milik.x, it.y - milik.y) < JARI_RONDA }
            .sortedBy { hypot(it.x - milik.x, it.y - milik.y) }
            .take(3)
        dekat.forEach { it.dipesan = true }
        w.singgahan.addAll(dekat.map { petakDi(it.x, it.y) })
        // Kurang dari tiga obor: sisanya berjalan-jalan di sekitar rumah.
        val acak = Acak(w.pihak * 997 + pihak[w.pihak].unit.indexOf(w) * 31 + hari)
        var coba = 0
        while (w.singgahan.size < 3 && coba++ < 24) {
            val x = milik.x + acak.nextInt(-4, 5)
            val y = milik.y + acak.nextInt(-4, 5)
            if (peta.bisaDilalui(x, y)) w.singgahan.add(y * peta.lebar + x)
        }
    }
    while (w.singgahan.isNotEmpty()) {
        val t = w.singgahan.removeFirst()
        if (t != petak(w) && pencari[w.pihak].nomorDaratan(t) == daratan) return tuju(w, t)
    }
    val t = kota.pintu(milik)
    if (!w.pulangTidur && t != null && t != petak(w) && pencari[w.pihak].nomorDaratan(t) == daratan) {
        w.pulangTidur = true
        tuju(w, t)
        return
    }
    if (ngobrolDulu(w)) return
    w.lelap = true
    w.meronda = false
}

internal fun Permainan.pulangKeRumah(w: Warga) {
    val rumah = kota.rumah(pihak[w.pihak])
    val t = kota.pintu(rumah[pihak[w.pihak].unit.indexOf(w).coerceAtLeast(0) % rumah.size])
    w.meronda = false
    w.bekerja = false
    w.membangun = false
    w.lamaTaruh = 0f
    w.singgahan.clear()
    if (!w.pulangTidur && t != null && t != petak(w) && pencari[w.pihak].nomorDaratan(t) == daratan(w)) {
        w.pulangTidur = true
        tuju(w, t)
        return
    }
    if (ngobrolDulu(w)) return
    w.lelap = true
}
