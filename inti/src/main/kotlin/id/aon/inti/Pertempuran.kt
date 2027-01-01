package id.aon.inti

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import id.aon.inti.Permainan.Companion.AWAL_SERANG
import id.aon.inti.Permainan.Companion.DETIK_AMAN
import id.aon.inti.Permainan.Companion.DETIK_KEDIP
import id.aon.inti.Permainan.Companion.DETIK_TABIB
import id.aon.inti.Permainan.Companion.DETIK_TENANG
import id.aon.inti.Permainan.Companion.JANGKAUAN
import id.aon.inti.Permainan.Companion.JANGKAUAN_LEPAS
import id.aon.inti.Permainan.Companion.JARAK_ANTRE
import id.aon.inti.Permainan.Companion.JARAK_BANTU
import id.aon.inti.Permainan.Companion.JARAK_KEJAR
import id.aon.inti.Permainan.Companion.JARI_PANAH
import id.aon.inti.Permainan.Companion.JARI_PULIH
import id.aon.inti.Permainan.Companion.JARI_TABIB
import id.aon.inti.Permainan.Companion.JEDA_ANTRE
import id.aon.inti.Permainan.Companion.JEDA_KEJAR
import id.aon.inti.Permainan.Companion.LAJU_PANAH
import id.aon.inti.Permainan.Companion.MENARA_KE_KAPAL
import id.aon.inti.Permainan.Companion.NYAWA_SEPETAK
import id.aon.inti.Permainan.Companion.PULIH_DEKAT
import id.aon.inti.Permainan.Companion.PULIH_SENAPATI
import id.aon.inti.Permainan.Companion.PULIH_TABIB
import id.aon.inti.Permainan.Companion.RUAS_DICOBA
import id.aon.inti.Permainan.Companion.SISA_BIDIK
import id.aon.inti.Permainan.Companion.TANPA_TEMPAT

