package id.aon.game

import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.RectF
import id.aon.game.TampilanWilayah.Aksi
import id.aon.game.TampilanWilayah.Kelompok
import id.aon.game.TampilanWilayah.Lapis
import id.aon.inti.Flora
import id.aon.inti.Tanaman
import id.aon.inti.rencanaJalanVasal
import id.aon.inti.Vasal
import id.aon.inti.alasanTidakBisaUpeti
import id.aon.inti.statusKampung
import id.aon.inti.Bangunan
import id.aon.inti.Dagang
import id.aon.inti.Ilmu
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.Medan
import id.aon.inti.Pintu
import id.aon.inti.Sikap
import id.aon.inti.Sumber
import id.aon.inti.Ternak
import id.aon.inti.Warga
import id.aon.inti.alasanTidakBisaBeli
import id.aon.inti.alasanTidakBisaJual
import id.aon.inti.alasanTidakBisaPedagang
import id.aon.inti.alasanTidakBisaPindah
import id.aon.inti.biayaPindah
import id.aon.inti.butuhPekerja
import id.aon.inti.calonPekerja
import id.aon.inti.calonPengumpul
import id.aon.inti.hargaBeli
import id.aon.inti.hargaJual
import id.aon.inti.hasilBongkar
import id.aon.inti.puingDekat
import kotlin.math.floor

internal fun TampilanWilayah.ikonHewan(hewan: Ternak, x: Float, y: Float): List<Lapis> {
    val deret = when (hewan) {
        Ternak.KERBAU -> gambar.kerbauMakan
        Ternak.AYAM -> gambar.ayamMakan
        Ternak.DOMBA -> gambar.dombaMakan
    }
    // Dua ekor supaya jelas terbaca sebagai peternakan.
    return listOf(Lapis(deret[0][0], x, y), Lapis(deret[0][3], x - 0.5f, y + 0.5f))
}

/** Sepotong pagar yang memanjang, untuk ikon. */
internal fun TampilanWilayah.ikonPagar(j: JenisBangunan): List<Lapis> {
    val d = gambar.dinding(j.bahanKayu, rupa[saya])
    return listOf(Lapis(d.ruas[4]), Lapis(d.tiang), Lapis(d.ruas[0]), Lapis(d.ruas[4], 1f), Lapis(d.tiang, 1f))
}

internal fun TampilanWilayah.ikon(j: JenisBangunan): List<Lapis> {
    val dasar = listOf(Lapis(gambarJadi(j, saya, 0)))
    if (j.dinding) return ikonPagar(j)
    val hewan = j.ternak ?: return dasar
    return dasar + listOfNotNull(teduhan(j)?.let { Lapis(it) }) + ikonHewan(hewan, 0.6f, 0.1f)
}

/** Satuan berdiri menghadap pemain, untuk ikon. */
internal fun TampilanWilayah.diam(j: JenisUnit) =
    rupaOrang(saya).let { r ->
        // Kapal tampak dari samping, jung dengan layar terkembang.
        r.kapal[j]?.let { it[if (it.size == 2) 1 else 0][Postur.arahIkon(j)] }
            ?: (if (j == JenisUnit.WARGA) r.warga else r.pasukan.getValue(j).jalan)[0][Postur.arahIkon(j)]
    }

internal fun TampilanWilayah.ikonIlmu(i: Ilmu) = listOf(
    Lapis(
        when (i) {
            Ilmu.BILAH -> rupaOrang(saya).pasukan.getValue(JenisUnit.PENDEKAR).jalan[0][0]
            Ilmu.PERISAI -> diam(JenisUnit.PRAJURIT)
            Ilmu.PERKAKAS -> rupaOrang(saya).bangun[0][0]
        },
    ),
)

