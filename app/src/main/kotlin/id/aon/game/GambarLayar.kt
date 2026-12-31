package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.os.SystemClock
import id.aon.game.TampilanWilayah.Companion.KENTONGAN
import id.aon.game.TampilanWilayah.Lapis
import id.aon.game.TampilanWilayah.Sentuhan
import id.aon.inti.Bangunan
import id.aon.inti.DaftarKerajaan
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.Pintu
import id.aon.inti.Sikap
import id.aon.inti.SuasanaHari
import id.aon.inti.Sumber
import id.aon.inti.biayaPindah
import id.aon.inti.jamHari
import id.aon.inti.jaringan.Obrolan
import id.aon.inti.lamaMain
import id.aon.inti.pekerjaDi

/** Ikon tombol pilih, urut dengan [TampilanWilayah.namaTombol]. */
private val IKON_PILIH = arrayOf("semua", "orang", "pasukan", "blok", "batal")

/** Ucapan pemain lain tampil sebentar di kiri atas; selengkapnya di tombol obrolan. */
internal fun TampilanWilayah.ucapanBaru(c: Canvas, batasnya: Float, dariBawah: Boolean = false) {
    val baru = bersama?.ucapanBaru().orEmpty()
    val lebar = if (minimap.kotak.right > 0f && !tamat && !dariBawah) minimap.kotak.left - 12 * dp else width - 12 * dp
    hud.gambarUcapan(c, batasnya, dariBawah, minOf(lebar, 360 * dp), minOf(height * 0.4f, 240 * dp), baru.map { (u, umur) ->
        val nama = if (u.dari == bersama?.ruang?.saya) "Kamu" else if (u.penonton) "${u.nama} (penonton)" else u.nama
        val warna = if (u.kerajaan.isEmpty()) Gaya.REDUP else RupaKerajaan.dari(u.kerajaan).warna
        Hud.Melayang(nama, u.isi, warna, (minOf(umur, Obrolan.lamaTampil(u.isi) - umur) / 250f).coerceIn(0f, 1f))
    })
    // Sesudah permainan berhenti layarnya tidak digambar terus.
    if (tamat && baru.isNotEmpty()) postInvalidateOnAnimation()
}

/** Kosongkan semua pilihan dan tombol perintah. */
internal fun TampilanWilayah.lepasPerintah() {
    bersihkan()
    if (permainan.jumlahTerpilih > 0) permainan.batalPilih()
    aksi = emptyList()
    for (t in tombol + tombolSamping) t.setEmpty()
    kartu.setEmpty()
}

