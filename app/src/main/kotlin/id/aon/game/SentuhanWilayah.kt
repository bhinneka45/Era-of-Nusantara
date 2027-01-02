package id.aon.game

import id.aon.inti.rencanaJalanVasal
import id.aon.inti.StatusKampung
import id.aon.inti.statusKampung
import id.aon.inti.dijelajahi
import id.aon.inti.terpantau
import id.aon.inti.tampak
import android.os.SystemClock
import android.view.MotionEvent
import android.view.ViewConfiguration
import id.aon.game.TampilanWilayah.Companion.KENTONGAN
import id.aon.game.TampilanWilayah.Kelompok
import id.aon.game.TampilanWilayah.Sentuhan
import id.aon.inti.Bangunan
import id.aon.inti.Ilmu
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.Latihan
import id.aon.inti.Permainan
import id.aon.inti.Sumber
import id.aon.inti.Warga
import id.aon.inti.alasanTidakBisaPindah
import id.aon.inti.pasarBuka
import id.aon.inti.puingDekat
import id.aon.inti.sumberKota
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

internal fun TampilanWilayah.layarX(w: Warga) = kamera.keLayarX(w.x, w.y)

/** Tengah badan warga di layar, sedikit di atas titik kakinya. */
internal fun TampilanWilayah.badanY(w: Warga) = kamera.keLayarY(w.x, w.y) - kamera.skala *
    if (w.jenis.laut) LukisKapal.tengah(w.jenis) else Postur.dari(w.jenis).tengah

internal fun TampilanWilayah.wargaDi(x: Float, y: Float) = terdekat(permainan.warga.filter { !it.tidur && !it.pegawai }, x, y)

/** Unit yang badannya kena ketuk; gajah, kuda, dan kapal lebih besar, jadi lebih mudah kena. */
internal fun TampilanWilayah.terdekat(unit: List<Warga>, x: Float, y: Float): Warga? {
    fun jarak(w: Warga) = hypot(layarX(w) - x, badanY(w) - y) -
        if (w.jenis.laut) minOf(kamera.skala * LukisKapal.setengahPanjang(w.jenis) * 0.6f, 30 * dp)
        else if (Postur.dari(w.jenis) != Postur.ORANG) minOf(kamera.skala * 0.4f, 24 * dp) else 0f
    return unit.minByOrNull(::jarak)?.takeIf { jarak(it) < 24 * dp }
}

internal fun TampilanWilayah.tengahX(e: MotionEvent, kecuali: Int): Float {
    var j = 0f
    var n = 0
    for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getX(i); n++ }
    return j / n
}

internal fun TampilanWilayah.tengahY(e: MotionEvent, kecuali: Int): Float {
    var j = 0f
    var n = 0
    for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getY(i); n++ }
    return j / n
}

