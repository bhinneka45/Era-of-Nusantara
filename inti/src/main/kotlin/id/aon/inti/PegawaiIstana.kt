package id.aon.inti

import kotlin.math.roundToInt
import id.aon.inti.Permainan.Companion.DETIK_AMAN
import id.aon.inti.Permainan.Companion.DETIK_BONGKAR
import id.aon.inti.Permainan.Companion.DETIK_JALAN
import id.aon.inti.Permainan.Companion.DETIK_JEMBATAN
import id.aon.inti.Permainan.Companion.DETIK_PEGAWAI
import id.aon.inti.Permainan.Companion.DETIK_SUMUR
import id.aon.inti.Permainan.Companion.DETIK_TAGIH
import id.aon.inti.Permainan.Companion.DETIK_TARUH
import id.aon.inti.Permainan.Companion.DETIK_TUKANG
import id.aon.inti.Permainan.Companion.JARAK_PAJAK
import id.aon.inti.Permainan.Companion.JARI_JAGA_PEGAWAI
import id.aon.inti.Permainan.Companion.JARI_WILAYAH
import id.aon.inti.Permainan.Companion.SELANG_PALU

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
            s.terancam = maxOf(0f, s.terancam - detik)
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
        val lawan = ArrayList<Warga>()
        lawanSekitar(s.nomor, s.candi.x + 0.5f, s.candi.y + 0.5f, JARI_WILAYAH + JARI_JAGA_PEGAWAI + 1f) { o, _ ->
            if (dijaga.any { hypot(it.x + 0.5f - o.x, it.y + 0.5f - o.y) <= JARI_JAGA_PEGAWAI }) lawan.add(o)
        }
        for (w in s.unit) {
            if (!w.pegawai || w.tukang) continue
            val sasaran = w.incaran
            if (sasaran != null && sasaran !in lawan) {
                w.incaran = null
                w.jalur.clear()
            }
            if (w.incaran != null) continue
            val dekat = lawan.filter { terjangkau(w, it) }
                .minWithOrNull(compareBy<Warga> { hypot(it.x - w.x, it.y - w.y) }.thenBy { it.id }) ?: continue
            w.incaran = dekat
            w.meronda = false
            w.jalur.clear()
        }
    }
}

internal fun Permainan.awasiSerangan(s: Pihak, detik: Float) {
    val tadi = s.terancam
    s.terancam = maxOf(0f, tadi - detik)
    val diserbu = adaLawanDekat(s)
    if (diserbu || s.berlindung) s.terancam = DETIK_AMAN
    for (w in s.unit) {
        if (!w.tukang) continue
        // Serangan baru: tinggalkan tujuan, langsung lari ke istana.
        if (tadi <= 0f && s.terancam > 0f) w.jalur.clear()
        if (w.lelap && s.terancam <= 0f && !saatObor) w.lelap = false
    }
}

/** Ada lawan di dekat bangunan atau tukang pihak [s]. */
internal fun Permainan.adaLawanDekat(s: Pihak): Boolean {
    // Tukang selalu di sekitar bangunan, jadi cukup melihat sejauh bangunan yang paling tepi.
    lawanSekitar(s.nomor, s.candi.x + 0.5f, s.candi.y + 0.5f, tanah.jangkauan(s) + JARI_JAGA_PEGAWAI + 2f) { o, _ ->
        if (s.gedung.any { !it.runtuh && hypot(it.x + 0.5f - o.x, it.y + 0.5f - o.y) <= JARI_JAGA_PEGAWAI } ||
            s.unit.any { it.tukang && !it.tidur && hypot(it.x - o.x, it.y - o.y) <= JARI_JAGA_PEGAWAI }) return true
    }
    return false
}

