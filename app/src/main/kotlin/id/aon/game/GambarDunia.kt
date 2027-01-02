package id.aon.game

import id.aon.inti.Tanaman
import id.aon.inti.Flora
import id.aon.inti.KegiatanKerja
import id.aon.inti.pekerjaWilayah
import id.aon.inti.sawahWilayah
import id.aon.inti.tempatKerja
import id.aon.inti.berobor
import id.aon.inti.SuasanaHari
import id.aon.inti.tersamar
import id.aon.inti.pekerjaJalan
import id.aon.inti.JenisWargaWilayah
import id.aon.inti.pendudukWilayah
import id.aon.inti.StatusKampung
import id.aon.inti.Kampung
import id.aon.inti.Pedagang
import id.aon.inti.semuaPedagang
import id.aon.inti.KapalAsing
import id.aon.inti.Pejalan
import id.aon.inti.semuaKapalAsing
import id.aon.inti.dermagaKampung
import id.aon.inti.vasalSeberang
import id.aon.inti.statusKampung
import id.aon.inti.dijelajahi
import id.aon.inti.terpantau
import id.aon.inti.tampak
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import id.aon.game.TampilanWilayah.Companion.JARI_KOTAK
import id.aon.game.TampilanWilayah.Companion.TENGGELAM
import id.aon.game.TampilanWilayah.Companion.TINGGI_MENARA
import id.aon.game.TampilanWilayah.Companion.URUTAN_JEMBATAN
import id.aon.inti.Bangunan
import id.aon.inti.Insan
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.Jiwa
import id.aon.inti.Kegiatan
import id.aon.inti.Medan
import id.aon.inti.Pangkat
import id.aon.inti.Permainan
import id.aon.inti.Peta
import id.aon.inti.PotretJalan
import id.aon.inti.Sumber
import id.aon.inti.Ternak
import id.aon.inti.Warga
import kotlin.math.abs
import kotlin.math.hypot

/** Belah ketupat tapak bangunan berpusat di petak (x, y). */
internal fun TampilanWilayah.tapak(c: Canvas, x: Int, y: Int, r: Int, warna: Int, isi: Boolean, ry: Int = r) {
    val x0 = (x - r).toFloat(); val x1 = (x + r + 1).toFloat()
    val y0 = (y - ry).toFloat(); val y1 = (y + ry + 1).toFloat()
    jalurTapak.rewind()
    jalurTapak.moveTo(kamera.keLayarX(x0, y0), kamera.keLayarY(x0, y0))
    jalurTapak.lineTo(kamera.keLayarX(x1, y0), kamera.keLayarY(x1, y0))
    jalurTapak.lineTo(kamera.keLayarX(x1, y1), kamera.keLayarY(x1, y1))
    jalurTapak.lineTo(kamera.keLayarX(x0, y1), kamera.keLayarY(x0, y1))
    jalurTapak.close()
    lukis.cat.color = warna
    lukis.cat.style = if (isi) Paint.Style.FILL else Paint.Style.STROKE
    lukis.cat.strokeWidth = 2 * dp
    c.drawPath(jalurTapak, lukis.cat)
    lukis.cat.style = Paint.Style.FILL
}

internal fun TampilanWilayah.bilah(
    c: Canvas, x: Float, y: Float, bagian: Float,
    warna: Int = Color.rgb(120, 220, 90), setengah: Float = 24 * dp,
) {
    lukis.cat.color = Color.argb(180, 0, 0, 0)
    c.drawRect(x - setengah, y, x + setengah, y + 6 * dp, lukis.cat)
    lukis.cat.color = warna
    val kiri = x - setengah + dp
    c.drawRect(kiri, y + dp, kiri + 2 * (setengah - dp) * bagian.coerceIn(0f, 1f), y + 5 * dp, lukis.cat)
}

/** Sprite bangunan yang didirikan selama permainan. */
internal fun TampilanWilayah.gambarGedung(b: Bangunan) = when {
    !b.selesai && b.jenis == JenisBangunan.MENARA -> gambar[if (b.kemajuan < b.jenis.lamaBangun / 2) "fondasi_menara_0" else "fondasi_menara_1"]
    !b.selesai && b.jenis.dinding -> gambar[if (b.jenis.bahanKayu) "fondasi_dinding_0" else "fondasi_dinding_1"]
    !b.selesai && b.jenis == JenisBangunan.DERMAGA ->
        gambar.fondasiDermaga[(b.kemajuan / b.jenis.lamaBangun * 3).toInt().coerceIn(0, 2)][permainan.sisiDermaga(b.x, b.y)]
    b.jenis == JenisBangunan.MENARA -> gambar.gedung(b.jenis, rupa[b.pihak], if (b.penghuni > 0) 1 else 0)
    !b.selesai -> (b.kemajuan / b.jenis.lamaBangun * 3).toInt().coerceIn(0, 2).let {
        if (b.jenis.panen > 0f) gambar.lahan[it] else if (b.setengahX == 0) gambar.fondasiKecil[it] else gambar.fondasi[it]
    }
    b.gambar != null -> gambar[b.gambar!!]
    b.kosong -> gambar["${b.jenis.name.lowercase()}_kosong"]
    else -> gambarJadi(b.jenis, b.pihak, if (b.jenis == JenisBangunan.DERMAGA) permainan.sisiDermaga(b.x, b.y) else (b.x + b.y) and 1)
}

/** Bangunan kecil di sudut belakang kandang; null = bukan kandang. */
internal fun TampilanWilayah.teduhan(jenis: JenisBangunan) = when (jenis.ternak) {
    Ternak.KERBAU -> gambar["teduhan"]
    Ternak.AYAM -> gambar["rumah_unggas"]
    Ternak.DOMBA -> gambar["teduh_domba"]
    null -> null
}

internal fun TampilanWilayah.catatDinding(gedung: List<Bangunan>) {
    petakDinding.clear()
    for (b in gedung) if (b.jenis.pertahanan && b.selesai) petakDinding[b.y * peta.lebar + b.x] = b
}

/** Arah tetangga yang disambung; tetangga serong hanya bila tidak sudah tersambung lewat sisinya. */
internal fun TampilanWilayah.sambunganDinding(x: Int, y: Int, ada: (Int, Int) -> Boolean) = PotretJalan.ARAH.indices.filter { i ->
    val (dx, dy) = PotretJalan.ARAH[i]
    ada(x + dx, y + dy) && (dx == 0 || dy == 0 || !ada(x + dx, y) && !ada(x, y + dy))
}

/** Satu petak pagar, benteng, atau gerbang: ruas di belakang tiang dulu, lalu yang di depan. */
internal fun TampilanWilayah.gambarDinding(c: Canvas, jenis: JenisBangunan, pihak: Int, x: Int, y: Int, sambung: List<Int>, terbuka: Boolean, zoom: Float) {
    val d = gambar.dinding(jenis.bahanKayu, rupa[pihak])
    // Gerbang mengikuti garis pagarnya; kalau sendirian, melintangi jalan di bawahnya.
    val garis = when {
        !jenis.gerbang -> -1
        else -> (0..3).firstOrNull { it in sambung && it + 4 in sambung } ?: sambung.firstOrNull()?.rem(4)
            ?: if (jalanDi(x + 1, y) || jalanDi(x - 1, y)) 2 else 0
    }
    fun ruas(depan: Boolean) {
        for (i in sambung) {
            val (dx, dy) = PotretJalan.ARAH[i]
            if ((dx + dy > 0) == depan && (garis < 0 || i % 4 != garis)) sprite(c, d.ruas[i], x + 0.5f, y + 0.5f, zoom)
        }
    }
    ruas(false)
    sprite(c, if (garis < 0) d.tiang else d.gerbang[garis][if (terbuka) 1 else 0], x + 0.5f, y + 0.5f, zoom)
    ruas(true)
}

internal fun TampilanWilayah.gedung(c: Canvas, b: Bangunan, zoom: Float) {
    val s = gambarGedung(b)
    sprite(c, s, b.x + 0.5f, b.y + 0.5f, zoom)
    penutup.catat(s, b.x + 0.5f, b.y + 0.5f)
}

/** [lebih] = kelonggaran untuk benda yang lebih lebar daripada bangunan. */
internal fun TampilanWilayah.terlihat(x: Int, y: Int, lebih: Float = 0f) =
    kamera.keLayarX(x + 0.5f, y + 0.5f) in -kamera.skala * (2 + lebih)..width + kamera.skala * (2 + lebih) &&
        kamera.keLayarY(x + 0.5f, y + 0.5f) in -kamera.skala * (2 + lebih)..height + kamera.skala * (3 + lebih)

internal fun TampilanWilayah.jalanDi(x: Int, y: Int) = y * peta.lebar + x in permainan.jalanTanah

/** Lingkaran jangkauan [jari] petak di tanah. */
internal fun TampilanWilayah.lingkar(c: Canvas, x: Int, y: Int, jari: Float, warna: Int) {
    val px = kamera.keLayarX(x + 0.5f, y + 0.5f)
    val py = kamera.keLayarY(x + 0.5f, y + 0.5f)
    val r = jari * kamera.skala * 1.4142f
    lukis.cat.style = Paint.Style.STROKE
    lukis.cat.strokeWidth = 1.5f * dp
    lukis.cat.color = warna
    c.drawOval(px - r, py - r / 2, px + r, py + r / 2, lukis.cat)
    lukis.cat.style = Paint.Style.FILL
}

internal fun TampilanWilayah.gambarJadi(jenis: JenisBangunan, pihak: Int, ragam: Int) =
    if (jenis.dinding) gambar.dinding(jenis.bahanKayu, rupa[pihak]).tiang
    else gambar.gedung(jenis, rupa[pihak], when (jenis) {
        JenisBangunan.RUMAH, JenisBangunan.DERMAGA -> ragam
        JenisBangunan.ISTANA, JenisBangunan.PASAR -> permainan.zaman(pihak).ordinal
        else -> 0
    })