internal fun TampilanWilayah.selesai(x: Float, y: Float) {
    when (sentuhan) {
        Sentuhan.TOMBOL -> {
            val a = aksiDitekan
            val tawaran = tawaranDitekan
            tawaranDitekan = null
            if (tawaran != null) {
                if (tawaran.kotak.contains(x, y)) tawaran.jalankan()
                return
            }
            val panah = listOf(hud.panahKiri, hud.panahKanan).indexOfFirst { it.contains(x, y) && it.contains(awalX, awalY) }
            if (a != null) {
                if (a.kotak.contains(x, y)) a.jalankan()
            } else if (panah >= 0) {
                gulirBangun.halaman(if (panah == 0) -1 else 1, 56 * dp)
            } else if (hud.tombolMenu.contains(x, y) && hud.tombolMenu.contains(awalX, awalY)) {
                menu()
            } else if (hud.tombolObrolan.contains(x, y) && hud.tombolObrolan.contains(awalX, awalY)) {
                obrolan()
            } else if (hud.tombolKecepatan.any { it.contains(x, y) && it.contains(awalX, awalY) }) {
                val k = hud.tombolKecepatan.indexOfFirst { it.contains(x, y) && it.contains(awalX, awalY) }
                kecepatan = k
                pesan = when (k) {
                    0 -> "Permainan dijeda"
                    1 -> "Kecepatan normal (1×)"
                    else -> "Kecepatan ${k}×"
                }
            } else when (tombol.indexOfFirst { it.contains(x, y) && it.contains(awalX, awalY) }) {
                0 -> { bersihkan(); permainan.pilihSemua(); pesanPilihan() }
                1 -> { bersihkan(); permainan.pilihYang { !it.prajurit }; pesanPilihan() }
                2 -> { bersihkan(); pilihPasukan(); pesanPilihan() }
                3 -> {
                    modeBlok = !modeBlok
                    pesan = if (modeBlok) "Mode Blok: seret satu jari untuk memilih" else "Mode Blok mati"
                }
                4 -> { bersihkan(); permainan.batalPilih(); pesan = "Pilihan dibatalkan" }
            }
        }
        Sentuhan.SAMPING -> when {
            sampingDitekan < 0 || !tombolSamping[sampingDitekan].contains(x, y) -> {}
            sampingDitekan == 0 -> wargaMenganggur()
            sampingDitekan == KENTONGAN -> {
                val berlindung = !permainan.berlindung
                if (suruh.kentongan()) pesan = if (berlindung) "Kentongan dipukul: warga berlindung. Ketuk lagi bila sudah aman"
                else "Sudah aman: semua kembali ke pekerjaannya"
            }
            else -> panggilRegu(sampingDitekan)
        }
        // Ucapan yang diketuk dibalas; jangan sampai menjadi perintah ke tempat yang tertutup olehnya.
        Sentuhan.TUNGGU -> if (hud.kotakUcapan.contains(x, y)) obrolan() else ketuk(x, y)
        Sentuhan.KOTAK -> if (hypot(x - awalX, y - awalY) <= geserMin) ketuk(x, y) else {
            val kiri = minOf(awalX, x); val kanan = maxOf(awalX, x)
            val atas = minOf(awalY, y); val bawah = maxOf(awalY, y)
            bersihkan()
            permainan.pilihYang { layarX(it) in kiri..kanan && badanY(it) in atas..bawah }
            pesanPilihan()
        }
        Sentuhan.TARIK -> if (!serangDi(x, y)) jalan(x, y)
        else -> {}
    }
}

/** Mulai menarik pagar. Dari ujung garis yang sudah ada berarti memanjangkan atau memindah ujung itu. */
internal fun TampilanWilayah.mulaiGaris(x: Float, y: Float) {
    val t = petakDi(x, y)
    val a = pangkal
    val b = ujung
    fun dekat(u: Pair<Int, Int>?) = u != null && maxOf(abs(u.first - t.first), abs(u.second - t.second)) <= 1
    if (garis != null && !dekat(b) && dekat(a)) { pangkal = b; ujung = a }
    else if (garis == null || !dekat(b)) pangkal = if (garis == null && dekat(a)) a else sambungan(t)
    tarikGaris(x, y)
}

internal fun TampilanWilayah.tarikGaris(x: Float, y: Float) {
    val t = petakDi(x, y)
    if (t == ujung && garis != null) return
    ujung = t
    susunGaris()
}

/** Dekat pagar atau menara sendiri: menyambung tepat ke sana. */
internal fun TampilanWilayah.sambungan(t: Pair<Int, Int>): Pair<Int, Int> {
    val b = permainan.bangunan.filter { it.jenis.pertahanan && !it.runtuh && maxOf(abs(it.x - t.first), abs(it.y - t.second)) <= 1 }
        .minByOrNull { abs(it.x - t.first) + abs(it.y - t.second) } ?: return t
    return b.x to b.y
}

internal fun TampilanWilayah.susunGaris() {
    val jenis = rencana ?: return
    val (x0, y0) = pangkal ?: return
    val (x1, y1) = ujung ?: return
    val r = permainan.rencanaPagar(jenis, x0, y0, x1, y1)
    garis = r
    val gerbang = if (r.gerbang > 0) " (${r.gerbang} gerbang di atas jalan)" else ""
    val potong = if (r.terpotong) "; yang di luar tanah kota dilewati" else ""
    pesan = permainan.alasanTidakBisaPagar(r) ?: "Tekan Letakkan$gerbang, atau tarik lagi ujungnya$potong"
}

