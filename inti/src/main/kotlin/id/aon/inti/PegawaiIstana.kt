package id.aon.inti
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

import id.aon.inti.Permainan.Companion.DETIK_TARUH
import id.aon.inti.Permainan.Companion.JARAK_BANTU_GIRING
import id.aon.inti.Permainan.Companion.JARAK_GIRING
import id.aon.inti.Permainan.Companion.SELANG_PALU
import id.aon.inti.Permainan.Companion.PULIH_PER_DETIK
import id.aon.inti.Permainan.Companion.DETIK_SAPU
import id.aon.inti.Permainan.Companion.DETIK_BERSIH_SUMUR
import id.aon.inti.Permainan.Companion.DETIK_PEGAWAI
import id.aon.inti.Permainan.Companion.DETIK_JALAN
import id.aon.inti.Permainan.Companion.DETIK_JEMBATAN
import id.aon.inti.Permainan.Companion.DETIK_BONGKAR
import id.aon.inti.Permainan.Companion.DETIK_SUMUR
import id.aon.inti.Permainan.Companion.DETIK_TUKANG
import id.aon.inti.Permainan.Companion.DETIK_AMAN
import id.aon.inti.Permainan.Companion.DETIK_TAGIH
import id.aon.inti.Permainan.Companion.JARI_WILAYAH
import id.aon.inti.Permainan.Companion.JARI_JAGA_PEGAWAI
import id.aon.inti.Permainan.Companion.JARAK_PAJAK

// Pegawai dan tukang istana: pajak, obor, sumur, jalan, sapu.

/** Bangunan di sekitar candi, yang dijaga pegawai istana. */
internal fun Permainan.wilayah(s: Pihak) = s.gedung.filter {
    !it.runtuh && hypot((it.x - s.candi.x).toFloat(), (it.y - s.candi.y).toFloat()) <= JARI_WILAYAH
}

/**
 * Pegawai dan tukang datang satu per satu, bubar bila istananya roboh. Pegawai menghadang lawan
 * di wilayahnya; tukang bersembunyi di istana selagi ada serangan dan malam hari.
 */

internal fun Permainan.aturPegawai(detik: Float) {
    for (s in pihak) {
        if (s.istana == null) {
            s.unit.removeAll { it.pegawai }
            s.jedaPegawai = DETIK_PEGAWAI
            s.jedaTukang = DETIK_TUKANG
            continue
        }
        // Satu orang tiap kali, tidak sekaligus; saat lengkap hitungannya diam.
        if (s.unit.count { it.pegawai && !it.tukang } >= s.zaman.pegawai) s.jedaPegawai = DETIK_PEGAWAI
        else {
            s.jedaPegawai -= detik
            if (s.jedaPegawai <= 0f && datangkanPegawai(s)) s.jedaPegawai = DETIK_PEGAWAI
        }
        if (s.unit.count { it.tukang } >= s.zaman.tukang) s.jedaTukang = DETIK_TUKANG
        else {
            s.jedaTukang -= detik
            if (s.jedaTukang <= 0f && datangkanPegawai(s, tukang = true)) s.jedaTukang = DETIK_TUKANG
        }
        awasiSerangan(s, detik)
        if (s.unit.none { it.pegawai }) continue
        val dijaga = wilayah(s)
        fun diWilayah(o: Warga) = dijaga.any { hypot(it.x + 0.5f - o.x, it.y + 0.5f - o.y) <= JARI_JAGA_PEGAWAI }
        val lawan = pihak[1 - s.nomor].unit.filter { it.nyawa > 0 && !it.tidur && diWilayah(it) }
        for (w in s.unit) {
            if (!w.pegawai || w.tukang) continue
            val sasaran = w.incaran
            if (sasaran != null && sasaran !in lawan) {
                w.incaran = null
                w.jalur.clear()
            }
            if (w.incaran != null) continue
            val dekat = lawan.filter { pencari.nomorDaratan(petak(it)) == pencari.nomorDaratan(petak(w)) }
                .minByOrNull { hypot(it.x - w.x, it.y - w.y) } ?: continue
            w.incaran = dekat
            w.meronda = false
            w.jalur.clear()
        }
    }
}