/** Kejar atau pukul sasaran. false bila [w] tidak punya sasaran. */
internal fun Permainan.bertarung(w: Warga, detik: Float): Boolean {
    w.incaran?.let {
        val terlaluJauh = w.prajurit && !w.menyerbu && !manusia(w) && hypot(it.x - w.posX, it.y - w.posY) > JARAK_KEJAR
        // Yang mencegat sambil lewat tidak terpancing jauh dari jalannya.
        val terpancing = !w.sergapX.isNaN() && hypot(it.x - w.sergapX, it.y - w.sergapY) > batasKejar(w) ||
            // Yang sangat defensif tidak melangkah mengejar sasaran pilihannya sendiri.
            !w.sergapX.isNaN() && w.sikap == Sikap.SANGAT_DEFENSIF && hypot(it.x - w.x, it.y - w.y) > jangkauan(w) &&
            !bersebelahan(w, floor(it.x).toInt(), floor(it.y).toInt(), 0, 0)
        if (it.nyawa <= 0 || it.tidur || !it.dilihat(w.pihak) || terlaluJauh || terpancing || !terjangkau(w, it) && !terpanah(w, it) && !terbidik(w, it)) {
            // Sasarannya tumbang di tengah kerumunan: ayunannya diteruskan ke lawan di sebelahnya.
            w.incaran = if (it.nyawa <= 0 && w.menyerang && w.prajurit) lawanSejangkau(w) else null
            w.petakKejar = -1
            w.jalur.clear()
            // Yang memancing dibiarkan pergi; tidak langsung dikejar lagi.
            if (terpancing) w.jedaTengok = 3f
        }
    }
    if (w.incaran == null) {
        // Yang bertahan kembali ke tempatnya sesudah lawannya pergi atau tumbang.
        if (!w.sergapX.isNaN() && w.bertahan && w.tujuanSergap < 0) {
            val t = floor(w.sergapY).toInt() * peta.lebar + floor(w.sergapX).toInt()
            if (t != petak(w) && cari(w).nomorDaratan(t) == daratan(w)) tuju(w, t)
        }
        w.sergapX = Float.NaN
    }
    w.incaranAsal?.let {
        // Pagarnya sudah jebol, olehnya atau oleh kawannya: teruskan ke sasaran semula.
        if (it.runtuh) w.incaranAsal = null
        else if (w.incaranGedung?.runtuh == true || !terhalang(w, it)) {
            w.incaranGedung = it
            w.incaranAsal = null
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
        hypot(u.x - w.x, u.y - w.y) <= jangkauan(w) ||
            w.jalur.isEmpty() && bersebelahan(w, floor(u.x).toInt(), floor(u.y).toInt(), 0, 0)
    } else bersebelahan(w, g!!) || w.jenis.jarakJauh && jarakKe(w, g) <= jangkauan(w)
    // Sudah dalam jangkauan tetapi tepat di atas orang lain: maju terus sampai ke tempatnya sendiri.
    if (dekat && (w.jalur.isEmpty() || !bertumpuk(w))) {
        w.jalur.clear()
        w.petakKejar = -1
        // Mulai dari ancang-ancang, bukan dari pose menghantam.
        if (!w.menyerang) w.lamaSerang = minOf(AWAL_SERANG * w.jedaSerang, w.jedaSerang - w.pulihSerang)
        w.menyerang = true
        val dx = (u?.x ?: (g!!.x + 0.5f)) - w.x
        val dy = (u?.y ?: (g!!.y + 0.5f)) - w.y
        // Tepat setitik dengan lawannya: tetap menghadap ke arah semula.
        if (hypot(dx, dy) > 0.05f) w.arah = arahKe(dx, dy)
        w.lamaSerang += detik
        if (w.lamaSerang >= w.jedaSerang) {
            w.lamaSerang -= w.jedaSerang
            w.pulihSerang = w.jedaSerang
            when {
                w.jenis.jarakJauh -> lepasPanah(w, u, g)
                u != null -> { lukai(u, w); if (w.jenis == JenisUnit.GAJAH) injak(w, u) else if (w.jenis.khas != null) sapu(w, u) }
                else -> gempur(g!!, w)
            }
            w.lari = 0f
            if (w.tabuh < Khas.TABUH_PENUH && (w.jenis.khas?.giat ?: 0f) > 0f) w.tabuh++
        }
        return true
    }
    w.menyerang = false
    w.lamaSerang = 0f
    w.tunda -= detik
    val x = if (u != null) floor(u.x).toInt() else g!!.x
    val y = if (u != null) floor(u.y).toInt() else g!!.y
    val sasaran = y * peta.lebar + x
    // Yang barusan tidak kebagian tempat menunggu sebentar sebelum mencari lagi.
    // Kapal yang tujuannya masih dalam jarak tembak meneruskan jalurnya, tidak berganti haluan tiap sasarannya bergeser.
    if (w.jenis.laut && w.jalur.isNotEmpty() && sasaran != w.petakKejar && w.tunda <= 0f && masihTerbidik(w, x, y, g)) {
        w.petakKejar = sasaran
        w.tunda = JEDA_KEJAR
    } else if (w.jalur.isEmpty() && w.petakKejar != TANPA_TEMPAT || sasaran != w.petakKejar && w.tunda <= 0f) {
        // Kapal, dan pemanah yang membidik kapal, cukup mendekat sampai jarak tembaknya.
        val t = if (w.jenis.laut || u?.jenis?.laut == true && w.jenis.jarakJauh) tempatBidik(w, x, y, g?.setengahX ?: 0, g?.setengahY ?: 0)
            else tempatBerdiri(w, x, y, g?.setengahX ?: 0, g?.setengahY ?: 0)
            // Pemanah cukup sampai dalam jarak tembak walau sekeliling sasaran sudah penuh.
            ?: if (w.jenis.jarakJauh) pencari[w.pihak].tujuanSekitar(x, y, daratan(w), 1).firstOrNull() else null
        if (t == null && w.jenis.laut) {
            // Sasarannya terlalu jauh dari laut.
            w.incaran = null
            w.incaranGedung = null
        } else if (t == null && g != null && terhalang(w, g)) {
            // Tidak ada jalan ke sana: robohkan dulu pagar yang menghalangi.
            val pagar = penghalang(w, g)
            if (pagar != null) w.incaranAsal = g
            w.incaranGedung = pagar
        } else if (t == null) {
            w.tunda = JEDA_ANTRE
            w.petakKejar = TANPA_TEMPAT
            if (g != null) mendekat(w, g)
        } else {
            w.petakKejar = sasaran
            w.tunda = JEDA_KEJAR
            tuju(w, t)
        }
    }
    return true
}

/** Sekeliling [b] sudah penuh kawan: pindah ke ruas pagar sebelahnya, atau menunggu giliran di dekatnya. */
internal fun Permainan.mendekat(w: Warga, b: Bangunan) {
    val asal = w.incaranAsal
    if (asal != null) {
        val lain = penghalang(w, asal)
        if (lain != null && lain !== b && tempatBerdiri(w, lain.x, lain.y, lain.setengahX, lain.setengahY) != null) {
            w.incaranGedung = lain
            return
        }
    }
    if (w.jalur.isNotEmpty() || jarakKe(w, b) <= JARAK_ANTRE) return
    kerapatan.catat(pihak) { it === w }
    cari(w).tujuanSekitar(b.x, b.y, daratan(w), 1) { kerapatan.lapang(it, w.jenis) }.firstOrNull()?.let { tuju(w, it) }
}

/** Semua sisi [b] tertutup bagi [w], mis. oleh pagar; bukan sekadar penuh orang. */
internal fun Permainan.terhalang(w: Warga, b: Bangunan): Boolean {
    val asal = daratan(w)
    if (bersebelahan(w, b) || asal < 0) return false
    for (dy in -b.setengahY - 1..b.setengahY + 1) for (dx in -b.setengahX - 1..b.setengahX + 1) {
        if (abs(dx) <= b.setengahX && abs(dy) <= b.setengahY) continue
        val x = b.x + dx
        val y = b.y + dy
        if (x in 0 until peta.lebar && y in 0 until peta.tinggi && pencari[w.pihak].nomorDaratan(y * peta.lebar + x) == asal) return false
    }
    return true
}

/** Ruas pagar lawan yang paling mudah ditembus [w] dalam perjalanan ke [b]: dekat, tipis, atau sudah retak. */
internal fun Permainan.penghalang(w: Warga, b: Bangunan): Bangunan? = pihak[b.pihak].gedung
    .filter { it !== b && it.jenis.pertahanan && it.selesai && !it.runtuh }
    .sortedBy {
        hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) + 1.5f * hypot((it.x - b.x).toFloat(), (it.y - b.y).toFloat()) +
            it.nyawa / it.jenis.tahan / NYAWA_SEPETAK
    }
    .filterTo(ArrayList()) { !terhalang(w, it) }
    .let { ruas -> ruas.take(RUAS_DICOBA).firstOrNull { tempatBerdiri(w, it.x, it.y, 0, 0) != null } ?: ruas.firstOrNull() }

