package id.aon.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import id.aon.inti.Gulir
import id.aon.inti.Sumber
import kotlin.math.abs

/**
 * Antarmuka di atas permainan: bar sumber daya, waktu, kekuatan kerajaan kita dan satu lawan, pesan,
 * serta letak tombol di bawah layar. Hanya menggambar; tidak menyimpan keadaan permainan.
 */
class Hud(private val dp: Float, private val lukis: Lukis, private val gambarIkon: (String) -> Bitmap) {
    class Isi(
        /** Kayu, makanan, emas, batu (urutan [id.aon.inti.Sumber]), lalu penduduk. */
        val stok: List<String>,
        val waktu: String,
        /** "siang" atau "malam", di bawah waktu. */
        val paruhHari: String,
        val kita: String,
        val zamanKita: String,
        val kekuatanKita: Int,
        val lawan: String,
        val zamanLawan: String,
        val kekuatanLawan: Int,
    )

    /** Tombol menu di ujung kanan bar sumber daya. */
    val tombolMenu = RectF()
    /** Tombol obrolan, hanya saat bermain bersama. */
    val tombolObrolan = RectF()
    /** Tempat ucapan yang sedang melayang; kosong bila tidak ada. */
    val kotakUcapan = RectF()
    /** Tombol kecepatan: 0 = jeda (||), 1 = normal (1x), 2 = 2x, 3 = 3x. */
    val tombolKecepatan = List(4) { RectF() }
    private val bar = RectF()
    private val adu = RectF()
    private val pil = RectF()
    private val pilLama = RectF()
    private val bentuk = Path()
    private val kotakIkon = RectF()
    private val catIkon = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /**
     * Layar mendatar: sumber daya dan kartu jam berpasangan di tengah atas, kecepatan dan menu di kanan
     * bawah, pesan di bawah, lama bermain di bawah tombol peta.
     */
    var mendatar = false
        private set
    private var atasBar = 0f
    private var tinggiLayar = 0f
    /** Tempat deret kecepatan (atau obrolan) dan lama bermain. */
    private val deret = RectF()
    /** Batas atas bagian peta yang bebas di tengah layar. */
    val batasAtas get() = if (mendatar) atasBar else adu.bottom

    /** Tepi bawah kedua bar. */
    val bawah get() = adu.bottom
    /** Tepi bawah deret tombol kecepatan dan jam lama bermain. */
    val bawahKecepatan get() = if (mendatar) bar.bottom else pilLama.bottom
    /** Di deret kecepatan atau obrolan, termasuk celahnya. */
    fun diDeret(x: Float, y: Float) =
        if (mendatar) deret.contains(x, y) else y < pilLama.bottom && x >= deret.left && x <= kananKecepatan
    var kananKecepatan = 0f
        private set
    fun diJam(x: Float, y: Float) = pilLama.contains(x, y)
    /** Ikon sumber daya (urutan [id.aon.inti.Sumber]) yang kena di bar atas; null bila bukan. */
    fun sumberKena(x: Float, y: Float): Int? {
        if (!bar.contains(x, y)) return null
        val kolom = (bar.width() - if (mendatar) 0f else 40 * dp) / 5
        return ((x - bar.left) / kolom).toInt().takeIf { it in 0..3 }
    }
    /** Di nama lawan, bagian kanan bar kedua. */
    fun diLawan(x: Float, y: Float) = adu.contains(x, y) && x > adu.centerX() + 30 * dp
    /** Di nama kerajaan kita, bagian kiri bar kedua. */
    fun diKita(x: Float, y: Float) = adu.contains(x, y) && x < adu.centerX() - 30 * dp
    /** Tepi kiri dan kanan bar. */
    val kiri get() = bar.left
    val kanan get() = if (mendatar) adu.right else bar.right

