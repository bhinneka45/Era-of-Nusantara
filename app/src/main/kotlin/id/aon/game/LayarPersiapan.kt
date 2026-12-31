package id.aon.game

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kesulitan
import id.aon.inti.Panduan
import id.aon.inti.Persiapan
import id.aon.inti.Susunan

/**
 * Layar sebelum bermain: main sendiri atau bersama, kerajaan sendiri, kerajaan yang dimainkan komputer
 * dan tingkatnya. Aturannya ada di [Persiapan]; pilihan terakhir diingat HP.
 */
class LayarPersiapan(
    layar: Activity,
    /** Ada permainan tersimpan yang akan diganti. */
    private val adaLama: Boolean,
    private val mulai: (Susunan) -> Unit,
    private val bersama: () -> Unit,
    val kembali: () -> Unit,
) : LayarBersiap(layar) {
    private val ingatan = layar.getSharedPreferences("persiapan", Context.MODE_PRIVATE)
    private val pilihan = Persiapan.dari(ingatan.getString("terakhir", null))
    /** Kerajaan yang keterangannya sedang ditampilkan. */
    private var dilihat = pilihan.saya

    private val peta = PetaPilih(layar) { lihat(it) }
    private val mode = deretMode(bersama = false) { bersama() }
    private val rincian = wadah()
    private val cepat = wadah()
    private val daftar = wadah()

    init {
        tata()
        segarkan()
    }

    override fun kepala() = kepala("‹ Kembali", "Permainan baru", "") { kembali() }
    override fun satuKolom() = listOf<View>(mode) to listOf<View>(peta, rincian, cepat, daftar)
    override fun duaKolom() = listOf<View>(mode, peta, cepat) to listOf<View>(rincian, daftar)

    /** Tulis ulang semua bagian sesudah pilihan berubah. */
    private fun segarkan() {
        isiRincian()
        isiCepat()
        isiDaftar()
        isiKaki()
        peta.tampilkan(dilihat) {
            when (it) {
                pilihan.saya -> PetaNusantara.Peran.SAYA
                in pilihan.lawan -> PetaNusantara.Peran.IKUT
                else -> PetaNusantara.Peran.TIDAK_IKUT
            }
        }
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
        val kotak = kartuKerajaan(dilihat)
        rincian.addView(kotak)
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
        // Tiga per baris supaya namanya tidak terhimpit.
        tingkat.toList().chunked(3).forEachIndexed { n, baris ->
            alat.deret(cepat, baris.map { it.nama }, nyala = baris.indexOf(sama), ukuran = 12f) { ubah { pilihan.aturSemuaTingkat(tingkat[n * 3 + it]) } }
        }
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
        b.addView(titik(kode))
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
}
