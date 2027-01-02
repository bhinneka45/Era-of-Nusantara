package id.aon.game

import android.graphics.Bitmap
import android.graphics.Color
import id.aon.inti.Kabut
import id.aon.inti.Permainan
import id.aon.inti.kabutLayar

/**
 * Tirai kabut wilayah, satu piksel tiap petak: belum dijelajahi gelap pekat, tidak terpantau tipis.
 * Dibentangkan dengan penghalusan sehingga tepinya melembut. Dipakai peta utama, peta kecil, dan peta besar.
 */
class LukisKabut(private val permainan: Permainan) {
    private val lebar = permainan.peta.lebar
    private val tinggi = permainan.peta.tinggi
    private var tirai: Bitmap? = null
    private var piksel = IntArray(0)
    private var sumber: Kabut? = null
    private var ubah = -1

    /** null bila semuanya tampak. */
    fun bitmap(): Bitmap? {
        val k = permainan.kabutLayar ?: return null
        val b = tirai ?: Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888).also {
            tirai = it
            piksel = IntArray(lebar * tinggi)
        }
        if (k !== sumber || k.ubah != ubah) {
            sumber = k
            ubah = k.ubah
            for (y in 0 until tinggi) for (x in 0 until lebar) {
                piksel[y * lebar + x] = if (k.terpantau(x, y)) 0 else if (k.dijelajahi(x, y)) TIPIS else GELAP
            }
            b.setPixels(piksel, 0, lebar, 0, 0, lebar, tinggi)
        }
        return b
    }

    private companion object {
        val GELAP = Color.rgb(9, 8, 10)
        val TIPIS = Color.argb(105, 9, 8, 14)
    }
}