    /** [batasKanan] = tepi kiri ruang yang dipakai peta kecil. */
    fun gambarAtas(c: Canvas, lebarLayar: Float, tinggiLayar: Float, atasAman: Float, batasKanan: Float, isi: Isi) {
        // Dua kartu sama lebar, sambungannya tepat di tengah layar, dan tidak menabrak peta kecil.
        val tengahLayar = lebarLayar / 2
        val separuh = minOf(LEBAR_KARTU * dp, batasKanan - tengahLayar - (CELAH / 2 + 6) * dp)
        mendatar = lebarLayar > tinggiLayar && separuh >= LEBAR_KARTU_MIN * dp
        this.tinggiLayar = tinggiLayar
        val atas = atasAman + 6 * dp
        atasBar = atas
        if (mendatar) {
            bar.set(tengahLayar - CELAH / 2 * dp - separuh, atas, tengahLayar - CELAH / 2 * dp, atas + TINGGI_BARIS * dp)
            adu.set(tengahLayar + CELAH / 2 * dp, atas, tengahLayar + CELAH / 2 * dp + separuh, bar.bottom)
            // Sejajar dengan tombol pilihan di kiri bawah.
            val dasar = tinggiLayar - 14 * dp
            deret.set(lebarLayar - (8 + LEBAR_DERET) * dp, dasar - TINGGI_DERET * dp, lebarLayar - 8 * dp, dasar)
        } else {
            val lebar = minOf(lebarLayar - 12 * dp, 440 * dp)
            val x = (lebarLayar - lebar) / 2
            bar.set(x, atas, x + lebar, atas + 34 * dp)
            adu.set(x, bar.bottom + 4 * dp, x + lebar, bar.bottom + 46 * dp)
            deret.set(x, adu.bottom + 4 * dp, x + lebar, adu.bottom + 32 * dp)
        }
        val x = bar.left
        val lebar = bar.width()
        Gaya.panel(c, lukis.cat, bar, 9 * dp, dp)
        // Di layar mendatar menu pindah ke pojok kanan bawah.
        val ruangMenu = if (mendatar) 0f else 40 * dp
        if (mendatar) tombolMenu.set(deret.right - 40 * dp, deret.top, deret.right, deret.bottom)
        else tombolMenu.set(bar.right - 40 * dp, bar.top, bar.right, bar.bottom)
        val kolom = (lebar - ruangMenu) / 5
        for ((i, nilai) in isi.stok.withIndex()) {
            val kx = x + kolom * i + 6 * dp
            ikon(c, i, kx + 8 * dp, bar.centerY(), 23 * dp)
            tulis(c, nilai, kx + 21 * dp, bar.centerY() + 4.5f * dp, 13f, Gaya.TEKS, Paint.Align.LEFT, kolom - 27 * dp, true)
        }
        if (!mendatar) {
            lukis.cat.color = Gaya.BINGKAI
            c.drawRect(tombolMenu.left, bar.top + 6 * dp, tombolMenu.left + dp, bar.bottom - 6 * dp, lukis.cat)
            gambarGarisMenu(c)
        }

        Gaya.panel(c, lukis.cat, adu, 9 * dp, dp)
        val sisi = adu.width() / 2 - 46 * dp
        pihak(c, isi.kita, isi.zamanKita, isi.kekuatanKita, adu.left + 9 * dp, Paint.Align.LEFT, Gaya.KITA, sisi)
        // Sandbox tidak punya lawan: sisi kanan dan perbandingan kekuatan tidak digambar.
        val adaLawan = isi.lawan.isNotEmpty()
        if (adaLawan) pihak(c, isi.lawan, isi.zamanLawan, isi.kekuatanLawan, adu.right - 9 * dp, Paint.Align.RIGHT, Gaya.LAWAN, sisi)
        tulis(c, isi.waktu, adu.centerX(), adu.top + 22 * dp, 16f, Gaya.EMAS, Paint.Align.CENTER, 86 * dp, true)
        tulis(c, isi.paruhHari, adu.centerX(), adu.top + 33 * dp, 9f, Gaya.REDUP, Paint.Align.CENTER, 86 * dp)
        if (!adaLawan) return
        // Perbandingan kekuatan: biru milik kita, merah lawan.
        val jumlah = (isi.kekuatanKita + isi.kekuatanLawan).coerceAtLeast(1)
        val a = adu.left + 9 * dp
        val b = adu.right - 9 * dp
        val tengah = a + (b - a) * isi.kekuatanKita / jumlah
        val y = adu.bottom - 6 * dp
        lukis.cat.color = Gaya.KITA
        c.drawRect(a, y, tengah, y + 3 * dp, lukis.cat)
        lukis.cat.color = Gaya.LAWAN
        c.drawRect(tengah, y, b, y + 3 * dp, lukis.cat)
    }

