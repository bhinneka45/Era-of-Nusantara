package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import id.aon.inti.Permainan.Companion.JARAK_JAGA
import id.aon.inti.Permainan.Companion.JARI_MENEPI

internal fun Permainan.hentikan(w: Warga) {
    w.jalur.clear()
    w.lepasIncaran()
    w.tujuanSergap = -1
    w.meronda = false
    w.pulangTidur = false
    w.singgahan.clear()
    w.bekerja = false
    w.membangun = false
    w.lamaTaruh = 0f
}

internal fun Permainan.tanpaTugas(w: Warga) = diam(w)

/** Bisakah [w] berjalan sampai ke petak (x, y). */
internal fun Permainan.bisaKe(w: Warga, x: Int, y: Int) =
    peta.bisaDilalui(x, y, w.pihak) && pencari[w.pihak].nomorDaratan(y * peta.lebar + x) == daratan(w)

internal fun Permainan.tempati(b: Bangunan) {
    for (dy in -b.setengahY..b.setengahY) for (dx in -b.setengahX..b.setengahX) peta.bersihkanSemak(b.x + dx, b.y + dy)
    if (b.jenis.pertahanan) {
        // Selama pagar lamanya masih berdiri, fondasi penggantinya tidak membuka apa pun.
        if (!b.selesai && pertahanan.sepetak(b)?.selesai == true) return
        peta.pasangPertahanan(b.x, b.y, b.selesai && !b.jenis.gerbang, if (!b.jenis.gerbang) 0 else if (b.selesai) b.pihak + 1 else -1)
        return
    }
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
    for (s in pihak) for (w in s.unit) {
        if (w.jalur.isEmpty()) continue
        if (w.jenis.laut) { alihkanKapal(w); continue }
        var lx = floor(w.x).toInt()
        var ly = floor(w.y).toInt()
        val aman = w.jalur.all { (x, y) ->
            val boleh = peta.bisaDilalui(x.toInt(), y.toInt(), w.pihak) && peta.tembusPagar(lx, ly, x.toInt(), y.toInt())
            lx = x.toInt(); ly = y.toInt()
            boleh
        }
        if (aman) continue
        if (daratan(w) < 0) { w.jalur.clear(); continue } // keluar dulu, lihat maju()
        val (x, y) = w.jalur.last()
        val t = pencari[w.pihak].tujuanSekitar(x.toInt(), y.toInt(), daratan(w), 1).firstOrNull()
        if (t == null) w.jalur.clear() else tuju(w, t)
    }
}

/** Ada dermaga baru di haluan kapal [w]: cari jalan lain. */
internal fun Permainan.alihkanKapal(w: Warga) {
    var tadi = petak(w)
    val aman = w.jalur.all { (x, y) ->
        val t = y.toInt() * peta.lebar + x.toInt()
        val boleh = perairan.nomorDaratan(t) >= 0 && (abs(t % peta.lebar - tadi % peta.lebar) <= 1 && abs(t / peta.lebar - tadi / peta.lebar) <= 1 || perairan.lurus(tadi, t))
        tadi = t
        boleh
    }
    if (aman) return
    val (x, y) = w.jalur.last()
    val t = if (daratan(w) < 0) null else perairan.tujuanSekitar(x.toInt(), y.toInt(), daratan(w), 1).firstOrNull()
    if (t == null) w.jalur.clear() else tuju(w, t)
}

internal fun Permainan.keTitikKumpul(w: Warga, b: Bangunan) {
    if (b.kumpul < 0) {
        // Komputer langsung memberi pekerjaan, jadi warganya tidak perlu berkumpul dulu.
        if (pihak[w.pihak].manusia && !w.prajurit && !w.lindung) kumpulDiAlun(w)
        return
    }
    val x = b.kumpul % peta.lebar
    val y = b.kumpul / peta.lebar
    if (w.jenis == JenisUnit.PERAHU && peta.ikanDi(x, y) && suruhKumpul(listOf(w), x, y) > 0) return
    if (!w.prajurit) {
        val ladang = pihak[w.pihak].gedung.firstOrNull { !it.runtuh && it.selesai && it.jenis.panen > 0f && it.menempati(x, y) }
        if (ladang != null && suruhGarap(listOf(w), ladang) > 0) return
        if (peta.sumberDi(x, y) != null && suruhKumpul(listOf(w), x, y) > 0) return
    }
    berangkatkan(listOf(w), x, y)
}