/**
 * Digambar per diagonal dari belakang ke depan (x + y naik), sehingga benda
 * di depan menutupi yang di belakangnya.
 */
/** Tirai kabut di atas pemandangan, mengikuti kemiringan peta. */
internal fun TampilanWilayah.gambarKabut(c: Canvas) {
    val tirai = minimap.kabut.bitmap() ?: return
    val x0 = kamera.keLayarX(0f, 0f)
    val y0 = kamera.keLayarY(0f, 0f)
    matriksKabut.setValues(
        floatArrayOf(
            kamera.keLayarX(1f, 0f) - x0, kamera.keLayarX(0f, 1f) - x0, x0,
            kamera.keLayarY(1f, 0f) - y0, kamera.keLayarY(0f, 1f) - y0, y0,
            0f, 0f, 1f,
        ),
    )
    c.drawBitmap(tirai, matriksKabut, catKabut)
}

internal fun TampilanWilayah.gambarDunia(layar: Canvas) {
    val jam = SystemClock.uptimeMillis()
    // Seluruh pemandangan digambar ke satu lapisan supaya bisa diwarnai menurut jam.
    var c = suasana.awali(layar, permainan.waktu)
    laut.gambar(c, kamera, jam)
    val sk = kamera.skala
    val zoom = sk * 2 / Gambar.PETAK // dari piksel gambar ke layar
    tanah.gambar(c, kamera)

    // Rentang diagonal (x+y) dan selisih (x-y) yang terlihat, dengan ruang untuk benda tinggi.
    val tengahD = kamera.pusatX + kamera.pusatY
    val tengahS = kamera.pusatX - kamera.pusatY
    val dAwal = (tengahD - height / sk - 5).toInt().coerceAtLeast(0)
    val dAkhir = (tengahD + height / sk + 11).toInt().coerceAtMost(peta.lebar + peta.tinggi - 2)
    val sAwal = tengahS - width / 2f / sk - 5
    val sAkhir = tengahS + width / 2f / sk + 5

    // Buih ombak di pantai. Di layar yang sangat jauh tidak terlihat, jadi dilewati.
    if (sk > 9 * dp) {
        fun darat(x: Int, y: Int) = x in 0 until peta.lebar && y in 0 until peta.tinggi &&
            peta.medan(x, y).let { it != Medan.LAUT && it != Medan.SUNGAI }
        for (d in dAwal..dAkhir) {
            val xAwal = maxOf(0, d - peta.tinggi + 1, ((d + sAwal) / 2).toInt())
            val xAkhir = minOf(peta.lebar - 1, d, ((d + sAkhir) / 2).toInt() + 1)
            for (x in xAwal..xAkhir) {
                val y = d - x
                if (peta.medan(x, y) != Medan.LAUT) continue
                val xm = darat(x - 1, y)
                val xp = darat(x + 1, y)
                val ym = darat(x, y - 1)
                val yp = darat(x, y + 1)
                if (xm) laut.buih(c, kamera, x, y, 0, ym, yp, jam)
                if (xp) laut.buih(c, kamera, x, y, 1, ym, yp, jam)
                if (ym) laut.buih(c, kamera, x, y, 2, xm, xp, jam)
                if (yp) laut.buih(c, kamera, x, y, 3, xm, xp, jam)
            }
        }
    }

    gambarJembatan(c, zoom)
    kota.lantaiAlun(c, zoom)

    // Ladang dan lantai pasar rata dengan tanah: digambar paling dulu agar warga tampak di dalamnya.
    semuaGedung.clear()
    for (n in 0 until permainan.banyakPihak) for (b in permainan.bangunan(n)) if (terlihat(b.x, b.y) && permainan.tampak(b)) semuaGedung.add(b)
    // Yang didirikan selama permainan; bangunan awal digambar bersama benda peta.
    val didirikan = semuaGedung.filter { it.gambar == null && !it.runtuh }
    catatDinding(didirikan)
    for (b in didirikan) if (b.jenis.panen > 0f) {
        sprite(c, gambarGedung(b), b.x + 0.5f, b.y + 0.5f, zoom)
    } else if (b.jenis == JenisBangunan.PASAR && b.selesai) kota.lantaiPasar(c, b, zoom)

    // Lingkaran pilihan dan tapak bangunan digambar di tanah.
    for (w in permainan.warga) if (w.terpilih && !w.tidur) {
        val px = layarX(w)
        val py = kamera.keLayarY(w.x, w.y)
        lukis.cat.style = Paint.Style.STROKE
        lukis.cat.strokeWidth = 2 * dp
        lukis.cat.color = Color.rgb(255, 230, 120)
        val r = lebarTapak(w) * sk
        c.drawOval(px - r, py - r * 0.48f, px + r, py + r * 0.48f, lukis.cat)
        lukis.cat.style = Paint.Style.FILL
    }
    gedungPilihan?.let {
        tapak(c, it.x, it.y, if (it.jenis.pertahanan) 0 else 1, Color.rgb(255, 230, 120), false, it.jenis.penandaY)
        val jangkau = Color.argb(150, 255, 230, 120)
        if (it.selesai && it.jenis == JenisBangunan.MENARA) lingkar(c, it.x, it.y, permainan.jangkauanMenara(it), jangkau)
        if (it.selesai && it.jenis == JenisBangunan.BALAI_TABIB) lingkar(c, it.x, it.y, Permainan.JARI_TABIB + 1.5f, jangkau)
    }
    // Lingkaran merah pada sasaran unit terpilih.
    for (w in permainan.warga) if (w.terpilih) {
        val merah = Color.rgb(240, 80, 60)
        val u = w.incaran?.takeIf { permainan.tampak(it) }
        if (u != null) {
            val px = layarX(u)
            val py = kamera.keLayarY(u.x, u.y)
            lukis.cat.style = Paint.Style.STROKE
            lukis.cat.strokeWidth = 2 * dp
            lukis.cat.color = merah
            val r = lebarTapak(u) * sk
            c.drawOval(px - r, py - r * 0.48f, px + r, py + r * 0.48f, lukis.cat)
            lukis.cat.style = Paint.Style.FILL
        } else w.incaranGedung?.let { tapak(c, it.x, it.y, it.setengahX, merah, false) }
    }

    // Puing dan jasad rata dengan tanah, jadi digambar sebelum yang berdiri.
    for (b in semuaGedung) if (b.runtuh && !b.puingBersih) {
        // Puing hilang bila petaknya sudah dibangun lagi.
        if (peta.adaBangunan(b.x, b.y)) continue
        val puing = if (b.jenis == JenisBangunan.DERMAGA) gambar.fondasiDermaga[0][permainan.sisiDermaga(b.x, b.y)]
        else gambar[if (b.jenis == JenisBangunan.CANDI) "puing" else if (b.jenis.pertahanan) "puing_dinding" else "puing_rumah"]
        sprite(c, puing, b.x + 0.5f, b.y + 0.5f, zoom)
    }
    // Tempat lama bangunan yang sedang dipindahkan.
    for (n in 0 until permainan.banyakPihak) for (b in permainan.bangunan(n)) if (b.puingDi >= 0 && !b.selesai && !b.runtuh) {
        val x = b.puingDi % peta.lebar
        val y = b.puingDi / peta.lebar
        if (terlihat(x, y) && !peta.adaBangunan(x, y)) sprite(c, gambar["puing_rumah"], x + 0.5f, y + 0.5f, zoom)
    }
    // Sawah wilayah penghasil makanan rata dengan tanah, jadi tidak ikut dibayangi.
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!terlihat(k.x, k.y, 16f) || !permainan.dijelajahi(k.x, k.y)) continue
        for ((x, y) in permainan.sawahWilayah(i)) sprite(c, gambar["sawah"], x + 0.5f, y + 0.5f, zoom)
    }
    for (j in permainan.jenazah) if (terlihat(j.x.toInt(), j.y.toInt()) && permainan.terpantau(j.x.toInt(), j.y.toInt())) {
        if (j.jenis.laut) { kapal.karam(c, j, zoom); continue }
        val r = rupaOrang(j.pihak)
        val bingkai = ((Permainan.DETIK_JENAZAH - j.sisa) / 0.12f).toInt()
        // Memudar pada detik terakhir.
        catGambar.alpha = (j.sisa * 255).toInt().coerceIn(0, 255)
        val pasukan = r.pasukan[j.jenis]
        val rebah = pasukan?.rebah ?: r.rebah
        val jasad = pasukan?.jasad ?: r.jasad
        sprite(c, if (bingkai < 3) rebah[bingkai.coerceAtLeast(0)][j.arah] else jasad[j.arah], j.x, j.y, zoom)
    }
    catGambar.alpha = 255

    urutanUnit.clear()
    for (n in 0 until permainan.banyakPihak) for (w in permainan.warga(n)) if (!w.tidur && terlihat(w.x.toInt(), w.y.toInt()) && permainan.tampak(w)) urutanUnit.add(w)
    urutanUnit.sortWith(menurutLetak)

    urutanBenda.clear()
    penutup.kosongkan()
    // Bangunan awal; yang sudah runtuh diganti puing.
    for (b in semuaGedung) if (b.gambar != null && !b.runtuh) urutanBenda.add((b.x + b.y) to { gedung(c, b, zoom) })
    // Bangunan kampung merdeka, tampak setelah daerahnya dijelajahi.
    for (k in peta.kampung) for (b in k.bangunan) if (terlihat(b.x, b.y) && permainan.dijelajahi(b.x, b.y)) {
        urutanBenda.add((b.x + b.y) to {
            // Tiap wilayah vasal punya bangunannya sendiri (tools/gambar_vasal.py).
            val s = gambar["vasal_${k.kode}_" + when (b.jenis) {
                JenisBangunan.ISTANA -> "pusat"
                JenisBangunan.LUMBUNG -> "lumbung"
                else -> "rumah_${b.ragam}"
            }]
            sprite(c, s, b.x + 0.5f, b.y + 0.5f, zoom)
            penutup.catat(s, b.x + 0.5f, b.y + 0.5f)
        })
    }
    // Tumpukan hasil di wilayah yang tidak punya sumbernya di dekatnya.
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!terlihat(k.x, k.y, 16f) || !permainan.dijelajahi(k.x, k.y)) continue
        for (t in permainan.tempatKerja(i)) if (!t.alami) {
            val tumpuk = when (k.hasil) {
                Sumber.EMAS -> gambar.emas[0]
                Sumber.BATU -> gambar.batu[0]
                Sumber.KAYU -> gambar.tanaman(Tanaman.JATI)
                Sumber.MAKANAN -> continue
            }
            urutanBenda.add((t.sumberX + t.sumberY) to { sprite(c, tumpuk, t.sumberX + 0.5f, t.sumberY + 0.5f, zoom) })
        }
    }
    // Bendera tuannya di atas rumah kepala wilayah.
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!terlihat(k.x, k.y, Kampung.JARI.toFloat())) continue
        val status = permainan.statusKampung(i)
        if (status.tuan >= 0 && permainan.dijelajahi(k.x, k.y)) urutanBenda.add((k.x + k.y + 1) to { bendera(c, k.x + 0.5f, k.y + 0.5f, rupa[status.tuan].warna) })
    }
    // Dermaga kecil kampung pesisir yang sudah menjadi vasal seberang laut.
    for (i in peta.kampung.indices) {
        val tuan = permainan.statusKampung(i).tuan
        if (tuan < 0) continue
        val t = permainan.dermagaKampung(i) ?: continue
        val x = t % peta.lebar
        val y = t / peta.lebar
        if (!terlihat(x, y) || !permainan.dijelajahi(x, y) || !permainan.vasalSeberang(i, tuan)) continue
        urutanBenda.add((x + y) to { sprite(c, gambar.gedung(JenisBangunan.DERMAGA, RupaKerajaan.dari(peta.kampung[i].gaya), 0), x + 0.5f, y + 0.5f, zoom) })
    }
    for (b in didirikan) {
        if (b.jenis.dinding) {
            // Selagi ditingkatkan, pagar lamanya yang tampak.
            val lama = petakDinding[b.y * peta.lebar + b.x]
            if (!b.selesai) { if (lama == null) urutanBenda.add((b.x + b.y) to { sprite(c, gambarGedung(b), b.x + 0.5f, b.y + 0.5f, zoom) }) }
            else if (terlihat(b.x, b.y)) urutanBenda.add((b.x + b.y) to {
                val sambung = sambunganDinding(b.x, b.y) { x, y -> petakDinding[y * peta.lebar + x]?.pihak == b.pihak }
                gambarDinding(c, b.jenis, b.pihak, b.x, b.y, sambung, b.jenis.gerbang && permainan.gerbangTerbuka(b), zoom)
            })
        } else if (b.jenis == JenisBangunan.PASAR && b.selesai) {
            continue // lapaknya digambar satu per satu di antara pengunjungnya
        } else if (b.jenis.panen <= 0f) {
            urutanBenda.add((b.x + b.y) to { gedung(c, b, zoom) })
        } else if (b.selesai) teduhan(b.jenis)?.let { s ->
            urutanBenda.add((b.x + b.y - 2) to { sprite(c, s, b.x + 0.5f, b.y + 0.5f, zoom) })
        }
    }
    urutanBenda.sortBy { it.first }

    urutanSela.clear()
    for (b in didirikan) if (b.selesai && b.jenis.berpagar) {
        pagarDepan(b.x, b.y, permainan.pintuTampak(b)) { s, x, y -> urutanSela.add((x + y) to { sprite(c, s, x, y, zoom) }) }
        if (!b.kosong) b.jenis.ternak?.let { ternak(c, b, it, zoom) }
    }
    kota.berdiri(semuaGedung, { x, y -> terlihat(x, y, 4f) }) { s, x, y ->
        urutanSela.add((x + y) to {
            sprite(c, s, x, y, zoom)
            penutup.catat(s, x, y)
        })
    }
    for (d in permainan.semuaPedagang) {
        if (d.diRumah || !terlihat(d.x.toInt(), d.y.toInt())) continue
        if (d.pihak != permainan.sudut && !permainan.terpantau(d.x.toInt(), d.y.toInt())) continue
        urutanSela.add((d.x + d.y) to { pedagang(c, d, zoom) })
    }
    for (k in permainan.semuaKapalAsing) {
        val milikku = k.tuju == permainan.sudut
        fun tampak(a: Pejalan) = terlihat(a.x.toInt(), a.y.toInt(), 3f) && (milikku || permainan.terpantau(a.x.toInt(), a.y.toInt()))
        if (tampak(k)) urutanSela.add((k.x + k.y) to { kapalAsing(c, k, zoom) })
        k.saudagar?.let { s -> if (tampak(s)) urutanSela.add((s.x + s.y) to { saudagar(c, s, zoom) }) }
    }
    // Sumur, obor batu, perempuan, dan anak-anak ikut diurutkan menurut letaknya.
    for (u in permainan.sumur) if (terlihat(u.x, u.y)) urutanSela.add(
        (u.x + u.y + 1f) to { sprite(c, gambar[if (u.kotor) "sumur_kotor" else "sumur"], u.x + 0.5f, u.y + 0.5f, zoom) },
    )
    for (o in permainan.obor) if (terlihat(o.x.toInt(), o.y.toInt())) urutanSela.add(
        (o.x + o.y) to { sprite(c, gambar[if (o.kecil) "obor_alun" else "obor_batu"], o.x, o.y, zoom) },
    )
    for (i in permainan.insan) if (!i.tidur && terlihat(i.x.toInt(), i.y.toInt()) && permainan.terpantau(i.x.toInt(), i.y.toInt())) urutanSela.add(
        (i.x + i.y) to { orang(c, rupaInsan(i), i.x, i.y, zoom, if (i.jenis == Jiwa.ANAK) 0.17f else 0.28f, i.arah) },
    )
    // Penduduk wilayah vasal.
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!terlihat(k.x, k.y, Kampung.JARI.toFloat()) || !permainan.terpantau(k.x, k.y)) continue
        val r = gambar.rupa(RupaKerajaan.dari(k.gaya))
        for (o in permainan.pendudukWilayah(i)) {
            val bingkai = if (o.berjalan) 1 + (o.tempuh * 14f).toInt() % 8 else 0
            val s = when (o.jenis) {
                JenisWargaWilayah.LELAKI -> r.warga[bingkai][o.arah]
                JenisWargaWilayah.PEREMPUAN -> r.perempuan[bingkai][o.arah]
                JenisWargaWilayah.ANAK -> (if (o.putri) r.putri else r.anak)[bingkai][o.arah]
            }
            urutanSela.add((o.x + o.y) to { orang(c, s, o.x, o.y, zoom, if (o.jenis == JenisWargaWilayah.ANAK) 0.17f else 0.28f, o.arah) })
        }
    }
    // Warga wilayah vasal yang mengumpulkan hasil wilayahnya.
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!terlihat(k.x, k.y, 16f) || !permainan.terpantau(k.x, k.y)) continue
        val r = gambar.rupa(RupaKerajaan.dari(k.gaya))
        for (o in permainan.pekerjaWilayah(i)) {
            val hasil = k.hasil.ordinal
            val s = when (o.kegiatan) {
                KegiatanKerja.PERGI -> r.warga[1 + (o.tempuh * 14f).toInt() % 8][o.arah]
                KegiatanKerja.KERJA -> when (k.hasil) {
                    Sumber.KAYU -> r.tebang
                    Sumber.MAKANAN -> r.petik
                    else -> r.tambang
                }[(o.lama * 8f).toInt() % 8][o.arah]
                KegiatanKerja.PULANG -> r.bawa[hasil][1 + (o.tempuh * 14f).toInt() % 8][o.arah]
                KegiatanKerja.TARUH -> r.taruh[hasil][(o.lama * 2f).toInt().coerceIn(0, 2)][o.arah]
            }
            urutanSela.add((o.x + o.y) to { orang(c, s, o.x, o.y, zoom, 0.28f, o.arah) })
        }
    }
    // Regu pembuat jalan vasal.
    for (i in peta.kampung.indices) {
        val pekerja = permainan.pekerjaJalan(i)
        if (pekerja.isEmpty()) continue
        val r = gambar.rupa(RupaKerajaan.dari(peta.kampung[i].gaya))
        for (o in pekerja) {
            val x = o.x.toInt()
            val y = o.y.toInt()
            if (!terlihat(x, y) || !permainan.terpantau(x, y)) continue
            val bingkai = if (o.berjalan) 1 + (o.tempuh * 14f).toInt() % 8 else 0
            val s = when {
                o.memasang -> r.gali[(jam / 100 % 8).toInt()][o.arah]
                o.pembawa -> r.bawa[Sumber.BATU.ordinal][bingkai][o.arah]
                else -> r.tukang[bingkai][o.arah]
            }
            urutanSela.add((o.x + o.y) to { orang(c, s, o.x, o.y, zoom, 0.28f, o.arah) })
        }
    }
    // Penjaga wilayah vasal, hanya selagi daerahnya terpantau.
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!terlihat(k.x, k.y, Kampung.JARI.toFloat()) || !permainan.terpantau(k.x, k.y)) continue
        val status = permainan.statusKampung(i)
        val prajurit = gambar.rupa(RupaKerajaan.dari(k.gaya)).pasukan.getValue(JenisUnit.PRAJURIT)
        for (n in 0 until StatusKampung.PENJAGA) {
            if (!status.hidup(n)) continue
            val px = status.xPenjaga(n)
            val py = status.yPenjaga(n)
            urutanSela.add((px + py - 1f) to {
                val arah = status.arahPenjaga(n)
                val tusuk = status.tusukanPenjaga(n)
                val s = when {
                    status.penjagaBerjalan(n) -> prajurit.jalan[1 + (status.tempuhPenjaga(n) * 8f).toInt() % (prajurit.jalan.size - 1)][arah]
                    tusuk >= 0f -> prajurit.serang[(tusuk * prajurit.serang.size).toInt().coerceIn(0, prajurit.serang.size - 1)][arah]
                    else -> prajurit.jalan[0][arah]
                }
                sprite(c, s, px, py, zoom)
            })
        }
    }
    urutanSela.sortBy { it.first }

    /** Semua yang berdiri, dari belakang ke depan. */
    fun berdiri() {
        var sela = 0
        var iu = 0
        var ib = 0
        for (d in 0..peta.lebar + peta.tinggi - 2) {
            while (ib < urutanBenda.size && urutanBenda[ib].first == d) urutanBenda[ib++].second()
            if (d in dAwal..dAkhir) {
                val xAwal = maxOf(0, d - peta.tinggi + 1, ((d + sAwal) / 2).toInt())
                val xAkhir = minOf(peta.lebar - 1, d, ((d + sAkhir) / 2).toInt() + 1)
                for (x in xAwal..xAkhir) tumbuhan(c, x, d - x, zoom)
            }
            while (true) {
                val unit = if (iu < urutanUnit.size) urutanUnit[iu].x + urutanUnit[iu].y else Float.MAX_VALUE
                val lain = if (sela < urutanSela.size) urutanSela[sela].first else Float.MAX_VALUE
                if (minOf(unit, lain) >= d + 2f) break
                if (lain < unit) {
                    urutanSela[sela++].second()
                    continue
                }
                val w = urutanUnit[iu++]
                if (w.kena > 0f) catGambar.colorFilter = kedip
                if (!w.jenis.laut) orang(c, rupa(w), w.x, w.y, zoom, TENGGELAM, w.arah)
                else if (bayanganKini == null) kapal.gambar(c, w, zoom)
                catGambar.colorFilter = null
            }
        }
    }

    // Bayangan lebih dulu, semuanya di satu lapisan supaya yang bertumpuk tidak makin gelap.
    // Di layar yang sangat jauh tidak terlihat, jadi dilewati.
    val bayangan = SuasanaHari.bayangan(SuasanaHari.jam(permainan.waktu))
    if (sk > 9 * dp && bayangan.pekat > 0.01f) {
        val lapisBayang = c.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), (bayangan.pekat * 255).toInt())
        bayanganKini = bayangan
        berdiri()
        bayanganKini = null
        c.restoreToCount(lapisBayang)
        penutup.kosongkan()
    }
    berdiri()

    for (w in urutanUnit) kapal.asap(c, w)
    gambarPanah(c)

    // Bayangan tembus: unit sendiri tetap terlihat di balik pohon, gunung, atau bangunan.
    catGambar.alpha = 100
    for (w in permainan.warga) if (!w.tidur && !w.jenis.laut) orang(c, rupa(w), w.x, w.y, zoom, TENGGELAM, w.arah)
    catGambar.alpha = 255

    burung.gambar(c, kamera, jam, suasana.suasana.malam)
    // Cahaya menurut jam; obor, tulisan, dan bilah di atasnya tetap terang.
    catatCahaya()
    suasana.akhiri(layar, c, kamera, jam)
    c = layar
    gambarApi(c, zoom)
    gambarKabut(c)

    gedungPilihan?.takeIf { it.kumpul >= 0 }?.let { b ->
        val x = b.kumpul % peta.lebar + 0.5f
        val y = b.kumpul / peta.lebar + 0.5f
        lukis.cat.color = Color.argb(150, 255, 230, 120)
        lukis.cat.strokeWidth = 1.5f * dp
        c.drawLine(kamera.keLayarX(b.x + 0.5f, b.y + 0.5f), kamera.keLayarY(b.x + 0.5f, b.y + 0.5f), kamera.keLayarX(x, y), kamera.keLayarY(x, y), lukis.cat)
        bendera(c, kamera.keLayarX(x, y), kamera.keLayarY(x, y), maxOf(sk * 0.9f, 22 * dp))
    }

    // Letak bangunan yang sedang direncanakan.
    rencana?.let { batasKawasan.gambar(c, kamera, it, lukis.cat, 1.5f * dp) }
    garis?.let { r ->
        val ada = r.ruas.mapTo(HashSet()) { it.y * peta.lebar + it.x }
        val hijau = permainan.alasanTidakBisaPagar(r) == null
        for (u in r.ruas) tapak(c, u.x, u.y, 0, if (hijau) Color.argb(90, 90, 230, 90) else Color.argb(110, 230, 70, 60), true)
        catGambar.alpha = 170
        for (u in r.ruas.sortedBy { it.x + it.y }) {
            val sambung = sambunganDinding(u.x, u.y) { x, y -> val t = y * peta.lebar + x; t in ada || petakDinding[t]?.pihak == saya }
            gambarDinding(c, u.jenis, saya, u.x, u.y, sambung, false, zoom)
        }
        catGambar.alpha = 255
    }
    if (rencana?.dinding == true) for (t in listOfNotNull(pangkal, ujung)) {
        lukis.cat.color = Color.rgb(255, 230, 120)
        c.drawCircle(kamera.keLayarX(t.first + 0.5f, t.second + 0.5f), kamera.keLayarY(t.first + 0.5f, t.second + 0.5f), 6 * dp, lukis.cat)
    }
    rencana?.takeIf { !it.dinding }?.let { j ->
        gambarKotakSah(c, j)
        val boleh = permainan.bisaBangun(j, rencanaX, rencanaY, kecuali = pindahan)
        tapak(c, rencanaX, rencanaY, if (j.pertahanan) 0 else 1, if (boleh) Color.argb(110, 90, 230, 90) else Color.argb(130, 230, 70, 60), true, j.penandaY)
        catGambar.alpha = 150
        val s = pindahan?.let(this::gambarGedung)
            ?: gambarJadi(j, saya, if (j == JenisBangunan.DERMAGA) permainan.sisiDermaga(rencanaX, rencanaY) else 0)
        if (j == JenisBangunan.MENARA) lingkar(c, rencanaX, rencanaY, permainan.jangkauanMenara(), Color.argb(150, 255, 230, 120))
        sprite(c, s, rencanaX + 0.5f, rencanaY + 0.5f, zoom)
        teduhan(j)?.let { sprite(c, it, rencanaX + 0.5f, rencanaY + 0.5f, zoom) }
        if (j.berpagar) pagarDepan(rencanaX, rencanaY, true) { p, x, y -> sprite(c, p, x, y, zoom) }
        catGambar.alpha = 255
    }

    // Nyawa tiap penjaga wilayah vasal; yang dikunci pasukanmu bertanda sasaran.
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!terlihat(k.x, k.y, Kampung.JARI.toFloat()) || !permainan.terpantau(k.x, k.y)) continue
        val status = permainan.statusKampung(i)
        for (n in 0 until StatusKampung.PENJAGA) {
            if (!status.hidup(n)) continue
            val px = kamera.keLayarX(status.xPenjaga(n), status.yPenjaga(n))
            val py = kamera.keLayarY(status.xPenjaga(n), status.yPenjaga(n)) - sk * 1.25f
            bilah(c, px, py, status.nyawaPenjaga(n) / StatusKampung.NYAWA_ORANG, setengah = 11 * dp)
            if (permainan.warga.any { it.terpilih && it.wilayahDiserbu == i && it.incarPenjaga == n }) teks(c, "▼", px, py - 5 * dp, Color.rgb(255, 90, 70))
        }
    }

    // Kemajuan bangun dan latih.
    for (b in permainan.bangunan) {
        // Pagar banyak ruasnya: bilahnya kecil, dan hanya pada yang sedang dikerjakan.
        if (b.jenis.dinding) {
            if (!b.selesai && b.kemajuan > 0f) bilah(c, kamera.keLayarX(b.x + 0.5f, b.y + 0.5f), kamera.keLayarY(b.x + 0.5f, b.y + 0.5f) - sk * 0.7f, b.kemajuan / b.jenis.lamaBangun, setengah = 11 * dp)
            continue
        }
        val px = kamera.keLayarX(b.x + 0.5f, b.y + 0.5f)
        val py = kamera.keLayarY(b.x + 0.5f, b.y + 0.5f) - sk * 2f
        if (b.jenis == JenisBangunan.MENARA && b.penghuni > 0) teks(c, "${b.penghuni}/${b.jenis.tampung}", px, py - sk * 1.4f, Color.WHITE)
        if (!b.selesai) bilah(c, px, py, b.kemajuan / b.jenis.lamaBangun)
        if (b.sedangDiisi) bilah(c, px, py, b.kemajuanIsi / b.jenis.lamaIsiUlang)
        else if (b.selesai && b.kosong) teks(c, "Kosong", px, py, Color.rgb(255, 230, 120))
        b.dilatih?.let { l ->
            bilah(c, px, py, b.lamaLatih / l.lama)
            teks(c, l.nama + if (b.antrean > 1) " +${b.antrean - 1}" else "", px, py - 4 * dp, Color.WHITE)
        }
    }
    permainan.tempa?.let { i ->
        val b = permainan.bangunan.firstOrNull { it.jenis == JenisBangunan.BENGKEL && it.selesai && !it.runtuh } ?: return@let
        val px = kamera.keLayarX(b.x + 0.5f, b.y + 0.5f)
        val py = kamera.keLayarY(b.x + 0.5f, b.y + 0.5f) - sk * 2f
        bilah(c, px, py, permainan.kemajuanTempa, Color.rgb(255, 160, 70))
        teks(c, i.nama, px, py - 4 * dp, Color.WHITE)
    }

    // Penelitian zaman tampak di atas candi.
    if (permainan.sedangNaikZaman) {
        val c0 = permainan.candi
        val px = kamera.keLayarX(c0.x + 0.5f, c0.y + 0.5f)
        val py = kamera.keLayarY(c0.x + 0.5f, c0.y + 0.5f) - sk * 2f - 28 * dp
        bilah(c, px, py, permainan.kemajuanZaman, Color.rgb(255, 210, 90))
        teks(c, "Zaman ${permainan.zamanBerikutnya?.nama}", px, py - 4 * dp, Color.rgb(255, 230, 120))
    }

    // Kemajuan bangunan lawan yang sedang didirikan.
    for (b in semuaGedung) if (b.pihak != saya && !b.selesai && !b.runtuh) {
        bilah(c, kamera.keLayarX(b.x + 0.5f, b.y + 0.5f), kamera.keLayarY(b.x + 0.5f, b.y + 0.5f) - sk * 2f,
            b.kemajuan / b.jenis.lamaBangun, Color.rgb(235, 140, 60))
    }

    // Bilah nyawa: unit yang terluka atau terpilih, dan bangunan yang rusak.
    val hijau = Color.rgb(120, 220, 90)
    val merahLawan = Color.rgb(235, 80, 60)
    for (w in urutanUnit) if (!w.tidur && (w.nyawa < w.nyawaPenuh || w.terpilih)) {
        bilah(c, layarX(w), kamera.keLayarY(w.x, w.y) - sk * tinggiBadan(w) - 12 * dp,
            w.nyawa.toFloat() / w.nyawaPenuh, if (w.pihak == saya) hijau else merahLawan, 11 * dp)
    }
    for (w in urutanUnit) if (!w.tidur) tandaUnit(c, w)
    for (b in semuaGedung) if (!b.runtuh && b.nyawa < b.nyawaPenuh) {
        val tinggi = when (b.jenis) { JenisBangunan.CANDI -> 3.2f; JenisBangunan.ISTANA -> 2.8f; JenisBangunan.MENARA -> 3.2f; else -> if (b.jenis.dinding) 1.1f else 1.8f }
        bilah(c, kamera.keLayarX(b.x + 0.5f, b.y + 0.5f), kamera.keLayarY(b.x + 0.5f, b.y + 0.5f) - sk * tinggi,
            b.nyawa.toFloat() / b.nyawaPenuh, if (b.pihak == saya) hijau else merahLawan, (if (b.jenis.dinding) 11 else 24) * dp)
    }

    // Tulisan hasil yang naik saat muatan ditaruh.
    for (w in permainan.warga) if (w.lamaTaruh > 0f) {
        val jenis = w.jenisMuatan ?: continue
        val naik = 0.9f + w.lamaTaruh / Permainan.DETIK_TARUH * 0.7f
        if (w.jenis.laut) {
            teks(c, "+${w.muatan} Ikan", layarX(w), kamera.keLayarY(w.x, w.y) - sk * naik, Color.rgb(255, 230, 120))
            continue
        }
        teks(c, "+${w.muatan} ${when (asal(w)?.ternak) { null -> namaSumber(jenis); Ternak.AYAM -> "Telur"; else -> "Daging" }}", layarX(w), kamera.keLayarY(w.x, w.y) - sk * naik, Color.rgb(255, 230, 120))
    }

    // Banyak penumpang di atas jung sendiri.
    for (w in permainan.warga) if (w.penumpang.isNotEmpty() && terlihat(w.x.toInt(), w.y.toInt())) {
        teks(c, "${w.isiKapal}/${w.jenis.muat}", layarX(w), kamera.keLayarY(w.x, w.y) - sk * tinggiBadan(w) - 17 * dp, Color.WHITE)
    }

    // Penanda kecil di atas unit terpilih.
    lukis.cat.color = Color.rgb(255, 230, 120)
    for (w in permainan.warga) if (w.terpilih && !w.tidur) {
        val px = layarX(w)
        val py = kamera.keLayarY(w.x, w.y) - sk * tinggiBadan(w)
        lukis.segitiga(c, px - 4 * dp, py - 6 * dp, px + 4 * dp, py - 6 * dp, px, py)
    }
    for (n in 0 until permainan.banyakPihak) {
        val k = permainan.kerajaanDari(n)
        if (!terlihat(k.x.toInt(), k.y.toInt()) || n != saya && !permainan.dijelajahi(k.x.toInt(), k.y.toInt())) continue
        val x = kamera.keLayarX(k.x, k.y)
        val y = kamera.keLayarY(k.x, k.y) - sk * 3.8f
        // Titik sewarna pakaiannya, sama dengan di peta kecil.
        lukis.tulisan.textSize = 13 * dp
        val setengah = lukis.tulisan.measureText(k.nama) / 2
        lukis.cat.color = Color.BLACK
        c.drawCircle(x - setengah - 9 * dp, y - 4.5f * dp, 5 * dp, lukis.cat)
        lukis.cat.color = rupa[n].warna
        c.drawCircle(x - setengah - 9 * dp, y - 4.5f * dp, 4 * dp, lukis.cat)
        teks(c, k.nama, x, y, if (permainan.kalah(n)) Gaya.REDUP else if (n == saya) Color.rgb(255, 230, 120) else Color.WHITE)
    }
    // Nama lokasi tiap wilayah vasal, sesudah dijelajahi; titiknya sewarna tuannya.
    for (i in peta.kampung.indices) {
        val k = peta.kampung[i]
        if (!terlihat(k.x, k.y, Kampung.JARI.toFloat()) || !permainan.dijelajahi(k.x, k.y)) continue
        val tuan = permainan.statusKampung(i).tuan
        val x = kamera.keLayarX(k.x + 0.5f, k.y + 0.5f)
        val y = kamera.keLayarY(k.x + 0.5f, k.y + 0.5f) - sk * 3.4f
        if (tuan >= 0) {
            lukis.tulisan.textSize = 13 * dp
            val setengah = lukis.tulisan.measureText(k.nama) / 2
            lukis.cat.color = Color.BLACK
            c.drawCircle(x - setengah - 9 * dp, y - 4.5f * dp, 5 * dp, lukis.cat)
            lukis.cat.color = rupa[tuan].warna
            c.drawCircle(x - setengah - 9 * dp, y - 4.5f * dp, 4 * dp, lukis.cat)
        }
        teks(c, k.nama, x, y, Color.WHITE)
    }
}

