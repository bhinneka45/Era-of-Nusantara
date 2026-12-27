package id.aon.game

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.os.Build
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kendali
import id.aon.inti.Susunan

class MainActivity : Activity() {
    private lateinit var nusantara: TampilanPeta
    private var wilayah: TampilanWilayah? = null
    private var persiapan: LayarPersiapan? = null
    private enum class Tampak { NUSANTARA, PERSIAPAN, WILAYAH }
    private var tampak = Tampak.NUSANTARA
    private val diWilayah get() = tampak == Tampak.WILAYAH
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
        nusantara = TampilanPeta(this, { lanjutkan() }, { siapkan() }, { bukaPanduan() }) {
            Pengaturan(this, suara, diAwal = true, { muatWilayah()?.permainan }).tampilkan()
        }
        savedInstanceState?.getFloatArray("kamera")?.let { nusantara.pulihkan(it) }
        if (savedInstanceState?.getBoolean("diWilayah") == true && muatWilayah() != null) lanjutkan() else bukaNusantara()
    }

    override fun onResume() {
        super.onResume()
        // Permainan yang sudah tamat tidak memutar musik lagi.
        suara.putarMusik(wilayah?.takeIf { diWilayah && !it.tamat }?.let(::musik))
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

    private fun musik(layar: TampilanWilayah) = RupaKerajaan.dari(layar.permainan.kerajaan.kode).rumpun

    private fun buatWilayah(susunan: Susunan) = TampilanWilayah(
        this, gambar, suara, susunan,
        menu = { bukaMenu() }, keluar = { bukaNusantara() }, mainLagi = { siapkan() },
    )

    /** Permainan yang sedang ada di memori, atau dimuat dari simpanan; null bila belum pernah main. */
    private fun muatWilayah(): TampilanWilayah? {
        wilayah?.let { return it }
        val isi = simpanan.baca() ?: return null
        return buatWilayah(isi.susunan).takeIf { it.pulihkan(isi) }.also { wilayah = it }
    }

    /** Permainan yang belum berjalan tidak disimpan; yang sudah tamat dibuang simpanannya. */
    private fun simpanGame(): Boolean {
        val layar = wilayah ?: return false
        if (layar.tamat) {
            simpanan.hapus()
            return false
        }
        if (layar.permainan.waktu == 0f) return false
        return simpanan.tulis(layar.letakKamera, layar.permainan)
    }

    override fun onDestroy() {
        suara.lepas()
        super.onDestroy()
    }

    private fun lanjutkan() {
        val layar = muatWilayah()?.takeIf { !it.tamat } ?: return siapkan()
        bukaWilayah(layar)
    }

    // Layar wilayah tetap di memori, sehingga permainan tidak hilang saat kembali ke peta.
    private fun bukaWilayah(layar: TampilanWilayah) {
        tampak = Tampak.WILAYAH
        persiapan = null
        layar.dijeda = false
        setContentView(layar)
        suara.putarMusik(musik(layar))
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
        pilihan("Permainan baru") { siapkan() }
        pilihan("Simpan dan keluar ke peta") {
            simpanGame()
            bukaNusantara()
        }
        panel.dialog.setOnCancelListener { layar.dijeda = false }
        panel.tampil()
    }

    /** Panduan bergambar kerajaan yang sedang dimainkan. */
    private fun bukaPanduan(ditutup: () -> Unit = {}) =
        PanelPanduan(this, wilayah?.permainan?.kerajaan?.kode ?: "sriwijaya", ditutup).tampilkan()

    /** Layar sebelum bermain. Permainan yang sedang ada baru diganti sesudah tombol mulai ditekan. */
    private fun siapkan() {
        val dariWilayah = diWilayah && wilayah?.tamat == false
        simpanGame()
        suara.putarMusik(null)
        tampak = Tampak.PERSIAPAN
        persiapan = LayarPersiapan(
            this, adaLama = judulLanjutan() != null,
            mulai = { susunan ->
                simpanan.hapus()
                bukaWilayah(buatWilayah(susunan).also { wilayah = it })
            },
            bersama = { mainBersama() },
            kembali = { if (dariWilayah) lanjutkan() else bukaNusantara() },
        )
        setContentView(persiapan)
    }

    /** Bermain dengan pemain lain lewat internet. */
    private fun mainBersama() {
        val panel = Panel(this, "Main bersama")
        panel.isi.addView(panel.teks("Bermain dengan pemain lain lewat internet sedang disiapkan dan datang di pembaruan berikutnya. Untuk sekarang, lawannya komputer."))
        panel.tombol("Mengerti", utama = true) { panel.tutup() }
        panel.tampil()
    }

    /** Keterangan permainan yang bisa dilanjutkan, atau null. */
    private fun judulLanjutan(): String? {
        val layar = wilayah
        if (layar != null) {
            val p = layar.permainan
            return if (!layar.tamat && p.waktu > 0f) keterangan(p.susunan, p.waktu) else null
        }
        val isi = simpanan.baca() ?: return null
        return keterangan(isi.susunan, isi.waktu)
    }

    private fun keterangan(s: Susunan, detik: Float): String {
        val saya = s.peserta[s.saya.coerceAtLeast(0)]
        val lawan = s.peserta.filter { it !== saya }
        val siapa = when (lawan.size) {
            0 -> "tanpa lawan"
            1 -> "melawan ${DaftarKerajaan.nama(lawan[0].kerajaan)}" + if (lawan[0].kendali == Kendali.KOMPUTER) " (${lawan[0].kesulitan.nama})" else ""
            else -> "melawan ${lawan.size} kerajaan"
        }
        return "${DaftarKerajaan.nama(saya.kerajaan)} $siapa, ${(detik / 60).toInt()} menit"
    }

    private fun bukaNusantara() {
        tampak = Tampak.NUSANTARA
        persiapan = null
        suara.putarMusik(null)
        nusantara.lanjutan = judulLanjutan()
        setContentView(nusantara)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        when (tampak) {
            Tampak.WILAYAH -> if (wilayah?.tutupPeta() != true) bukaMenu()
            Tampak.PERSIAPAN -> persiapan?.kembali?.invoke()
            Tampak.NUSANTARA -> super.onBackPressed()
        }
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