/**
 * Petak kosong di sekeliling bangunan, sisi depan diutamakan. Yang tersambung dengan candinya
 * didahulukan, supaya tidak keluar ke celah hutan yang buntu atau ke luar pagar.
 */
internal fun Permainan.petakKeluar(b: Bangunan, jenis: JenisUnit = JenisUnit.WARGA): Int? {
    kerapatan.catat(pihak)
    val cari = if (jenis.laut) perairan else pencari[b.pihak]
    val kota = if (jenis.laut) perairan.utama else kota.pintu(pihak[b.pihak].candi)?.let(cari::nomorDaratan)
    var cadangan: Int? = null
    for (r in b.setengahX + 1..b.setengahX + 3) {
        for (dx in r downTo -r) for (dy in r downTo -r) {
            if (maxOf(abs(dx), abs(dy)) != r || !cari.bisa(b.x + dx, b.y + dy)) continue
            if (peta.adaGerbang(b.x + dx, b.y + dy)) continue
            val t = (b.y + dy) * peta.lebar + b.x + dx
            if (!kerapatan.lapang(t, jenis)) continue
            if (kota == null || cari.nomorDaratan(t) == kota) return t
            if (cadangan == null) cadangan = t
        }
    }
    return cadangan
}

internal fun Permainan.berangkatkan(semua: List<Warga>, x: Int, y: Int): Int {
    var berangkat = 0
    // Kapal bermuatan yang disuruh ke daratan: merapat lalu menurunkan penumpangnya.
    val mendarat = ArrayList<Warga>()
    if (peta.medan(x, y) != Medan.LAUT) for (w in semua) if (w.dalamKapal.isNotEmpty()) {
        if (pelayaran.mendarat(w, x, y, mendarat.map { it.jalur.lastOrNull()?.let { (a, b) -> b.toInt() * peta.lebar + a.toInt() } ?: petak(it) })) mendarat.add(w)
    }
    berangkat += mendarat.size
    val regu = if (mendarat.isEmpty()) semua else semua.filter { it !in mendarat }
    val mundur = regu.filterTo(HashSet()) { it.tempur && (it.incaran != null || lawanDekat(it) != null) }
    regu.forEach { it.berhenti() }
    // Petak yang sudah ditempati atau dituju orang lain dilewati.
    val ikut = regu.toHashSet()
    kerapatan.catat(pihak) { it in ikut }
    for ((nomor, rombongan) in regu.groupBy(::daratan)) {
        val bagian = kerapatan.bagikan(rombongan, cari(rombongan[0]), x, y, nomor)
        for ((w, t) in if (rombongan[0].jenis.laut) tanpaSilang(bagian) else bagian) {
            w.tujuanSergap = if (w.tempur && w !in mundur) t else -1
            tuju(w, t)
            berangkat++
        }
    }
    return berangkat
}

/**
 * Kapal bertukar tempat tujuan selama itu memendekkan jaraknya (kuadrat), supaya haluannya tidak saling
 * silang dan armadanya mempertahankan susunan. Besar dan kecil tidak ditukar: ruang yang diperlukan berbeda.
 */
internal fun Permainan.tanpaSilang(bagian: List<Pair<Warga, Int>>): List<Pair<Warga, Int>> {
    val kapal = bagian.map { it.first }
    val tujuan = IntArray(bagian.size) { bagian[it].second }
    fun jarak(w: Warga, t: Int): Float {
        val dx = t % peta.lebar + 0.5f - w.x
        val dy = t / peta.lebar + 0.5f - w.y
        return dx * dx + dy * dy
    }
    var berubah = true
    var putaran = 0
    while (berubah && putaran++ < kapal.size) {
        berubah = false
        for (i in kapal.indices) for (j in i + 1 until kapal.size) {
            if (kapal[i].jenis.besar != kapal[j].jenis.besar) continue
            if (jarak(kapal[i], tujuan[j]) + jarak(kapal[j], tujuan[i]) + 0.01f < jarak(kapal[i], tujuan[i]) + jarak(kapal[j], tujuan[j])) {
                tujuan[i] = tujuan[j].also { tujuan[j] = tujuan[i] }
                berubah = true
            }
        }
    }
    return kapal.indices.map { kapal[it] to tujuan[it] }
}

