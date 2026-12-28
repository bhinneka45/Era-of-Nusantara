package id.aon.inti.jaringan
import id.aon.inti.maju

/** Permainan yang dijalankan bersama: keadaannya hanya berubah lewat fungsi-fungsi ini. */
interface Dunia {
    /** Majukan satu langkah tetap ([MainBersama.DETIK_LANGKAH] detik). */
    fun langkah()
    /** Jalankan perintah pemain [pihak]; perintah yang sudah tidak berlaku diabaikan diam-diam. */
    fun perintah(pihak: Int, isi: String)
    /** [bot] = komputer mengambil alih kerajaan [pihak]; false = pemainnya kembali. */
    fun kendali(pihak: Int, bot: Boolean)
    /** Sidik seluruh keadaan; harus sama di semua HP pada giliran yang sama. */
    fun cap(): String
    fun potret(): ByteArray
    /** Nomor pihak yang menang; null selama masih berlangsung. */
    val pemenang: Int?
}

/**
 * Lockstep: menjalankan [Dunia] persis menurut giliran dari server, dengan laju yang mengikuti
 * datangnya giliran. Semua dipanggil dari satu utas (utas layar).
 *
 * [buat] membuat dunia baru dari susunan peserta, atau dari potret bila ada, lalu menyerahkannya
 * lewat fungsi yang diberikan: boleh nanti, asal dari utas yang sama. Selama itu giliran yang datang
 * dikumpulkan dulu.
 */