internal fun TampilanWilayah.isiSprite(s: Gambar.Sprite) = tepiIsi.getOrPut(s) {
    val b = s.bitmap
    val piksel = IntArray(b.width * b.height)
    b.getPixels(piksel, 0, b.width, 0, 0, b.width, b.height)
    val r = Rect(b.width, b.height, 0, 0)
    for (y in 0 until b.height) for (x in 0 until b.width) if (piksel[y * b.width + x] ushr 24 > 120) {
        r.left = minOf(r.left, x); r.top = minOf(r.top, y)
        r.right = maxOf(r.right, x + 1); r.bottom = maxOf(r.bottom, y + 1)
    }
    r
}

/** Gambar ikon (lapis demi lapis) sebesar mungkin di dalam [ruang]. */
internal fun TampilanWilayah.gambarIkon(c: Canvas, ikon: List<Lapis>, ruang: RectF) {
    fun letak(l: Lapis): RectF {
        val s = l.gambar
        val isi = isiSprite(s)
        val skalaX = s.lebar.toFloat() / s.bitmap.width
        val skalaY = s.tinggi.toFloat() / s.bitmap.height
        val x = (l.x - l.y) * Gambar.PETAK / 2 - s.jangkarX
        val y = (l.x + l.y) * Gambar.PETAK / 4 - s.jangkarY
        return RectF(x + isi.left * skalaX, y + isi.top * skalaY, x + isi.right * skalaX, y + isi.bottom * skalaY)
    }
    val letak = ikon.map(::letak)
    val semua = RectF(letak[0])
    for (r in letak) semua.union(r)
    val skala = minOf(ruang.width() / semua.width(), ruang.height() / semua.height())
    for ((l, r) in ikon.zip(letak)) {
        val kiri = ruang.centerX() + (r.left - semua.centerX()) * skala
        val atas = ruang.centerY() + (r.top - semua.centerY()) * skala
        kotak.set(kiri, atas, kiri + r.width() * skala, atas + r.height() * skala)
        c.drawBitmap(l.gambar.bitmap, isiSprite(l.gambar), kotak, catGambar)
    }
}