/**
 * Kotak di sekitar rancangan: hijau bisa menjadi tengah bangunan, merah tidak. Dihitung ulang bila
 * rancangannya bergeser, dan berkala karena orang di petaknya berpindah.
 */
internal fun TampilanWilayah.gambarKotakSah(c: Canvas, jenis: JenisBangunan) {
    val jam = SystemClock.uptimeMillis()
    val kunci = listOf(jenis, pindahan, rencanaX, rencanaY)
    if (kunci != kunciKotak || jam - saatKotak > 250) {
        kunciKotak = kunci
        saatKotak = jam
        kotakSah = permainan.petakSah(jenis, rencanaX, rencanaY, JARI_KOTAK, pindahan)
    }
    val lebar = 2 * JARI_KOTAK + 1
    for (i in kotakSah.indices) {
        val x = rencanaX - JARI_KOTAK + i % lebar
        val y = rencanaY - JARI_KOTAK + i / lebar
        tapak(c, x, y, 0, if (kotakSah[i]) Color.argb(75, 90, 230, 90) else Color.argb(75, 230, 70, 60), true)
        // Garis tepi memisahkan tiap petak; tanpanya petak sewarna menyatu jadi satu bidang.
        tapak(c, x, y, 0, Color.argb(90, 255, 255, 255), false)
    }
}

