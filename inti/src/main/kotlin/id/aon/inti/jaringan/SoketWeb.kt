package id.aon.inti.jaringan

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Sambungan dua arah ke server; [SoketWeb] yang sungguhan, uji boleh memakai tiruan. */
interface Saluran {
    /** Menunggu pesan berikutnya: String atau ByteArray; null bila sudah ditutup. */
    fun baca(): Any?
    fun kirim(isi: String)
    fun kirim(isi: ByteArray)
    fun tutup()
    /** [baca] gagal bila tidak ada apa pun yang datang selama ini. */
    fun batasDiam(milidetik: Int)
}

/** WebSocket sisi pemain (RFC 6455) di atas soket biasa, tanpa pustaka tambahan. */
class SoketWeb private constructor(private val soket: Socket, private val masuk: DataInputStream, private val keluar: OutputStream) : Saluran {
    private val acak = SecureRandom()

    override fun baca(): Any? {
        val kumpulan = ByteArrayOutputStream()
        var teks = true
        while (true) {
            val a = masuk.read()
            if (a < 0) return null
            val b = masuk.readUnsignedByte()
            val panjang = when (val n = b and 0x7f) {
                126 -> masuk.readUnsignedShort().toLong()
                127 -> masuk.readLong()
                else -> n.toLong()
            }
            if (b and 0x80 != 0 || panjang < 0 || panjang + kumpulan.size() > PESAN_MAKS) throw IOException("bingkai tidak sah")
            val isi = ByteArray(panjang.toInt()).also { masuk.readFully(it) }
            when (val jenis = a and 0x0f) {
                TUTUP -> { tutup(); return null }
                PING -> bingkai(PONG, isi)
                PONG -> Unit
                LANJUTAN, TEKS, BINER -> {
                    if (jenis != LANJUTAN) teks = jenis == TEKS
                    kumpulan.write(isi)
                    if (a and 0x80 != 0) return kumpulan.toByteArray().let { if (teks) String(it, Charsets.UTF_8) else it }
                }
                else -> throw IOException("jenis bingkai $jenis")
            }
        }
    }

    override fun batasDiam(milidetik: Int) { soket.soTimeout = milidetik }

    override fun kirim(isi: String) = bingkai(TEKS, isi.toByteArray(Charsets.UTF_8))
    override fun kirim(isi: ByteArray) = bingkai(BINER, isi)

    /** Ditulis dari utas pengirim, dan dari utas pembaca saat membalas ping. */
    @Synchronized
    private fun bingkai(jenis: Int, isi: ByteArray) {
        val n = isi.size
        val hasil = ByteArrayOutputStream(n + 14)
        hasil.write(0x80 or jenis)
        when {
            n < 126 -> hasil.write(0x80 or n)
            n < 65536 -> { hasil.write(0x80 or 126); hasil.write(n shr 8); hasil.write(n and 0xff) }
            else -> { hasil.write(0x80 or 127); for (g in 56 downTo 0 step 8) hasil.write((n.toLong() shr g).toInt() and 0xff) }
        }
        val topeng = ByteArray(4).also(acak::nextBytes)
        hasil.write(topeng)
        hasil.write(ByteArray(n) { (isi[it].toInt() xor topeng[it and 3].toInt()).toByte() })
        keluar.write(hasil.toByteArray())
        keluar.flush()
    }

    override fun tutup() {
        try { soket.close() } catch (_: IOException) { }
    }

    companion object {
        private const val LANJUTAN = 0
        private const val TEKS = 1
        private const val BINER = 2
        private const val TUTUP = 8
        private const val PING = 9
        private const val PONG = 10
        private const val PESAN_MAKS = 16L * 1024 * 1024
        private const val SAMBUNG_MAKS = 8_000
        /** Server mengirim ping tiap 10 detik; diam selama ini berarti sambungannya mati. */
        const val DIAM_MAKS = 25_000

        fun buka(alamat: AlamatServer): SoketWeb {
            val soket = Socket()
            try {
                soket.connect(InetSocketAddress(alamat.tuan, alamat.port), SAMBUNG_MAKS)
                soket.tcpNoDelay = true
                soket.soTimeout = DIAM_MAKS
                val kunci = Base64.getEncoder().encodeToString(ByteArray(16).also(SecureRandom()::nextBytes))
                val keluar = soket.getOutputStream()
                keluar.write(
                    ("GET ${alamat.jalan} HTTP/1.1\r\nHost: ${alamat.tuan}:${alamat.port}\r\nUpgrade: websocket\r\n" +
                        "Connection: Upgrade\r\nSec-WebSocket-Version: 13\r\nSec-WebSocket-Key: $kunci\r\n\r\n").toByteArray(),
                )
                keluar.flush()
                val masuk = DataInputStream(BufferedInputStream(soket.getInputStream(), 16 * 1024))
                val kepala = bacaKepala(masuk)
                if (!kepala[0].startsWith("HTTP/1.1 101")) throw IOException("server menjawab ${kepala[0]}")
                val harap = Base64.getEncoder().encodeToString(
                    MessageDigest.getInstance("SHA-1").digest((kunci + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").toByteArray()),
                )
                val jawab = kepala.firstOrNull { it.startsWith("sec-websocket-accept:", ignoreCase = true) }?.substringAfter(':')?.trim()
                if (jawab != harap) throw IOException("jabat tangan tidak cocok")
                return SoketWeb(soket, masuk, keluar)
            } catch (e: Exception) {
                soket.close()
                throw e
            }
        }

        private fun bacaKepala(masuk: DataInputStream): List<String> {
            val baris = ArrayList<String>()
            val k = StringBuilder()
            var total = 0
            while (true) {
                val c = masuk.read()
                if (c < 0 || ++total > 16 * 1024) throw IOException("jabat tangan terputus")
                if (c == '\n'.code) {
                    if (k.isEmpty()) return baris.ifEmpty { throw IOException("jabat tangan kosong") }
                    baris.add(k.toString())
                    k.clear()
                } else if (c != '\r'.code) k.append(c.toChar())
            }
        }
    }
}

/** Letak server multiplayer. */
data class AlamatServer(val tuan: String, val port: Int, val jalan: String = "/ws-nusantara") {
    companion object {
        /** Server milik pemilik proyek (Altare, Singapore). Jalannya sendiri, supaya bisa berdampingan dengan game lain. */
        val RESMI = AlamatServer("age-of-nusantara.go.tryaltare.ai", 28400)
    }
}