internal fun TampilanWilayah.susunAksi(): List<Aksi> {
    menuBangun = false
    val jenis = rencana
    if (jenis != null && jenis.dinding) {
        val r = garis
        val bangun = if (r == null) null else {
            val biaya = listOfNotNull("${r.kayu} kayu".takeIf { r.kayu > 0 }, "${r.batu} batu".takeIf { r.batu > 0 })
            Aksi("Letakkan", (listOf("${r.ruas.size} petak") + biaya).joinToString(", "), permainan.alasanTidakBisaPagar(r) == null) { letakkan() }
        }
        return listOfNotNull(
            bangun,
            Aksi("Selesai", if (r == null) "kembali" else "garis ini batal", true) { urungRencana(); pesan = "Selesai memagari" },
        )
    }
    pindahan?.let { b ->
        val (kayu, batu) = permainan.biayaPindah(b.jenis)
        val boleh = permainan.bisaBangun(b.jenis, rencanaX, rencanaY, kecuali = b) && permainan.alasanTidakBisaPindah(b) == null
        return listOf(
            Aksi("Pindahkan", bahan(kayu, batu), boleh) { pindahkan(b) },
            Aksi("Urung", "tidak jadi", true) { urungRencana(); gedungPilihan = b; pesan = "${b.jenis.nama} tetap di tempatnya" },
        )
    }
    if (jenis != null) return listOf(
        Aksi(
            "Letakkan", jenis.nama,
            permainan.bisaBangun(jenis, rencanaX, rencanaY) && permainan.alasanTidakBisaBangun(jenis) == null,
        ) { letakkan() },
        Aksi("Urung", "tidak jadi", true) { urungRencana(); pesan = "Batal membangun" },
    )
    val tunggul = tunggulPilihan
    if (tunggul != null) {
        val (tx, ty) = tunggul
        val tunas = peta.tunasDi(tx, ty) != null
        if (tunas || permainan.puingDekat(tx, ty) != null) return listOf(
            Aksi("Bersihkan", if (tunas) "tidak tumbuh lagi" else "pungut puingnya", true) {
                tunggulPilihan = null
                val n = suruh.bersihkan(tx, ty)
                pesan = if (n > 0) "$n warga membersihkan" else "Tidak bisa dicapai"
            },
            Aksi("Biarkan", "warga ke sana", true) {
                tunggulPilihan = null
                val n = suruh.jalan(tx, ty)
                if (n > 0) pesan = "$n orang berjalan"
            },
        )
        tunggulPilihan = null
    }
    sumberPilihan?.let { pilihan ->
        if (permainan.jumlahTerpilih == 0 && gedungPilihan == null && rencana == null) return aksiSumber(pilihan)
        sumberPilihan = null
    }
    val b = gedungPilihan
    val kampung = kampungPilihan
    if (kampung >= 0 && b == null && permainan.jumlahTerpilih == 0) return aksiKampung(kampung)
    if (aturKumpul) return listOf(
        Aksi("Urung", "titik kumpul tetap", true) { aturKumpul = false; pesan = "Titik kumpul tidak diubah" },
    )
    if (b != null && yakinBongkar) return listOf(
        Aksi("Ya, bongkar", permainan.hasilBongkar(b).let { (kayu, batu) -> "kembali ${bahan(kayu, batu)}" }, true) { bongkar(b) },
        Aksi("Urung", "tidak jadi", true) { yakinBongkar = false; pesan = "${b.jenis.nama} tidak jadi dibongkar" },
    )
    if (b != null && b.jenis == JenisBangunan.PASAR && b.selesai) return aksiPasar() + tombolDagang(b) + aksiTata(b, bergambar = true)
    if (b != null && b.kawanan != null) {
        val tutup = b.kawanan?.pintu == Pintu.TERBUKA
        return aksiPekerja(b) + listOf(
            Aksi(if (tutup) "Tutup pintu" else "Buka pintu", "warga ke pintu", true) {
                pesan = if (suruh.pintu(b)) "Warga menuju pintu kandang" else "Tidak ada warga yang bisa ke pintu"
            },
        ) + aksiTata(b)
    }
    if (b != null && b.jenis.pertahanan) return aksiPekerja(b) + aksiPertahanan(b)
    if (b != null && b.selesai && b.jenis == JenisBangunan.BENGKEL) return Ilmu.values().map { i ->
        val t = permainan.tingkatIlmu(i) + 1
        val ditempa = permainan.tempa == i
        val judul = when {
            ditempa -> "${i.nama} ${(permainan.kemajuanTempa * 100).toInt()}%"
            t > Ilmu.TINGKAT_MAKS -> "${i.nama} penuh"
            else -> "${i.nama} $t"
        }
        val biaya = if (ditempa || t > Ilmu.TINGKAT_MAKS) emptyList() else i.biaya(t)
        Aksi(judul, "", permainan.alasanTidakBisaTempa(i) == null, ikonIlmu(i), biaya) { tempa(i) }
    } + aksiTata(b, bergambar = true)
    val latihan = b?.let(permainan::latihan).orEmpty()
    if (b != null && latihan.isNotEmpty() && b.selesai) {
        val daftar = latihan.mapTo(ArrayList()) { l ->
            Aksi(l.nama.replaceFirstChar(Char::uppercase), "", permainan.alasanTidakBisaLatih(b, l) == null, listOf(Lapis(diam(l.unit))), l.biaya, bintang = l.unit.khas != null) {
                latih(b, l)
            }
        }
        val z = permainan.zamanBerikutnya
        if (b.jenis == JenisBangunan.CANDI && z != null) {
            val ikon = listOf(Lapis(gambar.gedung(JenisBangunan.ISTANA, rupa[saya], z.ordinal)))
            daftar.add(
                if (permainan.sedangNaikZaman) {
                    Aksi("${z.nama} ${(permainan.kemajuanZaman * 100).toInt()}%", "", false, ikon) {
                        pesan = permainan.alasanTidakBisaNaik() ?: pesan
                    }
                } else {
                    Aksi("Zaman ${z.nama}", "", permainan.alasanTidakBisaNaik() == null, ikon, listOf(Sumber.MAKANAN to z.makanan, Sumber.EMAS to z.emas)) {
                        naikZaman()
                    }
                },
            )
        }
        if (b.jenis == JenisBangunan.DERMAGA) daftar.add(tombolDagang(b))
        // Sikap bawaan hanya berarti bagi yang melatih pasukan.
        if (latihan.any { it.tempat != JenisBangunan.CANDI }) {
            if (pilihSikap) return aksiSikap(b.sikap, { s ->
                if (suruh.sikapBarak(b, s)) pesan = "Pasukan baru dari sini: ${s.nama.lowercase()}, ${s.keterangan}"
                pilihSikap = false
            }) + Aksi("Urung", "tidak jadi", true) { pilihSikap = false }
            daftar.add(Aksi("Sikap", b.sikap.nama.lowercase(), true, lencana = ikonSikap(b.sikap)) { pilihSikap = true; pesan = "Pilih sikap bawaan pasukan baru" })
        }
        daftar.add(Aksi("Kumpul", "", true, bendera = true) {
            aturKumpul = true
            pesan = if (b.jenis == JenisBangunan.CANDI) "Ketuk pohon, tambang, ladang, atau tanah tujuan warga baru"
            else if (b.jenis == JenisBangunan.DERMAGA) "Ketuk laut tempat kapal baru berkumpul"
            else "Ketuk tempat pasukan baru berkumpul"
        })
        return daftar + aksiTata(b, bergambar = true)
    }
    if (b != null) return aksiPekerja(b) + aksiTata(b)
    if (permainan.warga.none { it.terpilih && !it.prajurit }) {
        kelompok = Kelompok.UTAMA
        val regu = permainan.warga.filter { it.terpilih && it.tempur }
        val sikap = regu.map { it.sikap }.distinct().singleOrNull()
        // Prajurit terpilih: ketujuh sikap langsung tampil.
        val sikapnya = if (regu.isEmpty()) emptyList() else aksiSikap(sikap) { s ->
            if (suruh.sikap(s) > 0) pesan = "${s.nama}: ${s.keterangan}"
        }
        val isi = permainan.warga.filter { it.terpilih }.flatMap { it.penumpang }
        if (permainan.warga.none { it.terpilih }) return sikapnya
        if (isi.isEmpty()) return sikapnya + aksiJelajah()
        return sikapnya + aksiJelajah() + Aksi("Turunkan", "${isi.size} orang di pantai terdekat", true) {
            pesan = if (suruh.turunkanPenumpang() > 0) "Jung merapat untuk menurunkan penumpangnya" else "Tidak ada pantai untuk merapat"
        }
    }
    menuBangun = true
    val jelajahi = if (kelompok == Kelompok.UTAMA && permainan.warga.any { it.terpilih }) listOf(aksiJelajah()) else emptyList()
    val daftar = JenisBangunan.values().filter { it != JenisBangunan.CANDI && !it.gerbang && kelompokDari(it) == kelompok }.map { j ->
        Aksi(j.nama.removePrefix("Kandang "), "", permainan.alasanTidakBisaBangun(j) == null, ikon(j)) { pilihRencana(j) }
    }
    if (kelompok != Kelompok.UTAMA) return daftar + Aksi("Kembali", "bangunan lain", true) { kelompok = Kelompok.UTAMA }
    return jelajahi + daftar + listOf(
        Aksi("Peternakan", "", true, ikonHewan(Ternak.KERBAU, 0f, 0f)) { kelompok = Kelompok.KANDANG; pesan = "Pilih kandang" },
        Aksi("Pertahanan", "", true, ikonPagar(JenisBangunan.BENTENG)) { kelompok = Kelompok.PERTAHANAN; pesan = "Pilih menara, pagar, atau benteng" },
    )
}

