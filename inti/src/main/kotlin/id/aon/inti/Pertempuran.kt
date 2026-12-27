package id.aon.inti
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

import id.aon.inti.Permainan.Companion.DETIK_KEDIP
import id.aon.inti.Permainan.Companion.AWAL_SERANG
import id.aon.inti.Permainan.Companion.JEDA_KEJAR
import id.aon.inti.Permainan.Companion.JANGKAUAN_LEPAS
import id.aon.inti.Permainan.Companion.JEDA_SERANG
import id.aon.inti.Permainan.Companion.DETIK_AMAN
import id.aon.inti.Permainan.Companion.JANGKAUAN
import id.aon.inti.Permainan.Companion.JARAK_JAGA
import id.aon.inti.Permainan.Companion.JARAK_BANTU
import id.aon.inti.Permainan.Companion.JARAK_KEJAR

// Pertempuran dan bangunan runtuh.

/** Kejar atau pukul sasaran. false bila [w] tidak punya sasaran. */
internal fun Permainan.bertarung(w: Warga, detik: Float): Boolean {
    w.incaran?.let {
        val terlaluJauh = w.pihak == MUSUH && w.prajurit && !w.menyerbu && hypot(it.x - w.posX, it.y - w.posY) > JARAK_KEJAR
        if (it.nyawa <= 0 || it.tidur || terlaluJauh || pencari.nomorDaratan(petak(it)) != pencari.nomorDaratan(petak(w))) {
            w.incaran = null
            w.petakKejar = -1
            w.jalur.clear()
        }
    }
    if (w.incaranGedung?.runtuh == true) {
        w.incaranGedung = null
        w.petakKejar = -1
        w.jalur.clear()
    }
    val u = w.incaran
    val g = if (u == null) w.incaranGedung else null
    if (u == null && g == null) { w.menyerang = false; return false }
    val dekat = if (u != null) {
        // Sekali sudah memukul, jangkauannya sedikit lebih longgar supaya animasinya tidak putus-putus.
        hypot(u.x - w.x, u.y - w.y) <= (if (w.menyerang) JANGKAUAN_LEPAS else JANGKAUAN) ||
            w.jalur.isEmpty() && bersebelahan(w, floor(u.x).toInt(), floor(u.y).toInt(), 0, 0)
    } else bersebelahan(w, g!!)
    if (dekat) {
        w.jalur.clear()
        w.petakKejar = -1
        // Mulai dari ancang-ancang, bukan dari pose menghantam.
        if (!w.menyerang) w.lamaSerang = AWAL_SERANG
        w.menyerang = true
        w.arah = if (u != null) arahKe(u.x - w.x, u.y - w.y) else arahKe(g!!.x + 0.5f - w.x, g.y + 0.5f - w.y)
        w.lamaSerang += detik
        if (w.lamaSerang >= JEDA_SERANG) {
            w.lamaSerang -= JEDA_SERANG
            if (u != null) lukai(u, w) else gempur(g!!, w)
        }
        return true
    }
    w.menyerang = false
    w.lamaSerang = 0f
    w.tunda -= detik
    val x = if (u != null) floor(u.x).toInt() else g!!.x
    val y = if (u != null) floor(u.y).toInt() else g!!.y
    val sasaran = y * peta.lebar + x
    if (w.jalur.isEmpty() || sasaran != w.petakKejar && w.tunda <= 0f) {
        val t = tempatBerdiri(w, x, y, g?.setengahX ?: 0, g?.setengahY ?: 0)
        if (t == null) w.tunda = 0.5f else {
            w.petakKejar = sasaran
            w.tunda = JEDA_KEJAR
            tuju(w, t)
        }
    }
    return true
}

