package id.aon.game

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import id.aon.inti.Bab
import id.aon.inti.Butir
import id.aon.inti.Panduan

/**
 * Layar "Cara bermain": daftar bab, lalu isi bab dengan tombol sebelumnya dan berikutnya.
 * Isinya seluruhnya dari [Panduan]; di sini hanya tampilannya. [kerajaan] menentukan rupa gambarnya.
 */
class PanelPanduan(private val layar: Activity, kerajaan: String, private val ditutup: () -> Unit = {}) {
    private val dp = layar.resources.displayMetrics.density
    private fun px(n: Int) = (n * dp).toInt()

    private val panel = Panel(layar, JUDUL)
    private val cuplikan = Cuplikan(layar.assets, kerajaan)
    private val petunjuk = PilihanPetunjuk(layar)
    /** Nomor bab yang sedang dibaca; -1 = daftar isi. */
    private var dibaca = -1

    fun tampilkan() {
        daftarIsi()
        panel.dialog.setOnCancelListener { ditutup() }
        // Tombol kembali di dalam bab membawa ke daftar isi dulu.
        panel.dialog.setOnKeyListener { _, kode, e ->
            if (kode != KeyEvent.KEYCODE_BACK || dibaca < 0) return@setOnKeyListener false
            if (e.action == KeyEvent.ACTION_UP) daftarIsi()
            true
        }
        panel.tampil(lebarMaks = 520, penuh = true)
    }

    private fun ganti(bab: Int, judul: String) {
        dibaca = bab
        panel.judul.text = judul
        panel.isi.removeAllViews()
        panel.kaki.removeAllViews()
        panel.gulir.scrollTo(0, 0)
    }

    private fun daftarIsi() {
        ganti(-1, JUDUL)
        panel.isi.addView(CheckBox(layar).apply {
            text = "Tampilkan petunjuk saat bermain"
            setTextColor(Gaya.TEKS)
            buttonTintList = ColorStateList.valueOf(Gaya.EMAS)
            isChecked = petunjuk.nyala
            setOnCheckedChangeListener { _, v -> petunjuk.nyala = v }
        })
        Panduan.bab.forEachIndexed { i, b ->
            panel.tombol("", utama = i == 0) { buka(i) }.apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setPadding(px(14), px(7), px(14), px(7))
                text = SpannableString("${b.judul}\n${b.ringkas}").apply {
                    val awal = b.judul.length
                    setSpan(RelativeSizeSpan(0.82f), awal, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(ForegroundColorSpan(if (i == 0) Gaya.TEKS else Gaya.REDUP), awal, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        kaki("Tutup" to {
            panel.tutup()
            ditutup()
        })
    }

    private fun buka(i: Int) {
        val b: Bab = Panduan.bab[i]
        ganti(i, b.judul)
        b.butir.forEach(::tambah)
        kaki(
            "‹ Sebelumnya" to { if (i > 0) buka(i - 1) else daftarIsi() },
            "Daftar isi" to { daftarIsi() },
            if (i < Panduan.bab.lastIndex) "Berikutnya ›" to { buka(i + 1) } else "Selesai" to { daftarIsi() },
        )
    }

    /** Deret tombol yang tetap di bawah; yang terakhir ditonjolkan. */
    private fun kaki(vararg tombol: Pair<String, () -> Unit>) {
        for ((i, t) in tombol.withIndex()) panel.tombol(t.first, utama = i == tombol.lastIndex, wadah = panel.kaki, aksi = t.second).apply {
            setPadding(px(4), 0, px(4), 0)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(if (i > 0) px(7) else 0, px(10), 0, px(14))
            }
        }
    }

    /** Gambar di kiri, judul dan kalimatnya di kanan. */
    private fun tambah(b: Butir) {
        val baris = LinearLayout(layar).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(8), 0, px(8))
        }
        b.contoh?.let(cuplikan::ambil)?.let { g ->
            baris.addView(
                ImageView(layar).apply {
                    setImageBitmap(g)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                LinearLayout.LayoutParams(px(52), px(52)).apply { marginEnd = px(12) },
            )
        }
        val tulisan = LinearLayout(layar).apply { orientation = LinearLayout.VERTICAL }
        tulisan.addView(panel.teks(b.judul, 15f, Gaya.EMAS).apply { typeface = Typeface.DEFAULT_BOLD })
        for (kalimat in b.isi) tulisan.addView(panel.teks(kalimat, 14f).apply {
            setLineSpacing(0f, 1.12f)
            setPadding(if (kalimat.startsWith("•")) px(6) else 0, px(3), 0, 0)
        })
        baris.addView(tulisan, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        panel.isi.addView(baris)
    }

    private companion object {
        const val JUDUL = "Cara bermain"
    }
}