/** Setengah lebar lingkaran pilihan dan letak puncak kepala, dalam satuan lebar petak di layar. */
internal fun TampilanWilayah.lebarTapak(w: Warga) = if (w.jenis.laut) LukisKapal.lebarTapak(w.jenis) else Postur.dari(w.jenis).lebar

internal fun TampilanWilayah.tinggiBadan(w: Warga) = if (w.jenis.laut) LukisKapal.tinggi(w.jenis) else Postur.dari(w.jenis).tinggi

/** Pangkat berupa siku emas di atas kepala, dan tanda tambah hijau selagi memulihkan diri. */
internal fun TampilanWilayah.tandaUnit(c: Canvas, w: Warga) {
    val x = layarX(w)
    val y = kamera.keLayarY(w.x, w.y) - kamera.skala * tinggiBadan(w) - 15 * dp
    val siku = when (w.pangkat) { Pangkat.BIASA -> 0; Pangkat.HULUBALANG -> 1; Pangkat.SENAPATI -> 2 }
    for (k in 0 until siku) {
        val dasar = y - k * 5 * dp
        for ((warna, tebal) in listOf(Color.argb(200, 40, 26, 8) to 4f, Color.rgb(255, 208, 72) to 2.2f)) {
            lukis.cat.color = warna
            lukis.cat.strokeWidth = tebal * dp
            c.drawLine(x - 6 * dp, dasar, x, dasar - 4 * dp, lukis.cat)
            c.drawLine(x, dasar - 4 * dp, x + 6 * dp, dasar, lukis.cat)
        }
    }
    if (w.racun > 0f) {
        // Gelembung racun hijau yang naik bergantian.
        for (k in 0 until 3) {
            val naik = (SystemClock.uptimeMillis() % 900 / 900f + k / 3f) % 1f
            lukis.cat.color = Color.argb((235 * (1 - naik)).toInt(), 150, 220, 60)
            c.drawCircle(x + (k - 1) * 5 * dp, y + (16 - 14 * naik) * dp, (2.6f - naik) * dp, lukis.cat)
        }
    }
    if (w.tertahan > 0f) {
        // Tali tempuling yang membelit lambungnya.
        val r = kamera.skala * lebarTapak(w) * 0.62f
        val ky = kamera.keLayarY(w.x, w.y) - kamera.skala * 0.16f
        catRiak.strokeWidth = maxOf(kamera.skala * 0.035f, 1.5f * dp)
        val warna = catRiak.color
        catRiak.color = Color.rgb(222, 196, 138)
        for (k in 0 until 2) c.drawArc(x - r, ky - r * 0.5f - k * 4 * dp, x + r, ky + r * 0.5f - k * 4 * dp, 8f, 164f, false, catRiak)
        catRiak.color = warna
    }
    if (w.pulih && w.pihak == saya) {
        val naik = (SystemClock.uptimeMillis() % 1200) / 1200f
        lukis.cat.color = Color.argb((255 * (1 - naik)).toInt(), 130, 235, 110)
        val px = x + 15 * dp
        val py = y + (6 - 10 * naik) * dp
        c.drawRect(px - 4 * dp, py - 1.2f * dp, px + 4 * dp, py + 1.2f * dp, lukis.cat)
        c.drawRect(px - 1.2f * dp, py - 4 * dp, px + 1.2f * dp, py + 4 * dp, lukis.cat)
    }
}