/** Jari mulai di atas rancangan bangunan: seretan berikutnya memindah rancangannya, bukan petanya. */
internal fun TampilanWilayah.pegangRancangan(x: Float, y: Float): Boolean {
    val jenis = rencana ?: return false
    val (px, py) = petakDi(x, y)
    // Gambarnya menjulang di atas tapaknya, jadi menyentuh badannya juga boleh.
    val kena = floatArrayOf(0f, 0.7f, 1.4f).any { turun ->
        val (tx, ty) = petakDi(x, y + turun * kamera.skala)
        maxOf(abs(tx - rencanaX), abs(ty - rencanaY)) <= maxOf(jenis.setengah, 1)
    }
    pegangX = px - rencanaX
    pegangY = py - rencanaY
    return kena
}

internal fun TampilanWilayah.seretRancangan(x: Float, y: Float) {
    val (px, py) = petakDi(x, y)
    taruhRancangan(px - pegangX, py - pegangY)
}

internal fun TampilanWilayah.taruhRancangan(px: Int, py: Int) {
    val jenis = rencana ?: return
    // Tepi pantai berkelok, jadi dermaga bergeser sendiri ke letak sah di dekatnya.
    val geser = if (jenis.pesisir) permainan.letakTerdekat(jenis, px, py)?.takeIf { (x, y) -> maxOf(abs(x - px), abs(y - py)) <= 3 } else null
    val x = geser?.first ?: px
    val y = geser?.second ?: py
    if (x == rencanaX && y == rencanaY && sentuhan == Sentuhan.RANCANGAN) return
    rencanaX = x
    rencanaY = y
    pesan = permainan.alasanLetak(jenis, x, y, pindahan) ?: if (pindahan == null) "Tekan Letakkan" else "Tekan Pindahkan"
}

/** Jari di tepi layar saat menarik pagar atau rancangan: peta ikut bergeser. */
internal fun TampilanWilayah.geserTepi() {
    if (sentuhan != Sentuhan.PAGAR && sentuhan != Sentuhan.RANCANGAN) return
    val tepi = 36 * dp
    val laju = 5 * dp
    val dx = if (kiniX < tepi) laju else if (kiniX > width - tepi) -laju else 0f
    val dy = if (kiniY < hud.batasAtas + tepi) laju else if (kiniY > height - tepi) -laju else 0f
    if (dx == 0f && dy == 0f) return
    kamera.geser(dx, dy)
    if (sentuhan == Sentuhan.PAGAR) tarikGaris(kiniX, kiniY) else seretRancangan(kiniX, kiniY)
    postInvalidateOnAnimation()
}

/** true bila [benda] yang sama baru saja diketuk juga. */
internal fun TampilanWilayah.ketukDua(benda: Any): Boolean {
    val kini = SystemClock.uptimeMillis()
    val dua = benda == ketukTerakhir && kini - saatKetuk < ViewConfiguration.getDoubleTapTimeout()
    ketukTerakhir = benda.takeIf { !dua }
    saatKetuk = kini
    return dua
}

internal fun TampilanWilayah.lihatKe(w: Warga) = kamera.atur(w.x, w.y, kamera.skala)

/** Pilih warga menganggur berikutnya dan lihat ke sana. */
internal fun TampilanWilayah.wargaMenganggur() {
    val semua = permainan.menganggur
    if (semua.isEmpty()) {
        pesan = "Tidak ada warga yang menganggur"
        return
    }
    val w = semua[(semua.indexOfFirst { it.terpilih } + 1) % semua.size]
    bersihkan()
    permainan.pilih(w)
    lihatKe(w)
    pesan = if (semua.size > 1) "${semua.size} warga menganggur, ketuk lagi untuk yang berikutnya" else "Satu warga menganggur"
}

internal fun TampilanWilayah.simpanRegu(n: Int) {
    val banyak = permainan.simpanRegu(n)
    pesan = if (banyak > 0) "Regu $n: $banyak orang tersimpan" else "Pilih dulu orangnya, lalu tahan untuk menyimpan regu $n"
}

internal fun TampilanWilayah.panggilRegu(n: Int) {
    val isi = permainan.isiRegu(n)
    if (isi.isEmpty()) return simpanRegu(n)
    bersihkan()
    permainan.pilihRegu(n)
    if (ketukDua(n)) lihatKe(isi[0])
    pesanPilihan()
}

internal fun TampilanWilayah.bersihkan() {
    urungRencana()
    kelompok = Kelompok.UTAMA
    gedungPilihan = null
    tunggulPilihan = null
    sumberPilihan = null
    pilihSikap = false
}

