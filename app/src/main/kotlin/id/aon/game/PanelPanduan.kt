package id.aon.game

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Space
import android.widget.TextView
import id.aon.inti.Bab
import id.aon.inti.Butir
import id.aon.inti.Contoh
import id.aon.inti.Kelompok
import id.aon.inti.Panduan

/**
 * Layar "Cara bermain": daftar bab berupa kartu bergambar yang dikelompokkan, lalu isi bab di lembar lontar.
 * Di layar lebar ada daftar bab di samping. Isinya seluruhnya dari [Panduan]; di sini hanya tampilannya.
 * [kerajaan] = kode kerajaan yang rupanya dipakai untuk gambarnya.
 */
class PanelPanduan(private val layar: Activity, kerajaan: String, private val ditutup: () -> Unit = {}) : Perabot(layar) {
    private val cuplikan = Cuplikan(layar.assets, kerajaan)
    private val petunjuk = PilihanPetunjuk(layar)
    private val huruf = Hiasan.huruf(layar)
    /** Nomor bab yang sedang dibaca; -1 = daftar isi. */
    private var dibaca = -1
    private val dialog = Dialog(layar)

    private val badan = FrameLayout(layar)
    private val akar: LinearLayout = object : LinearLayout(layar) {
        // HP diputar selagi panduan terbuka: ukur dan susun ulang.
        override fun onConfigurationChanged(baru: Configuration?) {
            super.onConfigurationChanged(baru)
            post {
                aturUkuran()
                if (dibaca < 0) daftarIsi() else buka(dibaca)
            }
        }
    }

    /** Lebar jendela panduan dalam dp. */
    private val lebarJendela get() = (layar.resources.displayMetrics.widthPixels / dp).toInt() - 2 * TEPI
    private val lebar get() = lebarJendela >= LEBAR_DUA_SISI
    /** Layar pendek (HP mendatar): judul dan gambar diperkecil supaya bacaannya lega. */
    private val pendek get() = layar.resources.displayMetrics.heightPixels / dp < 500

