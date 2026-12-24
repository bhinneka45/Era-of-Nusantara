package id.aon.game

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.ScrollView
import android.os.Build
import id.aon.inti.Kesulitan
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
        nusantara = TampilanPeta(this, { lanjutkan() }, { pilihKerajaan() }) {
            Pengaturan(this, suara) { muatWilayah()?.permainan }.tampilkan()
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
        val isi = arrayOf(
            "Lanjutkan", "Simpan permainan", "Permainan baru", "Simpan dan keluar ke peta",
            "Audio",
        )
        AlertDialog.Builder(this)
            .setTitle("Permainan dijeda")
            .setItems(isi) { _, i ->
                when (i) {
                    0 -> layar.dijeda = false
                    1 -> {
                        layar.beriTahu(if (simpanGame()) "Permainan disimpan" else "Gagal menyimpan")
                        layar.dijeda = false
                    }
                    2 -> pilihKerajaan()
                    3 -> {
                        simpanGame()
                        bukaNusantara()
                    }
                    4 -> bukaAudio()
                }
            }
            .setOnCancelListener { layar.dijeda = false }
            .show()
    }

    private fun bukaAudio() {
        val tepi = (20 * resources.displayMetrics.density).toInt()
        val isi = panelAudio(this, suara).apply { setPadding(tepi, tepi / 2, tepi, 0) }
        AlertDialog.Builder(this)
            .setTitle("Audio")
            .setView(ScrollView(this).apply { addView(isi) })
            .setPositiveButton("Selesai") { _, _ -> bukaMenu() }
            .setOnCancelListener { bukaMenu() }
            .show()
    }

    /** Mulai permainan baru dengan kerajaan pilihan; kerajaan lainnya dimainkan komputer. */
    private fun pilihKerajaan() {
        val nama = Sumatera.buat().kerajaan.map { it.nama }.toTypedArray()
        val adaLama = judulLanjutan() != null
        AlertDialog.Builder(this)
            .setTitle(if (adaLama) "Kerajaan baru (simpanan lama diganti)" else "Pilih kerajaan")
            .setItems(nama) { _, i -> pilihKesulitan(i) }
            .setNegativeButton("Batal") { _, _ -> wilayah?.dijeda = false }
            .setOnCancelListener { wilayah?.dijeda = false }
            .show()
    }

    private fun pilihKesulitan(pilihan: Int) {
        val tingkat = arrayOf(Kesulitan.MUDAH, Kesulitan.SEDANG, Kesulitan.SULIT)
        val isi = tingkat.map { "${it.nama} (serangan pertama setelah ${(it.seranganPertama / 60).toInt()} menit)" }
        AlertDialog.Builder(this)
            .setTitle("Tingkat kesulitan")
            .setItems(isi.toTypedArray()) { _, i ->
                simpanan.hapus()
                bukaWilayah(buatWilayah(pilihan, tingkat[i]).also { wilayah = it })
            }
            .setNegativeButton("Batal") { _, _ -> wilayah?.dijeda = false }
            .setOnCancelListener { wilayah?.dijeda = false }
            .show()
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
