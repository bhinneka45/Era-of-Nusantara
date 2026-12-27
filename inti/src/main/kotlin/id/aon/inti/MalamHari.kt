package id.aon.inti
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

import id.aon.inti.Permainan.Companion.DETIK_TARUH
import id.aon.inti.Permainan.Companion.DETIK_SIANG
import id.aon.inti.Permainan.Companion.DETIK_NGOBROL_MALAM
import id.aon.inti.Permainan.Companion.JARI_TUNGGU_TEMAN
import id.aon.inti.Permainan.Companion.JARI_RONDA

// Malam hari: setor muatan, ronda, pulang, tidur.

internal fun Permainan.usaiBekerja(w: Warga) =
    !w.prajurit && !w.pegawai && !w.baru && !w.bertempur && malam && w.begadang != hari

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
    w.jenisMuatan?.let { pihak[w.pihak].stok[it.ordinal] += w.muatan }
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
    val daratan = pencari.nomorDaratan(petak(w))
    fun petakDi(x: Float, y: Float) = y.toInt() * peta.lebar + x.toInt()
    if (!w.meronda) {
        w.meronda = true
        w.bekerja = false
        w.membangun = false
        w.lamaTaruh = 0f
        val dekat = kota.obor
            .filter { it.pihak == w.pihak && !it.nyala && !it.dipesan && hypot(it.x - milik.x, it.y - milik.y) < JARI_RONDA }
            .sortedBy { hypot(it.x - milik.x, it.y - milik.y) }
            .take(3)
        dekat.forEach { it.dipesan = true }
        w.singgahan.addAll(dekat.map { petakDi(it.x, it.y) })
        // Kurang dari tiga obor: sisanya berjalan-jalan di sekitar rumah.
        val acak = kotlin.random.Random(w.pihak * 997 + pihak[w.pihak].unit.indexOf(w) * 31 + hari)
        var coba = 0
        while (w.singgahan.size < 3 && coba++ < 24) {
            val x = milik.x + acak.nextInt(-4, 5)
            val y = milik.y + acak.nextInt(-4, 5)
            if (peta.bisaDilalui(x, y)) w.singgahan.add(y * peta.lebar + x)
        }
    }
    while (w.singgahan.isNotEmpty()) {
        val t = w.singgahan.removeFirst()
        if (t != petak(w) && pencari.nomorDaratan(t) == daratan) return tuju(w, t)
    }
    val t = kota.pintu(milik)
    if (!w.pulangTidur && t != null && t != petak(w) && pencari.nomorDaratan(t) == daratan) {
        w.pulangTidur = true
        tuju(w, t)
        return
    }
    tidurkan(w)
}

internal fun Permainan.pulangKeRumah(w: Warga) {
    val rumah = kota.rumah(pihak[w.pihak])
    val t = kota.pintu(rumah[pihak[w.pihak].unit.indexOf(w).coerceAtLeast(0) % rumah.size])
    w.meronda = false
    w.bekerja = false
    w.membangun = false
    w.lamaTaruh = 0f
    w.singgahan.clear()
    if (!w.pulangTidur && t != null && t != petak(w) && pencari.nomorDaratan(t) == pencari.nomorDaratan(petak(w))) {
        w.pulangTidur = true
        tuju(w, t)
        return
    }
    tidurkan(w)
}

/** Sampai di rumah: mengobrol sebentar bila ada teman di dekatnya, baru tidur. */
internal fun Permainan.tidurkan(w: Warga) {
    if (w.pihak == PEMAIN && !w.prajurit) {
        if (w.mulaiNgobrol < 0f || waktu - w.mulaiNgobrol > DETIK_SIANG) w.mulaiNgobrol = waktu
        fun lain(jarak: Float) = saya.unit.firstOrNull {
            it !== w && !it.pegawai && !it.prajurit && !it.tidur && hypot(it.x - w.x, it.y - w.y) < jarak
        }
        // Menunggu sebentar bila masih ada yang berjalan pulang; mengobrol bila sudah berdekatan.
        if (waktu - w.mulaiNgobrol < DETIK_NGOBROL_MALAM && lain(JARI_TUNGGU_TEMAN) != null) {
            val teman = lain(2f)
            w.mengobrol = true
            if (teman != null) w.arah = arahKe(teman.x - w.x, teman.y - w.y)
            // Tetap terhitung meronda supaya tidak kembali bekerja.
            w.meronda = true
            return
        }
    }
    w.mengobrol = false
    w.tidur = true
    w.meronda = false
}

/**
 * Yang sedang tampak mengobrol: perempuan dan anak, warga sepulang kerja, serta pegawai atau
 * tukang yang berdiri di dekat mereka. Untuk digambar.
 */