/** Keterangan bangunan yang dipilih atau sedang direncanakan, di atas tombol aksi. */
internal fun TampilanWilayah.gambarKartu(c: Canvas) {
    kartu.setEmpty()
    // Selagi memagari, peta di bawah jari jangan tertutup; biayanya ada di tombol.
    if (rencana?.dinding == true && pangkal != null) return
    val b = gedungPilihan
    val jenis = rencana ?: b?.jenis?.takeIf { !aturKumpul } ?: return
    val baris = ArrayList(jenis.keterangan)
    baris[1] = "Manfaat: ${baris[1]}"
    // Yang sudah berdiri tidak perlu harganya; kartunya jadi tidak menutupi peta di layar lebar.
    if (rencana == null && b?.selesai == true) baris.removeAt(0)
    pindahan?.let {
        val (kayu, batu) = permainan.biayaPindah(jenis)
        baris.clear()
        baris.add("Biaya memindahkan: ${bahan(kayu, batu)} · dibangun ulang ${jenis.lamaBangun.toInt()} detik")
        baris.add("Hijau = boleh di situ, merah = tidak")
    }
    // Di layar lebar kartunya menutupi dermaga dan pasar: cukup manfaatnya. Keunggulan kapal tetap muncul saat dibuat.
    if ((jenis == JenisBangunan.DERMAGA || jenis == JenisBangunan.PASAR) && width > height) baris.subList(baris.indexOfFirst { it.startsWith("Manfaat") } + 1, baris.size).clear()
    if (rencana == null && b != null && b.selesai) permainan.latihan(b).firstOrNull { it.unit.khas != null }?.let { l ->
        // Manfaat barak sudah jelas; barisnya dipakai untuk ini supaya kartunya tidak makin tinggi.
        if (jenis == JenisBangunan.BARAK) baris.removeAt(0)
        baris.add("★ ${l.nama.replaceFirstChar(Char::uppercase)}, satuan khas ${permainan.kerajaan.nama} (${l.zaman.nama}):")
        baris.add(l.unit.keunggulan)
    }
    if (rencana == null && b != null) permainan.pekerjaDi(b).let { if (it > 0) baris.add("Dikerjakan $it warga") }
    rencana?.takeIf { pindahan == null }?.let { r -> permainan.alasanTidakBisaBangun(r)?.let { baris.add("Belum bisa: $it") } }
    if (rencana == null && b != null && b.selesai && jenis == JenisBangunan.MENARA) {
        baris.add(if (b.penghuni == 0) "Kosong: pilih orang, lalu ketuk menara ini" else "Berisi ${b.penghuni} dari ${jenis.tampung} orang")
    }
    if (rencana == null && b != null && b.selesai && jenis.panen > 0f) {
        val pintu = when (b.kawanan?.pintu) {
            Pintu.TERBUKA -> " · pintu terbuka"
            Pintu.PULANG -> " · hewan sedang pulang"
            Pintu.TERTUTUP -> " · pintu tertutup"
            null -> ""
        }
        baris.add(if (b.kosong) "Sekarang kosong: pilih warga, ketuk untuk mengisi" else "Sisa ${b.isi} makanan$pintu")
    }
    val lebar = minOf(width - 16 * dp, 360 * dp)
    val tinggi = (42 + baris.size * 16) * dp
    val bawah = (aksi.minOfOrNull { it.kotak.top } ?: tombol[0].top) - 8 * dp
    kartu.set((width - lebar) / 2, bawah - tinggi, (width + lebar) / 2, bawah)
    Gaya.panel(c, lukis.cat, kartu, 10 * dp, dp)
    hud.judul(c, permainan.namaBangunan(jenis), kartu.centerX(), kartu.top + 20 * dp, 15f, lebar - 24 * dp)
    for ((i, isi) in baris.withIndex()) {
        hud.tulis(c, isi, kartu.centerX(), kartu.top + (48 + i * 16) * dp, 11f, Gaya.TEKS, lebar = lebar - 24 * dp)
    }
}

/** Tulisan kabar penting di kiri atas. */
internal fun TampilanWilayah.gambarKabar(c: Canvas, isi: String, warna: Int, atas: Float) {
    lukis.cat.color = warna
    c.drawRoundRect(6 * dp, atas, 146 * dp, atas + 26 * dp, 13 * dp, 13 * dp, lukis.cat)
    hud.tulis(c, isi, 76 * dp, atas + 17 * dp, 12f, Color.WHITE, tebal = true)
}