/** Bisa menyerang [b]: jalannya terbuka, atau hanya terhalang pagar yang bisa dirobohkan; bagi kapal, cukup dekat dari laut. */
internal fun Permainan.bisaDiserbu(w: Warga, b: Bangunan) =
    if (w.jenis.laut) w.tempur && tempatBidik(w, b.x, b.y, b.setengahX, b.setengahY) != null else !terhalang(w, b) || penghalang(w, b) != null

/** Jarak serang; sekali sudah memukul sedikit lebih longgar supaya animasinya tidak putus-putus. */
internal fun Permainan.jangkauan(w: Warga) = maxOf(w.jenis.jangkau, JANGKAUAN) + if (w.menyerang) JANGKAUAN_LEPAS - JANGKAUAN else 0f

/** Jarak ke tepi bangunan terdekat. */
internal fun Permainan.jarakKe(w: Warga, b: Bangunan) = hypot(
    maxOf(0f, abs(w.x - b.x - 0.5f) - b.setengahX - 0.5f), maxOf(0f, abs(w.y - b.y - 0.5f) - b.setengahY - 0.5f),
)

internal fun Permainan.tingkatIlmu(w: Warga, i: Ilmu) = if (w.prajurit) pihak[w.pihak].ilmu[i.ordinal] else 0

/** Kerusakan satu serangan sesudah keunggulan jenis, tempaan bengkel, dan satuan khas; paling sedikit 1. */
internal fun Permainan.kerusakan(penyerang: Warga, korban: Warga): Int = maxOf(
    1,
    (penyerang.daya * penyerang.jenis.unggul(korban.jenis) * seranganKhas(penyerang, korban) * tahananKhas(korban, penyerang.jenis.jarakJauh) *
        (1f + Ilmu.BILAH_PER_TINGKAT * tingkatIlmu(penyerang, Ilmu.BILAH)) *
        (1f - Ilmu.PERISAI_PER_TINGKAT * tingkatIlmu(korban, Ilmu.PERISAI))).roundToInt(),
)

/** Pengali serangan [w] dari kemampuannya sendiri, kawan yang menyemangatinya, dan lawan yang menggentarkannya. */
internal fun Permainan.seranganKhas(w: Warga, korban: Warga): Float {
    var n = 1f
    w.jenis.khas?.let { k ->
        if (korban.nyawa >= korban.nyawaPenuh) n *= k.utuh
        if (korban.nyawa * 2 <= korban.nyawaPenuh) n *= k.sekarat
        if (w.lari >= Khas.JARAK_TERJANG) n *= k.terjang
        n *= 1f + k.amuk * (1f - w.nyawa.toFloat() / w.nyawaPenuh).coerceIn(0f, 1f)
    }
    pihak[w.pihak].satuanKhas?.let { if (it.khas!!.semangat != 1f && didampingi(w, it, w.pihak)) n *= it.khas.semangat }
    pihak[korban.pihak].satuanKhas?.let { if (it.khas!!.gentar != 1f && didampingi(w, it, korban.pihak)) n *= it.khas.gentar }
    return n
}

