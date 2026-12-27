package id.aon.inti

import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * Jual beli di pasar: kayu, makanan, dan batu ditukar dengan emas. Tiap kerajaan punya harganya
 * sendiri, yang turun bila sering dijual, naik bila sering dibeli, dan mendekati wajar lagi tiap hari.
 */

/** Titik (px, py) berada di antara lapak pasar ini. */
internal fun Bangunan.diLapak(px: Float, py: Float) = abs(px - x - 0.5f) < 1.5f && abs(py - y - 0.5f) < 1.5f

fun Permainan.adaPasar(nomor: Int = sudut) = pihak[nomor].gedung.any { it.jenis == JenisBangunan.PASAR && it.selesai && !it.runtuh }

/** Pasar hanya melayani di siang hari. */
fun Permainan.pasarBuka(nomor: Int = sudut) = !malam && adaPasar(nomor)

/** Emas yang didapat dari menjual [Dagang.PAKET] satuan [jenis] sekarang. */
fun Permainan.hargaJual(jenis: Sumber, nomor: Int = sudut) = (Dagang.JUAL * pihak[nomor].harga[jenis.ordinal]).roundToInt()

/** Emas untuk membeli [Dagang.PAKET] satuan [jenis] sekarang. */
fun Permainan.hargaBeli(jenis: Sumber, nomor: Int = sudut) = (Dagang.BELI * pihak[nomor].harga[jenis.ordinal]).roundToInt()

private fun Permainan.alasanTutup(jenis: Sumber, nomor: Int): String? = when {
    jenis == Sumber.EMAS -> "Emas tidak diperdagangkan"
    !adaPasar(nomor) -> "Belum ada pasar"
    malam -> "Pasar tutup di malam hari"
    else -> null
}

/** null bila satu paket [jenis] bisa dijual; selain itu alasannya. */
fun Permainan.alasanTidakBisaJual(jenis: Sumber, nomor: Int = sudut): String? = alasanTutup(jenis, nomor)
    ?: if (punya(pihak[nomor], jenis) < Dagang.PAKET) "${jenis.nama} kurang (perlu ${Dagang.PAKET})" else null

/** null bila satu paket [jenis] bisa dibeli; selain itu alasannya. */
fun Permainan.alasanTidakBisaBeli(jenis: Sumber, nomor: Int = sudut): String? = alasanTutup(jenis, nomor)
    ?: hargaBeli(jenis, nomor).let { if (punya(pihak[nomor], Sumber.EMAS) < it) "Emas kurang (perlu $it)" else null }

internal fun Permainan.jual(s: Pihak, jenis: Sumber): Boolean {
    if (alasanTidakBisaJual(jenis, s.nomor) != null) return false
    s.stok[Sumber.EMAS.ordinal] += hargaJual(jenis, s.nomor)
    bayar(s, jenis, Dagang.PAKET)
    geserHarga(s, jenis, -Dagang.TURUN)
    return true
}

internal fun Permainan.beli(s: Pihak, jenis: Sumber): Boolean {
    if (alasanTidakBisaBeli(jenis, s.nomor) != null) return false
    bayar(s, Sumber.EMAS, hargaBeli(jenis, s.nomor))
    s.stok[jenis.ordinal] += Dagang.PAKET
    geserHarga(s, jenis, Dagang.NAIK)
    return true
}

private fun geserHarga(s: Pihak, jenis: Sumber, d: Float) {
    s.harga[jenis.ordinal] = (s.harga[jenis.ordinal] + d).coerceIn(Dagang.TERENDAH, Dagang.TERTINGGI)
}

/** Pergantian hari: harga mendekati wajar lagi, dengan naik turun kecil. */
internal fun Permainan.segarkanHarga(hari: Int) {
    for (s in pihak) {
        val acak = Acak(hari * 31 + s.nomor)
        for (i in s.harga.indices) {
            val goyang = acak.nextFloat() * 0.3f - 0.15f
            s.harga[i] = (1f + (s.harga[i] - 1f) * 0.6f + goyang).coerceIn(Dagang.TERENDAH, Dagang.TERTINGGI)
        }
    }
}

object Dagang {
    /** Banyak barang tiap kali jual atau beli, dan harga wajarnya dalam emas. */
    const val PAKET = 100
    const val JUAL = 60
    const val BELI = 100
    internal const val TURUN = 0.08f
    internal const val NAIK = 0.1f
    /** Batas pengali harga. */
    const val TERENDAH = 0.5f
    const val TERTINGGI = 1.7f
}