internal fun TampilanWilayah.bahan(kayu: Int, batu: Int) =
    listOfNotNull("$kayu kayu".takeIf { kayu > 0 }, "$batu batu".takeIf { batu > 0 }).joinToString(", ").ifEmpty { "tanpa bahan" }

/**
 * Tombol memindahkan dan membongkar [b]. [bergambar] = di samping tombol bergambar: biayanya berupa ikon,
 * dan mengirim warga untuk memperbaikinya cukup satu tombol.
 */
internal fun TampilanWilayah.aksiTata(b: Bangunan, bergambar: Boolean = false): List<Aksi> {
    val perbaiki = if (!bergambar || !b.rusak) emptyList() else listOf(
        Aksi("Perbaiki", "", listOf(true, false).any { permainan.calonPekerja(b, it).isNotEmpty() }, listOf(Lapis(rupaOrang(saya).bangun[0][0]))) {
            pesan = if (suruh.tempatkan(b, true) || suruh.tempatkan(b, false)) "Seorang warga memperbaiki ${b.jenis.nama.lowercase()}" else "Tidak ada warga yang bisa ke sana"
        },
    )
    if (b.jenis == JenisBangunan.CANDI) return perbaiki
    val (kayu, batu) = permainan.biayaPindah(b.jenis)
    val biaya = listOf(Sumber.KAYU to kayu, Sumber.BATU to batu).filter { it.second > 0 }
    val (kembaliKayu, kembaliBatu) = permainan.hasilBongkar(b)
    val kembali = listOf(Sumber.KAYU to kembaliKayu, Sumber.BATU to kembaliBatu).filter { it.second > 0 }
    return perbaiki + listOfNotNull(
        if (b.selesai && !b.jenis.longgar) Aksi("Pindah", bahan(kayu, batu), permainan.alasanTidakBisaPindah(b) == null, biaya = if (bergambar) biaya else emptyList()) { mulaiPindah(b) } else null,
        Aksi("Bongkar", "kembali ${bahan(kembaliKayu, kembaliBatu)}", true, biaya = if (bergambar) kembali else emptyList(), untung = true) {
            yakinBongkar = true
            pesan = "Bongkar ${b.jenis.nama.lowercase()} ini? Bahannya hanya kembali sebagian"
        },
    )
}