/** Pengali kerusakan yang diterima [w] dari kemampuannya sendiri dan kawan yang melindunginya. */
internal fun Permainan.tahananKhas(w: Warga, jauh: Boolean): Float {
    var n = 1f
    w.jenis.khas?.let { k ->
        if (jauh) n *= k.tahanPanah
        if (k.tahanHutan != 1f && diHutan(w)) n *= k.tahanHutan
        if (k.tahanKota != 1f && pihak[w.pihak].gedung.any { it.selesai && !it.runtuh && jarakKe(w, it) <= Khas.JARI_KOTA }) n *= k.tahanKota
    }
    pihak[w.pihak].satuanKhas?.let { if (it.khas!!.lindungi != 1f && didampingi(w, it, w.pihak)) n *= it.khas.lindungi }
    return n
}

/** Ada [jenis] lain milik pihak [nomor] di dekat [w]. */
internal fun Permainan.didampingi(w: Warga, jenis: JenisUnit, nomor: Int): Boolean {
    sekitar(w.x, w.y, Khas.JARI_PENGARUH) { o ->
        if (o !== w && o.jenis == jenis && o.pihak == nomor && o.nyawa > 0 && !o.tidur && hypot(o.x - w.x, o.y - w.y) <= Khas.JARI_PENGARUH) return true
    }
    return false
}

internal fun Permainan.diHutan(w: Warga) = peta.medan(w.x.toInt(), w.y.toInt()) == Medan.HUTAN

/** Pemanah bisa mengenai lawan di balik pagar. */
internal fun Permainan.terpanah(w: Warga, o: Warga) = w.jenis.jarakJauh && hypot(o.x - w.x, o.y - w.y) <= jangkauan(w)

/**
 * Petak terdekat bagi [w] yang membuat persegi panjang berpusat (x, y) berjari [rx], [ry] masuk
 * jarak tembaknya; yang lowong didahulukan. null bila tidak ada.
 */
internal fun Permainan.tempatBidik(w: Warga, x: Int, y: Int, rx: Int, ry: Int): Int? {
    val cari = cari(w)
    val nomor = daratan(w)
    val jangkau = w.jenis.jangkau - SISA_BIDIK
    val r = jangkau.toInt() + 1
    kerapatan.catat(pihak) { it === w }
    var terbaik: Int? = null
    var nilai = Float.MAX_VALUE
    for (ty in maxOf(0, y - ry - r)..minOf(peta.tinggi - 1, y + ry + r)) for (tx in maxOf(0, x - rx - r)..minOf(peta.lebar - 1, x + rx + r)) {
        val t = ty * peta.lebar + tx
        if (cari.nomorDaratan(t) != nomor || hypot(maxOf(0, abs(tx - x) - rx) + 0f, maxOf(0, abs(ty - y) - ry) + 0f) > jangkau) continue
        val jarak = hypot(tx + 0.5f - w.x, ty + 0.5f - w.y) + if (kerapatan.lapang(t, w.jenis)) 0f else 20f
        if (jarak < nilai) { nilai = jarak; terbaik = t }
    }
    return terbaik
}

/** Ujung jalur [w] masih membuat sasaran di (x, y), atau bangunan [g], masuk jarak tembaknya. */
internal fun Permainan.masihTerbidik(w: Warga, x: Int, y: Int, g: Bangunan?): Boolean {
    val (tx, ty) = w.jalur.lastOrNull() ?: return false
    val dx = maxOf(0, abs(tx.toInt() - x) - (g?.setengahX ?: 0))
    val dy = maxOf(0, abs(ty.toInt() - y) - (g?.setengahY ?: 0))
    return hypot(dx + 0f, dy + 0f) <= w.jenis.jangkau - SISA_BIDIK
}

/** Dari darat ke laut atau sebaliknya: ada tempat yang bisa dicapai [w] untuk menembak [o]. */
internal fun Permainan.terbidik(w: Warga, o: Warga): Boolean {
    if (!w.jenis.jarakJauh || w.jenis.laut == o.jenis.laut) return false
    val cari = cari(w)
    val nomor = daratan(w)
    val jangkau = w.jenis.jangkau - SISA_BIDIK
    val r = jangkau.toInt() + 1
    val ox = o.x.toInt()
    val oy = o.y.toInt()
    for (dy in -r..r) for (dx in -r..r) {
        if (ox + dx !in 0 until peta.lebar || oy + dy !in 0 until peta.tinggi || hypot(dx + 0f, dy + 0f) > jangkau) continue
        if (cari.nomorDaratan((oy + dy) * peta.lebar + ox + dx) == nomor) return true
    }
    return false
}

/** Bisakah [w] melukai [o] sekarang atau sesudah mendekat; kapal di lepas pantai hanya bisa dipanah. */
internal fun Permainan.bisaMelawan(w: Warga, o: Warga) = w.jenis.daya > 0 && (terjangkau(w, o) || terpanah(w, o) || terbidik(w, o))

