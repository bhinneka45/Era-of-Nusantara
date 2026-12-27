package id.aon.game
import id.aon.game.TampilanWilayah.Sentuhan
import id.aon.game.TampilanWilayah.Aksi
import id.aon.game.TampilanWilayah.Lapis
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Rect
import android.graphics.RectF
import android.os.SystemClock
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import id.aon.inti.AlasanDiam
import id.aon.inti.Bangunan
import id.aon.inti.Bunyi
import id.aon.inti.Insan
import id.aon.inti.Jiwa
import id.aon.inti.Kegiatan
import id.aon.inti.Kejadian
import id.aon.inti.JenisBangunan
import id.aon.inti.KameraIso
import id.aon.inti.Pintu
import id.aon.inti.Ternak
import id.aon.inti.Kesulitan
import id.aon.inti.MUSUH
import id.aon.inti.jamHari
import id.aon.inti.lamaMain
import id.aon.inti.KetukBeruntun
import id.aon.inti.Medan
import id.aon.inti.PEMAIN
import id.aon.inti.Permainan
import id.aon.inti.Peta
import id.aon.inti.PotretJalan
import id.aon.inti.Sumber
import id.aon.inti.Sumatera
import id.aon.inti.Warga
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot


// Tombol aksi di bawah layar beserta ikonnya.

internal fun TampilanWilayah.ikonHewan(hewan: Ternak, x: Float, y: Float): List<Lapis> {
    val deret = when (hewan) {
        Ternak.KERBAU -> gambar.kerbauMakan
        Ternak.AYAM -> gambar.ayamMakan
        Ternak.DOMBA -> gambar.dombaMakan
    }
    // Dua ekor supaya jelas terbaca sebagai peternakan.
    return listOf(Lapis(deret[0][0], x, y), Lapis(deret[0][3], x - 0.5f, y + 0.5f))
}