internal fun TampilanWilayah.gambarHasil(c: Canvas, menang: Boolean) {
    lukis.cat.color = Color.argb(150, 0, 0, 0)
    c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), lukis.cat)
    val x = width / 2f
    val y = height / 2f
    val setengah = minOf(width / 2f - 16 * dp, 160 * dp)
    catHasil.set(x - setengah, y - 90 * dp, x + setengah, y + 90 * dp)
    Gaya.panel(c, lukis.cat, catHasil, 14 * dp, dp, Gaya.DASAR)
    val judul = if (permainan.penonton) "SELESAI" else if (menang) "MENANG!" else "KALAH"
    hud.judul(c, judul, x, y - 46 * dp, 28f, 2 * setengah - 32 * dp, if (menang) Gaya.EMAS else Color.rgb(235, 80, 60))
    lukis.tulisan.textSize = 13 * dp
    lukis.tulisan.color = Color.WHITE
    fun roboh(n: Int) = "${permainan.namaBangunan(JenisBangunan.CANDI, n)} ${permainan.kerajaanDari(n).nama} telah roboh"
    /** Saat main bersama, nama pemainnya ikut disebut. */
    fun peserta(n: Int) = permainan.kerajaanDari(n).nama.let { k -> bersama?.namaPemain(n)?.let { "$it ($k)" } ?: k }
    val pemenang = permainan.hasil
    val kabar = if (permainan.penonton) "${peserta(pemenang!!)} menang" else if (!menang) roboh(saya) else if (permainan.banyakPihak == 2) roboh(1 - saya) else "Semua kerajaan lain telah runtuh"
    hud.tulis(c, "$kabar · ${lamaMain(permainan.waktu)}", x, y - 12 * dp, 13f, Color.WHITE, lebar = 2 * setengah - 24 * dp)
    val sebab = if (permainan.penonton) "Semua kerajaan lain telah runtuh." else if (menang) "Bangunan pusat lawan roboh adalah cara menang." else if (bersama != null && pemenang != null) "Pemenangnya ${peserta(pemenang)}." else "Kiat bertahan ada di menu Cara bermain."
    hud.tulis(c, sebab, x, y + 7 * dp, 11f, Gaya.REDUP, lebar = 2 * setengah - 24 * dp)
    lukis.tulisan.color = Color.WHITE
    tombolLagi.set(x - setengah + 16 * dp, y + 22 * dp, x - 6 * dp, y + 72 * dp)
    tombolKePeta.set(x + 6 * dp, y + 22 * dp, x + setengah - 16 * dp, y + 72 * dp)
    val tombolnya = arrayListOf(tombolLagi to "Main lagi", tombolKePeta to "Ke peta")
    if (bersama != null) {
        // Obrolan tetap bisa dibuka sesudah permainan selesai.
        hud.gambarTombolObrolan(c, bersama.belumDibaca)
        ucapanBaru(c, hud.bawahKecepatan + 6 * dp)
        // Permainan berikutnya dimulai dari room.
        tombolLagi.setEmpty()
        tombolnya.clear()
        tombolnya.add(tombolKePeta to if (permainan.hasil == null) "Keluar room" else "Kembali ke room")
        if (permainan.hasil != null) tombolKePeta.left = x - setengah + 16 * dp
    }
    // Kerajaan lain masih bertarung: pemain yang kalah boleh meneruskan menonton.
    if (permainan.hasil == null && bersama != null) {
        tombolTonton.set(x - setengah + 16 * dp, y + 22 * dp, x - 6 * dp, y + 72 * dp)
        tombolnya.add(tombolTonton to "Tonton")
    } else if (permainan.hasil == null) {
        val sepertiga = (2 * setengah - 44 * dp) / 3
        for ((i, t) in listOf(tombolLagi, tombolTonton, tombolKePeta).withIndex()) {
            val kiri = x - setengah + 16 * dp + i * (sepertiga + 6 * dp)
            t.set(kiri, y + 22 * dp, kiri + sepertiga, y + 72 * dp)
        }
        tombolnya.add(tombolTonton to "Tonton")
    } else tombolTonton.setEmpty()
    for ((t, judul) in tombolnya) {
        hud.gambarTombol(c, t, Gaya.UTAMA)
        lukis.tulisan.textSize = 14 * dp
        c.drawText(judul, t.centerX(), t.centerY() + 5 * dp, lukis.tulisan)
    }
}

internal fun TampilanWilayah.lawanHidup() = (0 until permainan.banyakPihak).filter { it != saya && !permainan.kalah(it) }

/** Lawan terkuat yang sepulau; bila tidak ada, yang terkuat di mana pun. -1 = tanpa lawan. */
internal fun TampilanWilayah.lawanUtama(hidup: List<Int>) =
    (hidup.filter { it in sepulau }.ifEmpty { hidup }).maxByOrNull(permainan::kekuatan) ?: -1

/** Penonton melihat keadaan kerajaan berikutnya. */
internal fun TampilanWilayah.gantiTontonan() {
    val hidup = (0 until permainan.banyakPihak).filter { !permainan.kalah(it) }
    permainan.sudut = hidup.firstOrNull { it > saya } ?: hidup.firstOrNull() ?: return
    sepulau = permainan.lawanSedaratan()
    lawanDipilih = -1
    val k = permainan.kerajaan
    kamera.atur(k.x, k.y + 1f, kamera.skala)
    pesan = "${k.nama} · ${DaftarKerajaan.dari(k.kode)?.pulau} · ${pemain(saya)}"
}