internal fun Permainan.panahMenara(b: Bangunan, u: Warga, nomor: Int) {
    val x = b.x + 0.5f
    val y = b.y + 0.5f
    catat(Bunyi.PANAH, x, y, b.pihak)
    // Dilepas beruntun, tidak serempak.
    val lama = maxOf(0.12f, hypot(u.x - x, u.y - y) / LAJU_PANAH)
    terbang.add(Panah(x, y, null, u, null, u.x, u.y, b).also { it.lama = lama; it.terbang = -0.09f * nomor })
}

/** Panah [w] ke [sasaran] atau [g]; bila sasaran itu sudah pasti tumbang, yang di dekatnya yang dibidik. */
internal fun Permainan.lepasPanah(w: Warga, sasaran: Warga?, g: Bangunan?) {
    val u = if (sasaran != null && akanGugur(sasaran)) lawanSejangkau(w, sasaran) ?: sasaran else sasaran
    val x = u?.x ?: (g!!.x + 0.5f)
    val y = u?.y ?: (g!!.y + 0.5f)
    catat(if (w.jenis == JenisUnit.JUNG_PERANG) Bunyi.CETBANG else Bunyi.PANAH, w.x, w.y, w.pihak)
    terbang.add(Panah(w.x, w.y, w, u, g, x, y).also { it.lama = maxOf(0.12f, hypot(x - w.x, y - w.y) / LAJU_PANAH) })
}

internal fun Permainan.lukaPanah(p: Panah, korban: Warga) =
    if (p.menara != null) lukaMenara(p.menara, korban) else kerusakan(p.penyerang!!, korban)

/** Anak panah yang sudah melayang ke [u] cukup untuk menumbangkannya. */
internal fun Permainan.akanGugur(u: Warga) =
    terbang.isNotEmpty() && terbang.sumOf { if (it.sasaran === u) lukaPanah(it, u) else 0 } >= u.nyawa

/**
 * Lawan yang bisa langsung diserang [w] dari tempatnya berdiri; yang bersenjata didahulukan.
 * Selagi merobohkan bangunan hanya yang bersenjata. [dekat] = sasaran semula seorang pemanah:
 * dicari yang terdekat dengannya dan belum pasti tumbang.
 */
internal fun Permainan.lawanSejangkau(w: Warga, dekat: Warga? = null): Warga? {
    val jangkau = jangkauan(w)
    val pusat = dekat ?: w
    var pilihan: Warga? = null
    var nilai = Float.MAX_VALUE
    lawanSekitar(w.pihak, w.x, w.y, jangkau) { o, _ ->
        if ((o.tempur || w.incaranGedung == null) && (w.jenis.jarakJauh || terjangkau(w, o)) && (dekat == null || !akanGugur(o))) {
            val n = hypot(o.x - pusat.x, o.y - pusat.y) + if (o.tempur) 0f else jangkau
            if (n < nilai || n == nilai && o.id < pilihan!!.id) { nilai = n; pilihan = o }
        }
    }
    return pilihan
}

/**
 * Panah mengikuti sasarannya dan melukai satu orang saat tiba. Bila sasarannya keburu gugur atau
 * masuk bangunan, yang kena ialah lawan yang berdiri bertumpuk di titik itu, kalau ada.
 */
internal fun Permainan.terbangkanPanah(detik: Float) {
    if (terbang.isEmpty()) return
    for (p in terbang) {
        p.sasaran?.let { p.x1 = it.x; p.y1 = it.y }
        p.terbang += detik
        if (p.terbang < p.lama) continue
        if (p.peluru) percik(p)
        if (p.sasaran == null) {
            gempur(p.gedung!!, p.penyerang!!)
            continue
        }
        var kena = p.sasaran.takeIf { it.nyawa > 0 && !it.tidur }
        if (kena == null) {
            var nilai = JARI_PANAH
            sekitar(p.x1, p.y1, JARI_PANAH) { o ->
                val jarak = hypot(o.x - p.x1, o.y - p.y1)
                if (o.pihak == p.sasaran.pihak && o.nyawa > 0 && !o.tidur && jarak <= nilai && (jarak < nilai || o.id < (kena?.id ?: Int.MAX_VALUE))) { nilai = jarak; kena = o }
            }
        }
        val korban = kena ?: continue
        if (p.menara != null) lukaiOlehMenara(korban, p.menara) else lukai(korban, p.penyerang!!)
    }
    terbang.removeAll { it.terbang >= it.lama }
}