    private fun gambarGarisMenu(c: Canvas) {
        lukis.cat.color = Gaya.EMAS
        for (i in -1..1) {
            val y = tombolMenu.centerY() + i * 6 * dp
            c.drawRect(tombolMenu.centerX() - 8 * dp, y - dp, tombolMenu.centerX() + 8 * dp, y + dp, lukis.cat)
        }
    }

    private fun gambarMenuBawah(c: Canvas) {
        if (!mendatar) return
        Gaya.panel(c, lukis.cat, tombolMenu, 9 * dp, dp)
        gambarGarisMenu(c)
    }

    /** Lama bermain di bawah tombol [peta]; hanya di layar mendatar. */
    fun gambarLamaDiPeta(c: Canvas, lama: String, peta: RectF) {
        if (!mendatar) return
        pilLama.set(peta.left, peta.bottom + 4 * dp, peta.right, peta.bottom + 32 * dp)
        isiLama(c, lama)
    }

    /** Deret tombol kecepatan (jeda, 1x, 2x, 3x) di kiri, lama bermain di kanan pada baris yang sama. */
    fun gambarKecepatan(c: Canvas, aktif: Int, lama: String) {
        val lebar = (if (mendatar) 34 else 38) * dp
        val celah = (if (mendatar) 3 else 4) * dp
        for (i in 0..3) {
            val kiri = deret.left + i * (lebar + celah)
            val r = tombolKecepatan[i]
            r.set(kiri, deret.top, kiri + lebar, deret.bottom)
            val nyala = i == aktif
            Gaya.panel(c, lukis.cat, r, 7 * dp, dp, if (nyala) Gaya.UTAMA else Gaya.PANEL)
            val warna = if (nyala) Gaya.EMAS else Gaya.TEKS
            when (i) {
                0 -> {
                    lukis.cat.color = warna
                    val cx = r.centerX()
                    val cy = r.centerY()
                    c.drawRect(cx - 5 * dp, cy - 6 * dp, cx - 1.5f * dp, cy + 6 * dp, lukis.cat)
                    c.drawRect(cx + 1.5f * dp, cy - 6 * dp, cx + 5 * dp, cy + 6 * dp, lukis.cat)
                }
                1 -> {
                    val cx = r.centerX()
                    val cy = r.centerY()
                    bidang(c, warna, cx - 4 * dp, cy - 6 * dp, cx + 6 * dp, cy, cx - 4 * dp, cy + 6 * dp)
                }
                else -> tulis(c, "${i}×", r.centerX(), r.centerY() + 4.5f * dp, 12f, warna, Paint.Align.CENTER, lebar - 6 * dp, true)
            }
        }
        kananKecepatan = tombolKecepatan.last().right
        gambarLama(c, lama)
        gambarMenuBawah(c)
    }

    /**
     * Pengganti tombol kecepatan saat bermain bersama: tombol obrolan dan [status] di kiri, lama bermain
     * di kanan. [belumDibaca] = banyaknya ucapan yang belum dibaca.
     */
    fun gambarStatus(c: Canvas, status: String, lama: String, belumDibaca: Int) {
        for (r in tombolKecepatan) r.setEmpty()
        gambarLama(c, lama)
        val atas = deret.top
        tombolObrolan.set(deret.left, atas, deret.left + 44 * dp, deret.bottom)
        lukis.tulisan.textSize = 12 * dp
        val kiri = tombolObrolan.right + 4 * dp
        val ujung = if (mendatar) tombolMenu.left else pilLama.left
        val lebar = minOf(lukis.tulisan.measureText(status) + 22 * dp, ujung - kiri - 6 * dp)
        pil.set(kiri, atas, kiri + lebar, deret.bottom)
        kananKecepatan = pil.right
        Gaya.panel(c, lukis.cat, pil, 7 * dp, dp)
        tulis(c, status, pil.centerX(), pil.centerY() + 4.5f * dp, 12f, Gaya.EMAS, Paint.Align.CENTER, lebar - 14 * dp)
        gambarTombolObrolan(c, belumDibaca)
        gambarMenuBawah(c)
    }