internal fun TampilanWilayah.urungRencana() {
    rencana = null
    pindahan = null
    pangkal = null
    ujung = null
    garis = null
}

/** Pasukan darat; bila sudah terpilih semua, tekan sekali lagi untuk kapal perang dan jung. */
internal fun TampilanWilayah.pilihPasukan() {
    fun darat(w: Warga) = w.prajurit && !w.jenis.laut
    fun armada(w: Warga) = w.jenis.laut && w.jenis != JenisUnit.PERAHU
    val terpilih = permainan.warga.filter { it.terpilih }
    val kapal = permainan.warga.any(::armada) && (permainan.warga.none { darat(it) && !it.tidur } || terpilih.isNotEmpty() && terpilih.all(::darat))
    permainan.pilihYang { if (kapal) armada(it) else darat(it) }
}

/** "3 orang", atau "2 kapal" bila yang terpilih hanya kapal. */
internal fun TampilanWilayah.sebut(n: Int) = "$n ${if (permainan.warga.all { !it.terpilih || it.jenis.laut }) "kapal" else "orang"}"

internal fun TampilanWilayah.petakDi(x: Float, y: Float) =
    floor(kamera.kePetaX(x, y)).toInt() to floor(kamera.kePetaY(x, y)).toInt()

/** Bangunan sendiri yang kena ketuk; gambarnya menjulang di atas petaknya. */
internal fun TampilanWilayah.gedungKena(x: Float, y: Float, cari: (Int, Int) -> Bangunan? = permainan::bangunanDi): Bangunan? {
    for (turun in floatArrayOf(0f, 0.7f, 1.4f, 2.1f, 2.8f)) {
        val (px, py) = petakDi(x, y + turun * kamera.skala)
        val b = cari(px, py)
        // Ladang rendah, jadi hanya kena bila diketuk dekat tapaknya.
        val batas = when {
            b == null -> 0f
            b.jenis.dinding -> 0f
            b.jenis.panen > 0f -> 0.7f
            b.jenis == JenisBangunan.MENARA -> 2.8f
            else -> 1.4f
        }
        if (b != null && (turun <= batas || b.jenis == JenisBangunan.CANDI)) return b
        // Sumber tepat di titik ketuk didahulukan daripada bangunan di bawahnya.
        if (turun == 0f && peta.sumberDi(px, py) != null) return null
    }
    return null
}

/** Nomor kampung yang bangunannya kena ketuk, bila daerahnya sudah dijelajahi; -1 bila tidak ada. */
internal fun TampilanWilayah.kampungKena(x: Float, y: Float): Int {
    for (turun in floatArrayOf(0f, 0.7f, 1.4f)) {
        val (px, py) = petakDi(x, y + turun * kamera.skala)
        if (!permainan.dijelajahi(px, py)) continue
        val i = peta.kampung.indexOfFirst { it.bangunanDi(px, py) != null }
        if (i >= 0) return i
    }
    return -1
}

/** Wilayah vasal dan nomor penjaganya yang kena ketuk, bila sedang terpantau. */
internal fun TampilanWilayah.penjagaKena(x: Float, y: Float): Pair<Int, Int>? {
    var kena: Pair<Int, Int>? = null
    var dekat = kamera.skala * 0.9f
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!permainan.terpantau(k.x, k.y)) continue
        val status = permainan.statusKampung(i)
        for (n in 0 until StatusKampung.PENJAGA) {
            if (!status.hidup(n)) continue
            val px = status.xPenjaga(n)
            val py = status.yPenjaga(n)
            val d = hypot(x - kamera.keLayarX(px, py), y - (kamera.keLayarY(px, py) - kamera.skala * 0.5f))
            if (d < dekat) { dekat = d; kena = i to n }
        }
    }
    return kena
}

/** Pasukan terpilih mengunci penjaga yang diketuk. false = biarkan ketukannya untuk yang lain. */
internal fun TampilanWilayah.urusPenjaga(i: Int, n: Int): Boolean {
    if (permainan.jumlahTerpilih == 0) return false
    val status = permainan.statusKampung(i)
    if (status.tuan == permainan.sudut) return false
    val berangkat = suruh.serbuKampung(i, n)
    if (berangkat > 0) pesan = "$berangkat pasukan mengunci penjaga ${status.kampung.nama}"
    return berangkat > 0
}