/** Siapa yang memainkan pihak [n]. */
internal fun TampilanWilayah.pemain(n: Int) = bersama?.namaPemain(n)?.takeIf { !digantikan[n] }?.let { "dimainkan $it" }
    ?: "komputer tingkat ${permainan.kesulitan(n).nama}"

/** Ketuk nama lawan di bar atas untuk melihat lawan berikutnya. */
internal fun TampilanWilayah.gantiLawan() {
    val hidup = lawanHidup()
    if (hidup.size < 2) return
    val kini = lawanDipilih.takeIf { it in hidup } ?: lawanUtama(hidup)
    lawanDipilih = hidup[(hidup.indexOf(kini) + 1) % hidup.size]
    val k = permainan.kerajaanDari(lawanDipilih)
    pesan = "${k.nama} · ${DaftarKerajaan.dari(k.kode)?.pulau} · ${pemain(lawanDipilih)}"
}

internal fun TampilanWilayah.gambarAtas(c: Canvas) {
    val stok = Sumber.values().map { if (permainan.sumberTakTerbatas) "∞" else permainan.stok(it).toString() } +
        "${permainan.penduduknya}/${permainan.kapasitas}"
    val paruh = SuasanaHari.nama(SuasanaHari.jam(permainan.waktu))
    val hidup = lawanHidup()
    val lawan = lawanDipilih.takeIf { it in hidup } ?: lawanUtama(hidup)
    hud.gambarAtas(
        c, width.toFloat(), height.toFloat(), atasAman,
        width - minimap.lebarnya - 6 * dp,
        Hud.Isi(
            stok, jamHari(permainan.waktu), paruh,
            permainan.kerajaan.nama + if (permainan.penonton && permainan.banyakPihak > 1) " ›" else "", permainan.zaman.nama, permainan.kekuatan(saya),
            if (lawan < 0) "" else permainan.kerajaanDari(lawan).nama + if (hidup.size > 1) " ›" else "",
            if (lawan < 0) "" else permainan.zaman(lawan).nama, if (lawan < 0) 0 else permainan.kekuatan(lawan),
        ),
    )
    if (bersama == null) hud.gambarKecepatan(c, kecepatan, lamaMain(permainan.waktu))
    else hud.gambarStatus(c, statusBersama(bersama), lamaMain(permainan.waktu), bersama.belumDibaca)
    // Pesan memudar sesudah beberapa detik, kecuali selagi menaruh bangunan.
    val umur = SystemClock.uptimeMillis() - pesanSejak
    val pekat = if (rencana != null) 1f else ((4500 - umur) / 500f).coerceIn(0f, 1f)
    val batas = if (minimap.kotak.right > 0f) minimap.kotak.left else width.toFloat()
    // Di layar mendatar pesannya di bawah: di atas deret tombol, atau di atas kartu bila sedang tampil.
    val atasTombol = aksi.minOfOrNull { it.kotak.top } ?: tombol[0].top.takeIf { it > 0f && !hanyaLihat } ?: (height - 8 * dp)
    val dasar = (if (kartu.isEmpty) atasTombol else kartu.top) - 6 * dp
    bawahPesan = hud.gambarPesan(c, width.toFloat(), batas - 6 * dp, dasar, pesan, pekat)
}