internal fun TampilanWilayah.ikon(j: JenisBangunan): List<Lapis> {
    val dasar = listOf(Lapis(gambarJadi(j, PEMAIN, 0)))
    val hewan = j.ternak ?: return dasar
    return dasar + listOfNotNull(teduhan(j)?.let { Lapis(it) }) + ikonHewan(hewan, 0.6f, 0.1f)
}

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
    val pindah = dipindah
    if (pindah != null) {
        if (!pindah.runtuh) return listOf(
            Aksi(
                "Pindahkan", pindah.jenis.nama,
                (rencanaX != pindah.x || rencanaY != pindah.y) &&
                    permainan.bisaDitaruh(pindah.jenis, rencanaX, rencanaY, pindah) &&
                    permainan.alasanTidakBisaPindah(pindah.jenis) == null,
            ) {
                if (permainan.pindahkan(pindah, rencanaX, rencanaY)) {
                    dipindah = null
                    gedungPilihan = null
                    pesan = "${pindah.jenis.nama} dibangun ulang di tempat baru"
                } else pesan = "Tidak bisa dipindahkan ke situ"
            },
            Aksi("Urung", "tidak jadi", true) { dipindah = null; pesan = "Batal memindahkan" },
        )
        dipindah = null
    }
    val jenis = rencana
    if (jenis != null) return listOf(
        Aksi(
            "Letakkan", jenis.nama,
            permainan.bisaBangun(jenis, rencanaX, rencanaY) && permainan.alasanTidakBisaBangun(jenis) == null,
        ) { letakkan() },
        Aksi("Urung", "tidak jadi", true) { rencana = null; pesan = "Batal membangun" },
    )
    val tunggul = tunggulPilihan
    if (tunggul != null) {
        val (tx, ty) = tunggul
        val adaTunas = peta.tunasDi(tx, ty) != null
        if (adaTunas || permainan.puingDekat(tx, ty) != null) return listOf(
            Aksi("Bersihkan", if (adaTunas) "tidak tumbuh lagi" else "pungut puing", true) {
                tunggulPilihan = null
                val n = permainan.suruhBersihkan(tx, ty)
                pesan = if (n > 0) "$n warga membersihkan" else "Tidak bisa dicapai"
            },
            Aksi("Biarkan", "warga ke sana", true) {
                tunggulPilihan = null
                val n = permainan.perintahkan(tx + 0.5f, ty + 0.5f)
                if (n > 0) pesan = "$n orang berjalan"
            },
        )
        tunggulPilihan = null
    }
    val b = gedungPilihan
    val l = b?.latihan
    if (b != null && b.jenis == JenisBangunan.PASAR && b.selesai) {
        val barang = listOf(Sumber.KAYU to "kayu", Sumber.MAKANAN to "makanan", Sumber.BATU to "batu")
        val buka = permainan.pasarBuka
        val daftar = barang.map { (s, nama) ->
            val beli = permainan.hargaBeli(s)
            if (pasarBeli) Aksi("Beli $nama", if (buka) "$beli emas" else "tutup malam", buka && permainan.stok(Sumber.EMAS) >= beli) { permainan.beli(s) }
            else Aksi("Jual $nama", if (buka) "+${permainan.hargaJual(s)} emas" else "tutup malam", buka && permainan.stok(s) >= Permainan.PAKET_PASAR) { permainan.jual(s) }
        }
        return daftar + Aksi(if (pasarBeli) "Mode jual" else "Mode beli", "ganti", true) { pasarBeli = !pasarBeli } + aksiPindah(b) + aksiBongkar(b) + aksiPekerja(b)
    }
    if (b != null && l == null && b.kawanan == null) return aksiPekerja(b) + aksiPindah(b) + aksiBongkar(b)
    if (b != null && b.kawanan != null) {
        val tutup = b.kawanan?.pintu == Pintu.TERBUKA
        return aksiPekerja(b) + listOf(
            aksiPindah(b),
            aksiBongkar(b),
            Aksi(if (tutup) "Tutup pintu" else "Buka pintu", "warga ke pintu", true) {
                pesan = if (permainan.suruhPintu(b)) "Warga menuju pintu kandang" else "Tidak ada warga yang bisa ke pintu"
            },
        )
    }
    if (b != null && aturTitik === b) return listOf(Aksi("Urung", "tidak jadi", true) { aturTitik = null; pesan = "Titik kumpul tidak diubah" })
    if (b != null && l != null && b.selesai) {
        val biaya = "${l.makanan} makanan" + if (l.emas > 0) ", ${l.emas} emas" else ""
        val daftar = mutableListOf(
            Aksi("Latih ${l.nama}", biaya, permainan.alasanTidakBisaLatih(b) == null) { latih(b) },
        )
        if (b.jenis == JenisBangunan.BARAK) {
            daftar.add(Aksi("Titik kumpul", "ketuk tanah", true) {
                aturTitik = b
                pesan = "Ketuk tanah tempat prajurit baru berkumpul"
            })
            if (b.titikKumpul >= 0) daftar.add(Aksi("Hapus titik", "diam di barak", true) {
                permainan.hapusTitikKumpul(b)
                pesan = "Titik kumpul dihapus"
            })
        }
        val z = permainan.zamanBerikutnya
        if (b.jenis == JenisBangunan.CANDI && z != null) {
            daftar.add(
                if (permainan.sedangNaikZaman) {
                    Aksi("Zaman ${z.nama}", "${(permainan.kemajuanZaman * 100).toInt()}%", false) {
                        pesan = permainan.alasanTidakBisaNaik() ?: pesan
                    }
                } else {
                    Aksi("Zaman ${z.nama}", "${z.makanan} makanan, ${z.emas} emas", permainan.alasanTidakBisaNaik() == null) {
                        naikZaman()
                    }
                },
            )
        }
        return daftar + aksiPekerja(b)
    }
    if (b != null && permainan.butuhPekerja(b)) return aksiPekerja(b)
    if (permainan.warga.none { it.terpilih && !it.prajurit }) { pilihKandang = false; return emptyList() }
    val daftar = JenisBangunan.values().filter { it != JenisBangunan.CANDI && (it.ternak != null) == pilihKandang }.map { j ->
        Aksi(j.nama.removePrefix("Kandang "), "", permainan.alasanTidakBisaBangun(j) == null, ikon(j)) { pilihRencana(j) }
    }
    return daftar + if (pilihKandang) Aksi("Kembali", "bangunan lain", true) { pilihKandang = false }
    else Aksi("Peternakan", "", true, ikonHewan(Ternak.KERBAU, 0f, 0f)) { pilihKandang = true; pesan = "Pilih kandang" }
}