internal fun Permainan.awasiSerangan(s: Pihak, detik: Float) {
    val tadi = s.terancam
    s.terancam = maxOf(0f, tadi - detik)
    val diserbu = pihak[1 - s.nomor].unit.any { o ->
        o.nyawa > 0 && !o.tidur && (
            s.gedung.any { !it.runtuh && hypot(it.x + 0.5f - o.x, it.y + 0.5f - o.y) <= JARI_JAGA_PEGAWAI } ||
                s.unit.any { it.tukang && !it.tidur && hypot(it.x - o.x, it.y - o.y) <= JARI_JAGA_PEGAWAI })
    }
    if (diserbu) s.terancam = DETIK_AMAN
    for (w in s.unit) {
        if (!w.tukang) continue
        // Serangan baru: tinggalkan tujuan, langsung lari ke istana.
        if (tadi <= 0f && s.terancam > 0f) w.jalur.clear()
        if (w.tidur && s.terancam <= 0f && !saatObor) w.tidur = false
    }
}

/** Seorang pegawai atau tukang keluar dari istana, tanpa biaya. */
internal fun Permainan.datangkanPegawai(s: Pihak, tukang: Boolean = false): Boolean {
    val t = petakKeluar(s.istana ?: return false) ?: return false
    val w = Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, pihak = s.nomor, pegawai = true, tukang = tukang)
    w.tingkat = s.zaman.ordinal
    w.nyawa = w.nyawaPenuh
    s.unit.add(w)
    return true
}

/** Untuk uji: semua pegawai dan tukang langsung datang. */
internal fun Permainan.lengkapiPegawai() {
    for (s in pihak) {
        while (s.unit.count { it.pegawai && !it.tukang } < s.zaman.pegawai && datangkanPegawai(s)) Unit
        while (s.unit.count { it.tukang } < s.zaman.tukang && datangkanPegawai(s, tukang = true)) Unit
    }
}

/** Berjalan ke [t] bila bisa dicapai dan belum di sana. */
/** Berjalan masuk ke lorong pasar. */
internal fun Permainan.keLorong(w: Warga): Boolean {
    val (x, y) = kota.titikPasar(pihak[w.pihak]) ?: return false
    if (!pergiKe(w, floor(y).toInt() * peta.lebar + floor(x).toInt())) return false
    w.jalur.add(x to y)
    return true
}

internal fun Permainan.diPasar(x: Float, y: Float) = pihak.any { s ->
    s.gedung.any { it.jenis == JenisBangunan.PASAR && it.selesai && !it.runtuh && diLapak(it, x, y) }
}

private fun diLapak(b: Bangunan, x: Float, y: Float) = abs(x - b.x - 0.5f) < 1.5f && abs(y - b.y - 0.5f) < 1.5f

/** Keluar ke petak kosong di sekitar pasar. */
internal fun Permainan.keluarPasar(w: Warga) {
    val x = floor(w.x).toInt()
    val y = floor(w.y).toInt()
    for (r in 3..6) {
        val calon = ArrayList<Int>()
        for (dy in -r..r) for (dx in -r..r) if (maxOf(abs(dx), abs(dy)) == r && peta.bisaDilalui(x + dx, y + dy) &&
            !diPasar(x + dx + 0.5f, y + dy + 0.5f)
        ) calon.add((y + dy) * peta.lebar + x + dx)
        for (t in calon.shuffled(acakPintu)) if (pergiKe(w, t)) return
    }
}

/**
 * Menandai siapa yang sedang bercakap: perempuan dan anak, warga sepulang kerja, pengunjung pasar,
 * serta pegawai yang berdiri di dekat mereka. Pengunjung pasar menghadap orang terdekat.
 */