    fun tampilkan() {
        akar.orientation = LinearLayout.VERTICAL
        akar.background = Hiasan.papan(layar, sudut = 14f, ukir = 28f)
        akar.addView(badan, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(akar)
        daftarIsi()
        dialog.setOnCancelListener { ditutup() }
        // Tombol kembali di dalam bab membawa ke daftar isi dulu.
        dialog.setOnKeyListener { _, kode, e ->
            if (kode != KeyEvent.KEYCODE_BACK || dibaca < 0) return@setOnKeyListener false
            if (e.action == KeyEvent.ACTION_UP) daftarIsi()
            true
        }
        dialog.show()
        aturUkuran()
    }

    private fun aturUkuran() {
        val ukuran = layar.resources.displayMetrics
        akar.setPadding(px(7), px(if (pendek) 3 else 6), px(7), px(if (pendek) 8 else 12))
        if (akar.childCount > 1) akar.removeViewAt(0)
        akar.addView(kepala(), 0, penuh())
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ukuran.widthPixels - px(2 * TEPI), ukuran.heightPixels - px(2 * TEPI))
        }
    }

    private fun tutup() {
        dialog.dismiss()
        ditutup()
    }

    private fun penuh() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun tegak() = LinearLayout(layar).apply { orientation = LinearLayout.VERTICAL }
    private fun datar() = LinearLayout(layar).apply { orientation = LinearLayout.HORIZONTAL }

    /**
     * Tempat kosong di ujung deret. Tingginya harus MATCH_PARENT seperti kartunya: bila tidak,
     * LinearLayout mengukur tinggi deret hanya dari tempat kosong itu dan kartunya hilang.
     */
    private fun isiKosong(deret: LinearLayout, n: Int, tepi: Int) = repeat(n) {
        deret.addView(Space(layar), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(px(tepi), 0, px(tepi), 0) })
    }

    private fun judulHias(tulisan: String, ukuran: Float, warna: Int = Gaya.EMAS) = teks(tulisan, ukuran, warna).apply { typeface = huruf }

    /** Judul di atas: gunungan, tulisan, dan tombol tutup, di atas deret tumpal. */
    private fun kepala(): View {
        val garis = object : Hiasan.Gambaran() {
            override fun gambar(c: Canvas, r: android.graphics.RectF) {
                val y = r.bottom - 10 * dp
                Hiasan.tumpal(c, cat, r.left + 10 * dp, r.right - 10 * dp, y, 14 * dp, 9 * dp)
                cat.shader = null
                cat.color = Gaya.EMAS
                c.drawRect(r.left + 6 * dp, y - 2 * dp, r.right - 6 * dp, y, cat)
            }
        }
        val tengah = datar().apply {
            gravity = Gravity.CENTER
            addView(View(layar).apply { background = Hiasan.gunungan(layar) }, LinearLayout.LayoutParams(px(24), px(32)).apply { marginEnd = px(10) })
            addView(judulHias(JUDUL, 21f).apply { setShadowLayer(3 * dp, 0f, 2 * dp, Color.BLACK) })
        }
        return FrameLayout(layar).apply {
            background = garis
            setPadding(px(10), px(if (pendek) 3 else 8), px(10), px(if (pendek) 15 else 18))
            addView(tengah, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(if (pendek) 34 else 40)))
            addView(judulHias("✕", 17f, Gaya.TEKS).apply {
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                contentDescription = "Tutup"
                background = Hiasan.tombol(layar, Gaya.UTAMA, Gaya.EMAS, sudut = 19f)
                setOnClickListener { tutup() }
            }, FrameLayout.LayoutParams(px(if (pendek) 32 else 38), px(if (pendek) 32 else 38), Gravity.END or Gravity.CENTER_VERTICAL).apply { marginEnd = px(8) })
        }
    }

    // ---------- daftar isi ----------

    private fun daftarIsi() {
        dibaca = -1
        val isi = tegak().apply { setPadding(px(9), 0, px(9), px(14)) }
        val kolom = (lebarJendela / LEBAR_KARTU).coerceIn(2, 5)
        for (k in Kelompok.values()) {
            isi.addView(judulKelompok(k.nama), penuh().apply { topMargin = px(6) })
            val anggota = Panduan.bab.withIndex().filter { it.value.kelompok == k }
            for (baris in anggota.chunked(kolom)) {
                val deret = datar()
                for ((i, b) in baris) deret.addView(kartuBab(i, b), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(px(5), px(5), px(5), px(5)) })
                isiKosong(deret, kolom - baris.size, 5)
                isi.addView(deret, penuh())
            }
        }
        isi.addView(CheckBox(layar).apply {
            text = "Tampilkan petunjuk saat bermain"
            textSize = 13.5f
            setTextColor(Gaya.TEKS)
            buttonTintList = ColorStateList.valueOf(Gaya.EMAS)
            isChecked = petunjuk.nyala
            setOnCheckedChangeListener { _, v -> petunjuk.nyala = v }
            background = latar(Color.argb(150, 20, 12, 6), 9)
            setPadding(px(8), px(10), px(12), px(10))
        }, penuh().apply { setMargins(px(5), px(12), px(5), 0) })
        badan.removeAllViews()
        badan.addView(ScrollView(layar).apply { addView(isi) })
    }

    private fun judulKelompok(nama: String) = datar().apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(px(5), px(6), px(5), px(2))
        addView(pemisah(), LinearLayout.LayoutParams(0, px(14), 1f))
        addView(judulHias(nama, 14.5f).apply { setPadding(px(10), 0, px(10), 0) })
        addView(pemisah(), LinearLayout.LayoutParams(0, px(14), 1f))
    }

    private fun gambar(contoh: Contoh, tepi: Int) = ImageView(layar).apply {
        setImageBitmap(cuplikan.ambil(contoh))
        scaleType = ImageView.ScaleType.FIT_CENTER
        background = Hiasan.medali(layar)
        setPadding(px(tepi), px(tepi), px(tepi), px(tepi))
    }

    private fun kartuBab(i: Int, b: Bab) = tegak().apply {
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(px(8), px(if (pendek) 6 else 10), px(8), px(if (pendek) 6 else 10))
        background = Hiasan.tombol(layar, KARTU, if (i == 0) Gaya.EMAS else Gaya.BINGKAI, sudut = 12f)
        isClickable = true
        setOnClickListener { buka(i) }
        val sisi = px(if (pendek) 52 else 66)
        addView(gambar(b.sampul, if (pendek) 8 else 11), LinearLayout.LayoutParams(sisi, sisi))
        addView(judulHias(b.judul, 13.5f).apply {
            gravity = Gravity.CENTER
            setPadding(0, px(7), 0, px(3))
        }, penuh())
        addView(teks(b.ringkas, 11.5f, Gaya.REDUP).apply { gravity = Gravity.CENTER }, penuh())
        if (i == 0) addView(cap("Mulai di sini", Gaya.UTAMA), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(6) })
    }

    // ---------- isi bab ----------

    private fun buka(i: Int) {
        dibaca = i
        val b = Panduan.bab[i]
        val kolomBaca = tegak()
        kolomBaca.addView(halaman(i, b), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { setMargins(px(5), 0, px(5), 0) })
        kolomBaca.addView(kaki(i), penuh())
        badan.removeAllViews()
        if (!lebar) badan.addView(kolomBaca) else badan.addView(datar().apply {
            addView(samping(i), LinearLayout.LayoutParams(px(LEBAR_SAMPING), ViewGroup.LayoutParams.MATCH_PARENT))
            addView(kolomBaca, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        })
    }

    /** Daftar bab di sisi kiri layar lebar. */
    private fun samping(kini: Int): View {
        val daftar = tegak().apply { setPadding(px(6), 0, px(4), px(8)) }
        var dipilih: View? = null
        for ((i, b) in Panduan.bab.withIndex()) {
            if (i == 0 || Panduan.bab[i - 1].kelompok != b.kelompok) daftar.addView(judulHias(b.kelompok.nama, 12f).apply { setPadding(px(6), px(8), 0, px(3)) })
            val baris = teks(b.judul, 13f, if (i == kini) Color.WHITE else Gaya.TEKS).apply {
                setPadding(px(10), px(8), px(8), px(8))
                if (i == kini) {
                    typeface = Typeface.DEFAULT_BOLD
                    background = Hiasan.tombol(layar, Gaya.UTAMA, Gaya.EMAS, sudut = 8f)
                } else background = latar(Color.argb(110, 20, 12, 6), 8, Color.TRANSPARENT)
                setOnClickListener { buka(i) }
            }
            if (i == kini) dipilih = baris
            daftar.addView(baris, penuh().apply { topMargin = px(3) })
        }
        val gulir = ScrollView(layar).apply {
            addView(daftar)
            post { dipilih?.let { scrollTo(0, maxOf(0, it.top - height / 3)) } }
        }
        // Menjauh dari ukiran di sudut kiri bawah.
        return FrameLayout(layar).apply {
            setPadding(px(2), 0, 0, px(8))
            addView(gulir)
        }
    }

    private fun halaman(i: Int, b: Bab): View {
        val isi = tegak().apply { setPadding(px(10), px(10), px(10), px(12)) }
        val kepalaBab = datar().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(2), px(if (pendek) 0 else 4), px(2), 0)
            val sisi = px(if (pendek) 52 else 70)
            addView(gambar(b.sampul, if (pendek) 8 else 11), LinearLayout.LayoutParams(sisi, sisi).apply { marginEnd = px(12) })
            addView(tegak().apply {
                addView(teks("${b.kelompok.nama} · bab ${i + 1} dari ${Panduan.bab.size}", 11f, Gaya.TINTA_REDUP))
                addView(judulHias(b.judul, 19f, Gaya.TINTA_BATA))
                addView(teks(b.ringkas, 13f, Gaya.TINTA_REDUP).apply { setTypeface(Typeface.DEFAULT, Typeface.ITALIC) })
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        isi.addView(kepalaBab, penuh())
        isi.addView(pemisah(Gaya.BINGKAI), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(if (pendek) 10 else 16)).apply { setMargins(0, px(if (pendek) 3 else 6), 0, px(2)) })

        val lebarHalaman = lebarJendela - if (lebar) LEBAR_SAMPING else 0
        val kolom = if (lebarHalaman >= LEBAR_DUA_KOLOM) 2 else 1
        // Pembuka yang tidak bergambar membentang selebar halaman; sisanya berbaris dari kiri ke kanan.
        val pembuka = if (kolom > 1 && b.butir.first().contoh == null) 1 else 0
        for (butir in b.butir.take(pembuka)) isi.addView(kartu(butir), penuh().apply { setMargins(px(3), px(4), px(3), px(4)) })
        for (baris in b.butir.drop(pembuka).chunked(kolom)) {
            val deret = datar()
            for (butir in baris) deret.addView(kartu(butir), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { setMargins(px(3), px(4), px(3), px(4)) })
            isiKosong(deret, kolom - baris.size, 3)
            isi.addView(deret, penuh())
        }
        return FrameLayout(layar).apply {
            background = Hiasan.lembar(layar)
            setPadding(px(3), px(6), px(3), px(6))
            addView(ScrollView(layar).apply { addView(isi) })
        }
    }

    /** Satu pokok: gambar (dan nomor langkah) di samping judul, lalu kalimatnya selebar kartu. */
    private fun kartu(b: Butir) = tegak().apply {
        background = latar(Color.argb(125, 255, 248, 226), 9, Color.argb(150, 140, 108, 56))
        setPadding(px(11), px(9), px(11), px(11))
        val nomor = NOMOR.find(b.judul)
        val judul = judulHias(if (nomor == null) b.judul else b.judul.substring(nomor.value.length), 14f, Gaya.TINTA_BATA)
        val atas = datar().apply { gravity = Gravity.CENTER_VERTICAL }
        val contoh = b.contoh
        if (contoh != null || nomor != null) {
            val sisi = if (contoh != null) 54 else 28
            val bingkai = FrameLayout(layar)
            if (contoh != null) bingkai.addView(gambar(contoh, 8), FrameLayout.LayoutParams(px(sisi), px(sisi)))
            if (nomor != null) bingkai.addView(teks(nomor.groupValues[1], 12f, Color.WHITE).apply {
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT_BOLD
                background = Hiasan.tombol(layar, Gaya.UTAMA, Gaya.EMAS, sudut = 12f)
            }, FrameLayout.LayoutParams(px(24), px(24), if (contoh != null) Gravity.TOP or Gravity.START else Gravity.CENTER))
            atas.addView(bingkai, LinearLayout.LayoutParams(px(sisi), px(sisi)).apply { marginEnd = px(10) })
        }
        atas.addView(judul, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(atas, penuh())
        for (kalimat in b.isi) addView(baris(kalimat, b.isi.size > 1), penuh().apply { topMargin = px(5) })
    }

    /** Kalimat diberi ketupat kecil bila pokoknya berisi lebih dari satu, supaya enak dipindai. */
    private fun baris(kalimat: String, bertanda: Boolean): View {
        val rincian = kalimat.startsWith("•")
        val tulisan: TextView = teks(if (rincian) kalimat.drop(1).trim() else kalimat, 14f, Gaya.TINTA).apply { setLineSpacing(0f, 1.14f) }
        if (!bertanda && !rincian) return tulisan
        return datar().apply {
            addView(teks(if (rincian) "•" else "◆", if (rincian) 13f else 8f, Gaya.TINTA_BATA).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                if (!rincian) setPadding(0, px(5), 0, 0)
            }, LinearLayout.LayoutParams(px(14), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = if (rincian) px(10) else 0 })
            addView(tulisan, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    /** Deret tombol di bawah halaman; yang terakhir ditonjolkan. */
    private fun kaki(i: Int) = datar().apply {
        setPadding(px(6), 0, px(6), 0)
        val tombol = listOf<Pair<String, () -> Unit>>(
            "‹ Sebelumnya" to { if (i > 0) buka(i - 1) else daftarIsi() },
            "Daftar isi" to { daftarIsi() },
            if (i < Panduan.bab.lastIndex) "Berikutnya ›" to { buka(i + 1) } else "Selesai" to { daftarIsi() },
        )
        for ((n, t) in tombol.withIndex()) tombol(t.first, utama = n == tombol.lastIndex, wadah = this, aksi = t.second).apply {
            setPadding(px(4), 0, px(4), 0)
            textSize = 13f
            if (pendek) {
                minHeight = px(36)
                minimumHeight = px(36)
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(if (n > 0) px(7) else 0, px(if (pendek) 5 else 8), 0, 0) }
        }
    }

    private companion object {
        const val JUDUL = "Cara Bermain"
        const val TEPI = 6
        /** Lebar (dp) mulai daftar bab tampil di samping halaman. */
        const val LEBAR_DUA_SISI = 640
        const val LEBAR_SAMPING = 210
        const val LEBAR_DUA_KOLOM = 560
        const val LEBAR_KARTU = 175
        val KARTU = Color.rgb(68, 48, 30)
        val NOMOR = Regex("^(\\d+)\\.\\s+")
    }
}
