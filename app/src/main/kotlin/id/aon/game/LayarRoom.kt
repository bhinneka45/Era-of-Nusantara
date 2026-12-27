package id.aon.game

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kesulitan
import id.aon.inti.ProfilKerajaan
import id.aon.inti.jaringan.IsiRuang
import id.aon.inti.jaringan.Keadaan
import id.aon.inti.jaringan.Kursi
import id.aon.inti.jaringan.RingkasRuang
import id.aon.inti.jaringan.peringatan

/**
 * Layar multiplayer sebelum bermain: daftar room yang tersedia, lalu isi room yang diikuti
 * (siapa memainkan kerajaan mana, bot, penonton, dan tombol siap atau mulai).
 */
class LayarRoom(
    private val layar: Activity,
    private val bersama: Bersama,
    /** Kerajaan pertama di room baru: yang terakhir dimainkan, lalu lawannya. */
    private val kerajaanAwal: List<String>,
    private val versi: Int,
    private val kembali: () -> Unit,
) : FrameLayout(layar) {
    private val dp = resources.displayMetrics.density
    private fun px(n: Int) = (n * dp).toInt()

    private val kepala = kolom()
    private val isi = LinearLayout(layar).apply { setPadding(px(16), px(4), px(16), px(16)) }
    private val kaki = kolom()

    init {
        setBackgroundColor(Gaya.DASAR)
        @Suppress("DEPRECATION")
        setOnApplyWindowInsetsListener { _, i ->
            setPadding(i.systemWindowInsetLeft, i.systemWindowInsetTop, i.systemWindowInsetRight, i.systemWindowInsetBottom)
            i
        }
        kepala.setPadding(px(16), px(10), px(16), px(6))
        kaki.setPadding(px(16), px(6), px(16), px(12))
        addView(
            kolom().apply {
                addView(kepala, MATCH_PARENT, WRAP_CONTENT)
                addView(ScrollView(layar).apply { addView(isi, MATCH_PARENT, WRAP_CONTENT) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
                addView(kaki, MATCH_PARENT, WRAP_CONTENT)
            },
            LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER_HORIZONTAL),
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // Di layar lebar isinya tidak direntangkan sampai ke tepi.
        getChildAt(0).layoutParams = LayoutParams(minOf(w, px(960)), MATCH_PARENT, Gravity.CENTER_HORIZONTAL)
        post { susun() }
    }

    /** Tampilkan keadaan terbaru. */
    fun susun() {
        kepala.removeAllViews()
        isi.removeAllViews()
        kaki.removeAllViews()
        val r = bersama.ruang
        when {
            bersama.nama.isEmpty() -> susunNama()
            r != null -> susunRoom(r)
            else -> susunDaftar()
        }
    }

    fun kabar(pesan: String) = Toast.makeText(layar, pesan, Toast.LENGTH_LONG).show()

    /** Tombol kembali HP. */
    fun mundur() = if (bersama.ruang != null) tanyaKeluar() else kembali()

    // ---- Nama ----

    private fun susunNama() {
        judul("Main bersama", "Pemain lain melihat nama ini di room.")
        val badan = kolom()
        isi.addView(badan, bagi())
        val isian = isian("Nama kamu", "", Bersama.PANJANG_NAMA) { pakaiNama(it) }
        badan.addView(isian, MATCH_PARENT, WRAP_CONTENT)
        tombolKaki("Lanjut") { pakaiNama(isian) }
    }

    /** Tombol utama (bila ada) dan "Kembali"; di layar melebar berdampingan supaya isinya kebagian tempat. */
    private fun tombolKaki(utama: String?, aksi: () -> Unit) {
        if (width > height) {
            val sebaris = LinearLayout(layar)
            kaki.addView(sebaris, MATCH_PARENT, WRAP_CONTENT)
            tombol(sebaris, "Kembali", sebaris = true) { kembali() }
            if (utama != null) tombol(sebaris, utama, utama = true, sebaris = true) { aksi() }
        } else {
            if (utama != null) tombol(kaki, utama, utama = true) { aksi() }
            tombol(kaki, "Kembali") { kembali() }
        }
    }

    private fun tutupPapanKetik(isian: EditText) {
        (layar.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(isian.windowToken, 0)
    }

    private fun pakaiNama(isian: EditText): Boolean {
        val nama = isian.text.toString().trim()
        if (nama.isEmpty()) { kabar("Isi nama dulu"); return false }
        bersama.gantiNama(nama)
        bersama.sambungkan()
        susun()
        return true
    }

    private fun ubahNama() {
        val panel = Panel(layar, "Ubah nama")
        val isian = isian("Nama kamu", bersama.nama, Bersama.PANJANG_NAMA) { if (pakaiNama(it)) panel.tutup() }
        panel.isi.addView(isian)
        panel.tombol("Simpan", utama = true) { if (pakaiNama(isian)) panel.tutup() }
        panel.tombol("Batal") { panel.tutup() }
        panel.tampil()
    }

    // ---- Daftar room ----

    private fun susunDaftar() {
        judul("Main bersama", "Pilih room yang tersedia, atau buat room sendiri.")
        val badan = kolom()
        isi.addView(badan, bagi())
        baris(badan, "Nama kamu: ${bersama.nama}", "", "Ubah") { ubahNama() }
        if (!bersama.tersambung) {
            val sebab = bersama.keterangan
            kosong(badan, when (bersama.keadaan) {
                Keadaan.BERHENTI -> sebab.ifEmpty { "Tidak tersambung ke server." }
                else -> if (sebab.isEmpty()) "Menyambung ke server…" else "$sebab.\nMencoba lagi…"
            })
        } else {
            bagian(badan, "Room yang tersedia")
            if (bersama.daftar.isEmpty()) kosong(badan, "Belum ada room. Buat yang pertama, lalu ajak teman masuk.")
            // Yang masih bisa diikuti bermain tampil lebih dulu.
            for (r in bersama.daftar.sortedWith(compareBy({ it.versi != versi }, { it.bermain }, { it.terbuka == 0 }))) kartuRoom(badan, r)
        }
        tombolKaki("Buat room".takeIf { bersama.tersambung }) { buatRoom() }
    }

    private fun kartuRoom(wadah: LinearLayout, r: RingkasRuang) {
        val kartu = kartu(wadah)
        kartu.addView(teks(r.nama, 16f, tebal = true))
        val keadaan = if (r.bermain) "Sedang bermain, ${r.menit} menit" else "Menunggu, dibuat ${r.tuan}"
        val jumlah = listOfNotNull(
            "${r.pemain} pemain", "${r.bot} bot".takeIf { r.bot > 0 }, "${r.penonton} penonton".takeIf { r.penonton > 0 },
            "${r.terbuka} kerajaan kosong".takeIf { !r.bermain && r.terbuka > 0 },
        ).joinToString(" · ")
        kartu.addView(teks("$keadaan\n$jumlah", 13f, Gaya.REDUP))
        if (r.versi != versi) {
            kartu.addView(teks(if (r.versi > versi) "Room ini memakai versi yang lebih baru. Perbarui game kamu." else "Room ini memakai versi lama.", 13f, Gaya.EMAS))
            return
        }
        val aksi = LinearLayout(layar)
        kartu.addView(aksi, MATCH_PARENT, WRAP_CONTENT)
        val bisaMain = !r.bermain && r.terbuka > 0
        if (bisaMain) tombol(aksi, "Ikut bermain", utama = true, sebaris = true) { bersama.server?.masuk(r.kode, penonton = false) }
        tombol(aksi, "Menonton", sebaris = true) { bersama.server?.masuk(r.kode, penonton = true) }
    }

    private fun buatRoom() {
        val panel = Panel(layar, "Buat room")
        val isian = isian("Nama room", "Room ${bersama.nama}", 24) { }
        panel.isi.addView(isian)
        panel.isi.addView(panel.teks("Kerajaan dan bot diatur sesudah room dibuat.", 12f, Gaya.REDUP))
        panel.tombol("Buat", utama = true) {
            bersama.server?.buat(isian.text.toString(), kerajaanAwal.map { Kursi(it) })
            panel.tutup()
        }
        panel.tombol("Batal") { panel.tutup() }
        panel.tampil()
    }

    // ---- Di dalam room ----

    private fun susunRoom(r: IsiRuang) {
        val aku = r.aku ?: return
        if (r.bermain) {
            judul(r.nama, "Permainan sedang berjalan.")
            isi.addView(kolom().also { kosong(it, if (bersama.memuat) "Menyiapkan peta…" else "Menunggu permainan selesai di HP pemain lain…") }, bagi())
            tombol(kaki, "Keluar room") { tanyaKeluar() }
            return
        }
        judul(r.nama, if (!bersama.tersambung) "Sambungan terputus. Mencoba lagi…" else if (r.akuTuan) "Kamu yang mengatur room ini." else "Dibuat ${r.orang.firstOrNull { it.id == r.tuan }?.nama ?: ""}.")
        val lebar = width > px(640)
        isi.orientation = if (lebar) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        val kiri = kolom()
        val kanan = kolom()
        isi.addView(kiri, bagi(lebar))
        isi.addView(kanan, bagi(lebar).apply { if (lebar) leftMargin = px(16) })

        bagian(kiri, "Kerajaan yang ikut")
        for (k in r.kursi) kartuKursi(kiri, r, k)
        if (r.akuTuan) {
            val lain = DaftarKerajaan.semua.filter { p -> r.kursi.none { it.kerajaan == p.kode } }
            if (lain.isNotEmpty()) tombol(kiri, "Tambah kerajaan") { tambahKerajaan(r, lain) }
        }

        bagian(kanan, "Pemain")
        for (o in r.orang.filter { !it.penonton }) kanan.addView(
            teks(
                o.nama + (if (o.id == r.saya) " (kamu)" else "") + " · " + when {
                    !o.hadir -> "terputus"
                    r.kursi.none { it.orang == o.id } -> "belum memilih kerajaan"
                    o.id == r.tuan -> "pembuat room"
                    o.siap -> "siap"
                    else -> "belum siap"
                },
                14f, if (o.siap || o.id == r.tuan) Gaya.TEKS else Gaya.REDUP,
            ).apply { setPadding(0, px(3), 0, px(3)) },
        )
        val penonton = r.orang.filter { it.penonton }
        bagian(kanan, "Penonton")
        kanan.addView(teks(if (penonton.isEmpty()) "Belum ada" else penonton.joinToString { it.nama + if (it.id == r.saya) " (kamu)" else "" }, 14f, Gaya.REDUP))
        if (aku.penonton) {
            if (r.kursi.any { !it.bot && it.orang == 0 }) tombol(kanan, "Ikut bermain") { bersama.server?.gantiPeran(penonton = false) }
        } else tombol(kanan, "Jadi penonton saja") { bersama.server?.gantiPeran(penonton = true) }

        val alasan = r.alasanTidakBisaMulai()
        val aksi = LinearLayout(layar)
        r.peringatan()?.let { kaki.addView(teks(it, 13f, Gaya.REDUP).apply { gravity = Gravity.CENTER }) }
        if (r.akuTuan || aku.penonton || aku.siap) alasan?.let { kaki.addView(teks(it, 13f, Gaya.EMAS).apply { gravity = Gravity.CENTER }) }
        kaki.addView(aksi, MATCH_PARENT, WRAP_CONTENT)
        tombol(aksi, "Keluar room", sebaris = true) { tanyaKeluar() }
        when {
            r.akuTuan -> tombol(aksi, "Mulai bermain", utama = true, sebaris = true, nyala = alasan == null) { bersama.server?.mulaiMain() }
            !aku.penonton -> tombol(aksi, if (aku.siap) "Batal siap" else "Siap", utama = !aku.siap, sebaris = true, nyala = r.kursiku != null) {
                bersama.server?.siap(!aku.siap)
            }
        }
    }

    private fun kartuKursi(wadah: LinearLayout, r: IsiRuang, k: Kursi) {
        val milikku = k.orang != 0 && k.orang == r.saya
        val aku = r.aku!!
        val penghuni = when {
            k.bot -> "Bot, tingkat ${tingkat(k.tingkat).lowercase()}"
            milikku -> "Kamu"
            k.orang != 0 -> r.orangDi(k)?.nama ?: ""
            else -> "Menunggu pemain"
        }
        val bisaPilih = !k.bot && k.orang == 0 && !aku.penonton
        baris(
            wadah, DaftarKerajaan.nama(k.kerajaan), DaftarKerajaan.dari(k.kerajaan)?.pulau ?: "", sorot = milikku, tengah = penghuni,
            aksi = if (bisaPilih) "Pilih" else null, aksi2 = if (r.akuTuan) "Atur" else null,
            tekan2 = { aturKursi(r, k) },
        ) { bersama.server?.pilihKerajaan(k.kerajaan) }
    }

    private fun aturKursi(r: IsiRuang, k: Kursi) {
        val panel = Panel(layar, DaftarKerajaan.nama(k.kerajaan))
        fun ganti(judul: String, dipakai: Boolean, baru: Kursi?) = panel.tombol(judul, utama = dipakai) {
            bersama.server?.atur(r.kursi.mapNotNull { if (it.kerajaan == k.kerajaan) baru else it })
            panel.tutup()
        }
        ganti("Dimainkan pemain", !k.bot, Kursi(k.kerajaan))
        for (t in TINGKAT) ganti("Bot, ${t.nama.lowercase()}", k.bot && k.tingkat == t.kode, Kursi(k.kerajaan, bot = true, tingkat = t.kode))
        if (r.kursi.size > 2) ganti("Tidak ikut bermain", false, null)
        panel.tombol("Batal") { panel.tutup() }
        panel.tampil()
    }

    private fun tambahKerajaan(r: IsiRuang, lain: List<ProfilKerajaan>) {
        val panel = Panel(layar, "Tambah kerajaan")
        for (p in lain) panel.tombol("${p.nama} · ${p.pulau}") {
            // Kerajaan tambahan dianggap bot dulu, supaya permainan tidak tertahan menunggu orang.
            bersama.server?.atur(r.kursi + Kursi(p.kode, bot = true, tingkat = Kesulitan.SEDANG.kode))
            panel.tutup()
        }
        panel.tombol("Batal", utama = true) { panel.tutup() }
        panel.tampil()
    }

    private fun tanyaKeluar() {
        val panel = Panel(layar, "Keluar dari room?")
        panel.tombol("Keluar room", utama = true) {
            bersama.keluarRoom()
            panel.tutup()
        }
        panel.tombol("Tetap di sini") { panel.tutup() }
        panel.tampil()
    }

    // ---- Bahan ----

    private fun kolom() = LinearLayout(layar).apply { orientation = LinearLayout.VERTICAL }

    private fun bagi(sebaris: Boolean = false) =
        if (sebaris) LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f) else LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)

    private fun teks(tulisan: String, ukuran: Float, warna: Int = Gaya.TEKS, tebal: Boolean = false) = TextView(layar).apply {
        text = tulisan
        textSize = ukuran
        setTextColor(warna)
        if (tebal) typeface = Typeface.DEFAULT_BOLD
    }

    private fun judul(utama: String, bawah: String) {
        kepala.addView(teks(utama, 22f, Gaya.EMAS, tebal = true))
        kepala.addView(teks(bawah, 13f, Gaya.REDUP))
    }

    private fun bagian(wadah: LinearLayout, judul: String) =
        wadah.addView(teks(judul, 15f, Gaya.EMAS, tebal = true).apply { setPadding(0, px(14), 0, px(2)) })

    private fun kosong(wadah: LinearLayout, pesan: String) = wadah.addView(
        teks(pesan, 14f, Gaya.REDUP).apply {
            gravity = Gravity.CENTER
            setPadding(px(12), px(36), px(12), px(36))
        },
        MATCH_PARENT, WRAP_CONTENT,
    )

    private fun latar(warna: Int, bingkai: Int) = GradientDrawable().apply {
        setColor(warna)
        cornerRadius = 10 * dp
        setStroke(px(1).coerceAtLeast(1), bingkai)
    }

    private fun kartu(wadah: LinearLayout, sorot: Boolean = false) = kolom().also {
        it.background = latar(if (sorot) SOROT else KARTU, if (sorot) Gaya.EMAS else Gaya.BINGKAI)
        it.setPadding(px(12), px(10), px(12), px(10))
        wadah.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(8) })
    }

    /** Kartu satu baris: keterangan di kiri, sampai dua tombol kecil di kanan. */
    private fun baris(
        wadah: LinearLayout, utama: String, bawah: String, aksi: String?, sorot: Boolean = false, tengah: String = "",
        aksi2: String? = null, tekan2: () -> Unit = {}, tekan: () -> Unit,
    ) {
        val datar = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
        val kiri = kolom()
        kiri.addView(teks(utama, 16f, tebal = true))
        if (tengah.isNotEmpty()) kiri.addView(teks(tengah, 14f))
        if (bawah.isNotEmpty()) kiri.addView(teks(bawah, 13f, Gaya.REDUP))
        datar.addView(kiri, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        for ((tulisan, jalankan) in listOf(aksi to tekan, aksi2 to tekan2)) if (tulisan != null) {
            datar.addView(buatTombol(tulisan, tulisan == aksi && aksi2 != null, true, jalankan), LinearLayout.LayoutParams(WRAP_CONTENT, px(44)).apply { leftMargin = px(8) })
        }
        kartu(wadah, sorot).addView(datar, MATCH_PARENT, WRAP_CONTENT)
    }

    private fun buatTombol(tulisan: String, utama: Boolean, nyala: Boolean, aksi: () -> Unit) = teks(tulisan, 15f).apply {
        gravity = Gravity.CENTER
        setPadding(px(16), 0, px(16), 0)
        isEnabled = nyala
        if (!nyala) setTextColor(Gaya.REDUP)
        background = latar(if (!nyala) Gaya.MATI else if (utama) Gaya.UTAMA else Gaya.TOMBOL, Gaya.BINGKAI)
        accessibilityDelegate = PERAN_TOMBOL
        setOnClickListener { aksi() }
    }

    private fun tombol(wadah: LinearLayout, tulisan: String, utama: Boolean = false, sebaris: Boolean = false, nyala: Boolean = true, aksi: () -> Unit) {
        val ukuran = if (sebaris) LinearLayout.LayoutParams(0, px(48), 1f) else LinearLayout.LayoutParams(MATCH_PARENT, px(48))
        ukuran.topMargin = px(8)
        if (sebaris && wadah.childCount > 0) ukuran.leftMargin = px(8)
        wadah.addView(buatTombol(tulisan, utama, nyala, aksi), ukuran)
    }

    /** [selesai] dipanggil saat tombol selesai di papan ketik ditekan, sebab papan ketik menutupi tombol di bawah. */
    private fun isian(petunjuk: String, awal: String, maks: Int, selesai: (EditText) -> Unit) = EditText(layar).apply {
        hint = petunjuk
        setText(awal)
        setSelection(text.length)
        filters = arrayOf(InputFilter.LengthFilter(maks))
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        setSingleLine()
        imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        setOnEditorActionListener { _, _, _ ->
            tutupPapanKetik(this)
            selesai(this)
            true
        }
        setTextColor(Gaya.TEKS)
        setHintTextColor(Gaya.REDUP)
        backgroundTintList = android.content.res.ColorStateList.valueOf(Gaya.EMAS)
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
    }

    private companion object {
        val KARTU = android.graphics.Color.rgb(50, 37, 26)
        val SOROT = android.graphics.Color.rgb(74, 54, 30)
        val TINGKAT = listOf(Kesulitan.MUDAH, Kesulitan.SEDANG, Kesulitan.SULIT, Kesulitan.SANGAT_SULIT)
        fun tingkat(kode: Int) = (TINGKAT.firstOrNull { it.kode == kode } ?: Kesulitan.SEDANG).nama
        /** Pembaca layar menyebutnya tombol. */
        val PERAN_TOMBOL = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(v: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(v, info)
                info.className = "android.widget.Button"
            }
        }
    }
}