/** Warga menganggur dan regu, di tepi kanan di bawah minimap; hanya yang sedang berguna. */
internal fun TampilanWilayah.gambarSamping(c: Canvas) {
    val lebar = 46 * dp
    val tinggi = 34 * dp
    val kanan = width - 6 * dp
    var atas = minimap.kotak.bottom + 6 * dp
    val menganggur = permainan.menganggur.size
    val gawat = permainan.diserang > 0f && !permainan.berlindung
    val adaRegu = permainan.warga.any { it.prajurit || it.regu > 0 }
    // Kentongan selalu di tempat yang sama, supaya cepat ditemukan saat genting.
    for (i in intArrayOf(KENTONGAN, 0, 1, 2, 3)) {
        val r = tombolSamping[i]
        // Di layar tegak tombol warga menganggur ada di deret bawah (lihat [gambarTombol]).
        if (i == 0 && !hud.mendatar) continue
        if (i != KENTONGAN && if (i == 0) menganggur == 0 else !adaRegu) { r.setEmpty(); continue }
        r.set(kanan - lebar, atas, kanan, atas + tinggi)
        atas += tinggi + 4 * dp
        if (i == 0) {
            gambarMenganggur(c, r, menganggur)
            continue
        }
        if (i == KENTONGAN) {
            // Menyala selagi warga berlindung, dan memerah saat kota diserang.
            hud.gambarTombol(c, r, if (gawat) Color.rgb(176, 44, 34) else if (permainan.berlindung) Gaya.UTAMA else Gaya.PANEL)
            gambarIkon(c, listOf(Lapis(gambar["ikon_kentongan"])), RectF(r.left + 3 * dp, r.top + 3 * dp, r.right - 3 * dp, r.bottom - if (permainan.berlindung) 12 * dp else 3 * dp))
            if (permainan.berlindung) hud.tulis(c, "aman?", r.centerX(), r.bottom - 4 * dp, 9f, Gaya.TEKS, lebar = lebar - 4 * dp)
            continue
        }
        val isi = permainan.isiRegu(i)
        val terpilih = isi.isNotEmpty() && isi.all { it.terpilih }
        hud.gambarTombol(c, r, if (terpilih) Gaya.UTAMA else Gaya.PANEL)
        hud.tulis(c, "$i", r.left + 12 * dp, r.centerY() + 5.5f * dp, 16f, if (isi.isEmpty()) Gaya.REDUP else Gaya.EMAS, tebal = true)
        hud.tulis(c, if (isi.isEmpty()) "regu" else "${isi.size}", r.right - 14 * dp, r.centerY() + 4 * dp, if (isi.isEmpty()) 8f else 12f,
            if (isi.isEmpty()) Gaya.REDUP else Gaya.TEKS, lebar = 24 * dp)
    }
}

private fun TampilanWilayah.gambarMenganggur(c: Canvas, r: RectF, jumlah: Int) {
    hud.gambarTombol(c, r, if (jumlah > 0) Gaya.UTAMA else Gaya.MATI)
    gambarIkon(c, listOf(Lapis(diam(JenisUnit.WARGA))), RectF(r.left + 3 * dp, r.top + 3 * dp, r.centerX(), r.bottom - 3 * dp))
    hud.tulis(c, "$jumlah", r.right - 13 * dp, r.centerY() + 5 * dp, 14f, if (jumlah > 0) Gaya.TEKS else Gaya.REDUP, lebar = 20 * dp, tebal = true)
}