internal fun Permainan.lukai(korban: Warga, penyerang: Warga) {
    if (korban.nyawa <= 0) return
    if (korban.pihak == PEMAIN) peringatkan(korban.x, korban.y)
    catat(Bunyi.PUKUL, korban.x, korban.y, korban.pihak)
    korban.kena = DETIK_KEDIP
    korban.nyawa -= penyerang.daya
    if (korban.nyawa <= 0) {
        korban.jalur.clear()
        gugur.add(Jenazah(korban.x, korban.y, korban.pihak, korban.arah, korban.prajurit))
        catat(Bunyi.GUGUR, korban.x, korban.y, korban.pihak)
        return
    }
    // Balas: lawan selalu; unit pemain hanya bila tidak sedang diperintah mengerjakan hal lain.
    val bebas = !korban.berjalan && (korban.prajurit || korban.tugas == null && korban.proyek == null)
    if (korban.tukang) pihak[korban.pihak].terancam = DETIK_AMAN
    if (korban.incaran == null && !korban.mundur && !korban.tukang && (korban.pihak == MUSUH || korban.pegawai || bebas)) korban.incaran = penyerang
    if (korban.pihak == MUSUH) panggil(korban.x, korban.y, penyerang)
}

internal fun Permainan.gempur(b: Bangunan, penyerang: Warga) {
    if (b.runtuh) return
    if (b.pihak == PEMAIN) peringatkan(b.x.toFloat(), b.y.toFloat())
    catat(Bunyi.PUKUL, b.x.toFloat(), b.y.toFloat(), b.pihak)
    pihak[b.pihak].terancam = DETIK_AMAN
    b.nyawa = maxOf(0, b.nyawa - penyerang.daya)
    if (b.pihak == MUSUH) panggil(b.x + 0.5f, b.y + 0.5f, penyerang)
    if (b.runtuh) runtuhkan(b)
}

internal fun Permainan.runtuhkan(b: Bangunan) {
    peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
    pencari.hitungDaratan()
    b.antrean = 0
    b.sedangDiisi = false
    if (b.jenis == JenisBangunan.RUMAH) keluarDariRumah(b)
    catat(Bunyi.ROBOH, b.x.toFloat(), b.y.toFloat(), b.pihak)
    if (b.jenis == JenisBangunan.CANDI && hasil == null) {
        hasil = 1 - b.pihak
        catat(if (hasil == PEMAIN) Bunyi.MENANG else Bunyi.KALAH, b.x.toFloat(), b.y.toFloat(), PEMAIN)
    }
}

/** Rumah roboh: yang tidur di dalamnya keluar hidup-hidup, lalu mencari tempat lain. */
internal fun Permainan.keluarDariRumah(b: Bangunan) {
    val t = kota.pintu(b) ?: return
    val x = t % peta.lebar + 0.5f
    val y = t / peta.lebar + 0.5f
    for (w in pihak[b.pihak].unit) if (w.tidur && !w.pegawai && hypot(w.x - x, w.y - y) < 1.5f) {
        w.tidur = false
        w.pulangTidur = false
        w.meronda = false
        w.singgahan.clear()
    }
    for (i in insan) if (i.pihak == b.pihak && i.tidur && hypot(i.x - x, i.y - y) < 1.5f) i.tidur = false
}

/** Prajurit lawan di sekitar (x, y) datang membantu. */
internal fun Permainan.panggil(x: Float, y: Float, penyerang: Warga) {
    for (o in dia.unit) if (o.prajurit && o.nyawa > 0 && !o.mundur && o.incaran == null && hypot(o.x - x, o.y - y) <= JARAK_BANTU) {
        o.incaran = penyerang
        o.jalur.clear()
    }
}

/** Prajurit yang menganggur menyerang lawan terdekat; prajurit lawan didahulukan. */
internal fun Permainan.jaga(w: Warga) {
    if (!w.prajurit || w.mundur || w.bertempur || w.tugas != null || w.proyek != null) return
    var pilihan: Warga? = null
    var nilai = Float.MAX_VALUE
    for (o in pihak[1 - w.pihak].unit) {
        val jarak = hypot(o.x - w.x, o.y - w.y)
        if (o.nyawa <= 0 || o.tidur || jarak > JARAK_JAGA) continue
        val n = if (o.prajurit) jarak else jarak + JARAK_JAGA
        if (n < nilai) { nilai = n; pilihan = o }
    }
    w.incaran = pilihan
}

internal fun Permainan.pulang(w: Warga) {
    if (hypot(w.posX - w.x, w.posY - w.y) < 0.8f) {
        w.mundur = false
        return
    }
    val t = floor(w.posY).toInt() * peta.lebar + floor(w.posX).toInt()
    if (pencari.nomorDaratan(t) == pencari.nomorDaratan(petak(w))) tuju(w, t)
}
