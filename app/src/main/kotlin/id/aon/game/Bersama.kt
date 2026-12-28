package id.aon.game

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import id.aon.inti.jaringan.AlamatServer
import id.aon.inti.jaringan.Dunia
import id.aon.inti.jaringan.IsiRuang
import id.aon.inti.jaringan.Keadaan
import id.aon.inti.jaringan.MainBersama
import id.aon.inti.jaringan.Obrolan
import id.aon.inti.jaringan.Pengirim
import id.aon.inti.jaringan.Pesan
import id.aon.inti.jaringan.RingkasRuang
import id.aon.inti.jaringan.Sambungan
import id.aon.inti.jaringan.Ucapan
import java.util.concurrent.Executors

/**
 * Multiplayer selama aplikasi terbuka: sambungan ke server, room yang diikuti, dan permainan
 * bersamanya. Semua keadaannya hanya disentuh dari utas layar.
 */
class Bersama(
    konteks: Context,
    private val versi: Int,
    private val alamat: AlamatServer = AlamatServer.RESMI,
    /** Membuat permainan dari susunan pemainnya, atau dari potret; dipanggil di utas latar. null bila tidak bisa dimuat. */
    private val buat: (Pesan.Mulai, ByteArray?) -> Dunia?,
) {
    /** Yang ingin tahu bila sesuatu berubah: layar room atau layar permainan. */
    interface Pendengar {
        fun berubah()
        /** Penolakan server atau kabar singkat, sudah berupa kalimat untuk pemain. */
        fun kabar(pesan: String)
        /** Permainan dimulai, atau dimuat ulang dengan dunia yang baru. */
        fun dimulai()
        fun tamat(pemenang: Int)
        /** Ada ucapan baru, atau riwayat obrolannya baru datang. */
        fun obrolan()
    }

    private val simpanan = konteks.getSharedPreferences("bersama", Context.MODE_PRIVATE)
    private val utas = Handler(Looper.getMainLooper())
    private var sambungan: Sambungan? = null
    private val pengirim = object : Pengirim {
        override fun perintah(isi: String) { sambungan?.perintah(isi) }
        override fun maju(n: Int, sesi: Int) { sambungan?.maju(n, sesi) }
        override fun cap(n: Int, sesi: Int, cap: String) { sambungan?.cap(n, sesi, cap) }
        override fun potret(n: Int, sesi: Int, data: ByteArray) { sambungan?.potret(n, sesi, data) }
        override fun usai(pemenang: Int) { sambungan?.usai(pemenang) }
    }

    // Peta besar perlu waktu untuk dibuat, jadi tidak di utas layar.
    private val pemuat = Executors.newSingleThreadExecutor { Thread(it, "nusantara-muat").apply { isDaemon = true } }
    val main: MainBersama = MainBersama(pengirim) { m, potret, jadi ->
        pemuat.execute {
            val baru = buat(m, potret)
            utas.post { if (baru == null) gagalMemuat() else dimuat(baru, jadi) }
        }
    }
    var pendengar: Pendengar? = null
    var keadaan = Keadaan.BERHENTI
        private set
    var keterangan = ""
        private set
    var daftar: List<RingkasRuang> = emptyList()
        private set
    /** Banyaknya orang yang tersambung ke server, di room mana pun. */
    var online = 0
        private set
    var ruang: IsiRuang? = null
        private set
    val obrolan = Obrolan()
    val belumDibaca get() = obrolan.belumDibaca(ruang?.saya ?: 0)
    /** Waktu datang dan ucapan orang yang baru datang, untuk ditampilkan sebentar di atas permainan. */
    private val baruDatang = ArrayDeque<Pair<Long, Ucapan>>()
    var nama: String = simpanan.getString("nama", "") ?: ""
        private set
    /** Tanda pengenal rahasia HP ini, supaya bisa kembali ke room yang sama sesudah terputus. */
    private val kunci: String = simpanan.getString("kunci", null) ?: List(32) { HURUF.random(ACAK) }.joinToString("").also {
        simpanan.edit().putString("kunci", it).apply()
    }

    /** Permainan di room ini sudah dimulai, tetapi petanya belum siap di HP ini. */
    val memuat get() = ruang?.bermain == true && !main.siap
    val tersambung get() = keadaan == Keadaan.TERSAMBUNG
    val server get() = sambungan

    /** Nama pemain kerajaan nomor [pihak] di permainan ini; null bila sejak awal dimainkan komputer. */
    fun namaPemain(pihak: Int) = main.mulai?.peserta?.getOrNull(pihak)?.nama?.takeIf { it.isNotEmpty() }

    fun obrolanDibaca() {
        obrolan.dibaca()
        baruDatang.clear()
    }

    /** Ucapan yang masih tampil di atas permainan dan umurnya (milidetik), paling banyak tiga, yang terbaru di belakang. */
    fun ucapanBaru(): List<Pair<Ucapan, Long>> {
        val kini = SystemClock.uptimeMillis()
        baruDatang.removeAll { (datang, u) -> kini - datang >= Obrolan.lamaTampil(u.isi) }
        while (baruDatang.size > 3) baruDatang.removeFirst()
        return baruDatang.map { (datang, u) -> u to kini - datang }
    }

    private fun tampilkan(u: Ucapan) { baruDatang.addLast(SystemClock.uptimeMillis() to u) }

    /** Kirim perintah pemain; terjadinya nanti, pada giliran yang sama di semua HP. */
    fun perintah(isi: String) {
        if (tersambung && main.siap) sambungan?.perintah(isi) else pendengar?.kabar("Sambungan terputus, perintah tidak terkirim")
    }

    fun gantiNama(baru: String) {
        nama = baru.trim().take(PANJANG_NAMA)
        simpanan.edit().putString("nama", nama).apply()
        // Server mengenal nama dari perkenalan, jadi sambungannya diulang.
        if (sambungan != null) { putuskan(); sambungkan() }
    }

    fun sambungkan() {
        if (sambungan != null || nama.isEmpty()) return
        lateinit var baru: Sambungan
        baru = Sambungan(nama, kunci, versi, alamat) { p -> utas.post { if (sambungan === baru) olah(p) } }
        sambungan = baru
        baru.mulai()
    }

    /** Tutup sambungan; bila masih di room, tempatnya ditahan server sebentar. */
    fun putuskan() {
        sambungan?.tutup()
        sambungan = null
        keadaan = Keadaan.BERHENTI
        daftar = emptyList()
        tinggalkan()
    }

    /** Lupakan room yang tadi diikuti beserta permainan dan obrolannya. */
    private fun tinggalkan() {
        ruang = null
        obrolan.kosongkan()
        baruDatang.clear()
        main.terima(Pesan.Keluar)
    }

    private var keluarNanti = false

    /** Tinggalkan room. Bila sedang terputus, disampaikan begitu tersambung lagi. */
    fun keluarRoom() {
        if (tersambung) sambungan?.keluar() else keluarNanti = true
        tinggalkan()
        pendengar?.berubah()
    }

    private fun dimuat(baru: Dunia, jadi: (Dunia) -> Unit) {
        jadi(baru)
        if (main.dunia !== baru) return
        pendengar?.dimulai()
        pendengar?.berubah()
    }

    private fun gagalMemuat() {
        pendengar?.kabar("Permainan di room ini tidak bisa dimuat")
        keluarRoom()
    }

    private fun olah(p: Pesan) {
        when (p) {
            is Pesan.Sambungan -> {
                // Kegagalan yang berulang tetap terbaca sambil mencoba lagi.
                if (p.keterangan.isNotEmpty() || p.keadaan == Keadaan.TERSAMBUNG) keterangan = p.keterangan
                keadaan = p.keadaan
                if (p.keadaan != Keadaan.TERSAMBUNG) daftar = emptyList()
            }
            is Pesan.Daftar -> { daftar = p.ruang; online = p.online }
            is Pesan.Ruang -> if (keluarNanti) { keluarNanti = false; keluarRoom() } else ruang = p.isi
            Pesan.Keluar -> { keluarNanti = false; tinggalkan() }
            is Pesan.Obrolan, is Pesan.Riwayat -> {
                if (keluarNanti) return
                if (p is Pesan.Riwayat) obrolan.ganti(p.isi).forEach(::tampilkan)
                else (p as Pesan.Obrolan).ucapan.let {
                    obrolan.tambah(it)
                    if (!it.kabar) tampilkan(it)
                }
                pendengar?.obrolan()
                return
            }
            is Pesan.Galat -> {
                if (keadaan != Keadaan.TERSAMBUNG) keterangan = p.pesan
                pendengar?.kabar(p.pesan)
            }
            else -> if (!keluarNanti) {
                main.terima(p)
                if (p is Pesan.Tamat) pendengar?.tamat(p.pemenang)
                // Giliran datang sepuluh kali sedetik dan tidak mengubah isi layar room.
                if (p is Pesan.Giliran) return
            }
        }
        pendengar?.berubah()
    }

    companion object {
        const val PANJANG_NAMA = 16
        private const val HURUF = "abcdefghijklmnopqrstuvwxyz0123456789"
        private val ACAK = kotlin.random.Random(java.security.SecureRandom().nextLong())
    }
}