/** Anak panah melayang dalam lengkung rendah dari pemanah ke sasarannya. */
internal fun TampilanWilayah.gambarPanah(c: Canvas) {
    val sk = kamera.skala
    for (p in permainan.panah) {
        if (!p.dilepas || !permainan.terpantau(p.x1.toInt(), p.y1.toInt())) continue
        if (p.peluru) { kapal.peluru(c, p); continue }
        if (p.dari == JenisUnit.PELEDANG) { kapal.tempuling(c, p); continue }
        val lempar = Lemparan.dari(p.dari)
        val tinggi = if (p.menara == null) 0.4f else TINGGI_MENARA
        val lengkung = minOf(0.6f, hypot(p.x1 - p.x0, p.y1 - p.y0) * 0.1f)
        fun x(f: Float) = kamera.keLayarX(p.x0 + (p.x1 - p.x0) * f, p.y0 + (p.y1 - p.y0) * f)
        fun y(f: Float) = kamera.keLayarY(p.x0 + (p.x1 - p.x0) * f, p.y0 + (p.y1 - p.y0) * f) -
            sk * (tinggi - (tinggi - 0.28f) * f + lengkung * 4 * f * (1 - f))
        val f = p.fase
        val dx = x(f) - x(f - 0.05f)
        val dy = y(f) - y(f - 0.05f)
        val n = sk * lempar.panjang / hypot(dx, dy).coerceAtLeast(0.01f)
        val ux = x(f)
        val uy = y(f)
        lukis.cat.strokeWidth = maxOf(1.5f * dp, sk * lempar.tebal)
        lukis.cat.color = Color.rgb(96, 62, 30)
        c.drawLine(ux - dx * n, uy - dy * n, ux, uy, lukis.cat)
        if (lempar == Lemparan.LEMBING) {
            lukis.cat.color = Color.rgb(222, 226, 234)
            c.drawLine(ux - dx * n * 0.18f, uy - dy * n * 0.18f, ux, uy, lukis.cat)
            continue
        }
        // Bulu di pangkal anak panah, atau kapas di pangkal damak.
        lukis.cat.color = Color.rgb(246, 240, 226)
        c.drawLine(ux - dx * n, uy - dy * n, ux - dx * n * 0.72f, uy - dy * n * 0.72f, lukis.cat)
    }
}