    fun gambarTombolObrolan(c: Canvas, belumDibaca: Int) {
        val r = tombolObrolan
        Gaya.panel(c, lukis.cat, r, 7 * dp, dp, if (belumDibaca > 0) Gaya.UTAMA else Gaya.PANEL)
        IkonObrolan.gambar(c, lukis.cat, if (belumDibaca > 0) r.centerX() - 8 * dp else r.centerX(), r.centerY(), 0.9f * dp, Gaya.EMAS)
        if (belumDibaca > 0) tulis(c, if (belumDibaca > 9) "9+" else "$belumDibaca", r.right - 11 * dp, r.centerY() + 5 * dp, 13f, Gaya.TEKS, lebar = 18 * dp, tebal = true)
    }

    /** Satu ucapan yang melayang; [warna] = kerajaan pengirimnya, [tampak] 0..1 selagi masuk dan keluar dari tepi kiri. */
    class Melayang(val nama: String, val isi: String, val warna: Int, val tampak: Float)

    /**
     * Ucapan yang baru datang di kiri, yang terbaru paling bawah: mulai dari [batas] ke bawah, atau
     * berakhir di sana bila [dariBawah]. Isinya utuh supaya obrolannya tidak perlu dibuka; bila melewati
     * [tinggiMaks], yang lama tidak ditampilkan.
     */
    fun gambarUcapan(c: Canvas, batas: Float, dariBawah: Boolean, lebarMaks: Float, tinggiMaks: Float, isi: List<Melayang>) {
        kotakUcapan.setEmpty()
        val t = lukis.tulisan
        val baris = 19 * dp
        val pinggir = 14 * dp
        val dalam = lebarMaks - 34 * dp
        val muat = maxOf(1, ((tinggiMaks - pinggir) / baris).toInt())
        var sisa = tinggiMaks
        val tampil = ArrayList<Triple<Melayang, Float, List<String>>>()
        for (u in isi.asReversed()) {
            t.textSize = UKURAN_UCAPAN * dp
            t.isFakeBoldText = true
            val lebarNama = minOf(t.measureText(u.nama + ": "), dalam)
            t.isFakeBoldText = false
            val potongan = bungkus(u.isi, dalam - lebarNama, dalam, muat)
            val tinggi = pinggir + baris * potongan.size + 5 * dp
            if (tinggi > sisa && tampil.isNotEmpty()) break
            sisa -= tinggi
            tampil.add(0, Triple(u, lebarNama, potongan))
        }
        var y = if (dariBawah) batas - (tinggiMaks - sisa) else batas
        for ((u, lebarNama, potongan) in tampil) {
            t.textSize = UKURAN_UCAPAN * dp
            val lebar = potongan.withIndex().maxOf { (i, b) -> t.measureText(b) + if (i == 0) lebarNama else 0f } + 34 * dp
            val x = 6 * dp - (1f - u.tampak) * (lebar + 6 * dp)
            pil.set(x, y, x + lebar, y + pinggir + baris * potongan.size)
            Gaya.panel(c, lukis.cat, pil, 10 * dp, 1.5f * dp, LATAR_UCAPAN, Gaya.EMAS)
            lukis.cat.color = u.warna
            c.drawCircle(pil.left + 13 * dp, pil.top + 16.5f * dp, 5 * dp, lukis.cat)
            val kiri = pil.left + 24 * dp
            tulis(c, "${u.nama}: ", kiri, pil.top + 22 * dp, UKURAN_UCAPAN, Gaya.EMAS, Paint.Align.LEFT, lebarNama, true)
            for ((i, b) in potongan.withIndex()) {
                tulis(c, b, if (i == 0) kiri + lebarNama else kiri, pil.top + 22 * dp + i * baris, UKURAN_UCAPAN, Gaya.TEKS, Paint.Align.LEFT)
            }
            if (kotakUcapan.isEmpty) kotakUcapan.set(pil) else kotakUcapan.union(pil)
            y = pil.bottom + 5 * dp
        }
    }