internal fun Permainan.tandaiIsyarat() {
    for (i in kota.insan) i.berisyarat = !i.tidur && i.kegiatan == Kegiatan.NGOBROL
    for (s in pihak) for (w in s.unit) w.berisyarat = !w.tidur && w.mengobrol && w.jalur.isEmpty() &&
        s.unit.any { it !== w && !it.tidur && hypot(it.x - w.x, it.y - w.y) < 2f }
    for (s in pihak) for (b in s.gedung) {
        if (b.jenis != JenisBangunan.PASAR || b.runtuh || !b.selesai) continue
        val orang = kota.insan.filter { !it.tidur && diLapak(b, it.x, it.y) }
        val unit = s.unit.filter { !it.tidur && diLapak(b, it.x, it.y) }
        val letak = orang.map { it.x to it.y } + unit.map { it.x to it.y }
        fun arahTeman(x: Float, y: Float) = letak.filter { hypot(it.first - x, it.second - y) in 0.05f..1.2f }
            .minByOrNull { hypot(it.first - x, it.second - y) }?.let { arahKe(it.first - x, it.second - y) }
        // Tanpa teman di dekatnya pun ia menawar ke pedagang.
        for (i in orang) if (!i.berjalan) {
            i.berisyarat = true
            arahTeman(i.x, i.y)?.let { i.arah = it }
        }
        for (w in unit) if (!w.berjalan && w.tugas == null && w.proyek == null) {
            w.berisyarat = true
            arahTeman(w.x, w.y)?.let { w.arah = it }
        }
    }
    for (s in pihak) {
        val bercakap = s.unit.filter { it.berisyarat }
        for (w in s.unit) if (w.pegawai && !w.tidur && !w.menyapu && !w.membangun && w.jalur.isEmpty() &&
            bercakap.any { hypot(it.x - w.x, it.y - w.y) < 2f }
        ) w.berisyarat = true
    }
}

internal fun Permainan.pergiKe(w: Warga, t: Int): Boolean {
    if (t == petak(w) || pencari.nomorDaratan(t) != pencari.nomorDaratan(petak(w))) return false
    tuju(w, t)
    return w.jalur.isNotEmpty()
}

/**
 * Pegawai yang senggang: setor pajak, nyalakan obor, perbaiki bangunan, tarik pajak (siang),
 * atau berpatroli. Malam hari selalu membawa obor.
 */

internal fun Permainan.tugasPegawai(w: Warga, detik: Float) {
    val s = pihak[w.pihak]
    val istana = s.istana ?: return
    if (petang && s.terancam <= 0f && bantuGiring(s, w)) return
    if (w.tukang) return tugasTukang(s, w, istana, detik)
    w.meronda = saatObor
    w.bekerja = false
    w.membangun = false
    // Berhenti sebentar mencatat pajak yang baru diterima.
    if (w.lamaTagih > 0f) {
        w.lamaTagih = maxOf(0f, w.lamaTagih - detik)
        return
    }
    if (w.muatan > 0) {
        if (!bersebelahan(w, istana)) {
            val t = kota.pintu(istana)
            if (t != null && pergiKe(w, t)) return
        }
        w.lamaTaruh += detik
        if (w.lamaTaruh < DETIK_TARUH) return
        w.lamaTaruh = 0f
        s.stok[Sumber.EMAS.ordinal] += w.muatan
        w.muatan = 0
        w.jenisMuatan = null
    }
    if (saatObor && datangiObor(w)) return
    if (perbaikiSendiri(w, detik)) return
    if (!petang && tarikPajak(s, w)) return
    if (!petang && acakPintu.nextInt(4) == 0 && keLorong(w)) return
    val titik = wilayah(s).mapNotNull { kota.pintu(it) }
    if (titik.isEmpty()) return
    repeat(4) {
        if (pergiKe(w, titik[acakPintu.nextInt(titik.size)])) return
    }
}

