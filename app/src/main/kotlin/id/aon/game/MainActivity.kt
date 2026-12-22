package id.aon.game

import android.app.Activity
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.os.Build

class MainActivity : Activity() {
    private lateinit var nusantara: TampilanPeta
    private var wilayah: TampilanWilayah? = null
    private var diWilayah = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nusantara = TampilanPeta(this, { bukaWilayah() }, { Pengaturan(this).tampilkan() })
        savedInstanceState?.getFloatArray("kamera")?.let { nusantara.pulihkan(it) }
        savedInstanceState?.getFloatArray("wilayah")?.let { data ->
            wilayah = TampilanWilayah(this) { bukaNusantara() }.also { it.pulihkan(data) }
        }
        if (savedInstanceState?.getBoolean("diWilayah") == true) bukaWilayah() else bukaNusantara()
    }

    // Layar wilayah disimpan, sehingga permainan tidak hilang saat kembali ke peta.
    private fun bukaWilayah() {
        val layar = wilayah ?: TampilanWilayah(this) { bukaNusantara() }.also { wilayah = it }
        diWilayah = true
        setContentView(layar)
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
        wilayah?.let { outState.putFloatArray("wilayah", it.simpan()) }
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