    /** Potong [isi] di spasi, baris pertama selebar [awal] dan berikutnya [ruang]; lebih dari [maks] baris diakhiri titik-titik. */
    private fun bungkus(isi: String, awal: Float, ruang: Float, maks: Int): List<String> {
        val baris = ArrayList<String>()
        var sisa = isi.trim()
        while (true) {
            val muat = lukis.tulisan.breakText(sisa, true, if (baris.isEmpty()) awal else ruang, null)
            if (muat >= sisa.length) break
            if (baris.size == maks - 1) return baris + (sisa.take(maxOf(0, muat - 1)).trimEnd() + "…")
            val spasi = sisa.lastIndexOf(' ', muat)
            // Kata pertama yang tidak muat di samping nama pindah ke baris berikutnya.
            val potong = if (spasi > 0) spasi else if (baris.isEmpty()) 0 else maxOf(1, muat)
            baris.add(sisa.take(potong))
            sisa = sisa.substring(potong).trimStart()
        }
        return baris + sisa
    }

    private fun gambarLama(c: Canvas, lama: String) {
        if (mendatar) return
        pilLama.set(deret.right - 74 * dp, deret.top, deret.right, deret.bottom)
        isiLama(c, lama)
    }

    private fun isiLama(c: Canvas, lama: String) {
        Gaya.panel(c, lukis.cat, pilLama, 7 * dp, dp)
        tulis(c, lama, pilLama.centerX(), pilLama.centerY() + 4.5f * dp, 13f, Gaya.TEKS, Paint.Align.CENTER, pilLama.width() - 10 * dp, true)
    }

    private fun pihak(c: Canvas, nama: String, zaman: String, kekuatan: Int, x: Float, rata: Paint.Align, warna: Int, lebar: Float) {
        val kiriKe = rata == Paint.Align.LEFT
        tulis(c, nama, x, adu.top + 16 * dp, 12f, warna, rata, lebar, true)
        // Pedang dan angka kekuatan, lalu nama zaman.
        val px = if (kiriKe) x + 6 * dp else x - 6 * dp
        pedang(c, px, adu.top + 26 * dp)
        val angka = kekuatan.toString()
        val xAngka = if (kiriKe) x + 15 * dp else x - 15 * dp
        tulis(c, angka, xAngka, adu.top + 31 * dp, 14f, Gaya.TEKS, rata, 56 * dp, true)
        val geser = lukis.tulisan.apply { textSize = 14 * dp }.measureText(angka) + 22 * dp
        tulis(c, zaman, if (kiriKe) x + geser else x - geser, adu.top + 31 * dp, 10f, Gaya.REDUP, rata, lebar - geser)
    }

    /**
     * Pesan singkat, jadi dua baris bila panjang; [pekat] 0..1 untuk memudarkannya. Di layar tegak
     * letaknya di bawah deret kecepatan dan tidak melewati [batas] (tepi minimap), di layar mendatar
     * di tengah bawah, berakhir di [dasar]. Hasilnya tepi bawah yang terpakai di atas layar.
     */
    fun gambarPesan(c: Canvas, lebarLayar: Float, batas: Float, dasar: Float, pesan: String, pekat: Float): Float {
        if (pekat <= 0f || pesan.isEmpty()) return bawahKecepatan
        lukis.tulisan.textSize = 12 * dp
        val ruang = if (mendatar) lebarLayar - 12 * dp else batas - 6 * dp
        var baris = listOf(pesan)
        if (lukis.tulisan.measureText(pesan) + 22 * dp > ruang) {
            // Dipotong di spasi yang paling dekat ke tengah.
            val potong = pesan.indices.filter { pesan[it] == ' ' }.minByOrNull { abs(it - pesan.length / 2) }
            if (potong != null) baris = listOf(pesan.take(potong), pesan.drop(potong + 1))
        }
        val lebar = minOf(baris.maxOf { lukis.tulisan.measureText(it) } + 22 * dp, ruang)
        val kanan = if (mendatar) (lebarLayar + lebar) / 2 else minOf((lebarLayar + lebar) / 2, batas)
        val tinggi = (7 + 16 * baris.size) * dp
        val atas = if (mendatar) dasar - tinggi else adu.bottom + 36 * dp
        pil.set(kanan - lebar, atas, kanan, atas + tinggi)
        lukis.cat.color = Color.argb((190 * pekat).toInt(), 20, 14, 10)
        c.drawRoundRect(pil, 11 * dp, 11 * dp, lukis.cat)
        // Bingkai emas tipis, memudar bersama pesannya.
        lukis.cat.style = Paint.Style.STROKE
        lukis.cat.strokeWidth = dp
        lukis.cat.color = Color.argb((210 * pekat).toInt(), 140, 108, 56)
        c.drawRoundRect(pil, 11 * dp, 11 * dp, lukis.cat)
        lukis.cat.style = Paint.Style.FILL
        val warna = Color.argb((255 * pekat).toInt(), 246, 238, 220)
        for ((i, isi) in baris.withIndex()) {
            tulis(c, isi, pil.centerX(), pil.top + (15.5f + 16 * i) * dp, 12f, warna, Paint.Align.CENTER, lebar - 16 * dp)
        }
        return if (mendatar) bawahKecepatan else pil.bottom
    }