/** Malam hari pegawai dan tukang ikut menghalau ternak yang masih di luar kandang. */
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
        w.tidur = false
        w.meronda = saatObor
        w.bekerja = false
        w.membangun = false
        w.arah = arahKe(hx - w.x, hy - w.y)
        if (hypot(hx - w.x, hy - w.y) <= JARAK_GIRING || !dekati(w, b, hx, hy)) k.giring(h)
        return true
    }
    return false
}

/** Berjalan ke obor terdekat yang belum menyala dan belum didatangi orang lain. */
internal fun Permainan.datangiObor(w: Warga): Boolean {
    val gelap = kota.obor.filter { it.pihak == w.pihak && !it.nyala && !it.dipesan }
        .sortedBy { hypot(it.x - w.x, it.y - w.y) }
    for (o in gelap) {
        o.dipesan = true
        if (pergiKe(w, o.y.toInt() * peta.lebar + o.x.toInt())) return true
    }
    return false
}

/** Menyapu alun-alun petak demi petak. false bila alun-alunnya tidak ada atau tidak terjangkau. */
internal fun Permainan.sapuAlun(w: Warga, detik: Float): Boolean {
    val a = alun.firstOrNull { it.pihak == w.pihak } ?: return false
    val di = floor(w.x).toInt() in a.x until a.x + a.lebar && floor(w.y).toInt() in a.y until a.y + a.tinggi
    if (di && w.lamaKerja < DETIK_SAPU) {
        w.bersihSumur = null
        w.menyapu = true
        w.lamaKerja += detik
        return true
    }
    w.lamaKerja = 0f
    repeat(6) {
        val x = a.x + acakPintu.nextInt(a.lebar)
        val y = a.y + acakPintu.nextInt(a.tinggi)
        if (peta.bisaDilalui(x, y) && pergiKe(w, y * peta.lebar + x)) return true
    }
    return false
}

/** Tukang: gali sumur, lalu buat jalan dan jembatan. Malam atau ada serangan: masuk istana. */
internal fun Permainan.tugasTukang(s: Pihak, w: Warga, istana: Bangunan, detik: Float) {
    w.meronda = false
    w.bekerja = false
    w.membangun = false
    w.menyapu = false
    val bersembunyi = saatObor || s.terancam > 0f
    if (!bersembunyi && (buatSumur(s, w, detik) || pungutPuingSendiri(w, detik) || buatJalan(s, w, detik) ||
            perbaikiSendiri(w, detik) || bersihkanSumur(w, detik))) return
    w.bersihkan = -1
    // Sesekali mampir ke pasar, selebihnya menyapu alun-alun.
    if (!bersembunyi && w.lamaKerja == 0f && acakPintu.nextInt(8) == 0 && keLorong(w)) return
    if (!bersembunyi && sapuAlun(w, detik)) return
    // Menjelang malam, sebelum bersembunyi, ikut menyalakan obor.
    if (saatObor && s.terancam <= 0f && !w.tidur && datangiObor(w)) {
        w.meronda = true
        return
    }
    if (!bersebelahan(w, istana)) {
        val t = kota.pintu(istana)
        if (t != null && pergiKe(w, t)) return
    }
    if (bersembunyi) w.tidur = true
}

/** Tukang memungut puing bangunan pihaknya sendiri tanpa disuruh. false bila tidak ada. */
internal fun Permainan.pungutPuingSendiri(w: Warga, detik: Float): Boolean {
    val semua = petakPuing()
    if (semua.isEmpty()) return false
    // Hanya puing sendiri, supaya tukang tidak menyeberang ke wilayah lawan.
    val milik = pihak[w.pihak].gedung.flatMap { b ->
        listOfNotNull(if (b.runtuh) b.y * peta.lebar + b.x else null, b.puingDi.takeIf { it >= 0 })
    }.toHashSet()
    val urut = semua.filter { it in milik }
        .sortedBy { hypot(it % peta.lebar + 0.5f - w.x, it / peta.lebar + 0.5f - w.y) }
    for (p in urut) {
        val x = p % peta.lebar
        val y = p / peta.lebar
        if (w.bersihkan != p) w.lamaKerja = 0f
        if (bersebelahan(w, x, y, 0, 0) && !w.berjalan) {
            w.bersihkan = p
            w.membangun = true
            w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
            w.lamaKerja += detik
            if (w.lamaKerja >= Permainan.DETIK_BERSIH_PUING) {
                bersihkanPuing(p)
                w.bersihkan = -1
                w.lamaKerja = 0f
            }
            return true
        }
        for ((dx, dy) in listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1, 1 to 1, -1 to -1, 1 to -1, -1 to 1)) {
            if (!peta.bisaDilalui(x + dx, y + dy) || !pergiKe(w, (y + dy) * peta.lebar + x + dx)) continue
            w.bersihkan = p
            return true
        }
    }
    return false
}