/** Tombol untuk kampung yang sedang dilihat. */
internal fun TampilanWilayah.aksiKampung(i: Int): List<Aksi> {
    val status = permainan.statusKampung(i)
    val tutup = Aksi("Tutup", "wilayah ${status.kampung.nama}", true) { kampungPilihan = -1 }
    val jalan = rencanaJalan
    if (status.tuan == permainan.sudut && jalan != null) return listOf(
        Aksi("Bangun jalan", if (jalan.halangan == null) "${jalan.batu} batu, ${jalan.petak} petak" else jalan.halangan!!, jalan.halangan == null) {
            if (suruh.jalanVasal(i)) {
                kampungPilihan = -1
                pesan = "Warga ${status.kampung.nama} mulai memasang jalan"
            } else pesan = permainan.rencanaJalanVasal(i).halangan ?: "Jalan tidak bisa dibuat"
        },
        tutup,
    )
    if (status.tuan >= 0 || hanyaLihat) return listOf(tutup)
    val halangan = permainan.alasanTidakBisaUpeti(i)
    return listOf(
        Aksi("Upeti", "${Vasal.UPETI} emas", halangan == null) {
            if (suruh.upeti(i)) {
                kampungPilihan = -1
                pesan = "Upeti dikirim ke wilayah ${status.kampung.nama}"
            } else pesan = permainan.alasanTidakBisaUpeti(i) ?: "Upeti tidak bisa dikirim"
        },
        tutup,
    )
}