    /**
     * Letakkan tombol pilihan di tengah bawah, selalu di tempat yang sama, dan tombol aksi di atasnya.
     * Semua ukuran mengikuti lebar layar. Bila [sebaris] diminta di layar mendatar, tombol aksi pindah
     * ke deret bawah, di antara tombol pilihan dan tombol kecepatan; hasilnya true bila jadi begitu.
     */
    fun tataTombol(
        lebar: Float, tinggi: Float, pilihan: List<RectF>, aksi: List<RectF>,
        bergambar: Boolean, berbiaya: Boolean, sebaris: Boolean, gulir: Gulir? = null,
    ): Boolean {
        jendelaGulir.setEmpty()
        panahKiri.setEmpty()
        panahKanan.setEmpty()
        val celah = 6 * dp
        val dasar = tinggi - 14 * dp
        val lp = 50 * dp
        val lebarPilihan = pilihan.size * (lp + celah) - celah
        val penuh = (if (bergambar) 54 else 116) * dp
        fun muat(ruang: Float, n: Int) = if (n == 0) 0f else minOf((ruang - celah * (n - 1)) / n, penuh)
        // Di layar sempit tombol yang banyak dibagi dua deret supaya tetap mudah diketuk.
        val deret = if (muat(lebar - 12 * dp, aksi.size) < (if (bergambar) penuh * 0.8f else 84 * dp) && aksi.isNotEmpty()) 2 else 1
        val kolom = (aksi.size + deret - 1) / deret
        val la = muat(lebar - 12 * dp, kolom)
        val ta = if (bergambar) la + (if (berbiaya) 22 else 10) * dp else 40 * dp
        val lebarAksi = if (kolom == 0) 0f else kolom * (la + celah) - celah
        // Mendatar: tombol pilihan di kiri bawah, dekat jempol; tombol aksi tetap di tengah, di atasnya.
        var x = if (lebar > tinggi) 10 * dp else (lebar - lebarPilihan) / 2
        for (r in pilihan) {
            r.set(x, dasar - 40 * dp, x + lp, dasar)
            x += lp + celah
        }
        // Tegak: pilihan bangunan satu deret saja di atas tombol pilihan; selebihnya digulir.
        if (gulir != null && !mendatar && aksi.isNotEmpty()) {
            val sisi = penuh
            val tinggiAksi = sisi + (if (berbiaya) 22 else 10) * dp
            val bawah = dasar - 48 * dp
            val isi = aksi.size * (sisi + celah) - celah
            var kiri: Float
            if (isi <= lebar - 12 * dp) {
                gulir.keAwal()
                kiri = (lebar - isi) / 2
            } else {
                val lebarPanah = LEBAR_PANAH * dp
                panahKiri.set(6 * dp, bawah - tinggiAksi, 6 * dp + lebarPanah, bawah)
                panahKanan.set(lebar - 6 * dp - lebarPanah, bawah - tinggiAksi, lebar - 6 * dp, bawah)
                jendelaGulir.set(panahKiri.right + celah, bawah - tinggiAksi, panahKanan.left - celah, bawah)
                gulir.atur(isi, jendelaGulir.width())
                kiri = jendelaGulir.left - gulir.posisi
            }
            for (r in aksi) {
                r.set(kiri, bawah - tinggiAksi, kiri + sisi, bawah)
                kiri += sisi + celah
            }
            return false
        }
        // Daftar yang terus bertambah (bangunan) tetap seukuran dan sebaris; sisanya digulir.
        if (gulir != null && mendatar && aksi.isNotEmpty()) {
            val awal = x
            val akhir = this.deret.left - celah
            val isi = aksi.size * (lp + celah) - celah
            var kiri: Float
            if (isi <= akhir - awal) {
                gulir.keAwal()
                kiri = awal + (akhir - awal - isi) / 2
            } else {
                val lebarPanah = LEBAR_PANAH * dp
                panahKiri.set(awal, dasar - 40 * dp, awal + lebarPanah, dasar)
                panahKanan.set(akhir - lebarPanah, dasar - 40 * dp, akhir, dasar)
                jendelaGulir.set(panahKiri.right + celah, dasar - 40 * dp, panahKanan.left - celah, dasar)
                gulir.atur(isi, jendelaGulir.width())
                kiri = jendelaGulir.left - gulir.posisi
            }
            for (r in aksi) {
                r.set(kiri, dasar - 40 * dp, kiri + lp, dasar)
                kiri += lp + celah
            }
            return true
        }
        if (sebaris && mendatar && aksi.isNotEmpty()) {
            // Seukuran tombol pilihan; baru dikecilkan bila ruang di antara keduanya tidak cukup.
            val awal = x
            val ruang = this.deret.left - celah - awal
            val ls = minOf(lp, (ruang - celah * (aksi.size - 1)) / aksi.size)
            if (ls >= LEBAR_SEBARIS_MIN * dp) {
                var kiri = awal + (ruang - aksi.size * (ls + celah) + celah) / 2
                for (r in aksi) {
                    r.set(kiri, dasar - 40 * dp, kiri + ls, dasar)
                    kiri += ls + celah
                }
                return true
            }
        }
        x = (lebar - lebarAksi) / 2
        val bawahAksi = dasar - 48 * dp
        for ((i, r) in aksi.withIndex()) {
            val kiri = x + i % kolom * (la + celah)
            val bawah = bawahAksi - (deret - 1 - i / kolom) * (ta + celah)
            r.set(kiri, bawah - ta, kiri + la, bawah)
        }
        return false
    }