/** Bintang emas penanda satuan khas. */
internal fun TampilanWilayah.bintang(c: Canvas, x: Float, y: Float, jari: Float) {
    for ((r, warna) in listOf(jari * 1.35f to Color.argb(210, 40, 26, 8), jari to Color.rgb(255, 212, 84))) {
        jejakBintang.rewind()
        for (k in 0 until 10) {
            val a = k * Math.PI.toFloat() / 5 - Math.PI.toFloat() / 2
            val n = if (k % 2 == 0) r else r * 0.45f
            val px = x + n * kotlin.math.cos(a)
            val py = y + n * kotlin.math.sin(a)
            if (k == 0) jejakBintang.moveTo(px, py) else jejakBintang.lineTo(px, py)
        }
        jejakBintang.close()
        lukis.cat.color = warna
        c.drawPath(jejakBintang, lukis.cat)
    }
}

/** Pedagang memikul, menuntun kuda beban, atau mengiringi pedati; kapal dagang memakai rupa perahu kerajaannya. */
private fun TampilanWilayah.pedagang(c: Canvas, d: Pedagang, zoom: Float) {
    val r = rupaOrang(d.pihak)
    if (d.laut) {
        val kapal = r.kapal.getValue(JenisUnit.PERAHU)
        sprite(c, kapal[if (d.berjalan) 1 + (d.tempuh * 6f).toInt() % (kapal.size - 1) else 0][d.arah], d.x, d.y, zoom)
    } else {
        val bingkai = if (d.berjalan) 1 + (d.tempuh * 14f).toInt() % 8 else 0
        orang(c, gambar.pedagang[d.id % gambar.pedagang.size][bingkai][d.arah], d.x, d.y, zoom, 0.28f, d.arah)
    }
}

/** Layar terkembang selagi berlayar, digulung saat bersandar. */
private fun TampilanWilayah.kapalAsing(c: Canvas, k: KapalAsing, zoom: Float) =
    sprite(c, gambar["asing_${k.asal.name.lowercase()}_${if (k.berjalan) 1 else 0}_${k.arah}"], k.x, k.y, zoom)

private fun TampilanWilayah.saudagar(c: Canvas, s: Pejalan, zoom: Float) {
    val bingkai = if (s.berjalan) 1 + (s.tempuh * 14f).toInt() % 8 else 0
    val rupa = gambar.rupa(RupaKerajaan.dari("melayu"))
    orang(c, rupa.bawa[Sumber.EMAS.ordinal][bingkai][s.arah], s.x, s.y, zoom, 0.28f, s.arah)
}

/** Bendera titik kumpul dengan pangkal tiang di (x, y). */
internal fun TampilanWilayah.bendera(c: Canvas, x: Float, y: Float, tinggi: Float) {
    lukis.cat.color = Color.argb(110, 0, 0, 0)
    c.drawOval(x - tinggi * 0.18f, y - tinggi * 0.07f, x + tinggi * 0.18f, y + tinggi * 0.07f, lukis.cat)
    lukis.cat.color = Color.rgb(110, 76, 44)
    c.drawRect(x - tinggi * 0.035f, y - tinggi, x + tinggi * 0.035f, y, lukis.cat)
    lukis.cat.color = Color.rgb(200, 48, 44)
    lukis.segitiga(c, x + tinggi * 0.03f, y - tinggi, x + tinggi * 0.62f, y - tinggi * 0.78f, x + tinggi * 0.03f, y - tinggi * 0.55f)
    lukis.cat.color = Gaya.EMAS
    c.drawCircle(x, y - tinggi, tinggi * 0.07f, lukis.cat)
}

internal fun TampilanWilayah.rupaInsan(i: Insan): Gambar.Sprite {
    val r = rupaOrang(i.pihak)
    val jalan = if (i.berjalan) 1 + (i.tempuh * 14f).toInt() % 8 else 0
    val kerja = (i.lama * 6f).toInt() % 4
    return when {
        i.jenis == Jiwa.ANAK ->
            if (i.kegiatan == Kegiatan.BERMAIN) (if (i.putri) r.mainPutri else r.main)[kerja][i.arah]
            else (if (i.putri) r.putri else r.anak)[jalan][i.arah]
        i.membawaAir -> r.air[jalan][i.arah]
        i.kegiatan == Kegiatan.MENIMBA -> r.timba[kerja][i.arah]
        i.kegiatan == Kegiatan.MENCUCI -> r.cuci[kerja][i.arah]
        i.kegiatan == Kegiatan.MENYAPU -> r.sapu[kerja][i.arah]
        i.berisyarat && !i.berjalan -> r.isyarat[LukisKota.isyarat(i.arah, i.y)][i.arah]
        else -> r.perempuan[jalan][i.arah]
    }
}

/**
 * Jembatan kayu di petak jalan yang berada di sungai, dari yang paling belakang: petak yang
 * tersambung ke dua arah memakai satu gambar melengkung, selain itu disusun dari separuh ruas.
 * Jalan di darat sudah tergambar di [tanah].
 */
internal fun TampilanWilayah.gambarJembatan(c: Canvas, zoom: Float) {
    val potret = tanah.potret
    for (t in potret.jembatan) {
        val x = t % peta.lebar
        val y = t / peta.lebar
        val arah = potret.arah(x, y)
        val belok = if (arah.size == 2) gambar.jembatanBelok(arah[0], arah[1]) else null
        if (belok != null) {
            sprite(c, belok, x + 0.5f, y + 0.5f, zoom)
            continue
        }
        val ruas = if (arah.size > 2) gambar.jembatanCabang else gambar.jembatan
        for (d in URUTAN_JEMBATAN) if (d in arah) sprite(c, ruas[d], x + 0.5f, y + 0.5f, zoom)
    }
}