/** Pecahan peluru cetbang melukai lawan di sekitar titik jatuhnya. */
internal fun Permainan.percik(p: Panah) {
    val kapal = p.penyerang!!
    val dekat = ArrayList<Warga>()
    lawanSekitar(kapal.pihak, p.x1, p.y1, JenisUnit.JARI_LEDAK) { o, _ -> if (o !== p.sasaran) dekat.add(o) }
    for (o in dekat) lukai(o, kapal, JenisUnit.BAGIAN_LEDAK)
}

/**
 * Terjangan gajah: semua lawan lain di sekitar sasaran, atau tepat di bawah kaki gajahnya, terluka
 * sekali menurut jaraknya. Yang bertumpuk setitik terkena sama berat.
 */
internal fun Permainan.injak(gajah: Warga, sasaran: Warga) {
    val dekat = ArrayList<Warga>()
    lawanSekitar(gajah.pihak, gajah.x, gajah.y, JenisUnit.JARI_INJAK * 2 + JANGKAUAN_LEPAS) { o, _ -> if (o !== sasaran && !o.jenis.laut) dekat.add(o) }
    for (o in dekat) {
        val jarak = minOf(hypot(o.x - sasaran.x, o.y - sasaran.y), hypot(o.x - gajah.x, o.y - gajah.y) + JenisUnit.INTI_INJAK)
        val bagian = JenisUnit.bagianInjak(jarak)
        if (bagian > 0f) lukai(o, gajah, bagian)
    }
}

/** Ayunan senjata yang ikut mengenai lawan di sebelah sasarannya. */
internal fun Permainan.sapu(w: Warga, sasaran: Warga) {
    val bagian = w.jenis.khas!!.ayun
    if (bagian <= 0f) return
    val dekat = ArrayList<Warga>()
    lawanSekitar(w.pihak, sasaran.x, sasaran.y, Khas.JARI_AYUN) { o, _ -> if (o !== sasaran && !o.jenis.laut) dekat.add(o) }
    for (o in dekat) lukai(o, w, bagian)
}

/** Racun melukai sekali tiap detik; yang gugur karenanya terhitung kemenangan penyumpitnya. */
internal fun Permainan.keracunan(w: Warga, detik: Float) {
    val sebelum = ceil(w.racun).toInt()
    w.racun = maxOf(0f, w.racun - detik)
    if (ceil(w.racun).toInt() < sebelum) {
        kurangi(w, w.dayaRacun)
        if (w.nyawa <= 0) w.racunDari?.let { menang(it, w) }
    }
    if (w.racun <= 0f || w.nyawa <= 0) { w.racun = 0f; w.racunDari = null }
}

/** [w] baru saja menumbangkan [korban]. */
internal fun Permainan.menang(w: Warga, korban: Warga) {
    if (!korban.tempur && (!korban.pegawai || korban.tukang)) return
    naikkanPangkat(w)
    val k = w.jenis.khas ?: return
    if (k.upeti > 0) pihak[w.pihak].stok[Sumber.EMAS.ordinal] += k.upeti
    if (k.pulihMenang > 0f && w.nyawa > 0) w.nyawa = minOf(w.nyawaPenuh, w.nyawa + (w.nyawaPenuh * k.pulihMenang).roundToInt())
}

internal fun Permainan.lukaMenara(b: Bangunan, korban: Warga) = (pertahanan.daya(b) * tahananKhas(korban, true) * (if (korban.jenis.laut) MENARA_KE_KAPAL else JenisUnit.PEMANAH.unggul(korban.jenis)) *
    (1f - Ilmu.PERISAI_PER_TINGKAT * tingkatIlmu(korban, Ilmu.PERISAI))).roundToInt()

internal fun Permainan.lukaiOlehMenara(korban: Warga, b: Bangunan) {
    menyerbu(b.pihak, korban.pihak)
    kurangi(korban, lukaMenara(b, korban))
    if (korban.nyawa <= 0 || b.runtuh || !korban.tempur) return
    // Pasukan yang sedang tidak disuruh apa-apa mendatangi menaranya.
    if (korban.bertempur || korban.mundur || korban.masukKe != null || korban.naikKe != null || korban.berjalan && manusia(korban)) return
    if (if (korban.jenis.laut) bisaDiserbu(korban, b) else bisaDidatangi(korban, b)) korban.incaranGedung = b
}