    /** Panah di ujung deret yang digulir dan jendela di antaranya; kosong bila tidak perlu digulir. */
    val panahKiri = RectF()
    val panahKanan = RectF()
    val jendelaGulir = RectF()

    fun gambarPanah(c: Canvas, r: RectF, arah: Int, bisa: Boolean) {
        gambarTombol(c, r, if (bisa) Gaya.PANEL else Gaya.MATI)
        val x = r.centerX()
        val y = r.centerY()
        bidang(c, if (bisa) Gaya.EMAS else Gaya.REDUP, x + arah * 6 * dp, y, x - arah * 5 * dp, y - 9 * dp, x - arah * 5 * dp, y + 9 * dp)
    }

    fun gambarTombol(c: Canvas, r: RectF, isi: Int) = Gaya.panel(c, lukis.cat, r, 9 * dp, dp, isi)

    /** Huruf judul; dipasang oleh [TampilanWilayah]. */
    var hurufJudul: Typeface? = null

    /** Judul berhuruf ukir emas dengan garis hias di bawahnya, berpusat di [x]; [y] = garis dasar tulisannya. */
    fun judul(c: Canvas, isi: String, x: Float, y: Float, ukuran: Float, lebar: Float, warna: Int = Gaya.EMAS) {
        val biasa = lukis.tulisan.typeface
        lukis.tulisan.typeface = hurufJudul ?: biasa
        tulis(c, isi, x, y, ukuran, warna, Paint.Align.CENTER, lebar)
        lukis.tulisan.typeface = biasa
        val setengah = lebar / 2 * 0.7f
        Hiasan.garisHias(c, lukis.cat, x - setengah, x + setengah, y + 7 * dp, dp, Gaya.EMAS)
    }

    /** Tulisan yang dikecilkan bila melebihi [lebar]. */
    fun tulis(
        c: Canvas, isi: String, x: Float, y: Float, ukuran: Float, warna: Int,
        rata: Paint.Align = Paint.Align.CENTER, lebar: Float = Float.MAX_VALUE, tebal: Boolean = false,
    ) {
        val t = lukis.tulisan
        t.textSize = ukuran * dp
        t.isFakeBoldText = tebal
        val w = t.measureText(isi)
        if (w > lebar && lebar > 0f) t.textSize = ukuran * dp * lebar / w
        t.color = warna
        t.textAlign = rata
        c.drawText(isi, x, y, t)
        t.textAlign = Paint.Align.CENTER
        t.isFakeBoldText = false
    }