/** Malam hari: obor, jendela rumah, dan peronda menerangi tanah di sekitarnya. */
internal fun TampilanWilayah.catatCahaya() {
    if (suasana.suasana.malam < 0.02f) return
    val sk = kamera.skala
    val jam = SystemClock.uptimeMillis()
    fun sinar(x: Float, y: Float, jari: Float, kuat: Float, benih: Int) {
        val kedip = 1f + 0.05f * kotlin.math.sin(jam / 130f + benih * 1.9f)
        suasana.cahaya(kamera.keLayarX(x, y), kamera.keLayarY(x, y), sk * jari * kedip, kuat)
    }
    for ((i, o) in permainan.obor.withIndex()) if (o.nyala && terlihat(o.x.toInt(), o.y.toInt())) {
        sinar(o.x, o.y, if (o.kecil) 1.4f else 2.3f, 0.40f, i)
    }
    for ((i, w) in urutanUnit.withIndex()) if (w.meronda || permainan.berobor(w)) sinar(w.x, w.y, 1.6f, 0.34f, i)
    // Lampu dari dalam bangunan; ladang, pagar, dan reruntuhan gelap.
    for ((i, b) in semuaGedung.withIndex()) if (b.selesai && !b.runtuh && !b.jenis.dinding && b.jenis.panen <= 0f) {
        sinar(b.x + 0.8f, b.y + 0.8f, 1.8f, 0.30f, i)
    }
}

/** Api obor batu dan obor peronda, digambar sesudah gelap supaya menyala. */
internal fun TampilanWilayah.gambarApi(c: Canvas, zoom: Float) {
    val sk = kamera.skala
    val jam = SystemClock.uptimeMillis()
    fun api(x: Float, y: Float, tinggi: Float, benih: Int, letak: Float = x + y) {
        val px = kamera.keLayarX(x, y)
        val py = kamera.keLayarY(x, y) - sk * 1.22f * tinggi
        if (px < -sk * 2 || px > width + sk * 2 || py < -sk * 2 || py > height + sk * 2) return
        if (penutup.menutupi(px, py, letak, zoom)) return
        val malam = suasana.suasana.malam
        // Pijar di sekitar sumbunya kecil dan lembut; penerangan tanahnya di [catatCahaya].
        val kedipan = 1f + 0.07f * kotlin.math.sin(jam / 90f + benih * 2.3f) + 0.04f * kotlin.math.sin(jam / 41f + benih)
        c.save()
        c.translate(px, py)
        c.scale(sk * 0.34f * kedipan, sk * 0.34f * kedipan)
        catCahaya.alpha = (8 + 46 * malam).toInt()
        c.drawCircle(0f, 0f, 1f, catCahaya)
        c.restore()
        lukisApi.gambar(c, px, py, sk, jam, benih, malam)
    }
    for (n in 0 until permainan.banyakPihak) for ((i, b) in permainan.bangunan(n).withIndex()) {
        if (!b.terbakar || !terlihat(b.x, b.y) || !permainan.terpantau(b.x, b.y)) continue
        api(b.x + 0.35f, b.y + 0.35f, 0.55f, i * 3 + 11, b.x + b.y + 1.5f)
        api(b.x + 0.7f, b.y + 0.55f, 0.42f, i * 3 + 12, b.x + b.y + 1.5f)
        api(b.x + 0.45f, b.y + 0.75f, 0.36f, i * 3 + 13, b.x + b.y + 1.5f)
    }
    for ((i, o) in permainan.obor.withIndex()) if (o.nyala && terlihat(o.x.toInt(), o.y.toInt())) api(o.x, o.y, if (o.kecil) 0.19f else 0.3f, i)
    for ((i, w) in urutanUnit.withIndex()) if (w.meronda || permainan.berobor(w)) {
        // Yang sedang mengobrol atau bekerja tidak memegang obornya.
        if (!rupaOrang(w.pihak).memegangObor(rupa(w))) continue
        // Ujung obor di tangan kanan, ikut arah hadap.
        val sudut = w.arah * (Math.PI / 4).toFloat()
        val cs = kotlin.math.cos(sudut)
        val sn = kotlin.math.sin(sudut)
        // Yang berenang lebih rendah, apinya ikut turun.
        val tinggi = if (diSungai(w.x, w.y)) 0.53f - TENGGELAM / 1.22f else 0.53f
        api(w.x + 0.12f * cs + 0.13f * sn, w.y + 0.12f * sn - 0.13f * cs, tinggi, i + 7, w.x + w.y)
    } else if (w.jenis.laut && suasana.suasana.malam > 0.3f) {
        // Pelita di ujung kapal yang menghadap pemain, supaya kapal tampak di laut yang gelap dan tidak tertutup layarnya.
        val sudut = w.arah * (Math.PI / 4).toFloat()
        val jauh = LukisKapal.setengahPanjang(w.jenis) * if (kotlin.math.cos(sudut) + kotlin.math.sin(sudut) > 0.3f) -0.78f else 0.8f
        api(w.x - jauh * kotlin.math.cos(sudut), w.y - jauh * kotlin.math.sin(sudut), if (w.jenis == JenisUnit.PERAHU) 0.3f else 0.62f, i + 3)
    }
    if (suasana.suasana.malam > 0.3f) for ((i, b) in semuaGedung.withIndex()) if (b.jenis == JenisBangunan.DERMAGA && b.selesai && !b.runtuh) {
        // Obor di kedua ujung geladak, di sisi laut.
        val (dx, dy) = when (permainan.sisiDermaga(b.x, b.y)) { 0 -> 1f to 0f; 1 -> 0f to 1f; 2 -> -1f to 0f; else -> 0f to -1f }
        for (s in intArrayOf(-1, 1)) api(b.x + 0.5f + dx * 1.12f - s * dy * 1.2f, b.y + 0.5f + dy * 1.12f + s * dx * 1.2f, 0.7f, i + s)
    }
}

internal fun TampilanWilayah.teks(c: Canvas, isi: String, x: Float, y: Float, warna: Int) {
    lukis.tulisan.textSize = 13 * dp
    lukis.tulisan.color = warna
    lukis.tulisan.setShadowLayer(3 * dp, 0f, 0f, Color.BLACK)
    c.drawText(isi, x, y, lukis.tulisan)
    lukis.tulisan.clearShadowLayer()
}

/** Asal muatan makanan; muatan dari simpanan lama dikira dari ladang yang digarap. */
internal fun TampilanWilayah.asal(w: Warga) =
    if (w.jenisMuatan == Sumber.MAKANAN) w.asalMuatan ?: w.ladang?.jenis else null

/** Potongan pagar di sisi depan ladang; pintunya di tengah sisi +x. */
internal inline fun TampilanWilayah.pagarDepan(bx: Int, by: Int, terbuka: Boolean, aksi: (Gambar.Sprite, Float, Float) -> Unit) {
    for (i in -1..1) {
        aksi(gambar[if (i != 0) "pagar_kx" else if (terbuka) "pagar_pintu" else "pagar_pintu_tutup"], bx + 0.5f + 1.45f, by + 0.5f + i * 0.967f)
        aksi(gambar["pagar_ky"], bx + 0.5f + i * 0.967f, by + 0.5f + 1.45f)
    }
}

internal fun TampilanWilayah.ternak(c: Canvas, b: Bangunan, hewan: Ternak, zoom: Float) {
    val (jalan, makan) = when (hewan) {
        Ternak.KERBAU -> gambar.kerbauJalan to gambar.kerbauMakan
        Ternak.AYAM -> gambar.ayamJalan to gambar.ayamMakan
        Ternak.DOMBA -> gambar.dombaJalan to gambar.dombaMakan
    }
    // Ayam mematuk lebih cepat daripada kerbau dan domba mengunyah.
    val langkah = if (hewan == Ternak.AYAM) 10f else 7f
    val suap = if (hewan == Ternak.AYAM) 7f else 3f
    for (k in b.kawanan?.ekor ?: return) {
        val x = b.x + 0.5f + k.dx
        val y = b.y + 0.5f + k.dy
        val deret = if (k.berjalan) jalan else makan
        val s = deret[(k.lama * if (k.berjalan) langkah else suap).toInt() % deret.size][k.arah]
        urutanSela.add((x + y) to { sprite(c, s, x, y, zoom) })
    }
}