/** Membersihkan sumur kotor terdekat dari sisinya. false bila tidak ada yang perlu atau terjangkau. */
internal fun Permainan.bersihkanSumur(w: Warga, detik: Float): Boolean {
    var u = w.bersihSumur?.takeIf { it.kotor && it in kota.sumur }
    if (u == null) {
        w.bersihSumur = null
        u = kota.sumur.filter { it.pihak == w.pihak && it.kotor }
            .minByOrNull { hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) } ?: return false
        w.lamaKerja = 0f
    }
    if (hypot(u.x + 0.5f - w.x, u.y + 0.5f - w.y) <= 1.5f) {
        w.bersihSumur = u
        w.menyapu = true
        w.arah = arahKe(u.x + 0.5f - w.x, u.y + 0.5f - w.y)
        w.lamaKerja += detik
        if (w.lamaKerja >= DETIK_BERSIH_SUMUR) {
            u.lamaKotor = 0f
            w.bersihSumur = null
            w.lamaKerja = 0f
        }
        return true
    }
    for ((dx, dy) in listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)) {
        val x = u.x + dx
        val y = u.y + dy
        if (!peta.bisaDilalui(x, y) || !pergiKe(w, y * peta.lebar + x)) continue
        w.bersihSumur = u
        return true
    }
    return false
}