/** Bagikan petak di sekitar (x, y) kepada [regu]; yang sudah ditempati atau dituju orang lain dilewati. */
internal fun Permainan.bagikan(regu: List<Warga>, x: Int, y: Int, nomor: Int): List<Pair<Warga, Int>> {
    kerapatan.catat(pihak) { it in regu }
    return kerapatan.bagikan(regu, cari(regu[0]), x, y, nomor)
}

/** Petak kosong untuk [w] yang terdekat dengan (x, y) di daratan [nomor]. */
internal fun Permainan.tempatLapang(w: Warga, x: Int, y: Int, nomor: Int): Int? {
    kerapatan.catat(pihak) { it === w }
    return cari(w).tujuanSekitar(x, y, nomor, 1) { kerapatan.lapang(it, w.jenis) && !peta.adaGerbang(it % peta.lebar, it / peta.lebar) }.firstOrNull()
}

internal fun Permainan.petak(w: Warga) = floor(w.y).toInt() * peta.lebar + floor(w.x).toInt()

/** Pencari jalan untuk [w]: laut bagi kapal, darat bagi yang lain. */
internal fun Permainan.cari(w: Warga): Pencari = if (w.jenis.laut) perairan else pencari[w.pihak]

internal fun Permainan.daratan(w: Warga) = cari(w).nomorDaratan(petak(w))

/** Bisakah [w] sampai ke [lawan]; yang berdiri di gerbangnya sendiri, atau kapal yang merapat, didatangi dari sebelahnya. */
internal fun Permainan.terjangkau(w: Warga, lawan: Warga): Boolean {
    val nomor = daratan(w)
    val t = petak(lawan)
    val cari = cari(w)
    if (cari.nomorDaratan(t) == nomor) return true
    return cari.nomorDaratan(t) < 0 && (-1..1).any { dy -> (-1..1).any { dx ->
        val x = t % peta.lebar + dx
        val y = t / peta.lebar + dy
        x in 0 until peta.lebar && y in 0 until peta.tinggi && cari.nomorDaratan(y * peta.lebar + x) == nomor
    } }
}

internal fun Permainan.tuju(w: Warga, t: Int) {
    val awal = petak(w)
    w.jalur.clear()
    // Lewati pusat petak sendiri dulu agar tidak memotong sudut.
    // Warga (bukan prajurit) lebih memilih lewat jalan yang sudah dibuat.
    val c = cari(w)
    val rute = if (c is Jalur && !w.prajurit) c.cari(awal, t, luar = Jalur.ENGGAN_LUAR_JALAN) else c.rute(awal, t)
    for (p in listOf(awal) + rute)
        w.jalur.add(p % peta.lebar + 0.5f to p / peta.lebar + 0.5f)
    // Kecuali itu berarti mundur padahal jalan lurus ke titik berikutnya aman: tanpa ini unit
    // yang sering mencari jalur ulang (mengejar lawan) tampak tersentak-sentak.
    if (w.jalur.size > 1) {
        val (ax, ay) = w.jalur[0]
        val (bx, by) = w.jalur[1]
        // Kapal tidak perlu lewat pusat petaknya: perairannya lapang, cukup garisnya bebas daratan.
        if ((w.jenis.laut || (ax - w.x) * (bx - w.x) + (ay - w.y) * (by - w.y) < 0f) && lurusAman(w.x, w.y, bx, by, cari(w))) {
            w.jalur.removeFirst()
        }
    }
}

internal fun Permainan.lurusAman(x0: Float, y0: Float, x1: Float, y1: Float, cari: Pencari): Boolean {
    // Titik jalur di darat selalu berdekatan. Titik jalur kapal bisa berjauhan, jadi garisnya diperiksa sepanjang itu:
    // kalau tidak, kapal yang mencari jalur ulang mundur dulu ke tengah petaknya.
    val jarak = hypot(x1 - x0, y1 - y0)
    if (cari !is Perairan && jarak > 3f) return false
    val cuplik = maxOf(8, (jarak * 3f).toInt() + 1)
    var lx = floor(x0).toInt()
    var ly = floor(y0).toInt()
    for (i in 1..cuplik) {
        val x = x0 + (x1 - x0) * i / cuplik
        val y = y0 + (y1 - y0) * i / cuplik
        val px = floor(x).toInt()
        val py = floor(y).toInt()
        if (!peta.tembusPagar(lx, ly, px, py)) return false
        lx = px
        ly = py
        // Sedikit dilebarkan supaya tidak menyerempet sudut petak yang tertutup.
        for (dx in floatArrayOf(-0.15f, 0.15f)) for (dy in floatArrayOf(-0.15f, 0.15f)) {
            if (!cari.bisa(floor(x + dx).toInt(), floor(y + dy).toInt())) return false
        }
    }
    return true
}

