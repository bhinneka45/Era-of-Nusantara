package id.aon.inti

import java.io.ByteArrayOutputStream
import java.io.EOFException

/** Tujuan keadaan permainan ditulis: berkas simpanan, atau hanya dihitung sidik jarinya. */
internal interface Penulis {
    fun bulat(n: Int)
    fun pecahan(f: Float) = bulat(f.toRawBits())
    fun benar(b: Boolean) = bulat(if (b) 1 else 0)
    fun daftar(isi: Collection<Int>) { bulat(isi.size); for (n in isi) bulat(n) }
    /** Titik-titik jalur; hampir selalu di tengah petak. */
    fun jalur(isi: Collection<Pair<Float, Float>>) { bulat(isi.size); for ((x, y) in isi) { pecahan(x); pecahan(y) } }
    fun teks(t: String) { bulat(t.length); for (c in t) bulat(c.code) }
}

/** Bilangan ditulis hemat: yang kecil cukup satu bita. */
internal class PenulisBerkas : Penulis {
    private val isi = ByteArrayOutputStream(1 shl 14)
    override fun bulat(n: Int) {
        // Tanda dipindah ke bit terbawah supaya -1 tetap pendek.
        var v = n shl 1 xor (n shr 31)
        while (v and 0x7f.inv() != 0) { isi.write(v and 0x7f or 0x80); v = v ushr 7 }
        isi.write(v)
    }
    override fun pecahan(f: Float) {
        val b = f.toRawBits()
        isi.write(b); isi.write(b shr 8); isi.write(b shr 16); isi.write(b shr 24)
    }
    fun hasil(): ByteArray = isi.toByteArray()
}

/** Sidik jari 64 bit dari semua yang ditulis. */
internal class PenulisCap : Penulis {
    var cap = -0x340d631b7bdddcdbL
        private set
    override fun bulat(n: Int) { cap = (cap xor n.toLong()) * 0x100000001b3L; cap = cap xor (cap ushr 29) }
}

internal class Pembaca(private val isi: ByteArray) {
    private var i = 0
    val letak get() = i
    private fun bita(): Int = if (i < isi.size) isi[i++].toInt() and 0xff else throw EOFException()
    fun bulat(): Int {
        var v = 0
        var geser = 0
        while (true) {
            val b = bita()
            v = v or (b and 0x7f shl geser)
            if (b and 0x80 == 0) break
            geser += 7
        }
        return v ushr 1 xor -(v and 1)
    }
    fun pecahan() = Float.fromBits(bita() or (bita() shl 8) or (bita() shl 16) or (bita() shl 24))
    fun benar() = bulat() != 0
    fun daftar(): List<Int> = List(bulat()) { bulat() }
    fun jalur(isi: ArrayDeque<Pair<Float, Float>>) { isi.clear(); repeat(bulat()) { isi.add(pecahan() to pecahan()) } }
    fun teks(): String = String(CharArray(bulat().coerceIn(0, 256)) { bulat().toChar() })
}