/** Satu sumur digali oleh satu tukang. */
internal fun Permainan.buatSumur(s: Pihak, w: Warga, detik: Float): Boolean {
    var u = w.garapSumur
    if (u == null) {
        if (s.unit.any { it.garapSumur != null }) return false
        u = kota.rencanaSumur(s) ?: return false
        w.garapSumur = u
        w.garapJalan = -1
        w.lamaKerja = 0f
    }
    if (!bersebelahan(w, u.x, u.y, 0, 0)) {
        val t = tempatBerdiri(w, u.x, u.y, 0, 0)
        if (t != null && pergiKe(w, t)) return true
    }
    w.membangun = true
    w.arah = arahKe(u.x + 0.5f - w.x, u.y + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik
    ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
    if (w.lamaKerja >= DETIK_SUMUR) {
        kota.bangunSumur(u)
        w.garapSumur = null
    }
    return true
}

internal fun Permainan.perbaikiSendiri(w: Warga, detik: Float): Boolean {
    val b = wilayah(pihak[w.pihak]).filter { it.rusak }.minByOrNull { hypot(it.x - w.x, it.y - w.y) } ?: return false
    if (!bersebelahan(w, b)) {
        val t = tempatBerdiri(w, b.x, b.y, b.setengahX, b.setengahY) ?: return false
        tuju(w, t)
        return true
    }
    w.membangun = true
    w.arah = arahKe(b.x + 0.5f - w.x, b.y + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik
    ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
    b.sisaPerbaikan += detik * PULIH_PER_DETIK
    val pulih = b.sisaPerbaikan.toInt()
    b.sisaPerbaikan -= pulih
    b.nyawa = minOf(b.jenis.nyawa, b.nyawa + pulih)
    return true
}

/** Sekitar 2-3 rumah tiap hari, bergiliran; pajaknya diterima dari perempuan penghuni rumah. */
internal fun Permainan.tarikPajak(s: Pihak, w: Warga): Boolean {
    val rumah = s.gedung.filter { it.jenis == JenisBangunan.RUMAH && it.selesai && !it.runtuh }
    if (s.hariPajak != hari) {
        s.hariPajak = hari
        s.pajakHariIni.clear()
        s.unit.forEach { it.pajakDari = null }
        repeat(minOf(rumah.size, 2 + hari % 2)) { s.pajakHariIni.add(rumah[(s.giliranPajak++).mod(rumah.size)]) }
    }
    val b = w.pajakDari ?: s.pajakHariIni.removeFirstOrNull()?.also { w.pajakDari = it } ?: return false
    val ibu = if (b.runtuh) null else kota.penghuni(s, b)
    if (ibu == null) {
        // Belum ada yang di rumah: didatangi lagi nanti.
        if (!b.runtuh) s.pajakHariIni.addLast(b)
        w.pajakDari = null
        return false
    }
    if (hypot(ibu.x - w.x, ibu.y - w.y) <= JARAK_PAJAK) {
        // Keduanya berhenti dan berhadapan.
        ibu.jalur.clear()
        ibu.niat = null
        ibu.membawaAir = false
        ibu.kegiatan = Kegiatan.DIAM
        ibu.rehat = 3f
        ibu.arah = arahKe(w.x - ibu.x, w.y - ibu.y)
        w.arah = arahKe(ibu.x - w.x, ibu.y - w.y)
        w.pajakDari = null
        w.jenisMuatan = Sumber.EMAS
        w.muatan = s.zaman.pajak
        w.lamaTagih = DETIK_TAGIH
        return true
    }
    if (pergiKe(w, ibu.y.toInt() * peta.lebar + ibu.x.toInt())) return true
    w.pajakDari = null
    return false
}

/** Datangi petak jalan berikutnya lalu kerjakan. Di sungai jadinya jembatan. */
internal fun Permainan.buatJalan(s: Pihak, w: Warga, detik: Float): Boolean {
    var p = w.garapJalan
    // Masih berlaku: ruas lama yang akan dibongkar, atau ruas baru yang belum jadi.
    if (p < 0 || !(if (p in kota.jalan) kota.usang(p) else !peta.adaBangunan(p % peta.lebar, p / peta.lebar))) {
        w.garapJalan = -1
        val dipesan = s.unit.filter { it !== w }.mapNotNullTo(HashSet()) { o -> o.garapJalan.takeIf { it >= 0 } }
        p = kota.petakJalanBerikut(s, dipesan) ?: kota.petakJalanUsang(s, berpenghuni, dipesan) ?: return false
        w.garapJalan = p
        w.lamaKerja = 0f
    }
    val bongkar = p in kota.jalan
    val x = p % peta.lebar
    val y = p / peta.lebar
    if (hypot(x + 0.5f - w.x, y + 0.5f - w.y) > 1.6f) {
        // Petak berpohon didatangi dari sebelahnya.
        for (dy in intArrayOf(0, -1, 1)) for (dx in intArrayOf(0, -1, 1)) {
            val t = (y + dy) * peta.lebar + x + dx
            if (pergiKe(w, t)) return true
        }
        // Tak terjangkau: langsung diselesaikan supaya antrean tidak macet.
        if (bongkar) kota.bongkar(p) else kota.aspal(p)
        w.garapJalan = -1
        return false
    }
    w.membangun = true
    w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik
    ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
    if (w.lamaKerja >= if (bongkar) DETIK_BONGKAR else if (peta.medan(x, y) == Medan.SUNGAI) DETIK_JEMBATAN else DETIK_JALAN) {
        if (bongkar) kota.bongkar(p) else kota.aspal(p)
        w.garapJalan = -1
    }
    return true
}

/** Obor di dekat peronda menyala. */
internal fun Permainan.nyalakanObor() {
    for (s in pihak) for (w in s.unit) if (w.meronda) {
        for (o in kota.obor) if (!o.nyala && hypot(o.x - w.x, o.y - w.y) < 1.4f) o.nyala = true
    }
}