/**
 * Petak kosong di sekeliling persegi panjang berpusat (x, y) berjari [rx], [ry] yang bisa
 * dicapai [w], terdekat dulu. [berbagi] = bila semuanya terisi, boleh yang sudah ada orangnya.
 */
internal fun Permainan.tempatBerdiri(
    w: Warga, x: Int, y: Int, rx: Int, ry: Int, berbagi: Boolean = false, tambahan: (Int, Int) -> Float = { _, _ -> 0f },
): Int? {
    val nomor = daratan(w)
    val cari = cari(w)
    kerapatan.catat(pihak) { it === w }
    var terbaik: Int? = null
    var nilai = Float.MAX_VALUE
    for (dy in -ry - 1..ry + 1) for (dx in -rx - 1..rx + 1) {
        if (abs(dx) <= rx && abs(dy) <= ry || !cari.bisa(x + dx, y + dy)) continue
        val t = (y + dy) * peta.lebar + x + dx
        if (cari.nomorDaratan(t) != nomor) continue
        val lapang = kerapatan.lapang(t, w.jenis)
        if (!lapang && !berbagi) continue
        val jarak = hypot(x + dx + 0.5f - w.x, y + dy + 0.5f - w.y) + tambahan(dx, dy) + if (lapang) 0f else 100f
        if (jarak < nilai) { nilai = jarak; terbaik = t }
    }
    return terbaik
}

internal fun Permainan.bersebelahan(w: Warga, x: Int, y: Int, rx: Int, ry: Int) =
    abs(floor(w.x).toInt() - x) <= rx + 1 && abs(floor(w.y).toInt() - y) <= ry + 1

internal fun Permainan.bersebelahan(w: Warga, b: Bangunan) = bersebelahan(w, b.x, b.y, b.setengahX, b.setengahY)

/** Tidak ada unit di petak itu dan sekelilingnya, supaya tidak ada yang terkurung. */
internal fun Permainan.tanpaUnit(x: Int, y: Int): Boolean {
    sekitar(x + 0.5f, y + 0.5f, 2f) { w ->
        if (abs(floor(w.x).toInt() - x) <= 1 && abs(floor(w.y).toInt() - y) <= 1) return false
    }
    return true
}