internal fun Permainan.lukai(korban: Warga, penyerang: Warga, bagian: Float = 1f) {
    if (korban.nyawa <= 0 || korban.tidur) return
    menyerbu(penyerang.pihak, korban.pihak)
    if (tertangkis(korban, penyerang)) catat(Bunyi.PUKUL, korban.x, korban.y, korban.pihak)
    else {
        kurangi(korban, (kerusakan(penyerang, korban) * bagian).roundToInt())
        if (korban.nyawa <= 0) { menang(penyerang, korban); return }
        penyerang.jenis.khas?.let { k ->
            if (k.racun > 0 && !korban.jenis.laut) {
                korban.racun = Khas.LAMA_RACUN
                korban.dayaRacun = k.racun + penyerang.tingkat / 2
                korban.racunDari = penyerang
            }
            if (k.menahan) korban.tertahan = Khas.LAMA_TERTAHAN
        }
    }
    // Panah bisa datang dari pemanah yang sudah gugur.
    if (penyerang.nyawa <= 0) return
    // Balas: lawan selalu; unit pemain hanya bila tidak sedang diperintah mengerjakan hal lain.
    val bebas = !korban.berjalan && (korban.prajurit || korban.tugas == null && korban.proyek == null)
    if (korban.tukang) pihak[korban.pihak].terancam = DETIK_AMAN
    if (korban.incaran == null && korban.jenis != JenisUnit.TELIK && korban.jenis != JenisUnit.PENYUSUP && !korban.mundur && !korban.tukang && korban.masukKe == null && !korban.lindung && korban.naikKe == null &&
        (!manusia(korban) || korban.pegawai || bebas) && bisaMelawan(korban, penyerang)
    ) {
        korban.incaran = penyerang
        if (manusia(korban)) {
            tandaiTempat(korban)
            bunyikanSiaga(korban, penyerang)
        }
    }
    if (!manusia(korban)) panggil(pihak[korban.pihak], korban.x, korban.y, penyerang)
}

/** Pukulan ini ditangkis [korban]; hantaman gajah dan panah tidak bisa ditangkis. */
internal fun Permainan.tertangkis(korban: Warga, penyerang: Warga): Boolean {
    val tiap = korban.jenis.khas?.tangkis ?: 0
    if (tiap == 0 || penyerang.jenis.jarakJauh || penyerang.jenis.golongan == JenisUnit.GAJAH) return false
    korban.tangkisan = (korban.tangkisan + 1) % tiap
    return korban.tangkisan == 0
}

internal fun Permainan.kurangi(korban: Warga, luka: Int) {
    if (korban.pihak == sudut) peringatkan(korban.x, korban.y)
    catat(Bunyi.PUKUL, korban.x, korban.y, korban.pihak)
    korban.kena = DETIK_KEDIP
    korban.lamaTenang = 0f
    korban.nyawa -= maxOf(1, luka)
    if (korban.nyawa > 0) return
    korban.jalur.clear()
    if (korban.jenis.laut) pelayaran.karam(korban)
    gugur.add(Jenazah(korban.x, korban.y, korban.pihak, korban.arah, korban.jenis))
    catat(if (korban.jenis.laut) Bunyi.KARAM else Bunyi.GUGUR, korban.x, korban.y, korban.pihak)
}

internal fun Permainan.naikkanPangkat(w: Warga) {
    if (!w.prajurit || w.nyawa <= 0) return
    val lama = w.pangkat
    val nyawaLama = w.nyawaPenuh
    w.kalahkan++
    if (w.pangkat == lama) return
    w.nyawa += w.nyawaPenuh - nyawaLama
    catat(Bunyi.PANGKAT, w.x, w.y, w.pihak)
}

/**
 * Yang terluka pulih di dekat candi atau istananya sendiri sesudah beberapa saat tidak
 * bertarung, dan lebih cepat di dekat balai tabib; Senapati pulih di mana saja.
 */
internal fun Permainan.pulihkanPasukan(detik: Float) {
    for (s in pihak) {
        if (s.gedung.isEmpty()) continue
        val tabib = s.gedung.filter { it.jenis == JenisBangunan.BALAI_TABIB && it.selesai && !it.runtuh }
        val dermaga = s.gedung.filter { it.jenis.pesisir && it.selesai && !it.runtuh }
        for (w in s.unit) {
            w.pulih = false
            w.lamaTenang = if (w.menyerang) 0f else w.lamaTenang + detik
            if (w.lamaTenang > Khas.LAMA_GIAT) w.tabuh = 0
            if (w.nyawa <= 0 || w.nyawa >= w.nyawaPenuh || w.lamaTenang < DETIK_TABIB) continue
            // Kapal diperbaiki di dermaga, orang diobati tabib.
            val diobati = (if (w.jenis.laut) dermaga else tabib).any { jarakKe(w, it) <= JARI_TABIB }
            if (!diobati && w.lamaTenang < DETIK_TENANG) continue
            val dekat = w.didalam != null || w.jenis.khas?.tahanHutan.let { it != null && it != 1f } && diHutan(w) || !w.jenis.laut && (!s.candi.runtuh && jarakKe(w, s.candi) <= JARI_PULIH ||
                s.istana?.let { jarakKe(w, it) <= JARI_PULIH } == true)
            if (!diobati && !dekat && w.pangkat != Pangkat.SENAPATI) continue
            w.pulih = true
            w.sisaPulih += detik * w.nyawaPenuh * s.kelebihan.pulih * (if (diobati) PULIH_TABIB else if (dekat) PULIH_DEKAT else PULIH_SENAPATI)
            val n = w.sisaPulih.toInt()
            w.sisaPulih -= n
            w.nyawa = minOf(w.nyawaPenuh, w.nyawa + n)
        }
    }
}