    /** Biaya berupa ikon kecil dan angka, berpusat di (x, y); [untung] = yang didapat, ditandai tambah. */
    fun gambarBiaya(c: Canvas, biaya: List<Pair<Sumber, Int>>, x: Float, y: Float, lebar: Float, warna: Int, untung: Boolean = false) {
        fun angka(n: Int) = if (untung) "+$n" else "$n"
        val t = lukis.tulisan
        t.textSize = 9.5f * dp
        val ruas = biaya.map { 11 * dp + t.measureText(angka(it.second)) }
        val jumlah = ruas.sum() + (biaya.size - 1) * 5 * dp
        val skala = minOf(1f, lebar / jumlah)
        c.save()
        c.scale(skala, skala, x, y)
        var kiri = x - jumlah / 2
        for ((i, b) in biaya.withIndex()) {
            ikon(c, b.first.ordinal, kiri + 5 * dp, y, 13 * dp)
            tulis(c, angka(b.second), kiri + 11 * dp, y + 3.4f * dp, 9.5f, warna, Paint.Align.LEFT)
            kiri += ruas[i] + 5 * dp
        }
        c.restore()
    }

    private fun bidang(c: Canvas, warna: Int, vararg titik: Float) {
        bentuk.rewind()
        bentuk.moveTo(titik[0], titik[1])
        for (i in 2 until titik.size step 2) bentuk.lineTo(titik[i], titik[i + 1])
        bentuk.close()
        lukis.cat.color = warna
        c.drawPath(bentuk, lukis.cat)
    }

    /** Ikon sisi [sisi] berpusat di (x, y): 0 kayu, 1 makanan, 2 emas, 3 batu, 4 penduduk. */
    private fun ikon(c: Canvas, i: Int, x: Float, y: Float, sisi: Float) =
        gambarSumber(c, IKON_SUMBER[i], x, y, sisi)

    /** Ikon bernama [nama] bersisi [sisi] piksel, berpusat di (x, y). */
    fun gambarSumber(c: Canvas, nama: String, x: Float, y: Float, sisi: Float) {
        kotakIkon.set(x - sisi / 2, y - sisi / 2, x + sisi / 2, y + sisi / 2)
        c.drawBitmap(gambarIkon(nama), null, kotakIkon, catIkon)
    }

    private fun pedang(c: Canvas, x: Float, y: Float) {
        val u = dp
        bidang(c, Gaya.TEKS, x + 6 * u, y - 6 * u, x + 5 * u, y - 2 * u, x - u, y + 4 * u, x - 4 * u, y + u, x + 2 * u, y - 5 * u)
        bidang(c, Gaya.EMAS, x - 6 * u, y - u, x + u, y + 6 * u, x - u, y + 6 * u, x - 6 * u, y + u)
        bidang(c, Gaya.EMAS, x - 3 * u, y + 2 * u, x - u, y + 4 * u, x - 5 * u, y + 7 * u, x - 6 * u, y + 6 * u)
    }

    private companion object {
        /** Ukuran bar di layar mendatar, dalam dp. */
        const val LEBAR_KARTU = 300
        const val LEBAR_KARTU_MIN = 220
        const val LEBAR_DERET = 190
        const val TINGGI_BARIS = 42
        const val TINGGI_DERET = 40
        /** Lebar tersempit tombol aksi yang masih ditaruh di deret bawah, dalam dp. */
        const val LEBAR_SEBARIS_MIN = 34
        const val LEBAR_PANAH = 30
        const val CELAH = 6
        val IKON_SUMBER = arrayOf("kayu", "makanan", "emas", "batu", "orang")
        /** Lebih besar dan lebih pekat daripada pesan permainan, supaya terbaca sekilas di tengah pertempuran. */
        const val UKURAN_UCAPAN = 15f
        val LATAR_UCAPAN = Color.argb(240, 44, 30, 20)
    }
}
