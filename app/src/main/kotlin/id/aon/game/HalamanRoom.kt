package id.aon.game

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kesulitan
import id.aon.inti.Persiapan
import id.aon.inti.jaringan.AturanRoom
import id.aon.inti.jaringan.IsiRuang
import id.aon.inti.jaringan.Izin
import id.aon.inti.jaringan.Kursi
import id.aon.inti.jaringan.Orang
import id.aon.inti.jaringan.Ubahan
import id.aon.inti.jaringan.peringatan

/**
 * Isi room sebelum bermain, disusun seperti layar "Main sendiri": peta, keterangan kerajaan, dan daftar
 * kerajaannya, ditambah pemain, penonton, dan obrolan. Pemilik room menentukan kerajaan yang boleh
 * dipilih, bot, dan banyaknya slot; pemain lain memilih kerajaannya sendiri.
 */
class HalamanRoom(
    layar: Activity,
    private val bersama: Bersama,
    /** Kerajaan yang keterangannya sedang ditampilkan. */
    private var dilihat: String,
    private val obrolan: () -> Unit,
    private val keluar: () -> Unit,
) : LayarBersiap(layar) {
    private lateinit var r: IsiRuang
    private lateinit var aku: Orang
    private val server get() = bersama.server

    private val peta = PetaPilih(layar) { lihat(it) }
    private val tanda = alat.teks("", 11.5f, Gaya.REDUP).apply { gravity = Gravity.CENTER }
    private val rincian = wadah()
    private val orang = wadah()
    private val cepat = wadah()
    private val daftar = wadah()
    private val barisObrolan = LinearLayout(layar)
    private var kepalaKini = ""
    private var tertata = false
    /** Tingkat untuk bot yang baru ditambahkan. */
    private var tingkat = Kesulitan.SEDANG

    init {
        // Bentuknya sama dengan titik di peta: berlubang, penuh, dan kelabu.
        tanda.text = SpannableStringBuilder().apply {
            for ((bentuk, warna, arti) in listOf(Triple("◉", TITIK_IKUT, "boleh dipilih"), Triple("●", TITIK_IKUT, "dimainkan"), Triple("●", TITIK_KOSONG, "tidak ikut"))) {
                append(if (isEmpty()) "" else "     ")
                val awal = length
                append(bentuk, ForegroundColorSpan(warna), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(RelativeSizeSpan(1.5f), awal, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                append(" $arti")
            }
        }
        tanda.setPadding(0, px(4), 0, px(6))
    }

    private fun bawahJudul() = when {
        !bersama.tersambung -> "Terputus, menyambung lagi…"
        r.akuTuan -> "Kamu pemilik room ini"
        else -> "Pemilik: ${r.orang.firstOrNull { it.id == r.tuan }?.nama ?: ""}"
    }

    override fun kepala() = kepala("‹ Keluar", r.nama, bawahJudul()) { keluar() }
    override fun satuKolom() = emptyList<View>() to listOf<View>(peta, tanda, rincian, orang, cepat, daftar)
    override fun duaKolom() = listOf<View>(peta, tanda, rincian, cepat) to listOf<View>(orang, daftar)

    fun segarkan() {
        r = bersama.ruang ?: return
        aku = r.aku ?: return
        // Yang baru masuk langsung diperlihatkan kerajaan yang masih bisa ia ambil.
        if (!tertata && !r.akuTuan && r.kursiku == null) r.kursi.firstOrNull(::bebas)?.let { dilihat = it.kerajaan }
        tertata = true
        if (r.bermain) {
            kepalaKini = ""
            return tampilkanBerjalan()
        }
        // Kerangkanya hanya dipasang ulang bila judulnya berubah, supaya letak gulirnya tetap.
        val judul = "${r.nama}\n${bawahJudul()}"
        if (kepalaKini != judul) {
            kepalaKini = judul
            tata()
        }
        peta.tampilkan(dilihat) { kode ->
            val k = kursi(kode)
            when {
                k == null -> PetaNusantara.Peran.TIDAK_IKUT
                k.orang == r.saya -> PetaNusantara.Peran.SAYA
                k.bot || k.orang != 0 -> PetaNusantara.Peran.IKUT
                else -> PetaNusantara.Peran.TERBUKA
            }
        }
        isiRincian()
        isiOrang()
        isiCepat()
        isiDaftar()
        isiKaki()
    }

    private fun tampilkanBerjalan() {
        removeAllViews()
        addView(kepala("‹ Keluar", r.nama, "Permainan sedang berjalan") { keluar() }, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(
            alat.teks(if (bersama.memuat) "Menyiapkan peta…" else "Menunggu permainan selesai di HP pemain lain…", 16f, Gaya.EMAS).apply { gravity = Gravity.CENTER },
            LayoutParams(MATCH_PARENT, 0, 1f),
        )
    }

    override fun onConfigurationChanged(baru: android.content.res.Configuration) {
        if (r.bermain) return
        super.onConfigurationChanged(baru)
        isiKaki()
    }

    private fun kursi(kode: String) = r.kursi.firstOrNull { it.kerajaan == kode }
    private fun bebas(k: Kursi?) = k != null && !k.bot && k.orang == 0

    private fun lihat(kode: String) {
        dilihat = kode
        segarkan()
    }

    private fun atur(kode: String, izin: Izin, t: Kesulitan = tingkat) {
        if (izin == Izin.BOT) tingkat = t
        server?.ubah(listOf(Ubahan(kode, izin, if (izin == Izin.BOT) t.kode else 0)))
    }

    private fun mainkan(kode: String) {
        // Pemilik room boleh langsung mengambil kerajaan yang tadinya bot atau tidak ikut.
        if (r.akuTuan && !bebas(kursi(kode))) atur(kode, Izin.TERBUKA)
        server?.pilihKerajaan(kode)
    }

    // ---- Kerajaan yang sedang dilihat ----

    private fun isiRincian() {
        rincian.removeAllViews()
        val kotak = kartuKerajaan(dilihat)
        rincian.addView(kotak)
        val k = kursi(dilihat)
        val izin = AturanRoom.izin(r.kursi, dilihat)
        val pemakai = k?.let { r.orangDi(it) }
        val keadaan = when {
            pemakai?.id == r.saya -> "Kerajaan ini kamu mainkan."
            pemakai != null -> "Dimainkan ${pemakai.nama}."
            izin == Izin.BOT -> "Dimainkan bot, tingkat ${AturanRoom.tingkat(k!!.tingkat).nama}."
            izin == Izin.TERBUKA -> "Boleh dipilih pemain, belum ada yang mengambil."
            else -> "Tidak ikut bermain."
        }
        kotak.addView(alat.teks(keadaan, 13f, Gaya.EMAS).apply { setPadding(0, px(8), 0, 0) })
        if (pemakai != null) return
        if (!aku.penonton && (r.akuTuan || izin == Izin.TERBUKA)) alat.tombol("Mainkan kerajaan ini", utama = true, wadah = kotak) { mainkan(dilihat) }
        if (!r.akuTuan) return
        val semua = Izin.values()
        alat.deret(kotak, semua.map { it.nama }, nyala = izin.ordinal) { if (semua[it] != izin) atur(dilihat, semua[it]) }
        if (izin != Izin.BOT) return
        val t = Kesulitan.values()
        t.toList().chunked(3).forEachIndexed { n, baris ->
            alat.deret(kotak, baris.map { it.nama }, nyala = baris.indexOf(AturanRoom.tingkat(k!!.tingkat)), ukuran = 12f) { atur(dilihat, Izin.BOT, t[n * 3 + it]) }
        }
    }

    // ---- Pemain dan penonton ----

    private fun isiOrang() {
        orang.removeAllViews()
        val kepala = LinearLayout(layar).apply { gravity = Gravity.BOTTOM }
        val judul = wadah()
        alat.bagian("Pemain (${r.pemain.size} dari ${r.slot} slot)", judul)
        kepala.addView(judul, LayoutParams(0, WRAP_CONTENT, 1f))
        if (r.akuTuan) {
            kepala.addView(alat.teks("Slot", 12f, Gaya.REDUP).apply { setPadding(0, 0, 0, px(8)) })
            alat.kecil(kepala, "−", 40, nyala = r.slot > maxOf(1, r.pemain.size)) { server?.aturSlot(r.slot - 1) }.contentDescription = "Kurangi slot pemain"
            alat.kecil(kepala, "+", 40, nyala = r.slot < DaftarKerajaan.MAKS_PESERTA) { server?.aturSlot(r.slot + 1) }.contentDescription = "Tambah slot pemain"
        }
        orang.addView(kepala, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(8) })
        for (o in r.pemain) kartuPemain(o)
        for (i in 0 until minOf(r.slotKosong, SLOT_TAMPAK)) kartuSlot(if (i == SLOT_TAMPAK - 1) r.slotKosong - i else 1, pertama = i == 0)

        alat.bagian("Penonton (${r.penonton.size})", orang)
        for (o in r.penonton) {
            val b = barisOrang(o, "Menonton" + if (o.id == r.tuan) " · pemilik room" else "")
            if (o.id != r.saya) tombolKeluarkan(b, o)
        }
        if (!aku.penonton) alat.tombol("Pindah menjadi penonton", wadah = orang) { server?.gantiPeran(penonton = true) }
        else if (r.slotKosong == 0) orang.addView(alat.teks("Slot pemain sudah penuh, jadi kamu menonton dulu.", 12f, Gaya.REDUP).apply { setPadding(0, px(6), 0, 0) })
    }

    /** Lencana, nama, dan keterangan; sisanya ditambahkan pemanggil di kanan. */
    private fun barisOrang(o: Orang, bawah: String): LinearLayout {
        val kode = r.kursiDari(o)?.kerajaan
        val b = LinearLayout(layar).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = alat.latar(if (o.id == r.saya) MILIKKU else KARTU, 10, if (o.id == r.saya) Gaya.EMAS else Gaya.BINGKAI)
            setPadding(px(10), px(7), px(10), px(7))
        }
        b.addView(alat.lencanaHuruf(o.nama, kode?.let { RupaKerajaan.dari(it).warna }), LayoutParams(px(36), px(36)).apply { marginEnd = px(10) })
        val nama = wadah()
        nama.addView(alat.teks(o.nama + if (o.id == r.saya) " (kamu)" else "", 15f).apply { typeface = Typeface.DEFAULT_BOLD })
        nama.addView(alat.teks(bawah, 12f, Gaya.REDUP))
        b.addView(nama, LayoutParams(0, WRAP_CONTENT, 1f))
        orang.addView(b, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(6) })
        return b
    }

    private fun kartuPemain(o: Orang) {
        val kode = r.kursiDari(o)?.kerajaan
        val b = barisOrang(o, listOfNotNull("Pemilik room".takeIf { o.id == r.tuan }, kode?.let(DaftarKerajaan::nama) ?: "Belum memilih kerajaan").joinToString(" · "))
        b.addView(when {
            !o.hadir -> alat.cap("Terputus", TERPUTUS)
            o.id == r.tuan -> alat.cap("Pemilik", PEMILIK)
            o.siap -> alat.cap("Siap", Perabot.SIAP)
            else -> alat.cap(if (kode == null) "Memilih" else "Belum siap", BELUM)
        })
        if (o.id != r.saya) tombolKeluarkan(b, o)
    }

    private fun tombolKeluarkan(b: LinearLayout, o: Orang) {
        if (!r.akuTuan) return
        alat.kecil(b, "✕", 36) {
            val panel = Panel(layar, "Keluarkan ${o.nama}?")
            panel.isi.addView(panel.teks("${o.nama} tidak bisa masuk lagi ke room ini."))
            panel.tombol("Keluarkan", utama = true) { server?.keluarkan(o.id); panel.tutup() }
            panel.tombol("Batal") { panel.tutup() }
            panel.tampil()
        }.contentDescription = "Keluarkan ${o.nama}"
    }

    /** Slot pemain yang masih kosong; penonton bisa mengisinya. */
    private fun kartuSlot(banyak: Int, pertama: Boolean) {
        val b = LinearLayout(layar).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = alat.latar(Gaya.DASAR, 10).apply { setStroke(px(1).coerceAtLeast(1), Gaya.BINGKAI, 6f * resources.displayMetrics.density, 4f * resources.displayMetrics.density) }
            minimumHeight = px(46)
            setPadding(px(14), px(4), px(10), px(4))
        }
        b.addView(alat.teks(if (banyak > 1) "$banyak slot kosong" else "Slot kosong", 14f, Gaya.REDUP), LayoutParams(0, WRAP_CONTENT, 1f))
        if (aku.penonton && pertama) alat.kecil(b, "Isi slot ini", 104, utama = true) { server?.gantiPeran(penonton = false) }
        else b.addView(alat.teks("Menunggu pemain", 12f, Gaya.REDUP))
        orang.addView(b, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(6) })
    }

    // ---- Susunan kerajaan ----

    private fun isiCepat() {
        cepat.removeAllViews()
        if (!r.akuTuan) return
        alat.bagian("Kerajaan yang boleh dipilih pemain", cepat)
        val acuan = r.kursiku?.kerajaan ?: dilihat
        alat.deret(cepat, listOf("Sepulau", "Semua kerajaan", "Tutup yang kosong"), ukuran = 12f) {
            server?.ubah(AturanRoom.bukaHanya(r.kursi, when (it) {
                0 -> Persiapan.sepulau(acuan).toSet() + acuan
                1 -> DaftarKerajaan.semua.map { p -> p.kode }.toSet()
                else -> emptySet()
            }))
        }
        alat.bagian("Bot", cepat)
        alat.deret(cepat, listOf("Isi sisanya dengan bot", "Tanpa bot"), ukuran = 12f) {
            server?.ubah(if (it == 0) AturanRoom.sisanyaBot(r.kursi, r.slot, acuan, tingkat) else AturanRoom.tanpaBot(r.kursi))
        }
        val bot = r.kursi.filter { it.bot }
        if (bot.isNotEmpty()) {
            val t = Kesulitan.values()
            val sama = bot.map { AturanRoom.tingkat(it.tingkat) }.toSet().singleOrNull()
            t.toList().chunked(3).forEachIndexed { n, baris ->
                alat.deret(cepat, baris.map { it.nama }, nyala = baris.indexOf(sama), ukuran = 12f) {
                    tingkat = t[n * 3 + it]
                    server?.ubah(AturanRoom.tingkatSemuaBot(r.kursi, t[n * 3 + it]))
                }
            }
        }
        cepat.addView(alat.teks("Ketuk satu kerajaan di peta untuk mengaturnya sendiri.", 12f, Gaya.REDUP).apply { setPadding(0, px(6), 0, 0) })
    }

    private fun isiDaftar() {
        daftar.removeAllViews()
        alat.bagian("Kerajaan di room ini (${r.kursi.size})", daftar)
        if (r.kursi.isEmpty()) daftar.addView(alat.teks("Belum ada kerajaan yang dibuka pemilik room.", 13f, Gaya.REDUP))
        for (k in r.kursi.sortedBy { if (it.orang != 0) 0 else if (it.bot) 2 else 1 }) barisKerajaan(k)
    }

    private fun barisKerajaan(k: Kursi) {
        val p = DaftarKerajaan.dari(k.kerajaan) ?: return
        val b = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
        b.addView(titik(p.kode))
        val nama = wadah().apply { setOnClickListener { lihat(p.kode) } }
        nama.addView(alat.teks(p.nama, 15f, if (k.orang == r.saya) Gaya.EMAS else Gaya.TEKS).apply { if (p.kode == dilihat) typeface = Typeface.DEFAULT_BOLD })
        nama.addView(alat.teks(p.pulau, 11.5f, Gaya.REDUP))
        b.addView(nama, LayoutParams(0, WRAP_CONTENT, 1f))
        val pemakai = r.orangDi(k)
        val t = AturanRoom.tingkat(k.tingkat)
        when {
            pemakai != null -> b.addView(alat.teks(if (pemakai.id == r.saya) "Kamu" else pemakai.nama, 13f, Gaya.EMAS).apply { typeface = Typeface.DEFAULT_BOLD })
            k.bot && r.akuTuan -> alat.kecil(b, "Bot: ${t.nama}", 118) { atur(p.kode, Izin.BOT, Kesulitan.values()[(t.ordinal + 1) % Kesulitan.values().size]) }
            k.bot -> b.addView(alat.teks("Bot, ${t.nama}", 13f, Gaya.REDUP))
            aku.penonton -> b.addView(alat.teks("Boleh dipilih", 12f, Gaya.REDUP))
            else -> alat.kecil(b, "Mainkan", 84, utama = r.kursiku == null) { mainkan(p.kode) }
        }
        if (r.akuTuan && pemakai == null) alat.kecil(b, "✕", 40) { atur(p.kode, Izin.TUTUP) }.contentDescription = "Keluarkan ${p.nama}"
        b.minimumHeight = px(44)
        daftar.addView(b, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(2) })
    }

    // ---- Obrolan dan tombol mulai ----

    private fun isiKaki() {
        kaki.removeAllViews()
        val alasan = r.alasanTidakBisaMulai()
        val kurangKerajaan = r.kursi.count { !it.bot } < r.pemain.size && r.akuTuan
        val catatan = listOfNotNull(
            "Kerajaan yang boleh dipilih lebih sedikit daripada pemainnya.".takeIf { kurangKerajaan },
            r.peringatan(),
            alasan?.let { "$it." }.takeIf { r.akuTuan || aku.siap },
            "Pilih kerajaan di peta atau di daftar.".takeIf { !r.akuTuan && !aku.penonton && r.kursiku == null },
            "Kamu menonton. Permainannya tampil begitu dimulai.".takeIf { aku.penonton && !r.akuTuan },
        )
        if (catatan.isNotEmpty()) kaki.addView(alat.teks(catatan.joinToString(" "), 12f, Perabot.JINGGA).apply {
            gravity = Gravity.CENTER
            setPadding(0, px(6), 0, 0)
        })
        val b = LinearLayout(layar).apply { orientation = if (mendatar) HORIZONTAL else VERTICAL }
        kaki.addView(b, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        fun ukuran(kiri: Int = 0) = if (mendatar) LayoutParams(0, px(46), 1f).apply { topMargin = px(7); marginStart = px(kiri) } else LayoutParams(MATCH_PARENT, px(46)).apply { topMargin = px(7) }
        (barisObrolan.parent as? LinearLayout)?.removeView(barisObrolan)
        b.addView(barisObrolan, ukuran())
        segarkanObrolan()
        val tombol = when {
            r.akuTuan -> alat.tombol("Mulai bermain", utama = true, wadah = b) { server?.mulaiMain() }.apply { aktif(alasan == null) }
            aku.penonton -> null
            else -> alat.tombol(if (aku.siap) "Batal siap" else "Siap", utama = !aku.siap, wadah = b) { server?.siap(!aku.siap) }.apply { aktif(r.kursiku != null) }
        }
        tombol?.layoutParams = ukuran(kiri = 8)
        tombol?.textSize = 16f
    }

    private fun View.aktif(nyala: Boolean) {
        isEnabled = nyala
        if (!nyala) background = alat.latar(Gaya.MATI, 9)
    }

    /** Ucapan terakhir dan banyaknya yang belum dibaca; ketuk untuk membuka obrolannya. */
    fun segarkanObrolan() {
        barisObrolan.removeAllViews()
        barisObrolan.apply {
            gravity = Gravity.CENTER_VERTICAL
            background = alat.latar(KARTU, 10)
            setPadding(px(12), 0, px(10), 0)
            contentDescription = "Buka obrolan"
            setOnClickListener { obrolan() }
        }
        barisObrolan.addView(IkonObrolan(layar), LayoutParams(px(24), px(24)).apply { marginEnd = px(8) })
        val u = bersama.obrolan.isi.lastOrNull()
        val tulisan = if (u == null) "Obrolan: sapa pemain lain di sini" else if (u.kabar) u.isi else "${if (u.dari == r.saya) "Kamu" else u.nama}: ${u.isi}"
        barisObrolan.addView(alat.teks(tulisan, 13.5f, if (u == null || u.kabar) Gaya.REDUP else Gaya.TEKS).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LayoutParams(0, WRAP_CONTENT, 1f))
        val belum = bersama.belumDibaca
        if (belum > 0) barisObrolan.addView(alat.cap("$belum baru", Gaya.UTAMA))
    }

    private companion object {
        /** Slot kosong yang digambar satu-satu; sisanya digabung di baris terakhir. */
        const val SLOT_TAMPAK = 3
        val KARTU = Color.rgb(50, 37, 26)
        val MILIKKU = Color.rgb(74, 54, 30)
        val PEMILIK = Color.rgb(134, 100, 34)
        val BELUM = Color.rgb(84, 72, 58)
        val TERPUTUS = Color.rgb(120, 44, 34)
        val TITIK_IKUT = Color.rgb(88, 176, 96)
        val TITIK_KOSONG = Color.rgb(150, 146, 136)
    }
}
