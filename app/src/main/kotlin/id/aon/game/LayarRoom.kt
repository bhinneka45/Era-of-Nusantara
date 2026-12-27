package id.aon.game

import android.app.Activity
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast

/**
 * Layar multiplayer sebelum bermain. Isinya berganti sendiri menurut keadaan: mengisi nama, daftar room
 * ([HalamanDaftar]), lalu isi room yang diikuti ([HalamanRoom]).
 */
class LayarRoom(
    private val layar: Activity,
    private val bersama: Bersama,
    /** Kerajaan yang terakhir dimainkan; langsung dipilihkan di room baru. */
    private val kerajaan: String,
    private val versi: Int,
    private val obrolan: () -> Unit,
    private val kembali: () -> Unit,
) : FrameLayout(layar) {
    private var halaman: LayarBersiap? = null

    init { setBackgroundColor(Gaya.DASAR) }

    /** Tampilkan keadaan terbaru. */
    fun susun() {
        val r = bersama.ruang
        if (r?.aku != null) {
            val h = halaman as? HalamanRoom ?: ganti(HalamanRoom(layar, bersama, r.kursiku?.kerajaan ?: kerajaan, obrolan) { tanyaKeluar() })
            h.segarkan()
        } else {
            val h = halaman as? HalamanDaftar ?: ganti(HalamanDaftar(layar, bersama, kerajaan, versi, ::kabar, kembali))
            h.segarkan()
        }
    }

    private fun <T : LayarBersiap> ganti(baru: T): T {
        removeAllViews()
        addView(baru, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        halaman = baru
        requestApplyInsets()
        return baru
    }

    /** Ucapan baru; hanya baris obrolannya yang berubah. */
    fun obrolanBerubah() { (halaman as? HalamanRoom)?.segarkanObrolan() }

    fun kabar(pesan: String) = Toast.makeText(layar, pesan, Toast.LENGTH_LONG).show()

    /** Tombol kembali HP. */
    fun mundur() = if (bersama.ruang != null) tanyaKeluar() else kembali()

    private fun tanyaKeluar() {
        val panel = Panel(layar, "Keluar dari room?")
        if (bersama.ruang?.akuTuan == true && (bersama.ruang?.orang?.size ?: 0) > 1) {
            panel.isi.addView(panel.teks("Pemilik room akan digantikan orang lain di room ini."))
        }
        panel.tombol("Keluar room", utama = true) {
            bersama.keluarRoom()
            panel.tutup()
        }
        panel.tombol("Tetap di sini") { panel.tutup() }
        panel.tampil()
    }
}

/** Sembunyikan papan ketik yang sedang dipakai [isian]. */
fun tutupPapanKetik(isian: EditText) {
    (isian.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(isian.windowToken, 0)
}
