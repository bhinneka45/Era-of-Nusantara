package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import id.aon.inti.statusKampung
import id.aon.inti.dijelajahi
import id.aon.inti.JenisUnit
import id.aon.inti.KameraIso
import id.aon.inti.Permainan

/**
 * Peta seluruh Nusantara di atas permainan, dengan daftar kerajaan yang ikut bermain. Ketuk tempat di
 * peta atau nama kerajaan untuk melihat ke sana. Permainan tetap berjalan selama petanya terbuka.
 */
class PetaBesar(
    private val permainan: Permainan, private val rupa: List<RupaKerajaan>,
    private val dp: Float, private val lukis: Lukis, private val hud: Hud,
) {
    var terbuka = false
    private val peta = PetaNusantara(dp, lukis)
    private val tutup = RectF()
    private val baris = List(permainan.banyakPihak) { RectF() }

    private fun titik() = List(permainan.banyakPihak) { n ->
        val k = permainan.kerajaanDari(n)
        PetaNusantara.Titik(
            k.x, k.y, k.nama, rupa[n].warna,
            when {
                permainan.kalah(n) -> PetaNusantara.Peran.RUNTUH
                n == permainan.sudut -> PetaNusantara.Peran.SAYA
                else -> PetaNusantara.Peran.IKUT
            },
        )
    }

    /** Ketuk di peta memindahkan kamera; ketuk di luar peta menutupnya. */
    fun ketuk(x: Float, y: Float, kamera: KameraIso) {
        terbuka = false
        if (tutup.contains(x, y)) return
        var n = baris.indexOfFirst { it.contains(x, y) }
        if (n < 0 && peta.kotak.contains(x, y)) n = peta.kena(titik(), x, y)
        if (n >= 0) permainan.kerajaanDari(n).let { kamera.atur(it.x, it.y + 1f, kamera.skala) }
        else if (peta.kotak.contains(x, y)) kamera.atur(peta.kePetaX(x), peta.kePetaY(y), kamera.skala)
    }

    fun gambar(c: Canvas, kamera: KameraIso, minimap: Minimap, atasAman: Float) {
        if (!terbuka) return
        val lebar = c.width.toFloat()
        val tinggi = c.height.toFloat()
        // Latar pekat supaya bar permainan di belakangnya tidak ikut terbaca.
        lukis.cat.color = Color.rgb(26, 18, 12)
        c.drawRect(0f, 0f, lebar, tinggi, lukis.cat)
        val atas = atasAman + 10 * dp
        hud.judul(c, "Peta Nusantara", lebar / 2, atas + 24 * dp, 19f, lebar - 200 * dp)
        tutup.set(lebar - 88 * dp, atas, lebar - 10 * dp, atas + 36 * dp)
        hud.gambarTombol(c, tutup, Gaya.UTAMA)
        hud.tulis(c, "Tutup", tutup.centerX(), tutup.centerY() + 5 * dp, 14f, Color.WHITE)

        val mendatar = lebar > tinggi
        val isi = atas + 46 * dp
        // Tegak: daftar di bawah peta. Mendatar: di sebelah kanannya.
        if (mendatar) peta.atur(10 * dp, isi, lebar * 0.62f, tinggi - 14 * dp)
        else peta.atur(6 * dp, isi, lebar - 6 * dp, isi + lebar * 0.5f)
        peta.gambar(c, minimap.medan, titik(), -1, minimap.kabut.bitmap())
        c.save()
        c.clipRect(peta.kotak)
        val cat = lukis.cat
        cat.style = Paint.Style.STROKE
        cat.strokeWidth = 2 * dp
        cat.color = Color.WHITE
        // Yang tampak di layar permainan, digambar sebagai lingkaran di sekitar tempatnya.
        c.drawCircle(peta.keLayarX(kamera.pusatX), peta.keLayarY(kamera.pusatY), 12 * dp, cat)
        // Kampung merdeka yang daerahnya sudah dijelajahi.
        cat.style = Paint.Style.FILL
        for ((i, kp) in permainan.peta.kampung.withIndex()) if (permainan.dijelajahi(kp.x, kp.y)) {
            val px = peta.keLayarX(kp.x.toFloat())
            val py = peta.keLayarY(kp.y.toFloat())
            cat.color = Color.BLACK
            c.drawCircle(px, py, 3.2f * dp, cat)
            val tuan = permainan.statusKampung(i).tuan
            cat.color = if (tuan < 0) Color.rgb(232, 205, 140) else rupa[tuan].warna
            c.drawCircle(px, py, 2.2f * dp, cat)
            if (mendatar) hud.tulis(c, kp.nama, px, py - 5 * dp, 9f, Color.WHITE)
        }
        // Kapal sendiri yang sedang jauh dari kota tetap mudah ditemukan.
        cat.style = Paint.Style.FILL
        for (w in permainan.warga) if (w.jenis.laut && w.jenis != JenisUnit.PERAHU) {
            cat.color = Color.BLACK
            c.drawCircle(peta.keLayarX(w.x), peta.keLayarY(w.y), 3 * dp, cat)
            cat.color = Color.WHITE
            c.drawCircle(peta.keLayarX(w.x), peta.keLayarY(w.y), 2 * dp, cat)
        }
        cat.style = Paint.Style.STROKE
        minimap.serangan()?.let { (x, y) ->
            cat.color = Color.rgb(255, 60, 40)
            c.drawCircle(peta.keLayarX(x), peta.keLayarY(y), 9 * dp, cat)
        }
        cat.style = Paint.Style.FILL
        c.restore()

        val kiri = if (mendatar) lebar * 0.62f + 10 * dp else 8 * dp
        val mulai = if (mendatar) isi else peta.kotak.bottom + 14 * dp
        val kolom = if (baris.size > (if (mendatar) 8 else 11) || !mendatar && baris.size > 2) 2 else 1
        val perKolom = (baris.size + kolom - 1) / kolom
        val l = (lebar - 8 * dp - kiri - (kolom - 1) * 6 * dp) / kolom
        val t = minOf((tinggi - 12 * dp - mulai) / perKolom, 44 * dp)
        val urut = baris.indices.sortedWith(compareBy({ it != permainan.sudut }, { permainan.kalah(it) }, { -permainan.kekuatan(it) }))
        for ((i, n) in urut.withIndex()) {
            val r = baris[n]
            val x = kiri + i / perKolom * (l + 6 * dp)
            val y = mulai + i % perKolom * t
            r.set(x, y, x + l, y + t - 4 * dp)
            val runtuh = permainan.kalah(n)
            hud.gambarTombol(c, r, if (n == permainan.sudut) Gaya.UTAMA else Gaya.TOMBOL)
            cat.color = Color.BLACK
            c.drawCircle(r.left + 13 * dp, r.centerY(), 6 * dp, cat)
            cat.color = if (runtuh) Gaya.REDUP else rupa[n].warna
            c.drawCircle(r.left + 13 * dp, r.centerY(), 5 * dp, cat)
            val ruang = l - 32 * dp
            val muatDua = t >= 34 * dp
            hud.tulis(
                c, permainan.kerajaanDari(n).nama, r.left + 25 * dp, r.centerY() + (if (muatDua) -2 else 4) * dp, 12f,
                if (runtuh) Gaya.REDUP else Gaya.TEKS, Paint.Align.LEFT, ruang, true,
            )
            val ket = if (runtuh) "runtuh" else "${permainan.zaman(n).nama} · kekuatan ${permainan.kekuatan(n)}"
            if (muatDua) hud.tulis(c, ket, r.left + 25 * dp, r.centerY() + 12 * dp, 10f, Gaya.REDUP, Paint.Align.LEFT, ruang)
        }
    }
}
