package id.aon.game

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.os.Build
import id.aon.inti.Sumatera

class MainActivity : Activity() {
    private lateinit var nusantara: TampilanPeta
    private var wilayah: TampilanWilayah? = null
    private var diWilayah = false
    // Sprite dimuat sekali saja, juga saat memulai permainan baru.
    private val gambar by lazy { Gambar(assets) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pakaiRefreshTertinggi()
        nusantara = TampilanPeta(this, { bukaWilayah() }, { Pengaturan(this) { wilayah?.permainan }.tampilkan() })
        savedInstanceState?.getFloatArray("kamera")?.let { nusantara.pulihkan(it) }
        savedInstanceState?.getFloatArray("wilayah")?.let { data ->
            wilayah = buatWilayah(savedInstanceState.getInt("pilihan")).also { it.pulihkan(data) }
        }
        if (savedInstanceState?.getBoolean("diWilayah") == true) bukaWilayah() else bukaNusantara()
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

    private fun buatWilayah(pilihan: Int) =
        TampilanWilayah(this, gambar, pilihan, keluar = { bukaNusantara() }, mainLagi = { pilihKerajaan() })

    // Layar wilayah disimpan, sehingga permainan tidak hilang saat kembali ke peta.
    private fun bukaWilayah() {
        val layar = wilayah ?: return pilihKerajaan()
        diWilayah = true
        setContentView(layar)
    }

    /** Mulai permainan baru dengan kerajaan pilihan; kerajaan lainnya dimainkan komputer. */
    private fun pilihKerajaan() {
        val nama = Sumatera.buat().kerajaan.map { it.nama }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Pilih kerajaan")
            .setItems(nama) { _, i ->
                wilayah = buatWilayah(i)
                bukaWilayah()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun bukaNusantara() {
        diWilayah = false
        setContentView(nusantara)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (diWilayah) bukaNusantara() else super.onBackPressed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putFloatArray("kamera", nusantara.simpan())
        wilayah?.let {
            outState.putFloatArray("wilayah", it.simpan())
            outState.putInt("pilihan", it.permainan.pilihan)
        }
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
}
