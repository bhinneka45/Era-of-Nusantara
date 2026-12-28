package id.aon.inti

import java.io.EOFException

/** Bentuk berkas simpan game: posisi kamera, siapa yang bermain, dan seluruh keadaan [Permainan]. */
object Simpanan {
    private const val TANDA = 0x414F4E32 // "AON2"

    class Isi internal constructor(val kamera: FloatArray, val susunan: Susunan, val waktu: Float, val data: ByteArray)

    fun tulis(kamera: FloatArray, p: Permainan): ByteArray {
        val k = PenulisBerkas()
        k.bulat(TANDA)
        k.bulat(Keadaan.VERSI)
        k.bulat(kamera.size)
        for (v in kamera) k.pecahan(v)
        k.bulat(if (p.penonton) -1 else p.susunan.saya)
        k.benar(p.susunan.bantuOtomatis)
        k.bulat(p.banyakPihak)
        for (i in 0 until p.banyakPihak) {
            k.teks(p.kerajaanDari(i).kode)
            k.bulat(p.kendali(i).ordinal)
            k.bulat(p.kesulitan(i).kode)
        }
        k.pecahan(p.waktu)
        val data = p.simpan()
        k.bulat(data.size)
        return k.hasil() + data
    }

    /** null bila berkasnya rusak, terpotong, atau dari versi game yang simpanannya berbeda. */
    fun baca(isi: ByteArray): Isi? = try {
        val k = Pembaca(isi)
        if (k.bulat() != TANDA || !Keadaan.terbaca(k.bulat())) null
        else {
            val kamera = FloatArray(k.bulat().coerceIn(0, 8)) { k.pecahan() }
            val saya = k.bulat()
            val bantu = k.benar()
            val peserta = List(k.bulat().coerceIn(1, 64)) {
                val kode = k.teks()
                val kendali = Kendali.values()[k.bulat()]
                val tingkat = k.bulat()
                Peserta(kode, kendali, Kesulitan.values().first { it.kode == tingkat })
            }
            val waktu = k.pecahan()
            val banyak = k.bulat()
            val mulai = k.letak
            if (banyak != isi.size - mulai) null
            else Isi(kamera, Susunan(peserta, saya, bantu), waktu, isi.copyOfRange(mulai, isi.size))
        }
    } catch (e: EOFException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: NoSuchElementException) {
        null
    } catch (e: IndexOutOfBoundsException) {
        null
    }
}
