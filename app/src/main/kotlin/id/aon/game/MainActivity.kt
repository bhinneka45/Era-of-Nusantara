package id.aon.game

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.os.Build
import id.aon.inti.Kesulitan
import id.aon.inti.Panduan
import id.aon.inti.Sumatera

class MainActivity : Activity() {
    private lateinit var nusantara: TampilanPeta
    private var wilayah: TampilanWilayah? = null
    private var diWilayah = false
    // Sprite dimuat sekali saja, juga saat memulai permainan baru.
    private val gambar by lazy { Gambar(assets) }
    private val simpanan by lazy { BerkasSimpan(this) }
    private val suara by lazy { Suara(this) }

    // Simpan berkala, berjaga bila aplikasi mati mendadak.
    private val berkala = Handler(Looper.getMainLooper())
    private val simpanBerkala: Runnable = Runnable {
        simpanGame()
        berkala.postDelayed(simpanBerkala, SELANG_SIMPAN)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pakaiRefreshTertinggi()
        nusantara = TampilanPeta(this, { lanjutkan() }, { pilihKerajaan() }, { bukaPanduan() }) {
            Pengaturan(this, suara, diAwal = true, { muatWilayah()?.permainan }).tampilkan()
        }
        savedInstanceState?.getFloatArray("kamera")?.let { nusantara.pulihkan(it) }
        if (savedInstanceState?.getBoolean("diWilayah") == true && muatWilayah() != null) lanjutkan() else bukaNusantara()
    }

    override fun onResume() {
        super.onResume()
        // Permainan yang sudah tamat tidak memutar musik lagi.
        suara.putarMusik(wilayah?.permainan?.takeIf { diWilayah && it.hasil == null }?.kerajaan?.nama)
        berkala.postDelayed(simpanBerkala, SELANG_SIMPAN)
    }

    override fun onPause() {
        berkala.removeCallbacks(simpanBerkala)
        suara.putarMusik(null)
        simpanGame()
        super.onPause()
    }

    /** Minta refresh rate tertinggi layar (mis. 120 Hz), pada resolusi yang sama. */
    @Suppress("DEPRECATION")
    private fun pakaiRefreshTertinggi() {
        val layar = windowManager.defaultDisplay
        val kini = layar.mode
        val terbaik = layar.supportedModes
            .filter { it.physicalWidth == kini.physicalWidth && it.physicalHeight == kini.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = terbaik.modeId }
    }

    private fun buatWilayah(pilihan: Int, kesulitan: Kesulitan) = TampilanWilayah(
        this, gambar, suara, pilihan, kesulitan,
        menu = { bukaMenu() }, keluar = { bukaNusantara() }, mainLagi = { pilihKerajaan() },
    )

    /** Permainan yang sedang ada di memori, atau dimuat dari simpanan; null bila belum pernah main. */
    private fun muatWilayah(): TampilanWilayah? {
        wilayah?.let { return it }
        val isi = simpanan.baca() ?: return null
        return buatWilayah(isi.pilihan, isi.kesulitan).also {
            it.pulihkan(isi.kamera + isi.data)
            wilayah = it
        }
    }

    /** Permainan yang belum berjalan tidak disimpan; yang sudah tamat dibuang simpanannya. */
    private fun simpanGame(): Boolean {
        val layar = wilayah ?: return false
        if (layar.permainan.hasil != null) {
            simpanan.hapus()
            return false
        }
        if (layar.permainan.waktu == 0f) return false
        val data = layar.simpan()
        return simpanan.tulis(data.copyOfRange(0, 3), data.copyOfRange(3, data.size))
    }

    override fun onDestroy() {
        suara.lepas()
        super.onDestroy()
    }

    private fun lanjutkan() {
        val layar = muatWilayah()?.takeIf { it.permainan.hasil == null } ?: return pilihKerajaan()
        bukaWilayah(layar)
    }

    // Layar wilayah tetap di memori, sehingga permainan tidak hilang saat kembali ke peta.
    private fun bukaWilayah(layar: TampilanWilayah) {
        diWilayah = true
        layar.dijeda = false
        setContentView(layar)
        suara.putarMusik(layar.permainan.kerajaan.nama)
    }