/** Seorang pegawai atau tukang keluar dari istana, tanpa biaya. */
internal fun Permainan.datangkanPegawai(s: Pihak, tukang: Boolean = false): Boolean {
    val t = petakKeluar(s.istana ?: return false) ?: return false
    val w = Warga(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, pihak = s.nomor, pegawai = true, tukang = tukang)
    daftarkan(w)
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
internal fun Permainan.pergiKe(w: Warga, t: Int): Boolean {
    if (t == petak(w) || pencari[w.pihak].nomorDaratan(t) != daratan(w)) return false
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
    if (petang && s.terancam <= 0f && !w.tidur && bantuGiring(s, w)) return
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
    if (saatObor && datangiObor(s, w)) return
    if (padamkanApi(s, w, detik)) return
    if (perbaikiSendiri(w, detik)) return
    if (!petang && tarikPajak(s, w)) return
    if (!petang && adaPasar(s.nomor) && acakPintu.nextInt(4) == 0 && keLorong(s, w)) return
    val titik = wilayah(s).filter { !it.jenis.dinding }.mapNotNull { kota.pintu(it) }
    if (titik.isEmpty()) return
    repeat(4) {
        if (pergiKe(w, titik[acakPintu.nextInt(titik.size)])) return
    }
}

/**
 * Tukang: perbaiki bangunan rusak, gali sumur, pungut puing, buat jalan dan jembatan, bongkar ruas lama,
 * lalu kuras sumur kotor; bila senggang menyapu alun-alun. Malam atau ada serangan: masuk istana.
 */
internal fun Permainan.tugasTukang(s: Pihak, w: Warga, istana: Bangunan, detik: Float) {
    w.meronda = false
    w.bekerja = false
    w.membangun = false
    w.menyapu = false
    val bersembunyi = saatObor || s.terancam > 0f
    w.jedaTengok -= detik
    if (!bersembunyi) {
        if (w.jedaTengok <= 0f) {
            if (perbaikiSendiri(w, detik) || buatSumur(s, w, detik) || pungutPuingSendiri(s, w, detik) ||
                buatJalan(s, w, detik) || bongkarJalan(s, w, detik) || kurasSumur(s, w, detik)) return
            // Tidak ada pekerjaan: tidak perlu diperiksa lagi tiap langkah.
            w.jedaTengok = 1f
        }
        if (w.lamaSapu == 0f && adaPasar(s.nomor) && acakPintu.nextInt(8) == 0 && keLorong(s, w)) return
        if (sapuAlun(s, w, detik)) return
    }
    w.bersihkan = -1
    w.bersihSumur = null
    w.lamaSapu = 0f
    // Sebelum bersembunyi, ikut menyalakan obor.
    if (saatObor && s.terancam <= 0f && !w.lelap && datangiObor(s, w)) {
        w.meronda = true
        return
    }
    if (!bersebelahan(w, istana)) {
        val t = kota.pintu(istana)
        if (t != null && pergiKe(w, t)) return
    }
    if (bersembunyi) w.lelap = true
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
        alihkanJalur()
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
    b.sisaPerbaikan += detik * lajuPerbaikan(b)
    val pulih = b.sisaPerbaikan.toInt()
    b.sisaPerbaikan -= pulih
    b.nyawa = minOf(b.nyawaPenuh, b.nyawa + pulih)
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
        w.muatan = (s.zaman.pajak * s.kelebihan.pajak).roundToInt()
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
    if (p < 0 || p in kota.jalan || !kota.bisaDiaspal(p)) {
        w.garapJalan = -1
        val dipesan = s.unit.filter { it !== w }.mapNotNullTo(HashSet()) { o -> o.garapJalan.takeIf { it >= 0 } }
        p = kota.petakJalanBerikut(s, dipesan) ?: return false
        w.garapJalan = p
        w.lamaKerja = 0f
    }
    val x = p % peta.lebar
    val y = p / peta.lebar
    if (hypot(x + 0.5f - w.x, y + 0.5f - w.y) > 1.6f) {
        // Petak berpohon didatangi dari sebelahnya.
        for (dy in intArrayOf(0, -1, 1)) for (dx in intArrayOf(0, -1, 1)) {
            val t = (y + dy) * peta.lebar + x + dx
            if (pergiKe(w, t)) return true
        }
        // Tak terjangkau: langsung dibuat supaya antrean tidak macet.
        kota.aspal(s, p)
        w.garapJalan = -1
        return false
    }
    w.membangun = true
    w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik
    ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
    if (w.lamaKerja >= if (peta.medan(x, y) == Medan.SUNGAI) DETIK_JEMBATAN else DETIK_JALAN) {
        kota.aspal(s, p)
        w.garapJalan = -1
    }
    return true
}

/** Sesudah semua jalan baru jadi: bongkar ruas lama yang dobel atau lebih jauh. */
internal fun Permainan.bongkarJalan(s: Pihak, w: Warga, detik: Float): Boolean {
    var p = w.bongkarJalan
    if (p < 0 || p !in kota.jalan) {
        w.bongkarJalan = -1
        val dipesan = s.unit.filter { it !== w }.mapNotNullTo(HashSet()) { o -> o.bongkarJalan.takeIf { it >= 0 } }
        // Ruas milik jalan baru yang masih dikerjakan tukang lain ditunggu dulu.
        if (s.unit.any { it.garapJalan >= 0 }) return false
        p = usang(s, dipesan) ?: return false
        w.bongkarJalan = p
        w.lamaKerja = 0f
    }
    val x = p % peta.lebar
    val y = p / peta.lebar
    if (hypot(x + 0.5f - w.x, y + 0.5f - w.y) > 1.6f && pergiKe(w, p)) return true
    w.membangun = true
    w.arah = arahKe(x + 0.5f - w.x, y + 0.5f - w.y)
    val tadi = w.lamaKerja
    w.lamaKerja += detik
    ketukan(w, tadi, SELANG_PALU, Bunyi.BANGUN)
    if (w.lamaKerja >= DETIK_BONGKAR) {
        // Rencana bisa berubah selama dikerjakan.
        if (usang(s, emptySet(), p) == p) kota.bongkar(p)
        w.bongkarJalan = -1
    }
    return true
}

internal fun Permainan.usang(s: Pihak, dipesan: Set<Int>, hanya: Int = -1) =
    kota.petakUsang(s, dipesan, hanya)

/** Obor di dekat peronda menyala. */
internal fun Permainan.nyalakanObor() {
    for (s in pihak) {
        val gelap = kota.oborMilik(s).filter { !it.nyala }
        if (gelap.isEmpty()) continue
        for (w in s.unit) if (w.meronda) for (o in gelap) if (hypot(o.x - w.x, o.y - w.y) < 1.4f) o.nyala = true
    }
}