/**
 * Ketukan di kampung: pasukan terpilih menyerbunya, atau (tanpa yang terpilih) keterangan dan tombolnya.
 * false = biarkan ketukannya menjadi perintah berjalan.
 */
internal fun TampilanWilayah.urusKampung(i: Int): Boolean {
    val status = permainan.statusKampung(i)
    val nama = status.kampung.nama
    if (permainan.jumlahTerpilih > 0) {
        if (status.tuan == permainan.sudut) return false
        val n = suruh.serbuKampung(i)
        if (n > 0) pesan = "$n pasukan menyerbu wilayah $nama"
        return n > 0
    }
    gedungPilihan = null
    kampungPilihan = i
    rencanaJalan = if (status.tuan == permainan.sudut && !hanyaLihat) permainan.rencanaJalanVasal(i) else null
    val tuan = when (status.tuan) {
        -1 -> "merdeka"
        permainan.sudut -> "milikmu"
        else -> "vasal ${permainan.kerajaanDari(status.tuan).nama}"
    }
    pesan = "Wilayah vasal $nama: $tuan, penghasil ${namaSumber(status.kampung.hasil).lowercase()}, penjaga ${status.penjaga}/${StatusKampung.PENJAGA}"
    return true
}

internal fun TampilanWilayah.musuhDi(x: Float, y: Float): Warga? =
    terdekat(permainan.musuh.filter { !it.tidur && permainan.tampak(it) }, x, y) // yang tidur atau tertutup kabut tidak tampak

/** Perintah serang bila (x, y) kena lawan. false bila di situ tidak ada lawan. */
internal fun TampilanWilayah.serangDi(x: Float, y: Float): Boolean {
    val w = musuhDi(x, y)
    val b = if (w == null) gedungKena(x, y, { px, py -> permainan.bangunanMusuhDi(px, py)?.takeIf { permainan.tampak(it) } }) else null
    val nama = permainan.kerajaanDari(w?.pihak ?: b?.pihak ?: return false).nama
    gedungPilihan = null
    val n = if (hanyaLihat) 0 else if (w != null) suruh.serang(w) else suruh.serang(b!!)
    if (n == 0 && !hanyaLihat) {
        // Jung tidak bersenjata: penumpangnya didaratkan di dekat sasaran.
        if (permainan.warga.any { it.terpilih && it.penumpang.isNotEmpty() }) {
            jalan(x, y)
            return true
        }
        if (permainan.warga.any { it.terpilih && it.tempur && it.jenis.laut }) {
            pesan = "Terlalu jauh dari laut untuk kapal perang"
            return true
        }
    }
    val sasaran = when {
        w == null -> "${namaGedung(b!!)} $nama"
        else -> "${w.jenis.nama.replaceFirstChar(Char::uppercase)} $nama"
    }
    pesan = if (n > 0) "${sebut(n)} menyerang: $sasaran"
    else "$sasaran: ${w?.nyawa ?: b!!.nyawa}/${w?.nyawaPenuh ?: b!!.nyawaPenuh}"
    return true
}

internal fun TampilanWilayah.pilihTunggul(x: Float, y: Float): Boolean {
    val (px, py) = petakDi(x, y)
    if (permainan.warga.none { it.terpilih && !it.prajurit }) return false
    val jenis = peta.tunasDi(px, py)?.takeIf { !peta.adaBangunan(px, py) }
    if (jenis == null && permainan.puingDekat(px, py) == null) return false
    tunggulPilihan = px to py
    gedungPilihan = null
    pesan = "${when (jenis) { null -> "Puing bangunan"; Sumber.KAYU -> "Tunggul pohon"; else -> "Bekas tanaman pangan" }}: bersihkan atau biarkan?"
    return true
}

internal fun TampilanWilayah.namaGedung(b: Bangunan) = permainan.namaBangunan(b.jenis, b.pihak)