internal fun TampilanWilayah.bongkar(b: Bangunan) {
    if (suruh.bongkar(b)) pesan = "${b.jenis.nama} dibongkar"
    gedungPilihan = null
}

/** Tombol mengirim warga ke [b] tanpa memilihnya dulu: yang menganggur, atau yang sedang bekerja di tempat lain. */
internal fun TampilanWilayah.aksiPekerja(b: Bangunan): List<Aksi> {
    if (!permainan.butuhPekerja(b)) return emptyList()
    fun kirim(judul: String, sebutan: String, menganggur: Boolean): Aksi {
        val n = permainan.calonPekerja(b, menganggur).size
        return Aksi(judul, "$n $sebutan", n > 0) {
            pesan = if (suruh.tempatkan(b, menganggur)) "Seorang warga menuju ${b.jenis.nama.lowercase()}" else "Tidak ada warga yang bisa ke sana"
        }
    }
    return listOf(kirim("Kirim warga", "menganggur", true), kirim("Alihkan warga", "sedang bekerja", false))
}

/** Tombol mengerahkan warga ke sumber daya yang dipilih, satu tiap ketukan. */
internal fun TampilanWilayah.aksiSumber(p: TampilanWilayah.PilihanSumber): List<Aksi> {
    val nama = namaSumber(p.jenis).lowercase()
    fun kirim(judul: String, sebutan: String, menganggur: Boolean): Aksi {
        val n = permainan.calonPengumpul(saya, p.jenis, menganggur).size
        return Aksi(judul, "$n $sebutan", n > 0) {
            pesan = if (suruh.kerahkan(p.x, p.y, menganggur)) "Seorang warga menuju $nama" else "Tidak ada warga yang bisa ke sana"
        }
    }
    return listOf(
        kirim("Kirim warga", "menganggur", true),
        kirim("Alihkan warga", "sedang bekerja", false),
        Aksi("Tutup", "selesai", true) { sumberPilihan = null },
    )
}

/** Tombol jelajah bagi unit terpilih, pasukan maupun warga. */
private fun TampilanWilayah.aksiJelajah(): Aksi {
    val regu = permainan.warga.filter { it.terpilih && !it.pegawai }
    val nyala = regu.isNotEmpty() && regu.all { it.jelajah }
    return Aksi("Jelajah", "", regu.isNotEmpty(), lencana = "sikap_jelajah", nyala = nyala) {
        if (suruh.jelajah() > 0) pesan = if (nyala) "Berhenti menjelajah" else "Menjelajah sendiri sampai diberi perintah lain"
    }
}

private fun ikonSikap(s: Sikap) = "sikap_" + s.name.lowercase()

/** Tombol bergambar tiap sikap; [dipakai] menyala. */
internal fun TampilanWilayah.aksiSikap(dipakai: Sikap?, pilih: (Sikap) -> Unit): List<Aksi> = Sikap.URUTAN.map { s ->
    Aksi(s.nama, "", true, lencana = ikonSikap(s), nyala = s == dipakai) { pilih(s) }
}

/** Pedagang di pasar, kapal dagang di dermaga. */
private fun TampilanWilayah.tombolDagang(b: Bangunan): Aksi {
    val laut = b.jenis == JenisBangunan.DERMAGA
    val nama = if (laut) "Kapal dagang" else "Pedagang"
    val ikon = if (laut) rupaOrang(saya).kapal.getValue(JenisUnit.PERAHU)[0][3] else rupaOrang(saya).bawa[Sumber.EMAS.ordinal][0][1]
    val halangan = permainan.alasanTidakBisaPedagang(b)
    val biaya = if (laut) listOf(Sumber.KAYU to Dagang.KAPAL_KAYU, Sumber.EMAS to Dagang.PEDAGANG_EMAS)
    else listOf(Sumber.MAKANAN to Dagang.PEDAGANG_MAKANAN, Sumber.EMAS to Dagang.PEDAGANG_EMAS)
    return Aksi(nama, "", halangan == null, listOf(Lapis(ikon)), biaya) {
        pesan = if (suruh.pedagang(b)) "$nama bersiap berangkat ke vasalmu" else halangan ?: "$nama tidak bisa dikirim"
    }
}