    /** Menu jeda: permainan berhenti selama menu terbuka. */
    private fun bukaMenu() {
        val layar = wilayah ?: return
        layar.dijeda = true
        val panel = Panel(this, "Permainan dijeda")
        fun pilihan(judul: String, utama: Boolean = false, aksi: () -> Unit) =
            panel.tombol(judul, utama) {
                panel.tutup()
                aksi()
            }
        pilihan("Lanjutkan", utama = true) { layar.dijeda = false }
        pilihan("Simpan permainan") {
            layar.beriTahu(if (simpanGame()) "Permainan disimpan" else "Gagal menyimpan")
            layar.dijeda = false
        }
        pilihan("Cara bermain") { bukaPanduan { bukaMenu() } }
        pilihan("Pengaturan") {
            Pengaturan(this, suara, diAwal = false, { layar.permainan }, ditutup = { bukaMenu() }).tampilkan()
        }
        pilihan("Permainan baru") { pilihKerajaan() }
        pilihan("Simpan dan keluar ke peta") {
            simpanGame()
            bukaNusantara()
        }
        panel.dialog.setOnCancelListener { layar.dijeda = false }
        panel.tampil()
    }

    /** Panduan bergambar kerajaan yang sedang dimainkan. */
    private fun bukaPanduan(ditutup: () -> Unit = {}) =
        PanelPanduan(this, (wilayah?.permainan?.kerajaan ?: Sumatera.KERAJAAN[0]).nama, ditutup).tampilkan()

    /** Mulai permainan baru dengan kerajaan pilihan; kerajaan lainnya dimainkan komputer. */
    private fun pilihKerajaan() {
        val nama = Sumatera.buat().kerajaan.map { it.nama }
        val adaLama = judulLanjutan() != null
        val panel = Panel(this, "Pilih kerajaan")
        if (adaLama) panel.isi.addView(panel.teks("Permainan yang tersimpan akan diganti.", 12f, Gaya.REDUP))
        nama.forEachIndexed { i, n ->
            panel.tombol(n) {
                panel.tutup()
                pilihKesulitan(i)
            }
        }
        pasangBatal(panel)
    }

    private fun pasangBatal(panel: Panel) {
        panel.tombol("Batal", utama = true) {
            panel.tutup()
            wilayah?.dijeda = false
        }
        panel.dialog.setOnCancelListener { wilayah?.dijeda = false }
        panel.tampil()
    }

    private fun pilihKesulitan(pilihan: Int) {
        val panel = Panel(this, "Tingkat kesulitan")
        panel.isi.addView(panel.teks(Panduan.SARAN_PEMULA, 12f, Gaya.REDUP))
        for (tingkat in Kesulitan.values().sortedByDescending { it.tanpaMusuh }) {
            val ket = if (tingkat.tanpaMusuh) "tanpa musuh, bebas membangun"
            else "serangan pertama setelah ${(tingkat.seranganPertama / 60).toInt()} menit"
            panel.tombol("${tingkat.nama} · $ket") {
                panel.tutup()
                simpanan.hapus()
                bukaWilayah(buatWilayah(pilihan, tingkat).also { wilayah = it })
            }
        }
        pasangBatal(panel)
    }

    /** Keterangan permainan yang bisa dilanjutkan, atau null. */
    private fun judulLanjutan(): String? {
        val layar = wilayah
        if (layar != null) {
            val p = layar.permainan
            return if (p.hasil == null && p.waktu > 0f) keterangan(p.kerajaan.nama, p.kesulitan, p.waktu) else null
        }
        val isi = simpanan.baca() ?: return null
        return keterangan(Sumatera.buat().kerajaan[isi.pilihan].nama, isi.kesulitan, isi.waktu)
    }

    private fun keterangan(kerajaan: String, kesulitan: Kesulitan, detik: Float) =
        "$kerajaan, ${kesulitan.nama}, ${(detik / 60).toInt()} menit"

    private fun bukaNusantara() {
        diWilayah = false
        suara.putarMusik(null)
        nusantara.lanjutan = judulLanjutan()
        setContentView(nusantara)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (diWilayah) bukaMenu() else super.onBackPressed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putFloatArray("kamera", nusantara.simpan())
        outState.putBoolean("diWilayah", diWilayah)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                it.hide(WindowInsets.Type.systemBars())
            }
        }
    }

    private companion object {
        const val SELANG_SIMPAN = 60_000L
    }
}