class MainBersama(
    private val pengirim: Pengirim,
    private val jam: () -> Long = System::nanoTime,
    private val buat: (Pesan.Mulai, ByteArray?, (Dunia) -> Unit) -> Unit,
) {
    /** Selama dimuat ulang, dunia yang lama tetap ada (tetapi diam) sampai penggantinya siap. */
    var dunia: Dunia? = null
        private set
    var mulai: Pesan.Mulai? = null
        private set
    /** Nama pemain yang sedang ditunggu; kosong bila permainan berjalan. */
    var ditunggu: List<String> = emptyList()
        private set
    /** Giliran terakhir yang selesai dijalankan, dan yang terakhir diterima. */
    var n = 0
        private set
    var diterima = 0
        private set
    /** Sedang mengejar permainan yang sudah lama berjalan. */
    var mengejar = false
        private set
    /** 0..1 selama [mengejar]. */
    val kemajuan get() = if (diterima <= awalKejar) 1f else (n - awalKejar).toFloat() / (diterima - awalKejar)

    /** false selama dunia yang baru masih dimuat. */
    var siap = false
        private set
    /** Dunia yang sedang dibuat; yang datang untuk nomor lama tidak dipakai lagi. */
    private var pesanan = 0
    private var awalKejar = 0
    private val isi = HashMap<Int, IsiGiliran>()
    private var langkahKe = 0
    private var sisa = 0f
    /** Banyak giliran yang diusahakan selalu tersedia; naik bila sambungan tersendat. */
    private var cadangan = CADANGAN_AWAL
    private var lancar = 0f
    private var kehabisan = true
    /** Lama tidak ada giliran baru padahal tidak sedang menunggu pemain mana pun, dalam detik. */
    private var sepi = 0f
    /** Giliran berhenti datang tanpa kabar: sambungan sedang buruk atau sudah putus. */
    val tersendat get() = siap && !usai && ditunggu.isEmpty() && sepi > SEPI_MAKS
    private var mintaPotret = false
    private var usai = false
    private var majuTerkirim = -1
    private var waktuMaju = 0L

    fun terima(p: Pesan) {
        when (p) {
            is Pesan.Mulai -> {
                mulai = p
                siap = false
                pesanan++
                n = p.potret
                diterima = p.potret
                isi.clear()
                langkahKe = 0
                sisa = 0f
                sepi = 0f
                kehabisan = true
                mintaPotret = false
                usai = false
                majuTerkirim = -1
                ditunggu = emptyList()
                if (p.potret == 0) pesan(p, null)
            }
            is Pesan.Potret -> {
                val m = mulai ?: return
                if (siap || m.potret == 0 || p.sesi != m.sesi || p.n != m.potret) return
                pesan(m, p.data)
            }
            is Pesan.Susul -> {
                for (g in p.isi) if (g.n > n) isi[g.n] = g
                diterima = maxOf(diterima, p.n)
                awalKejar = n
                mengejar = diterima - n > KEJAR
            }
            is Pesan.Giliran -> {
                if (p.isi.n <= diterima) return
                diterima = p.isi.n
                if (p.isi.perintah.isNotEmpty() || p.isi.kendali.isNotEmpty()) isi[p.isi.n] = p.isi
            }
            is Pesan.Tunggu -> ditunggu = p.siapa
            Pesan.Lanjut -> ditunggu = emptyList()
            Pesan.MintaPotret -> mintaPotret = true
            // Dunia yang sedang dimuat pun tidak dipakai lagi.
            Pesan.Selisih, Pesan.Keluar -> { siap = false; pesanan++ }
            else -> Unit
        }
    }

    private fun pesan(m: Pesan.Mulai, potret: ByteArray?) {
        val nomor = ++pesanan
        buat(m, potret) { baru ->
            if (nomor == pesanan) { dunia = baru; siap = true; kabarkanUsai(baru) }
        }
    }

    /**
     * Majukan permainan sebanyak [detik] waktu nyata, sejauh gilirannya sudah datang. [sesudah]
     * dipanggil tiap selesai satu langkah, mis. untuk membunyikan kejadiannya. Mengembalikan banyak langkah.
     */
    fun majukan(detik: Float, sesudah: () -> Unit = {}): Int {
        val m = mulai ?: return 0
        val d = dunia?.takeIf { siap } ?: return 0
        sepi = if (diterima > n || ditunggu.isNotEmpty()) 0f else sepi + detik
        val awal = jam()
        // Di HP yang lambat menggambar, jatah tetap per bingkai terlalu kecil untuk menyusul; jatahnya ikut lamanya bingkai.
        val anggaran = maxOf(ANGGARAN, (minOf(detik, BINGKAI_MAKS) * 0.5e9f).toLong())
        val tersedia = diterima - n - langkahKe.toFloat() / m.langkah
        var banyak = 0
        if (tersedia > KEJAR) {
            // Tertinggal jauh: secepat yang sanggup, asal layar masih sempat digambar.
            if (!mengejar) { mengejar = true; awalKejar = n }
            while (diterima - n > KEJAR_USAI && jam() - awal < anggaran) { selangkah(m, d); sesudah(); banyak++ }
            sisa = 0f
        } else {
            mengejar = false
            // Sedikit dipercepat atau diperlambat supaya cadangannya tetap, tanpa terlihat.
            sisa += minOf(detik, 0.25f) * (1f + ((tersedia - cadangan) * 0.08f).coerceIn(-0.12f, 0.35f))
            while (sisa >= DETIK_LANGKAH) {
                if (diterima <= n) {
                    // Giliran berikutnya belum datang.
                    sisa = 0f
                    if (!kehabisan && ditunggu.isEmpty()) { lancar = 0f; cadangan = minOf(CADANGAN_MAKS, cadangan + 0.5f) }
                    kehabisan = true
                    break
                }
                kehabisan = false
                sisa -= DETIK_LANGKAH
                selangkah(m, d)
                sesudah()
                banyak++
                if (jam() - awal > anggaran) { sisa = minOf(sisa, DETIK_LANGKAH * 3); break }
            }
            lancar += detik
            if (lancar > 20f) { lancar = 0f; cadangan = maxOf(CADANGAN_AWAL, cadangan - 0.5f) }
        }
        if (n != majuTerkirim && jam() - waktuMaju > SELANG_MAJU) {
            waktuMaju = jam()
            majuTerkirim = n
            pengirim.maju(n, m.sesi)
        }
        return banyak
    }

    private fun selangkah(m: Pesan.Mulai, d: Dunia) {
        if (langkahKe == 0) isi.remove(n + 1)?.let { g ->
            for ((pihak, bot) in g.kendali) d.kendali(pihak, bot)
            for ((pihak, perintah) in g.perintah) d.perintah(pihak, perintah)
        }
        d.langkah()
        // Tidak menunggu gilirannya habis: layar berhenti begitu ada pemenang, dan pemain lain menunggu kabar ini.
        kabarkanUsai(d)
        if (++langkahKe < m.langkah) return
        langkahKe = 0
        n++
        // Yang masih jauh di belakang tidak ikut dibandingkan.
        if (n % m.selangCap == 0 && diterima - n <= m.selangCap) pengirim.cap(n, m.sesi, d.cap())
        if (mintaPotret) {
            mintaPotret = false
            pengirim.potret(n, m.sesi, d.potret())
        }
    }

    private fun kabarkanUsai(d: Dunia) {
        val pemenang = d.pemenang ?: return
        if (usai) return
        usai = true
        pengirim.usai(pemenang)
    }

    companion object {
        const val DETIK_LANGKAH = 1f / 60
        private const val SEPI_MAKS = 1.5f
        private const val CADANGAN_AWAL = 1f
        private const val CADANGAN_MAKS = 5f
        private const val KEJAR = 15
        private const val KEJAR_USAI = 2
        /** Waktu paling lama untuk menghitung di dalam satu bingkai layar. */
        private const val ANGGARAN = 25_000_000L
        /** Bingkai yang lebih lama dari ini (detik) dianggap jeda, bukan HP lambat. */
        private const val BINGKAI_MAKS = 1f
        private const val SELANG_MAJU = 250_000_000L
    }
}
