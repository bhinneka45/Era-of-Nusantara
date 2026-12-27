package id.aon.game

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import id.aon.inti.Contoh
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.Sumber
import java.io.IOException

/**
 * Gambar kecil untuk panduan dan kartu petunjuk, dibaca langsung dari assets/gambar tanpa memuat
 * [Gambar] yang besar, supaya panduan di layar awal langsung terbuka.
 */
class Cuplikan(private val aset: AssetManager, kerajaan: String) {
    private val kerajaan = kerajaan.lowercase()
    private val tembolok = HashMap<String, Bitmap?>()

    /** Bagian gambar yang berisi saja, atau null bila gambarnya tidak ada. */
    fun ambil(contoh: Contoh): Bitmap? = nama(contoh).let { n -> tembolok.getOrPut(n) { muat(n) } }

    private fun nama(contoh: Contoh) = when (contoh) {
        is Contoh.Gedung -> gedung(contoh.jenis)
        is Contoh.Orang -> when (contoh.jenis) {
            JenisUnit.WARGA -> "warga_${kerajaan}_1_0"
            JenisUnit.PRAJURIT -> "prajurit${akhiran()}_0_1"
            else -> "${contoh.jenis.name.lowercase()}_${kerajaan}_0_1"
        }
        is Contoh.Hasil -> when (contoh.jenis) {
            Sumber.KAYU -> "pohon_0"
            Sumber.MAKANAN -> "semak_0"
            Sumber.EMAS -> "emas_0"
            Sumber.BATU -> "batu_0"
        }
    }

    private fun gedung(j: JenisBangunan): String = when (j) {
        JenisBangunan.CANDI -> "candi_$kerajaan"
        JenisBangunan.RUMAH, JenisBangunan.ISTANA, JenisBangunan.MENARA -> "${j.name.lowercase()}_${kerajaan}_0"
        JenisBangunan.LUMBUNG, JenisBangunan.BARAK -> j.name.lowercase() + akhiran()
        JenisBangunan.BENGKEL, JenisBangunan.BALAI_TABIB, JenisBangunan.BENTENG -> "${j.name.lowercase()}_$kerajaan"
        JenisBangunan.PAGAR -> "pagar_kayu"
        JenisBangunan.GERBANG_KAYU -> "gerbang_kayu_0_0"
        JenisBangunan.GERBANG_BATA -> "gerbang_${kerajaan}_0_0"
        else -> j.name.lowercase() // kebun, sawah, kandang
    }

    /** Beberapa sprite Sriwijaya tidak berakhiran nama kerajaan. */
    private fun akhiran() = if (kerajaan == "sriwijaya") "" else "_$kerajaan"

    private fun muat(nama: String): Bitmap? {
        val b = try {
            aset.open("gambar/$nama.png").use { BitmapFactory.decodeStream(it) } ?: return null
        } catch (e: IOException) {
            return null
        }
        val piksel = IntArray(b.width * b.height)
        b.getPixels(piksel, 0, b.width, 0, 0, b.width, b.height)
        var kiri = b.width; var atas = b.height; var kanan = 0; var bawah = 0
        // Bayangan tipis di tepinya tidak dihitung.
        for (y in 0 until b.height) for (x in 0 until b.width) if (piksel[y * b.width + x] ushr 24 > 120) {
            kiri = minOf(kiri, x); atas = minOf(atas, y)
            kanan = maxOf(kanan, x + 1); bawah = maxOf(bawah, y + 1)
        }
        if (kanan <= kiri) return null
        val l = kanan - kiri
        val t = bawah - atas
        val skala = minOf(1f, SISI_MAKS / maxOf(l, t))
        val kecil = Bitmap.createBitmap(b, kiri, atas, l, t)
        return Bitmap.createScaledBitmap(kecil, (l * skala).toInt().coerceAtLeast(1), (t * skala).toInt().coerceAtLeast(1), true)
    }

    private companion object {
        /** Sisi terpanjang dalam piksel; cukup tajam untuk gambar 52 dp. */
        const val SISI_MAKS = 192f
    }
}