internal fun TampilanWilayah.ketuk(x: Float, y: Float) {
    tunggulPilihan = null
    sumberPilihan = null
    pilihSikap = false
    kampungPilihan = -1
    if (petunjuk.kena(x, y)) {
        petunjuk.ketuk(x, y)?.let { pesan = it }
        return
    }
    if (rencana != null) {
        val (px, py) = petakDi(x, y)
        if (rencana!!.dinding) {
            // Mengetuk dua titik sama dengan menariknya.
            if (pangkal == null) pangkal = sambungan(px to py)
            ujung = px to py
            return susunGaris()
        }
        return taruhRancangan(px, py)
    }
    if (!aturKumpul && kartu.contains(x, y)) return
    if (hud.diLawan(x, y)) return gantiLawan()
    if (permainan.penonton && hud.diKita(x, y)) return gantiTontonan()
    // Ikon sumber daya di bar atas: tempatkan warga tanpa memilihnya dulu.
    val diBar = hud.sumberKena(x, y)
    if (diBar != null && !hanyaLihat) return pilihSumber(Sumber.values()[diBar])
    // Ketukan di bar atas atau deret tombol kecepatan tidak diteruskan ke peta.
    if (y < hud.bawah && x >= hud.kiri && x <= hud.kanan) return
    if (hud.diDeret(x, y)) return
    if (hud.diJam(x, y)) return
    if (hanyaLihat) {
        serangDi(x, y)
        return
    }
    if (aturKumpul) return taruhKumpul(x, y)
    val w = wargaDi(x, y)
    if (w != null && w.jenis.muat > 0 && permainan.warga.any { it.terpilih && !it.jenis.laut }) {
        gedungPilihan = null
        val n = suruh.naikKapal(w)
        pesan = when {
            n > 0 -> "$n orang menuju jung" + if (permainan.warga.count { it.terpilih && !it.jenis.laut } > n) ", yang lain tidak muat" else ""
            w.isiKapal >= w.jenis.muat -> "Jung ini sudah penuh"
            else -> "Tidak ada pantai untuk naik ke jung ini"
        }
        return
    }
    if (w != null) {
        gedungPilihan = null
        if (ketukDua(w)) {
            permainan.pilihYang { it.jenis == w.jenis && !it.tidur && layarX(it) in 0f..width.toFloat() && badanY(it) in 0f..height.toFloat() }
        } else permainan.pilih(w)
        suara.ketukPilih()
        pesanPilihan()
        return
    }
    if (serangDi(x, y)) return
    penjagaKena(x, y)?.let { (i, n) -> if (urusPenjaga(i, n)) return }
    val b = gedungKena(x, y)
    if (b == null) {
        val kampung = kampungKena(x, y)
        if (kampung < 0 || !urusKampung(kampung)) {
            if (!pilihSumberDi(x, y) && !pilihTunggul(x, y)) jalan(x, y)
        }
    } else if ((!b.selesai || b.rusak) && suruh.lanjutkanBangun(b) > 0) {
        pesan = "${if (b.selesai) "Memperbaiki" else "Melanjutkan"} ${b.jenis.nama.lowercase()}"
    } else if (b.jenis == JenisBangunan.MENARA && b.selesai && permainan.jumlahTerpilih > 0) {
        val n = suruh.isiMenara(b)
        pesan = if (n > 0) "$n orang naik ke menara" else if (b.penghuni >= b.jenis.tampung) "Menara sudah penuh" else "Gajah tidak bisa naik ke menara"
    } else if (b.jenis.dinding && permainan.warga.any { it.terpilih && it.prajurit }) {
        // Pasukan yang dikirim lewat gerbang atau ke dekat pagar tidak kehilangan pilihannya.
        jalan(x, y)
    } else if (!garap(b)) {
        permainan.batalPilih()
        gedungPilihan = b
        pesan = when {
            !b.selesai -> "${namaGedung(b)}: ${(b.kemajuan / b.jenis.lamaBangun * 100).toInt()}% (pilih warga untuk melanjutkan)"
            b.rusak -> "${namaGedung(b)} rusak ${b.nyawa}/${b.nyawaPenuh}: pilih warga untuk memperbaiki"
            b.jenis == JenisBangunan.RUMAH -> "Rumah: menambah ${Permainan.PER_RUMAH} penduduk"
            b.jenis == JenisBangunan.ISTANA -> "Istana: kerja +${(permainan.zaman.bonusIstana * 100).roundToInt()}%, penduduk +${permainan.zaman.pendudukIstana}, pegawai ${permainan.zaman.pegawai}, tukang ${permainan.zaman.tukang}"
            b.jenis == JenisBangunan.BENGKEL -> "Bengkel: pilih yang akan ditempa"
            b.jenis == JenisBangunan.LUMBUNG -> "Lumbung: tempat mengantar hasil"
            b.jenis == JenisBangunan.DERMAGA -> "Dermaga: pilih kapal yang akan dibuat"
            b.jenis == JenisBangunan.PASAR -> if (permainan.pasarBuka()) "Pasar: pilih barang yang dijual atau dibeli" else "Pasar tutup di malam hari, buka lagi besok pagi"
            b.sedangDiisi -> "${b.jenis.nama} sedang diisi ulang"
            b.kosong -> "${b.jenis.nama} kosong: pilih warga, ketuk untuk mengisi ulang"
            b.jenis.panen > 0f -> "${b.jenis.nama}: isi ${b.isi}/${b.jenis.isi}"
            else -> namaGedung(b)
        }
    }
}