internal fun TampilanWilayah.gambarTombol(c: Canvas) {
    // Saat tombol sedang ditekan, daftar lama dipertahankan supaya lepasnya kena tombol yang sama.
    if (sentuhan != Sentuhan.TOMBOL) aksi = susunAksi()
    val bergambar = aksi.any { it.ikon.isNotEmpty() || it.lencana != null }
    // Lencana bernama dua kata perlu ruang dua baris, sama tingginya dengan tombol berbiaya.
    val berbiaya = aksi.any { it.biaya.isNotEmpty() || it.lencana != null }
    // Deretan tujuh sikap tidak diberi baris sendiri di layar mendatar: sebaris dengan tombol lain.
    val sikap = aksi.count { it.lencana != null } >= Sikap.URUTAN.size
    // Ganti kelompok atau menu ditutup: gulirnya mulai dari awal.
    val kini = if (menuBangun) kelompok else null
    if (kini != kelompokDigulir) gulirBangun.keAwal()
    kelompokDigulir = kini
    // Tegak: tombol warga menganggur ikut deret bawah dan selalu ada, supaya tombol lain tidak bergeser.
    val bawah = if (hud.mendatar) tombol else tombol + tombolSamping[0]
    val sebaris = hud.tataTombol(width.toFloat(), height.toFloat(), bawah, aksi.map { it.kotak }, bergambar, berbiaya, sikap, gulirBangun.takeIf { menuBangun })
    if (!hud.mendatar) gambarMenganggur(c, tombolSamping[0], permainan.menganggur.size)
    for (i in namaTombol.indices) {
        val t = tombol[i]
        hud.gambarTombol(c, t, if (i == 3 && modeBlok) Gaya.UTAMA else Gaya.PANEL)
        hud.gambarSumber(c, IKON_PILIH[i], t.centerX(), t.centerY(), 30 * dp)
    }
    val jendela = hud.jendelaGulir
    if (!jendela.isEmpty) {
        hud.gambarPanah(c, hud.panahKiri, -1, gulirBangun.bisaKiri)
        hud.gambarPanah(c, hud.panahKanan, 1, gulirBangun.bisaKanan)
        c.save()
        c.clipRect(jendela.left, jendela.top - 4 * dp, jendela.right, jendela.bottom + 4 * dp)
    }
    for (a in aksi) {
        val r = a.kotak
        val lebar = r.width() - 6 * dp
        hud.gambarTombol(c, r, if (a.aktif) (if (bergambar && !a.nyala) Gaya.TOMBOL else Gaya.UTAMA) else Gaya.MATI)
        if (menuBangun && sebaris) {
            // Seukuran tombol pilihan: gambar di atas, nama kecil di bawahnya.
            catGambar.alpha = if (a.aktif) 255 else 110
            if (a.ikon.isNotEmpty()) gambarIkon(c, a.ikon, RectF(r.left + 3 * dp, r.top + 2 * dp, r.right - 3 * dp, r.bottom - 11 * dp))
            catGambar.alpha = 255
            val y = if (a.ikon.isEmpty()) r.centerY() + 3 * dp else r.bottom - 3 * dp
            hud.tulis(c, a.judul, r.centerX(), y, 8.5f, if (a.aktif) Gaya.TEKS else Gaya.REDUP, lebar = r.width() - 4 * dp)
        } else if (a.lencana != null && sebaris) {
            // Gambarnya saja; nama sikapnya muncul di pesan saat diketuk.
            hud.gambarSumber(c, a.lencana, r.centerX(), r.centerY(), minOf(r.width(), r.height()) - 4 * dp)
        } else if (a.lencana != null) {
            val kata = a.judul.split(' ')
            val sisi = minOf(r.width() - 4 * dp, r.height() - 27 * dp)
            hud.gambarSumber(c, a.lencana, r.centerX(), r.top + 2 * dp + sisi / 2, sisi)
            for ((i, t) in kata.withIndex()) {
                hud.tulis(c, t, r.centerX(), r.bottom - (if (kata.size > 1) 15 - 10 * i else 9) * dp, 9f, Gaya.TEKS, lebar = lebar + 2 * dp)
            }
        } else if (bergambar) {
            // Pudar = bahannya belum cukup.
            catGambar.alpha = if (a.aktif) 255 else 110
            val dasar = r.bottom - if (berbiaya) 13 * dp else 0f
            if (a.ikon.isNotEmpty()) {
                gambarIkon(c, a.ikon, RectF(r.left + 4 * dp, r.top + 3 * dp, r.right - 4 * dp, dasar - 15 * dp))
            }
            catGambar.alpha = 255
            if (a.bintang) bintang(c, r.right - 11 * dp, r.top + 11 * dp, 6.5f * dp)
            if (a.bendera) bendera(c, r.centerX() - 6 * dp, dasar - 19 * dp, dasar - r.top - 27 * dp)
            val warna = if (a.aktif) Gaya.TEKS else Gaya.REDUP
            val y = if (a.ikon.isEmpty() && !a.bendera) r.centerY() + 4 * dp else dasar - 5 * dp
            hud.tulis(c, a.judul, r.centerX(), y, 10f, warna, lebar = lebar)
            if (a.biaya.isNotEmpty()) hud.gambarBiaya(c, a.biaya, r.centerX(), dasar + 4 * dp, lebar, warna, a.untung)
        } else {
            hud.tulis(c, a.judul, r.centerX(), r.centerY() - 2 * dp, 13f, Gaya.TEKS, lebar = lebar, tebal = true)
            hud.tulis(c, a.rincian, r.centerX(), r.centerY() + 14 * dp, 10f, Gaya.TEKS, lebar = lebar)
        }
    }
    if (!jendela.isEmpty) c.restore()
}
