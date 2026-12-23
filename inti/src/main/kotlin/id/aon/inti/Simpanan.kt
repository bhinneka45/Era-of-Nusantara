package id.aon.inti

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/** Bentuk berkas simpan game: posisi kamera dan seluruh keadaan [Permainan]. */
object Simpanan {
    private const val TANDA = 0x414F4E31 // "AON1"
    private const val KAMERA = 3

    class Isi(val kamera: FloatArray, val data: FloatArray) {
        /** Lihat urutan di [Permainan.simpan]. */
        val pilihan get() = data[1].toInt()
        val waktu get() = data[2]
        val kesulitan get() = Kesulitan.values()
            .firstOrNull { it.kode == data[4].toInt() / Permainan.KODE_KESULITAN } ?: Kesulitan.SEDANG
    }

    fun tulis(kamera: FloatArray, data: FloatArray): ByteArray {
        require(kamera.size == KAMERA)
        val hasil = ByteArrayOutputStream(16 + data.size * 4)
        DataOutputStream(hasil).use { keluar ->
            keluar.writeInt(TANDA)
            keluar.writeInt(data.size)
            for (v in kamera) keluar.writeFloat(v)
            for (v in data) keluar.writeFloat(v)
        }
        return hasil.toByteArray()
    }

    /** null bila berkasnya rusak, terpotong, atau dari versi game yang simpanannya berbeda. */
    fun baca(isi: ByteArray): Isi? = try {
        DataInputStream(ByteArrayInputStream(isi)).use { masuk ->
            if (masuk.readInt() != TANDA) return null
            val banyak = masuk.readInt()
            if (banyak < 7 || isi.size != 8 + (KAMERA + banyak) * 4) return null
            val kamera = FloatArray(KAMERA) { masuk.readFloat() }
            val data = FloatArray(banyak) { masuk.readFloat() }
            if (data[0] != Permainan.VERSI_SIMPAN.toFloat() || data[1].toInt() !in 0..1) null
            else Isi(kamera, data)
        }
    } catch (e: IOException) {
        null
    }
}