/** Sumber daya [jenis] dipilih dari bar atas: warga dikirim ke ladang atau sumber terdekat kotanya. */
internal fun TampilanWilayah.pilihSumber(jenis: Sumber) {
    val petak = permainan.sumberKota(saya, jenis)
    if (petak == null) {
        pesan = "Tidak ada sumber ${namaSumber(jenis).lowercase()} di dekat kota"
        return
    }
    bukaSumber(jenis, petak.first, petak.second)
}

/** Sumber di peta diketuk tanpa ada yang terpilih. false bila di situ tidak ada. */
internal fun TampilanWilayah.pilihSumberDi(x: Float, y: Float): Boolean {
    if (permainan.jumlahTerpilih > 0) return false
    val (px, py) = petakDi(x, y)
    val jenis = peta.sumberDi(px, py) ?: return false
    if (peta.ikanDi(px, py)) return false
    bukaSumber(jenis, px, py)
    pesan = "${namaSumber(jenis)}: ${peta.sisaDi(px, py)} tersisa. Kirim atau alihkan warga ke sini"
    return true
}

private fun TampilanWilayah.bukaSumber(jenis: Sumber, x: Int, y: Int) {
    permainan.batalPilih()
    bersihkan()
    sumberPilihan = TampilanWilayah.PilihanSumber(jenis, x, y)
    pesan = "${namaSumber(jenis)}: kirim warga yang menganggur atau alihkan yang sedang bekerja"
}

/** Suruh warga terpilih menggarap [b]. false bila perintahnya bukan untuk ladang itu. */
internal fun TampilanWilayah.garap(b: Bangunan): Boolean {
    val n = suruh.garap(b)
    if (n > 0) pesan = "$n warga menggarap ${b.jenis.nama.lowercase()}"
    return n > 0
}

internal fun TampilanWilayah.pilihRencana(jenis: JenisBangunan) {
    // Keterangannya tetap ditampilkan walau bahannya belum cukup.
    urungRencana()
    rencana = jenis
    // Mulai dari letak sah terdekat dengan tengah layar. Bila pemain sedang melihat tempat jauh,
    // mis. kota lawan, kamera kembali ke kawasan kota sendiri.
    val tengah = petakDi(width / 2f, height / 2f).takeIf { (x, y) -> permainan.diKawasan(jenis, x, y) }
        ?: (permainan.candi.x to permainan.candi.y)
    val (tx, ty) = permainan.letakTerdekat(jenis, tengah.first, tengah.second) ?: tengah
    rencanaX = tx; rencanaY = ty
    val tampak = kamera.keLayarX(tx + 0.5f, ty + 0.5f) in 0f..width.toFloat() &&
        kamera.keLayarY(tx + 0.5f, ty + 0.5f) in hud.batasAtas..tombol[0].top
    if (!tampak) kamera.atur(tx + 0.5f, ty + 0.5f, kamera.skala)
    if (jenis.dinding) {
        pesan = if (permainan.zaman < jenis.zaman) permainan.alasanTidakBisaBangun(jenis)!!
        else "Tarik dengan satu jari dari titik ke titik; dua jari untuk menggeser peta"
        return
    }
    pesan = permainan.alasanTidakBisaBangun(jenis) ?: when {
        !jenis.pesisir -> "Seret gambarnya atau ketuk tanah untuk memindah, lalu tekan Letakkan"
        permainan.alasanLetak(jenis, tx, ty) == null -> "Seret gambarnya atau ketuk tepi pantai, lalu tekan Letakkan"
        else -> "Tidak ada pantai yang cocok di kawasan kotamu"
    }
}

