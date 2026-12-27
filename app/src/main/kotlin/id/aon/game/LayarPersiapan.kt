package id.aon.game

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kesulitan
import id.aon.inti.Nusantara
import id.aon.inti.Panduan
import id.aon.inti.Persiapan
import id.aon.inti.Susunan

/**
 * Layar sebelum bermain: main sendiri atau bersama, kerajaan sendiri, kerajaan yang dimainkan komputer
 * dan tingkatnya. Aturannya ada di [Persiapan]; pilihan terakhir diingat HP.
 */
class LayarPersiapan(
    private val layar: Activity,
    /** Ada permainan tersimpan yang akan diganti. */
    private val adaLama: Boolean,
    private val mulai: (Susunan) -> Unit,
    private val bersama: () -> Unit,
    val kembali: () -> Unit,
) : LinearLayout(layar) {
    private val alat = Perabot(layar)
    private fun px(n: Int) = alat.px(n)

    private val ingatan = layar.getSharedPreferences("persiapan", Context.MODE_PRIVATE)
    private val pilihan = Persiapan.dari(ingatan.getString("terakhir", null))
    /** Kerajaan yang keterangannya sedang ditampilkan. */
    private var dilihat = pilihan.saya
    private val gambarPusat = HashMap<String, Bitmap?>()

    private val peta = Peta(layar)
    private val rincian = wadah()
    private val cepat = wadah()
    private val daftar = wadah()
    private val kaki = wadah()
    /** Bagian yang bisa digulir; satu saat tegak, dua berdampingan saat mendatar. */
    private var gulir = emptyList<ScrollView>()

    private fun wadah() = LinearLayout(layar).apply { orientation = VERTICAL }

    init {
        orientation = VERTICAL
        setBackgroundColor(Gaya.DASAR)
        LapisTanah.diLatar {
            PetaNusantara.lukisan
            peta.postInvalidate()
        }
        susun(resources.configuration)
        segarkan()
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
        return super.onApplyWindowInsets(insets)
    }

    override fun onConfigurationChanged(baru: Configuration) {
        super.onConfigurationChanged(baru)
        susun(baru)
    }

    /** Letakkan semua bagian menurut arah layar. */
    private fun susun(k: Configuration) {
        removeAllViews()
        for (g in gulir) (g.getChildAt(0) as ViewGroup).removeAllViews()
        (kaki.parent as? ViewGroup)?.removeView(kaki)
        val penuh = ViewGroup.LayoutParams.MATCH_PARENT
        val pas = ViewGroup.LayoutParams.WRAP_CONTENT

        val kepala = LinearLayout(layar).apply {
            gravity = Gravity.CENTER_VERTICAL
            isBaselineAligned = false
            setPadding(px(12), px(6), px(12), px(4))
        }
        alat.tombol("‹ Kembali", wadah = kepala) { kembali() }.layoutParams = LayoutParams(px(96), pas)
        kepala.addView(
            alat.teks("Permainan baru", 18f, Gaya.EMAS).apply {
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            },
            LayoutParams(0, pas, 1f),
        )
        kepala.addView(View(layar), LayoutParams(px(96), 1))
        addView(kepala, LayoutParams(penuh, pas))

        val mode = wadah().apply { setPadding(px(12), 0, px(12), px(6)) }
        alat.deret(mode, listOf("Main sendiri", "Main bersama"), nyala = 0, ukuran = 14f) { if (it == 1) bersama() }

        fun kolom(vararg isi: View) = ScrollView(layar).apply {
            isFillViewport = true
            addView(wadah().apply {
                setPadding(px(12), 0, px(12), px(12))
                for (v in isi) addView(v, LayoutParams(penuh, pas))
            })
        }
        if (k.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            gulir = listOf(kolom(mode, peta, cepat), kolom(rincian, daftar))
            mode.setPadding(0, 0, 0, px(6))
            val dua = LinearLayout(layar)
            for (g in gulir) dua.addView(g, LayoutParams(0, penuh, 1f))
            addView(dua, LayoutParams(penuh, 0, 1f))
        } else {
            addView(mode, LayoutParams(penuh, pas))
            gulir = listOf(kolom(peta, rincian, cepat, daftar))
            addView(gulir[0], LayoutParams(penuh, 0, 1f))
        }
        kaki.setPadding(px(12), 0, px(12), px(10))
        addView(kaki, LayoutParams(penuh, pas))
    }

    /** Tulis ulang semua bagian sesudah pilihan berubah. */
    private fun segarkan() {
        isiRincian()
        isiCepat()
        isiDaftar()
        isiKaki()
        peta.susunTitik()
        ingatan.edit().putString("terakhir", pilihan.tulis()).apply()
    }

    private fun lihat(kode: String) {
        dilihat = kode
        segarkan()
    }

    private fun ubah(aksi: () -> Unit) {
        aksi()
        segarkan()
    }

    /** Kerajaan yang sedang dilihat: gambar, sejarah, kelebihan, dan dua tombolnya. */
    private fun isiRincian() {
        val p = DaftarKerajaan.dari(dilihat)!!
        rincian.removeAllViews()
        val kotak = wadah().apply {
            background = alat.latar(Color.rgb(50, 37, 26), 12)
            setPadding(px(12), px(10), px(12), px(12))
        }
        rincian.addView(kotak, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(8) })
        val atas = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
        atas.addView(
            ImageView(layar).apply {
                setImageBitmap(gambarPusat.getOrPut(p.kode) { Cuplikan(layar.assets, p.kode).pusat() })
                scaleType = ImageView.ScaleType.FIT_CENTER
            },
            LayoutParams(px(84), px(84)).apply { marginEnd = px(12) },
        )
        val judul = wadah()
        judul.addView(alat.teks(p.nama, 18f, Gaya.EMAS).apply { typeface = Typeface.DEFAULT_BOLD })
        judul.addView(alat.teks("${p.pulau} · ${p.masa}", 12f, Gaya.REDUP))
        for (k in p.kelebihan.teks) judul.addView(alat.teks("★ $k", 13f).apply { setPadding(0, px(3), 0, 0) })
        atas.addView(judul, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        kotak.addView(atas)
        kotak.addView(alat.teks("${p.sejarah} Bangunan pusatnya: ${p.pusat}.", 12.5f).apply {
            setPadding(0, px(8), 0, 0)
            setLineSpacing(0f, 1.1f)
        })
        val lawan = p.kode in pilihan.lawan
        if (p.kode == pilihan.saya) {
            kotak.addView(alat.teks("Kerajaan ini kamu mainkan. Ketuk kerajaan lain di peta untuk memilihnya.", 12.5f, Gaya.EMAS).apply {
                setPadding(0, px(8), 0, 0)
            })
        } else alat.deret(kotak, listOf("Mainkan kerajaan ini", if (lawan) "Keluarkan dari lawan" else "Jadikan lawan"), nyala = 0) {
            ubah { if (it == 0) pilihan.mainkan(p.kode) else if (lawan) pilihan.buangLawan(p.kode) else pilihan.tambahLawan(p.kode) }
        }
    }

    private fun isiCepat() {
        cepat.removeAllViews()
        alat.bagian("Pilih lawan sekaligus", cepat)
        alat.deret(cepat, listOf("Sepulau", "Semua kerajaan", "Tanpa lawan")) {
            ubah {
                when (it) {
                    0 -> pilihan.semuaSepulau()
                    1 -> pilihan.semuaKerajaan()
                    else -> pilihan.tanpaLawan()
                }
            }
        }
        if (pilihan.lawan.isEmpty()) return
        alat.bagian("Tingkat semua lawan", cepat)
        val tingkat = Kesulitan.values()
        val sama = pilihan.lawan.values.toSet().singleOrNull()
        alat.deret(cepat, tingkat.map { it.nama }, nyala = tingkat.indexOf(sama), ukuran = 12f) { ubah { pilihan.aturSemuaTingkat(tingkat[it]) } }
        cepat.addView(alat.teks(
            if (sama == null) "Tingkat tiap lawan berbeda, lihat di daftar."
            else "Serangan pertama paling cepat setelah ${(sama.seranganPertama / 60).toInt()} menit.", 12f, Gaya.REDUP,
        ).apply { setPadding(0, px(5), 0, 0) })
    }

    /** Siapa saja yang bermain. Ketuk namanya untuk melihat, ketuk tingkatnya untuk mengganti. */
    private fun isiDaftar() {
        daftar.removeAllViews()
        alat.bagian("Yang bermain (${pilihan.lawan.size + 1})", daftar)
        baris(pilihan.saya, "Kamu", utama = true, null)
        val tingkat = Kesulitan.values()
        for ((kode, t) in pilihan.lawan) baris(kode, t.nama, utama = false) {
            pilihan.aturTingkat(kode, tingkat[(t.ordinal + 1) % tingkat.size])
        }
        daftar.addView(alat.teks(
            if (pilihan.lawan.isEmpty()) Panduan.SARAN_PEMULA
            else "Lawan dimainkan komputer (bot). Ketuk tingkatnya untuk mengganti. ${Panduan.SARAN_PEMULA}", 12f, Gaya.REDUP,
        ).apply { setPadding(0, px(8), 0, 0) })
    }

    private fun baris(kode: String, keterangan: String, utama: Boolean, ganti: (() -> Unit)?) {
        val p = DaftarKerajaan.dari(kode)!!
        val b = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
        b.addView(
            View(layar).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(RupaKerajaan.dari(kode).warna)
                    setStroke(px(1), Color.BLACK)
                }
            },
            LayoutParams(px(16), px(16)).apply { marginEnd = px(10) },
        )
        b.addView(
            alat.teks(p.nama, 15f, if (utama) Gaya.EMAS else Gaya.TEKS).apply {
                if (kode == dilihat) typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER_VERTICAL
                minHeight = px(42)
                setOnClickListener { lihat(kode) }
            },
            LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )
        b.addView(alat.teks(p.pulau, 12f, Gaya.REDUP).apply { setPadding(0, 0, px(10), 0) })
        fun kecil(t: TextView, lebar: Int) = LayoutParams(px(lebar), px(36)).also {
            it.marginStart = px(6)
            t.layoutParams = it
            t.setPadding(0, 0, 0, 0)
            t.textSize = 12f
        }
        if (ganti != null) {
            kecil(alat.tombol(keterangan, wadah = b) { ubah(ganti) }, 96)
            kecil(alat.tombol("✕", wadah = b) { ubah { pilihan.buangLawan(kode) } }.apply { contentDescription = "Keluarkan ${p.nama}" }, 40)
        } else b.addView(alat.teks(keterangan, 13f, Gaya.EMAS).apply { typeface = Typeface.DEFAULT_BOLD })
        daftar.addView(b, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = px(2) })
    }

    private fun isiKaki() {
        kaki.removeAllViews()
        val catatan = listOfNotNull(pilihan.peringatan(), "Permainan yang tersimpan akan diganti.".takeIf { adaLama })
        if (catatan.isNotEmpty()) kaki.addView(alat.teks(catatan.joinToString(" "), 12f, Color.rgb(240, 190, 110)).apply {
            gravity = Gravity.CENTER
            setPadding(0, px(6), 0, 0)
        })
        val n = pilihan.lawan.size
        alat.tombol("Mulai: ${DaftarKerajaan.nama(pilihan.saya)}" + if (n > 0) " melawan $n kerajaan" else " tanpa lawan", utama = true, wadah = kaki) {
            mulai(pilihan.susunan())
        }.apply {
            textSize = 16f
            background = alat.latar(Gaya.UTAMA, 10, Gaya.EMAS)
            minHeight = px(48)
        }
    }

    /** Peta kecil yang bisa diketuk untuk melihat sebuah kerajaan. */
    private inner class Peta(konteks: Context) : View(konteks) {
        private val dp = resources.displayMetrics.density
        private val lukisan = PetaNusantara(dp, Lukis(dp))
        private var titik = emptyList<PetaNusantara.Titik>()

        fun susunTitik() {
            titik = Nusantara.KERAJAAN.map { k ->
                PetaNusantara.Titik(
                    k.x, k.y, k.nama, RupaKerajaan.dari(k.kode).warna,
                    when (k.kode) {
                        pilihan.saya -> PetaNusantara.Peran.SAYA
                        in pilihan.lawan -> PetaNusantara.Peran.IKUT
                        else -> PetaNusantara.Peran.TIDAK_IKUT
                    },
                )
            }
            invalidate()
        }

        override fun onMeasure(lebar: Int, tinggi: Int) {
            val l = MeasureSpec.getSize(lebar)
            setMeasuredDimension(l, l * Nusantara.TINGGI / Nusantara.LEBAR + px(8))
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = lukisan.atur(0f, 0f, w.toFloat(), h.toFloat())

        override fun onDraw(c: Canvas) = lukisan.gambar(
            c, if (PetaNusantara.siap) PetaNusantara.lukisan else null, titik, Nusantara.KERAJAAN.indexOfFirst { it.kode == dilihat },
        )

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                val i = lukisan.kena(titik, e.x, e.y)
                if (i >= 0) lihat(Nusantara.KERAJAAN[i].kode)
                performClick()
            }
            return true
        }

        override fun performClick() = super.performClick()
    }
}