/** Jual beli di pasar, berpasangan tiap barang. */
internal fun TampilanWilayah.aksiPasar(): List<Aksi> {
    val barang = listOf(Sumber.KAYU to gambar.tanaman(Tanaman.JATI), Sumber.MAKANAN to gambar.semak[0], Sumber.BATU to gambar.batu[0])
    return barang.flatMap { (s, ikon) ->
        val nama = namaSumber(s).lowercase()
        val tidakJual = permainan.alasanTidakBisaJual(s)
        val tidakBeli = permainan.alasanTidakBisaBeli(s)
        val jual = permainan.hargaJual(s)
        val beli = permainan.hargaBeli(s)
        listOf(
            Aksi("Jual $nama", "", tidakJual == null, listOf(Lapis(ikon)), listOf(Sumber.EMAS to jual), untung = true) {
                pesan = if (suruh.jual(s)) "${Dagang.PAKET} $nama terjual seharga $jual emas" else tidakJual ?: pesan
            },
            Aksi("Beli $nama", "", tidakBeli == null, listOf(Lapis(ikon)), listOf(Sumber.EMAS to beli)) {
                pesan = if (suruh.beli(s)) "${Dagang.PAKET} $nama dibeli seharga $beli emas" else tidakBeli ?: pesan
            },
        )
    }
}

internal fun TampilanWilayah.kelompokDari(j: JenisBangunan) = when {
    j.ternak != null -> Kelompok.KANDANG
    j.pertahanan -> Kelompok.PERTAHANAN
    else -> Kelompok.UTAMA
}

/** Tombol untuk pagar, gerbang, atau menara yang sedang dipilih. */
internal fun TampilanWilayah.aksiPertahanan(b: Bangunan) = listOfNotNull(
    if (b.selesai && b.jenis.dinding && !b.jenis.gerbang) {
        Aksi("Jadikan gerbang", permainan.alasanTidakBisaGerbang(b) ?: "langsung jadi", permainan.alasanTidakBisaGerbang(b) == null) {
            pesan = permainan.alasanTidakBisaGerbang(b) ?: "Gerbang terbuka sendiri untuk orang kita"
            if (suruh.gerbang(b)) gedungPilihan = permainan.bangunanDi(b.x, b.y) ?: b
        }
    } else null,
    if (b.penghuni > 0) Aksi("Keluarkan", "${b.penghuni} orang", true) {
        val isi = permainan.warga.filter { it.didalam === b }
        suruh.kosongkanMenara(b)
        gedungPilihan = null
        permainan.pilihYang { it in isi }
        pesanPilihan()
    } else null,
    Aksi("Bongkar", if (b.kemajuan <= 0f) "bahan kembali" else "separuh bahan kembali", true) {
        if (suruh.bongkar(b)) pesan = "${b.jenis.nama} dibongkar"
    },
)

/**
 * Petak sumber yang kena ketuk. Gambarnya berdiri di atas petaknya, jadi petak di bawah
 * titik ketuk juga diperiksa (pohon lebih tinggi daripada semak dan batu).
 */
internal fun TampilanWilayah.sumberKena(x: Float, y: Float): Pair<Int, Int>? {
    for (turun in floatArrayOf(0f, 0.3f, 0.7f, 1.2f, 1.8f, 2.5f)) {
        val py = y + turun * kamera.skala
        val px = floor(kamera.kePetaX(x, py)).toInt()
        val ppy = floor(kamera.kePetaY(x, py)).toInt()
        val s = peta.sumberDi(px, ppy) ?: continue
        val gunung = peta.medan(px, ppy) == Medan.GUNUNG
        val buah = s == Sumber.MAKANAN && turun <= 1.2f && Flora.pangan(peta, px, ppy)?.tinggi == true
        if (turun <= 0.3f || (s == Sumber.KAYU && turun <= 1.8f) || buah || gunung) return px to ppy
    }
    return null
}