internal fun TampilanWilayah.mulaiPindah(b: Bangunan) {
    permainan.alasanTidakBisaPindah(b)?.let { pesan = it; return }
    gedungPilihan = null
    urungRencana()
    rencana = b.jenis
    pindahan = b
    rencanaX = b.x
    rencanaY = b.y
    pesan = "Seret ${b.jenis.nama.lowercase()} atau ketuk tempat barunya, lalu tekan Pindahkan"
}

internal fun TampilanWilayah.pindahkan(b: Bangunan) {
    if (suruh.pindah(b, rencanaX, rencanaY)) {
        urungRencana()
        pesan = "${b.jenis.nama} dibangun ulang di tempat baru"
    } else pesan = permainan.alasanTidakBisaPindah(b) ?: permainan.alasanLetak(b.jenis, rencanaX, rencanaY, b) ?: "Tidak bisa dipindahkan ke sini"
}

internal fun TampilanWilayah.letakkan() {
    val jenis = rencana ?: return
    if (jenis.dinding) {
        susunGaris()
        val r = garis ?: return
        val (x0, y0) = pangkal ?: return
        val (x1, y1) = ujung ?: return
        val alasan = permainan.alasanTidakBisaPagar(r)
        if (!suruh.pagar(jenis, x0, y0, x1, y1)) { pesan = alasan ?: "Tidak bisa dibangun di sini"; return }
        pesan = "${r.ruas.size} petak ${jenis.nama.lowercase()} mulai dibangun. Tarik lagi untuk melanjutkan"
        // Ujungnya menjadi pangkal garis berikutnya.
        pangkal = r.ruas.last().let { it.x to it.y }
        ujung = null
        garis = null
        return
    }
    if (suruh.bangun(jenis, rencanaX, rencanaY)) {
        rencana = null
        kelompok = Kelompok.UTAMA
        pesan = "${jenis.nama} mulai dibangun"
    } else {
        pesan = permainan.alasanTidakBisaBangun(jenis) ?: permainan.alasanLetak(jenis, rencanaX, rencanaY)
            ?: "Tidak bisa dibangun di sini"
    }
}

internal fun TampilanWilayah.latih(b: Bangunan, l: Latihan) {
    val alasan = permainan.alasanTidakBisaLatih(b, l)
    val antrean = b.antrean + 1
    pesan = if (suruh.latih(b, l)) "Melatih ${l.nama} (antrean $antrean): ${l.unit.keunggulan}" else alasan!!
}

internal fun TampilanWilayah.tempa(i: Ilmu) {
    val alasan = permainan.alasanTidakBisaTempa(i)
    pesan = if (suruh.tempa(i)) "Menempa ${i.nama.lowercase()}: ${i.manfaat}" else alasan!!
}

/** Ketukan di peta sesudah menekan tombol Kumpul. */
internal fun TampilanWilayah.taruhKumpul(x: Float, y: Float) {
    val b = gedungPilihan ?: return
    val (px, py) = sumberKena(x, y) ?: gedungKena(x, y)?.let { it.x to it.y } ?: petakDi(x, y)
    pesan = when {
        !suruh.titikKumpul(b, px, py) -> return beriTahu("Tidak bisa dicapai dari ${b.jenis.nama.lowercase()}, pilih tempat lain")
        abs(px - b.x) <= b.setengahX && abs(py - b.y) <= b.setengahY -> "Titik kumpul dihapus"
        b.jenis == JenisBangunan.CANDI -> "Warga baru akan langsung ke sana"
        b.jenis == JenisBangunan.DERMAGA -> "Kapal baru akan berlayar ke sana"
        else -> "Pasukan baru akan berkumpul di sana"
    }
    aturKumpul = false
}

internal fun TampilanWilayah.naikZaman() {
    val z = permainan.zamanBerikutnya ?: return
    val alasan = permainan.alasanTidakBisaNaik()
    pesan = if (suruh.naikZaman()) "Menuju Zaman ${z.nama}: unit lebih kuat dan warga lebih cepat" else alasan!!
}
