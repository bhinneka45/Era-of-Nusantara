package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.os.SystemClock
import id.aon.inti.KabarVasal
import id.aon.inti.Singgah
import id.aon.inti.alasanTidakBisaJualAsing
import id.aon.inti.hargaTawaran
import id.aon.inti.tawaranUntuk
import kotlin.math.ceil

/** Satu tulisan hasil yang naik lalu memudar di peta, mis. "+20 emas". */
internal class Melayang(val x: Float, val y: Float, val teks: String, val baris: Int, val sejak: Long)

private const val LAMA_MELAYANG = 3500L

/** Tombol jawaban untuk saudagar asing. */
internal class TombolTawaran(val kotak: RectF, val jalankan: () -> Unit)

internal fun TampilanWilayah.catatMelayang(k: KabarVasal) {
    val kini = SystemClock.uptimeMillis()
    k.angka.forEachIndexed { i, teks -> melayang.add(Melayang(k.x, k.y, teks, i, kini)) }
}

internal fun TampilanWilayah.gambarMelayang(c: Canvas) {
    if (melayang.isEmpty()) return
    val kini = SystemClock.uptimeMillis()
    melayang.removeAll { kini - it.sejak >= LAMA_MELAYANG }
    for (m in melayang) {
        val umur = (kini - m.sejak) / LAMA_MELAYANG.toFloat()
        val x = kamera.keLayarX(m.x, m.y)
        val y = kamera.keLayarY(m.x, m.y) - kamera.skala * 1.4f - (umur * 34 + m.baris * 18 - 18) * dp
        val pekat = ((1f - umur) * 3f).coerceIn(0f, 1f)
        val gelap = Color.argb((210 * pekat).toInt(), 20, 14, 8)
        val warna = if (m.teks.startsWith("+")) Color.rgb(255, 224, 90) else Color.rgb(255, 150, 130)
        hud.tulis(c, m.teks, x + dp, y + dp, 15f, gelap, tebal = true)
        hud.tulis(c, m.teks, x, y, 15f, Color.argb((255 * pekat).toInt(), Color.red(warna), Color.green(warna), Color.blue(warna)), tebal = true)
    }
    if (melayang.isNotEmpty()) postInvalidateOnAnimation()
}

/** Tawaran saudagar asing, menumpuk kecil di sisi kiri: pilih barang yang dijual, atau tolak. */
internal fun TampilanWilayah.gambarTawaran(c: Canvas) {
    // Selagi ditekan, daftarnya dipertahankan supaya lepasnya kena tombol yang sama.
    if (tawaranDitekan != null) return gambarDaftarTawaran(c)
    tombolTawaran = emptyList()
    judulTawaran = ""
    val k = permainan.tawaranUntuk(saya) ?: return
    val lebar = 148 * dp
    val tinggi = 34 * dp
    val kiri = 6 * dp
    var atas = maxOf(hud.bawahKecepatan + 34 * dp, height * 0.34f)
    fun baris(jalankan: () -> Unit) = TombolTawaran(RectF(kiri, atas, kiri + lebar, atas + tinggi), jalankan).also { atas += tinggi + 4 * dp }
    judulTawaran = "Saudagar ${k.asal.nama} · ${ceil(k.tawar).toInt()} dtk"
    val harga = permainan.hargaTawaran(k, saya)
    isiTawaran = k.asal.beli.map { jenis ->
        val bisa = permainan.alasanTidakBisaJualAsing(k, jenis, saya)
        Triple(jenis.name.lowercase(), "Jual ${Singgah.MUATAN}  → +$harga emas", bisa == null)
    } + Triple("", "Tolak", true)
    tombolTawaran = k.asal.beli.map { jenis ->
        baris {
            val alasan = permainan.alasanTidakBisaJualAsing(k, jenis, saya)
            if (alasan != null) {
                pesan = alasan
            } else {
                suruh.jawabTawaran(k, jenis)
            }
        }
    } + baris { suruh.jawabTawaran(k, null) }
    gambarDaftarTawaran(c)
}

private fun TampilanWilayah.gambarDaftarTawaran(c: Canvas) {
    val pertama = tombolTawaran.firstOrNull()?.kotak ?: return
    val judul = RectF(pertama.left, pertama.top - 26 * dp, pertama.right, pertama.top - 4 * dp)
    hud.gambarTombol(c, judul, Gaya.PANEL)
    hud.tulis(c, judulTawaran, judul.centerX(), judul.centerY() + 4 * dp, 11f, Gaya.EMAS, lebar = judul.width() - 8 * dp, tebal = true)
    for ((t, isi) in tombolTawaran.zip(isiTawaran)) {
        val r = t.kotak
        val (ikon, teks, bisa) = isi
        hud.gambarTombol(c, r, if (!bisa) Gaya.MATI else if (ikon.isEmpty()) Gaya.PANEL else Gaya.UTAMA)
        val warna = if (bisa) Gaya.TEKS else Gaya.REDUP
        if (ikon.isEmpty()) hud.tulis(c, teks, r.centerX(), r.centerY() + 4 * dp, 12f, warna, lebar = r.width() - 8 * dp, tebal = true)
        else {
            hud.gambarSumber(c, ikon, r.left + 20 * dp, r.centerY(), 26 * dp)
            hud.tulis(c, teks, r.left + 38 * dp + (r.width() - 40 * dp) / 2, r.centerY() + 4 * dp, 12f, warna, lebar = r.width() - 42 * dp, tebal = true)
        }
    }
}
