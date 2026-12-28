package id.aon.game

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import id.aon.inti.jaringan.Obrolan
import id.aon.inti.jaringan.Ucapan

/** Jendela obrolan room, sama sebelum dan selama bermain. Permainannya tetap berjalan di belakangnya. */
class PanelObrolan(private val layar: Activity, private val bersama: Bersama, private val ditutup: () -> Unit) {
    private val panel = Panel(layar, "Obrolan")
    private val isian: EditText = panel.isian("Tulis pesan", "", Obrolan.PANJANG, EditorInfo.IME_ACTION_SEND) { kirim(it.text.toString()) }

    fun tampilkan() {
        panel.kaki.orientation = LinearLayout.VERTICAL
        panel.kaki.setPadding(panel.px(12), panel.px(6), panel.px(12), panel.px(12))
        val cepat = LinearLayout(layar)
        for (t in Obrolan.CEPAT) panel.kecil(cepat, t, lebar = 0) { bersama.server?.ucapkan(t) }
        val geser = HorizontalScrollView(layar).apply {
            isHorizontalScrollBarEnabled = false
            addView(cepat)
        }
        panel.kaki.addView(geser, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        val tulis = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
        tulis.addView(isian, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        panel.kecil(tulis, "Kirim", 72, utama = true) { kirim(isian.text.toString()) }
        panel.kecil(tulis, "Tutup", 72) { panel.tutup() }
        panel.kaki.addView(tulis, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = panel.px(8) })
        panel.dialog.setOnDismissListener {
            bersama.obrolanDibaca()
            ditutup()
        }
        segarkan()
        // Di dalam permainan jendelanya pendek dan tidak menggelapkan layar, supaya kotanya tetap terlihat.
        val bermain = bersama.ruang?.bermain == true
        panel.tampilUntukMengetik(lebarMaks = 520, tinggi = if (bermain) 360 else 640) { pendek ->
            // Saat mengetik dengan HP mendatar, sisa tingginya dipakai untuk pesannya.
            val tampak = if (pendek) View.GONE else View.VISIBLE
            panel.judul.visibility = tampak
            geser.visibility = tampak
            gulirKeBawah()
        }
        if (bermain) panel.dialog.window?.setDimAmount(0.15f)
    }

    fun tutup() = panel.tutup()

    private fun kirim(isi: String) {
        if (isi.isBlank()) return
        if (!bersama.tersambung) { panel.judul.text = "Obrolan (terputus)"; return }
        bersama.server?.ucapkan(isi)
        isian.setText("")
    }

    /** Tampilkan ucapan terbaru; semuanya dianggap sudah dibaca. */
    fun segarkan() {
        panel.judul.text = if (bersama.tersambung) "Obrolan" else "Obrolan (terputus)"
        panel.isi.removeAllViews()
        if (bersama.obrolan.isi.isEmpty()) panel.isi.addView(panel.teks("Belum ada pesan.", 13f, Gaya.REDUP).apply {
            gravity = Gravity.CENTER
            setPadding(0, panel.px(24), 0, 0)
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        var tadi: Ucapan? = null
        for (u in bersama.obrolan.isi) {
            tambah(u, berturut = tadi?.dari == u.dari && !u.kabar)
            tadi = u
        }
        bersama.obrolanDibaca()
        gulirKeBawah()
    }

    private fun gulirKeBawah() = panel.gulir.post { panel.gulir.scrollTo(0, panel.isi.height) }

    private fun tambah(u: Ucapan, berturut: Boolean) {
        val px = panel::px
        if (u.kabar) {
            panel.isi.addView(panel.teks(u.isi, 12f, Gaya.REDUP).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(8) })
            return
        }
        val saya = u.dari == bersama.ruang?.saya
        val balon = LinearLayout(layar).apply {
            orientation = LinearLayout.VERTICAL
            background = panel.latar(if (saya) SAYA else LAIN, 12)
            setPadding(px(11), px(6), px(11), px(7))
        }
        if (!berturut) {
            val kepala = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
            if (u.kerajaan.isNotEmpty()) kepala.addView(panel.bulatan(RupaKerajaan.dari(u.kerajaan).warna), LinearLayout.LayoutParams(px(10), px(10)).apply { marginEnd = px(6) })
            kepala.addView(panel.teks((if (saya) "Kamu" else u.nama) + if (u.penonton) " · penonton" else "", 12f, Gaya.EMAS).apply { typeface = Typeface.DEFAULT_BOLD })
            balon.addView(kepala)
        }
        balon.addView(panel.teks(u.isi, 14.5f))
        panel.isi.addView(balon, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            gravity = if (saya) Gravity.END else Gravity.START
            topMargin = px(if (berturut) 3 else 8)
            if (saya) marginStart = px(44) else marginEnd = px(44)
        })
    }

    private companion object {
        val SAYA = Color.rgb(92, 52, 34)
        val LAIN = Color.rgb(58, 44, 32)
    }
}

/** Balon percakapan bergaya game, untuk tombol obrolan. */
class IkonObrolan(konteks: Context) : View(konteks) {
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c: Canvas) = gambar(c, cat, width / 2f, height / 2f, width / 24f, Gaya.EMAS)

    companion object {
        private val ekor = Path()
        private val badan = RectF()

        /** Selebar 20 [u], berpusat di (x, y). */
        fun gambar(c: Canvas, cat: Paint, x: Float, y: Float, u: Float, warna: Int) {
            cat.style = Paint.Style.FILL
            cat.color = warna
            badan.set(x - 10 * u, y - 8 * u, x + 10 * u, y + 5 * u)
            c.drawRoundRect(badan, 5 * u, 5 * u, cat)
            ekor.rewind()
            ekor.moveTo(x - 6 * u, y + 4 * u)
            ekor.lineTo(x - 6 * u, y + 10 * u)
            ekor.lineTo(x + u, y + 4 * u)
            ekor.close()
            c.drawPath(ekor, cat)
            cat.color = Gaya.DASAR
            for (i in -1..1) c.drawCircle(x + i * 4.5f * u, y - 1.5f * u, 1.5f * u, cat)
        }
    }
}
