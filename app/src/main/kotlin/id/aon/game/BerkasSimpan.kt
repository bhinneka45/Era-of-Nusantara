package id.aon.game

import android.content.Context
import android.util.AtomicFile
import id.aon.inti.Permainan
import id.aon.inti.Simpanan
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** Satu simpanan otomatis di penyimpanan pribadi aplikasi. */
class BerkasSimpan(konteks: Context) {
    // AtomicFile: berkas lama tetap utuh bila aplikasi mati di tengah penulisan.
    private val berkas = AtomicFile(File(konteks.filesDir, "simpanan.aon"))

    fun baca(): Simpanan.Isi? = try {
        Simpanan.baca(berkas.readFully())
    } catch (e: IOException) {
        null
    }

    fun tulis(kamera: FloatArray, permainan: Permainan): Boolean {
        var keluar: FileOutputStream? = null
        return try {
            keluar = berkas.startWrite()
            keluar.write(Simpanan.tulis(kamera, permainan))
            berkas.finishWrite(keluar)
            true
        } catch (e: IOException) {
            keluar?.let { berkas.failWrite(it) }
            false
        }
    }

    fun hapus() = berkas.delete()
}