internal fun TampilanWilayah.jalan(x: Float, y: Float) {
    gedungPilihan = null
    val sumber = sumberKena(x, y)
    if (sumber == null) gedungKena(x, y)?.let { if (garap(it)) return }
    if (sumber != null) {
        val (sx, sy) = sumber
        val jenis = peta.sumberDi(sx, sy)!!
        if (peta.ikanDi(sx, sy)) {
            val n = suruh.kumpulkan(sx, sy)
            if (n == 0 && permainan.jumlahTerpilih > 0) suruhJalan(x, y)
            pesan = if (n > 0) "$n perahu menangkap ikan" else "Kawanan ikan: ${peta.sisaDi(sx, sy)} tersisa, ditangkap perahu nelayan"
            return
        }
        if (permainan.warga.none { it.terpilih && !it.prajurit }) {
            if (permainan.jumlahTerpilih > 0) {
                suruhJalan(x, y)
                return
            }
            pesan = "${namaSumber(jenis)}: ${peta.sisaDi(sx, sy)} tersisa"
            return
        }
        val n = suruh.kumpulkan(sx, sy)
        pesan = if (n > 0) "$n warga mengumpulkan ${namaSumber(jenis).lowercase()}" else "Tidak bisa dicapai"
        return
    }
    val muatan = permainan.warga.filter { it.terpilih }.sumOf { it.penumpang.size }
    val n = suruhJalan(x, y)
    if (n > 0) {
        val darat = petakDi(x, y).let { (px, py) -> peta.medan(px, py) != Medan.LAUT }
        pesan = when {
            muatan > 0 && darat -> "Berlayar untuk mendaratkan $muatan orang di sana"
            permainan.warga.all { !it.terpilih || it.jenis.laut } -> "$n kapal berlayar"
            else -> "$n orang berjalan"
        }
    }
}

internal fun TampilanWilayah.suruhJalan(x: Float, y: Float) = petakDi(x, y).let { (px, py) -> suruh.jalan(px, py) }

internal fun TampilanWilayah.namaSumber(s: Sumber) = when (s) {
    Sumber.KAYU -> "Kayu"
    Sumber.MAKANAN -> "Makanan"
    Sumber.EMAS -> "Emas"
    Sumber.BATU -> "Batu"
}

internal fun TampilanWilayah.angka(n: Float) = n.toString().removeSuffix(".0").replace('.', ',')

internal fun TampilanWilayah.pesanPilihan() {
    val pilihan = permainan.warga.filter { it.terpilih }
    val siapa = JenisUnit.values().map { j -> j to pilihan.count { it.jenis == j } }.filter { it.second > 0 }
        .joinToString(", ") { (j, n) -> "$n ${j.nama}" }
    val satu = pilihan.singleOrNull()
    if (satu != null && satu.jenis.laut && !satu.tempur) {
        val isi = if (satu.jenis.muat > 0) ", muatan ${satu.isiKapal}/${satu.jenis.muat}" else ""
        pesan = "${satu.jenis.nama.replaceFirstChar(Char::uppercase)} ${satu.nyawa}/${satu.nyawaPenuh}$isi: ${satu.jenis.keunggulan}"
        return
    }
    if (satu != null && satu.prajurit) {
        pesan = "${satu.pangkat.nama} ${satu.jenis.nama}".trim().replaceFirstChar(Char::uppercase) +
            " ${satu.nyawa}/${satu.nyawaPenuh}, daya ${satu.daya} tiap ${angka(satu.jedaSerang)} detik, " +
            "laju ${angka(satu.laju)}×: ${satu.jenis.keunggulan}"
        return
    }
    pesan = if (siapa.isEmpty()) "Tidak ada yang terpilih" else "$siapa terpilih"
}