internal fun Permainan.maju(w: Warga, detik: Float) {
    if (w.nyawa <= 0) return
    if (w.kena > 0f) w.kena = maxOf(0f, w.kena - detik)
    if (w.tertahan > 0f) w.tertahan = maxOf(0f, w.tertahan - detik)
    if (w.racun > 0f) { keracunan(w, detik); if (w.nyawa <= 0) return }
    if (w.pulihSerang > 0f) w.pulihSerang = maxOf(0f, w.pulihSerang - detik)
    if (w.didalam != null) return
    w.diKapal?.let { w.x = it.x; w.y = it.y; w.arah = it.arah; return }
    if (w.jalur.isEmpty() && !w.lelap && daratan(w) < 0) keluarDariPagar(w)
    if (w.masukKe != null || w.lindung && !w.lelap) {
        if (w.jalur.isEmpty()) pertahanan.menujuBangunan(w)
    } else if (w.naikKe != null) {
        pelayaran.majukanNaik(w, detik)
    } else if (w.mendarat >= 0) {
        if (w.jalur.isEmpty()) pelayaran.majukanTurun(w, detik)
    } else if (!run { if (w.jenis == JenisUnit.JAGABAYA) buruIntel(w); bertarung(w, detik) }) {
        if (w.tujuanSergap >= 0) sergap(w, detik)
        if (w.jalur.isEmpty()) {
            if (w.serbuKampung >= 0) serbuKampung(w, detik)
            else if (w.jelajah) {
                // Lawan yang terlihat dilayani dulu; selebihnya terus berjalan.
                jaga(w)
                if (!w.bertempur) melangkahJelajah(w)
            }
            else {
                kerjakan(w, detik)
                jaga(w)
                if (w.jenis == JenisUnit.JAGABAYA) {
                    if (w.jalur.isEmpty() && w.incaran == null && w.incaranGedung == null) rondaJagabaya(w)
                } else if (w.tempur && !manusia(w) && !w.menyerbu && !w.bertempur) pulang(w)
            }
        }
    }
    if (w.jalur.isNotEmpty()) { w.bekerja = false; w.membangun = false } else if (!w.bertempur) w.lari = 0f
    val dari = petak(w)
    var sisa = detik * laju(w)
    while (sisa > 0f && w.jalur.isNotEmpty()) {
        val (tx, ty) = w.jalur.first()
        val jarak = hypot(tx - w.x, ty - w.y)
        if (jarak > 0.001f) {
            w.arah = arahKe(tx - w.x, ty - w.y)
            w.tempuh += minOf(jarak, sisa)
            w.lari += minOf(jarak, sisa)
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
    // Jejak warga menjadi bahan tukang memilih jalan baru.
    if (!w.prajurit && !w.pegawai) petak(w).let { if (it != dari) kota.injak(w.pihak, it) }
}

/** Petak tempatnya berdiri baru saja ditutup pagar: melangkah ke petak terbuka terdekat, sisi dalam kota lebih dulu. */
internal fun Permainan.keluarDariPagar(w: Warga) {
    val cari = pencari[w.pihak]
    val rumah = pihak[w.pihak].gedung.firstOrNull()?.let(kota::pintu)?.let(cari::nomorDaratan)
    val px = floor(w.x).toInt()
    val py = floor(w.y).toInt()
    val (x, y) = (-2..2).flatMap { dy -> (-2..2).map { dx -> px + dx to py + dy } }
        .filter { (x, y) -> cari(w).bisa(x, y) }
        .minByOrNull { (x, y) ->
            hypot(x + 0.5f - w.x, y + 0.5f - w.y) + if (cari.nomorDaratan(y * peta.lebar + x) == rumah) 0f else 1f
        } ?: return
    w.jalur.add(x + 0.5f to y + 0.5f)
}

/**
 * Yang sudah berhenti tidak menumpuk di satu titik: yang senggang melangkah ke petak kosong
 * terdekat, yang sedang bekerja atau bertarung bergeser sedikit tanpa meninggalkan tugasnya.
 */
internal fun Permainan.renggangkan(detik: Float) {
    val diam = ArrayList<Warga>()
    for (s in pihak) for (w in s.unit) if (w.jalur.isEmpty() && !w.tidur && w.nyawa > 0) diam.add(w)
    kerapatan.tumpukan(diam) { a, b, nomorB ->
        // Salah satunya bisa saja sudah disuruh menepi pada pasangan sebelumnya.
        if (a.jalur.isEmpty() && b.jalur.isEmpty()) {
            val ngalah = if (senggang(b)) b else if (senggang(a)) a else null
            if (ngalah == null || !menepi(ngalah, diam)) {
                val (dx, dy) = kerapatan.arahJauh(a, b, nomorB)
                val langkah = Kerapatan.LAJU_GESER * detik
                val bergeser = geserkan(a, dx * langkah, dy * langkah)
                if (!geserkan(b, -dx * langkah, -dy * langkah) && !bergeser) {
                    // Terjepit: coba menyamping.
                    geserkan(b, dy * langkah, -dx * langkah)
                }
            }
        }
    }
}

/** Diperintah manusia, bukan komputer atau penjaga. */
internal fun Permainan.manusia(w: Warga) = pihak[w.pihak].manusia

internal fun Permainan.senggang(w: Warga) = if (w.prajurit) !w.bertempur && w.masukKe == null && w.tugas == null && w.naikKe == null && w.mendarat < 0 else diam(w)

/** Tepat di atas kawan yang sedang berhenti; yang hanya sedikit rapat cukup bergeser sesudahnya. */
internal fun Permainan.bertumpuk(w: Warga) = pihak[w.pihak].unit.any { o ->
    o !== w && o.jalur.isEmpty() && !o.tidur && o.nyawa > 0 && hypot(o.x - w.x, o.y - w.y) < if (w.jenis.laut) Kerapatan.JARAK_TUMPUK_KAPAL else Kerapatan.JARAK_TUMPUK
}

/** Berjalan ke petak terdekat yang benar-benar lowong. false bila sekelilingnya penuh. */
internal fun Permainan.menepi(w: Warga, diam: List<Warga>): Boolean {
    kerapatan.catat(pihak) { it === w }
    val t = cari(w).tujuanSekitar(floor(w.x).toInt(), floor(w.y).toInt(), daratan(w), 1) { p ->
        val x = p % peta.lebar
        val y = p / peta.lebar
        kerapatan.lapang(p, w.jenis) && !peta.adaGerbang(x, y) &&
            diam.none { it !== w && it.jalur.isEmpty() && kerapatan.terlaluRapat(x + 0.5f, y + 0.5f, w.jenis, it) }
    }.firstOrNull() ?: return false
    if (hypot(t % peta.lebar + 0.5f - w.x, t / peta.lebar + 0.5f - w.y) > JARI_MENEPI) return false
    tuju(w, t)
    // Dekat di peta, tetapi di balik tembok.
    if (w.jalur.size > JARI_MENEPI * 2) { w.jalur.clear(); return false }
    // Penjaga lawan pindah pos, supaya tidak bolak-balik ke tempat yang sudah terisi.
    w.posX = t % peta.lebar + 0.5f
    w.posY = t / peta.lebar + 0.5f
    return w.jalur.isNotEmpty()
}

/** Geser sedikit selama tugasnya masih bisa dikerjakan dari tempat baru. */
internal fun Permainan.geserkan(w: Warga, dx: Float, dy: Float): Boolean {
    val x = w.x + dx
    val y = w.y + dy
    val lama = petak(w)
    val tx = floor(x).toInt()
    val ty = floor(y).toInt()
    if (ty * peta.lebar + tx != lama) {
        val cari = cari(w)
        if (!cari.bisa(tx, ty) || !peta.tembusPagar(lama % peta.lebar, lama / peta.lebar, tx, ty)) return false
        // Serong tidak memotong sudut yang tertutup.
        if (!cari.bisa(tx, lama / peta.lebar) || !cari.bisa(lama % peta.lebar, ty)) return false
        val u = w.incaran
        val g = w.incaranGedung
        val l = w.ladang
        val boleh = when {
            u != null -> true
            g != null -> abs(tx - g.x) <= g.setengahX + 1 && abs(ty - g.y) <= g.setengahY + 1 || w.jenis.jarakJauh
            l != null && diDalam(w, l) -> abs(tx - l.x) <= l.setengahX && abs(ty - l.y) <= l.setengahY
            else -> false
        }
        if (!boleh) return false
    }
    val u = w.incaran
    if (u != null && w.menyerang && hypot(u.x - x, u.y - y) > maxOf(jangkauan(w) - 0.1f, hypot(u.x - w.x, u.y - w.y))) return false
    w.x = x
    w.y = y
    return true
}

/** Prajurit yang menganggur menyerang lawan terdekat. */
internal fun Permainan.jaga(w: Warga) {
    // Pengintai tidak membuka persembunyiannya sendiri.
    if (!w.tempur || w.jenis == JenisUnit.TELIK || w.jenis == JenisUnit.PENYUSUP || w.mundur || w.bertempur || w.tujuanSergap >= 0 || w.masukKe != null) return
    if (w.sikap == Sikap.AGRESIF_BANGUNAN) {
        w.incaranGedung = gedungDekat(w)
        if (w.incaranGedung != null) return
    }
    w.incaran = lawanDekat(w, pandang(w))
    val lawan = w.incaran
    if (lawan != null) { tandaiTempat(w); bunyikanSiaga(w, lawan) }
    else if (w.sikap == Sikap.SANGAT_AGRESIF) w.incaranGedung = gedungDekat(w)
}

/** Lawan terdekat yang terlihat [w]; yang bersenjata didahulukan. */
internal fun Permainan.lawanDekat(w: Warga, pandang: Float = maxOf(JARAK_JAGA, w.jenis.jangkau + 1f)): Warga? {
    var pilihan: Warga? = null
    var nilai = Float.MAX_VALUE
    lawanSekitar(w.pihak, w.x, w.y, pandang) { o, jarak ->
        val n = if (o.tempur) jarak else jarak + pandang
        if ((n < nilai || n == nilai && o.id < pilihan!!.id) && bisaMelawan(w, o)) { nilai = n; pilihan = o }
    }
    return pilihan
}

internal fun Permainan.pulang(w: Warga) {
    if (hypot(w.posX - w.x, w.posY - w.y) < 0.8f) {
        w.mundur = false
        return
    }
    val t = floor(w.posY).toInt() * peta.lebar + floor(w.posX).toInt()
    if (cari(w).nomorDaratan(t) == daratan(w)) tuju(w, t)
}