/** Gambar unit menurut yang sedang dilakukannya. */
internal fun TampilanWilayah.rupa(w: Warga): Gambar.Sprite {
    // Penyusup yang menyamar tampak seperti warga kerajaan yang melihatnya.
    if (permainan.tersamar(w, permainan.sudut)) {
        val langkah = if (w.berjalan) 1 + (w.tempuh * Postur.dari(JenisUnit.WARGA).langkah).toInt() % 8 else 0
        return rupaOrang(permainan.sudut).warga[langkah][w.arah]
    }
    val r = rupaOrang(w.pihak)
    val pasukan = r.pasukan[w.jenis]
    val jalan = if (w.berjalan) 1 + (w.tempuh * Postur.dari(w.jenis).langkah).toInt() % 8 else 0
    if (w.menyerang) {
        // Bingkai 0 = hantaman atau panah dilepas, tepat saat lamaSerang kembali ke nol.
        val deret = pasukan?.serang ?: if (w.pegawai) r.pegawaiPukul else r.pukul
        return deret[(w.faseSerang * deret.size).toInt().coerceIn(0, deret.size - 1)][w.arah]
    }
    if (permainan.berobor(w)) return r.jagaObor[jalan][w.arah]
    if (pasukan != null) return pasukan.jalan[jalan][w.arah]
    if (w.tukang) {
        val ayun = (SystemClock.uptimeMillis() / 170 % 4).toInt()
        return when {
            w.membangun -> r.gali[(w.lamaKerja * 10f).toInt() % 8][w.arah]
            w.menguras -> r.kuras[ayun][w.arah]
            w.menyapu -> r.tukangSapu[ayun][w.arah]
            w.meronda -> r.tukangObor[jalan][w.arah]
            else -> r.tukang[jalan][w.arah]
        }
    }
    if (w.berisyarat && !w.berjalan) return (if (w.pegawai) r.pegawaiBicara else r.bicara)[LukisKota.isyarat(w.arah, w.y)][w.arah]
    // Buku catatan hanya dibuka saat menagih pajak.
    if (w.pegawai && w.lamaTagih > 0f && !w.siaga && !w.berjalan) return r.tagih[w.arah]
    // Pedang dicabut saat menghadang lawan; selain itu obor di malam hari.
    if (w.pegawai) return (if (w.siaga) r.siaga else if (w.meronda) r.pegawaiObor else r.pegawai)[jalan][w.arah]
    val muatan = w.jenisMuatan?.takeIf { w.muatan > 0 }
    val kerja = (w.lamaKerja * 12f).toInt() % 8
    if (w.meronda) return r.ronda[jalan][w.arah]
    if (w.urusPintu != null && !w.inginBuka) {
        return if (w.berjalan) r.gembala[jalan][w.arah]
        else r.halau[(SystemClock.uptimeMillis() / 170 % 4).toInt()][w.arah]
    }
    // Isi keranjang mengikuti asal muatannya.
    val ternak = asal(w)?.ternak
    val bawa = if (ternak == null) muatan?.let { r.bawa[it.ordinal] }
    else if (ternak == Ternak.AYAM) r.bawaTelur else r.bawaDaging
    val taruh = if (ternak == null) muatan?.let { r.taruh[it.ordinal] }
    else if (ternak == Ternak.AYAM) r.taruhTelur else r.taruhDaging
    return when {
        muatan != null && w.lamaTaruh > 0f ->
            taruh!![(w.lamaTaruh / Permainan.DETIK_TARUH * 3).toInt().coerceIn(0, 2)][w.arah]
        // Mengisi ulang: mencangkul kebun dan sawah, memberi pakan di kandang.
        w.membangun && w.ladang?.kosong == true ->
            (if (w.ladang?.jenis?.ternak != null) r.petik else r.tambang)[kerja][w.arah]
        // Memungut puing sama geraknya dengan membangun.
        w.membangun || w.bekerja && w.bersihkan >= 0 && peta.tunasDi(w.bersihkan % peta.lebar, w.bersihkan / peta.lebar) == null ->
            r.bangun[kerja][w.arah]
        w.bekerja -> when (
            if (w.bersihkan < 0) w.tugas
            else peta.tunasDi(w.bersihkan % peta.lebar, w.bersihkan / peta.lebar)?.let {
                if (it == Sumber.KAYU) Sumber.KAYU else Sumber.MAKANAN
            }
        ) {
            Sumber.KAYU -> r.tebang
            Sumber.MAKANAN -> r.petik
            else -> r.tambang
        }[kerja][w.arah]
        muatan != null -> bawa!![jalan][w.arah]
        else -> r.warga[jalan][w.arah]
    }
}

internal fun TampilanWilayah.tumbuhan(c: Canvas, x: Int, y: Int, zoom: Float) {
    val medan = peta.medan(x, y)
    val sumber = peta.sumberDi(x, y)
    if (medan == Medan.LAUT) {
        if (sumber != null && bayanganKini == null) kapal.ikan(c, x, y, Peta.acak(x + 7, y + 13), zoom)
        return
    }
    if (sumber == null) {
        // Di jalan tidak ada tunggul, semak, atau kelapa.
        if (y * peta.lebar + x in permainan.jalanTanah) return
        val tunas = peta.tunasDi(x, y)
        if (tunas != null) {
            if (!peta.adaBangunan(x, y)) {
                sprite(c, gambar[if (tunas == Sumber.KAYU) "tunas" else "semak_kosong"], x + 0.5f, y + 0.5f, zoom)
            }
            return
        }
        if (medan != Medan.PANTAI || peta.adaBangunan(x, y)) return
    }
    val acak = Peta.acak(x + 7, y + 13)
    val ragam = acak / 100
    val pangan = if (sumber == Sumber.MAKANAN && medan != Medan.GUNUNG) Flora.pangan(peta, x, y) else null
    val s = when {
        // Tiap petak gunung tampak sebagai sumber: puncak besar berselang-seling bongkahan.
        medan == Medan.GUNUNG -> {
            val emas = sumber == Sumber.EMAS
            if ((x + y) % 2 == 0 && acak % 100 < 80) {
                (if (emas) gambar.gunungEmas else gambar.gunung).let { it[ragam % it.size] }
            } else (if (emas) gambar.emas else gambar.batu)[ragam % 3]
        }
        sumber == Sumber.MAKANAN -> pangan?.let { gambar.tanaman(it, ragam) } ?: gambar.semak[ragam % gambar.semak.size]
        sumber == Sumber.EMAS -> gambar.emas[ragam % gambar.emas.size]
        sumber == Sumber.BATU -> gambar.batu[ragam % gambar.batu.size]
        sumber == Sumber.KAYU -> gambar.tanaman(Flora.pohon(peta, x, y), ragam)
        acak % 100 < 18 -> gambar.tanaman(Flora.pantai(x, y), ragam)
        else -> return
    }
    // Puncak gunung terlalu besar untuk direbahkan.
    if (bayanganKini != null && medan == Medan.GUNUNG) return
    // Digeser sedikit dari tengah petak (tetap untuk petak yang sama) supaya tidak berbaris kaku.
    val gx = if (medan == Medan.GUNUNG) 0f else (acak / 7 % 25 - 12) / 100f
    val gy = if (medan == Medan.GUNUNG) 0f else (acak / 181 % 25 - 12) / 100f
    sprite(c, s, x + 0.5f + gx, y + 0.5f + gy, zoom)
    if (sumber == Sumber.KAYU || sumber == null || medan == Medan.GUNUNG || pangan?.tinggi == true) penutup.catat(s, x + 0.5f + gx, y + 0.5f + gy)
}

internal fun TampilanWilayah.diSungai(x: Float, y: Float) = peta.medan(x.toInt(), y.toInt()) == Medan.SUNGAI &&
    y.toInt() * peta.lebar + x.toInt() !in permainan.jalanTanah

/** Sprite orang; di sungai hanya bagian atas badan yang tampak, dengan riak dan cipratan kayuhan. */
/** Panji kecil berwarna [warna] di atas rumah kepala kampung yang sudah menjadi vasal. */
internal fun TampilanWilayah.bendera(c: Canvas, x: Float, y: Float, warna: Int) {
    val sk = kamera.skala
    val px = kamera.keLayarX(x, y)
    val bawah = kamera.keLayarY(x, y) - sk * 1.7f
    val atas = bawah - sk * 1.1f
    lukis.cat.style = Paint.Style.FILL
    lukis.cat.color = Color.rgb(70, 45, 25)
    c.drawRect(px - sk * 0.04f, atas, px + sk * 0.04f, bawah, lukis.cat)
    lukis.cat.color = warna
    c.drawRect(px + sk * 0.04f, atas, px + sk * 0.75f, atas + sk * 0.42f, lukis.cat)
}

internal fun TampilanWilayah.orang(c: Canvas, s: Gambar.Sprite, x: Float, y: Float, zoom: Float, tenggelam: Float, benih: Int) {
    if (!diSungai(x, y)) return sprite(c, s, x, y, zoom)
    // Yang berenang tidak membuat bayangan.
    if (bayanganKini != null) return
    val sk = kamera.skala
    val px = kamera.keLayarX(x, y)
    val muka = kamera.keLayarY(x, y) - sk * 0.04f
    val ayun = kotlin.math.sin(SystemClock.uptimeMillis() / 180f + benih)
    c.save()
    c.clipRect(0f, 0f, width.toFloat(), muka)
    c.translate(0f, sk * (tenggelam + 0.015f * ayun))
    sprite(c, s, x, y, zoom)
    c.restore()
    catRiak.strokeWidth = sk * 0.025f
    for ((jari, pekat) in listOf(0.16f to 190, 0.27f to 90)) {
        val r = sk * (jari + 0.02f * ayun)
        catRiak.alpha = pekat
        c.drawOval(px - r, muka - r * 0.42f, px + r, muka + r * 0.42f, catRiak)
    }
    // Cipratan bergantian kiri dan kanan mengikuti kayuhan.
    val sisi = if (ayun > 0f) 1f else -1f
    catRiak.alpha = (220 * abs(ayun)).toInt()
    c.drawCircle(px + sisi * sk * 0.17f, muka - sk * 0.04f, sk * 0.022f, catRiak)
    c.drawCircle(px + sisi * sk * 0.23f, muka, sk * 0.014f, catRiak)
}

internal fun TampilanWilayah.sprite(c: Canvas, s: Gambar.Sprite, x: Float, y: Float, zoom: Float) {
    val kiri = kamera.keLayarX(x, y) - s.jangkarX * zoom
    val atas = kamera.keLayarY(x, y) - s.jangkarY * zoom
    kotak.set(kiri, atas, kiri + s.lebar * zoom, atas + s.tinggi * zoom)
    val bayang = bayanganKini
    // Bayangan bisa masuk layar walau bendanya di luar.
    val lebih = if (bayang == null) 0f else s.tinggi * zoom * 2f
    if (kotak.right < -lebih || kotak.left > width + lebih || kotak.bottom < -lebih || kotak.top > height + lebih) return
    val bitmap = s.bitmap
    val isi = s.isi
    val skalaX = s.lebar * zoom / bitmap.width
    val skalaY = s.tinggi * zoom / bitmap.height
    kotak.set(kiri + isi.left * skalaX, atas + isi.top * skalaY, kiri + isi.right * skalaX, atas + isi.bottom * skalaY)
    if (bayang == null) {
        c.drawBitmap(bitmap, isi, kotak, catGambar)
        return
    }
    // Siluet direbahkan ke tanah dengan kaki benda sebagai porosnya.
    val kakiX = kamera.keLayarX(x, y)
    val kakiY = kamera.keLayarY(x, y)
    matriksBayang.setValues(floatArrayOf(1f, -bayang.x, kakiX, 0f, bayang.y, kakiY, 0f, 0f, 1f))
    matriksBayang.preTranslate(-kakiX, -kakiY)
    c.save()
    c.concat(matriksBayang)
    c.drawBitmap(bitmap, isi, kotak, catBayang)
    c.restore()
}