/** Pasukan yang sedang berjalan mencegat lawan yang ditemuinya, lalu meneruskan perjalanan. */
internal fun Permainan.sergap(w: Warga, detik: Float) {
    val t = w.tujuanSergap
    if (w.jalur.isEmpty()) {
        if (petak(w) == t || cari(w).nomorDaratan(t) != daratan(w)) { w.tujuanSergap = -1; return }
        tuju(w, t)
        // Tujuannya sudah tertutup atau tidak ada jalan lagi.
        if (w.jalur.size <= 1) w.tujuanSergap = -1
    }
    w.jedaTengok -= detik
    if (w.jedaTengok > 0f) return
    w.jedaTengok = JEDA_KEJAR
    val lawan = lawanDekat(w, pandang(w)) ?: return
    w.incaran = lawan
    w.sergapX = w.x
    w.sergapY = w.y
    w.jalur.clear()
    bunyikanSiaga(w, lawan)
}

internal fun Permainan.gempur(b: Bangunan, penyerang: Warga) {
    if (b.runtuh) return
    menyerbu(penyerang.pihak, b.pihak)
    if (b.pihak == sudut) peringatkan(b.x.toFloat(), b.y.toFloat())
    catat(Bunyi.PUKUL, b.x.toFloat(), b.y.toFloat(), b.pihak)
    pihak[b.pihak].terancam = DETIK_AMAN
    val luka = penyerang.daya * penyerang.jenis.gempur * (if (penyerang.jenis.golongan == JenisUnit.GAJAH) 1f else b.jenis.tahan) * (1f + Ilmu.BILAH_PER_TINGKAT * tingkatIlmu(penyerang, Ilmu.BILAH))
    b.nyawa = maxOf(0, b.nyawa - maxOf(1, luka.roundToInt()))
    if (penyerang.jenis == JenisUnit.PENYUSUP && b.selesai && !b.runtuh) b.api = maxOf(b.api, Intai.LAMA_API)
    if (!pihak[b.pihak].manusia && penyerang.nyawa > 0) panggil(pihak[b.pihak], b.x + 0.5f, b.y + 0.5f, penyerang)
    if (b.runtuh) { b.api = 0f; b.sisaApi = 0f; runtuhkan(b) }
}

internal fun Permainan.runtuhkan(b: Bangunan) {
    singkirkan(b)
    b.daftarLatih.clear()
    b.sedangDiisi = false
    catat(Bunyi.ROBOH, b.x.toFloat(), b.y.toFloat(), b.pihak)
    if (b.jenis == JenisBangunan.CANDI && !pihak[b.pihak].kalah) kalahkan(pihak[b.pihak])
}

/** Bangunan pusat [s] roboh: orangnya bubar, kotanya ditinggalkan. Yang terakhir berdiri menang. */
internal fun Permainan.kalahkan(s: Pihak) {
    s.kalah = true
    s.berlindung = false
    for (b in s.gedung) {
        pertahanan.kosongkan(b)
        b.daftarLatih.clear()
        if (b.runtuh) continue
        b.nyawa = 0
        b.sedangDiisi = false
        b.kawanan = null
        singkirkan(b)
    }
    for (w in s.unit) w.nyawa = 0
    kota.bubar(s)
    val x = s.candi.x.toFloat()
    val y = s.candi.y.toFloat()
    val berdiri = pihak.filter { !it.kalah }
    if (berdiri.size == 1) {
        hasil = berdiri[0].nomor
        catat(if (hasil == sudut) Bunyi.MENANG else Bunyi.KALAH, x, y, sudut)
    } else catat(if (s === saya) Bunyi.KALAH else Bunyi.KERAJAAN_RUNTUH, x, y, s.nomor)
}

/** Prajurit [s] di sekitar (x, y) datang membantu. */
internal fun Permainan.panggil(s: Pihak, x: Float, y: Float, penyerang: Warga) {
    for (o in s.unit) if (o.tempur && o.jenis != JenisUnit.TELIK && o.jenis != JenisUnit.PENYUSUP && o.nyawa > 0 && !o.tidur && !o.mundur && o.incaran == null && o.naikKe == null && hypot(o.x - x, o.y - y) <= JARAK_BANTU && bisaMelawan(o, penyerang)) {
        o.incaran = penyerang
        o.jalur.clear()
    }
}
