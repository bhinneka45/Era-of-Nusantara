package id.aon.inti

import kotlin.math.abs
import kotlin.math.sqrt

/*
 * Hitungan yang hasilnya sama persis di setiap HP. Main bersama lewat internet mengandalkannya:
 * tiap HP menghitung permainannya sendiri. Fungsi `hypot`, `atan2`, `sin`, dan `cos` bawaan boleh
 * berbeda di angka terakhir, jadi tidak dipakai di `inti/`; akar kuadrat selalu sama.
 */

/** Panjang garis miring. */
internal fun hypot(x: Float, y: Float): Float = sqrt(x * x + y * y)

/** Tangen 22,5 derajat: batas antara arah lurus dan serong. */
private const val TAN_SERONG = 0.41421357f

/** Arah 0..7 menuju ([dx], [dy]): 0 = +x, berputar 45 derajat ke arah +y. */
internal fun arahKe(dx: Float, dy: Float): Int {
    val a = abs(dx)
    val b = abs(dy)
    return when {
        b <= a * TAN_SERONG -> if (dx >= 0f) 0 else 4
        a <= b * TAN_SERONG -> if (dy > 0f) 2 else 6
        dx > 0f -> if (dy > 0f) 1 else 7
        else -> if (dy > 0f) 3 else 5
    }
}

/** Angka acak yang urutannya ditentukan [keadaan], supaya bisa disimpan dan diulang persis. */
class Acak(benih: Int) {
    var keadaan = benih * -0x61c88647 xor 0x2545f491
        internal set

    private fun berikut(): Int {
        keadaan += 0x6d2b79f5
        var t = keadaan
        t = (t xor (t ushr 15)) * (t or 1)
        t = t xor (t + (t xor (t ushr 7)) * (t or 61))
        return t xor (t ushr 14)
    }

    /** 0 sampai kurang dari [batas]. */
    fun nextInt(batas: Int) = ((berikut().toLong() and 0xffffffffL) * batas ushr 32).toInt()
    fun nextInt(dari: Int, sebelum: Int) = dari + nextInt(sebelum - dari)
    fun nextFloat() = (berikut() ushr 8) / 16777216f
    fun nextBoolean() = berikut() < 0
    fun <T> kocok(daftar: List<T>): List<T> {
        val hasil = daftar.toMutableList()
        for (i in hasil.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val t = hasil[i]
            hasil[i] = hasil[j]
            hasil[j] = t
        }
        return hasil
    }
}