/** Tombol menempatkan warga di bangunan [b]: yang menganggur atau yang sudah bertugas. */
internal fun TampilanWilayah.aksiPekerja(b: Bangunan): List<Aksi> {
    if (!permainan.butuhPekerja(b)) return emptyList()
    return listOf(true to "Menganggur", false to "Bertugas").map { (menganggur, nama) ->
        val n = permainan.calonPekerja(b, menganggur).size
        Aksi("+ $nama", "$n warga", n > 0) {
            pesan = if (permainan.tempatkan(b, menganggur)) "Satu warga menuju ${b.jenis.nama.lowercase()} (kini ${permainan.pekerjaDi(b)} pekerja)"
            else if (menganggur) "Tidak ada warga menganggur yang bisa ke sana" else "Tidak ada warga bertugas yang bisa dipindahkan"
        }
    }
}

/**
 * Petak sumber yang kena ketuk. Gambarnya berdiri di atas petaknya, jadi petak di bawah
 * titik ketuk juga diperiksa (pohon lebih tinggi daripada semak dan batu).
 */

internal fun TampilanWilayah.gambarTombol(c: Canvas) {
    // Saat tombol sedang ditekan, daftar lama dipertahankan supaya lepasnya kena tombol yang sama.
    if (sentuhan != Sentuhan.TOMBOL) aksi = susunAksi()
    val bergambar = aksi.any { it.ikon.isNotEmpty() }
    hud.tataTombol(width.toFloat(), height.toFloat(), tombol, aksi.map { it.kotak }, bergambar)
    for (i in namaTombol.indices) {
        val t = tombol[i]
        hud.gambarTombol(c, t, if (i == 3 && modeBlok) Gaya.UTAMA else Gaya.PANEL)
        hud.tulis(c, namaTombol[i], t.centerX(), t.centerY() + 4.5f * dp, 13f, Gaya.TEKS, lebar = t.width() - 4 * dp)
    }
    for (a in aksi) {
        val r = a.kotak
        val lebar = r.width() - 6 * dp
        hud.gambarTombol(c, r, if (a.aktif) (if (bergambar) Gaya.TOMBOL else Gaya.UTAMA) else Gaya.MATI)
        if (bergambar) {
            // Pudar = bahannya belum cukup.
            catGambar.alpha = if (a.aktif) 255 else 110
            if (a.ikon.isNotEmpty()) {
                gambarIkon(c, a.ikon, RectF(r.left + 4 * dp, r.top + 3 * dp, r.right - 4 * dp, r.bottom - 15 * dp))
            }
            catGambar.alpha = 255
            val y = if (a.ikon.isEmpty()) r.centerY() + 4 * dp else r.bottom - 5 * dp
            hud.tulis(c, a.judul, r.centerX(), y, 10f, if (a.aktif) Gaya.TEKS else Gaya.REDUP, lebar = lebar)
        } else {
            hud.tulis(c, a.judul, r.centerX(), r.centerY() - 2 * dp, 13f, Gaya.TEKS, lebar = lebar, tebal = true)
            hud.tulis(c, a.rincian, r.centerX(), r.centerY() + 14 * dp, 10f, Gaya.TEKS, lebar = lebar)
        }
    }
}
