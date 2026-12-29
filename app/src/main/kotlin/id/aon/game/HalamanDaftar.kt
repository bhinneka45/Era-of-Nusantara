package id.aon.game

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.LinearLayout
import id.aon.inti.jaringan.AturanRoom
import id.aon.inti.jaringan.Keadaan
import id.aon.inti.jaringan.RingkasRuang
import id.aon.inti.jaringan.StatusServer

/** Mengisi nama bila belum pernah, lalu memilih room yang tersedia atau membuat room baru. */
class HalamanDaftar(
    layar: Activity,
    private val bersama: Bersama,
    private val kerajaan: String,
    private val versi: Int,
    private val kabar: (String) -> Unit,
    private val kembali: () -> Unit,
) : LayarBersiap(layar) {
    private val mode = deretMode(bersama = true) { kembali() }
    private val diri = wadah()
    private val daftar = wadah()
    /** Isian nama dibuat sekali supaya tulisannya tidak hilang saat halaman disegarkan. */
    private val isianNama = alat.isian("Nama kamu", "", Bersama.PANJANG_NAMA) { pakaiNama(it) }
    private val kartuNama = susunKartuNama()

    init { tata() }

    override fun kepala() = kepala("‹ Kembali", "Permainan baru", "") { kembali() }
    override fun satuKolom() = listOf<View>(mode) to listOf<View>(diri, daftar)
    override fun duaKolom() = listOf<View>(mode, diri) to listOf<View>(daftar)

    fun segarkan() {
        diri.removeAllViews()
        daftar.removeAllViews()
        if (bersama.nama.isEmpty()) {
            diri.addView(kartuNama)
            return
        }
        isiDiri()
        isiDaftar()
    }

    // ---- Nama ----

    private fun susunKartuNama() = kotak().apply {
        gravity = Gravity.CENTER_HORIZONTAL
        addView(gambarPusat(kerajaan), LayoutParams(px(110), px(96)))
        addView(alat.teks("Siapa namamu?", 20f, Gaya.EMAS).apply {
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        addView(alat.teks("Nama ini dilihat pemain lain di room dan di obrolan. Nanti bisa diubah lagi.", 13f, Gaya.REDUP).apply {
            gravity = Gravity.CENTER
            setPadding(0, px(4), 0, px(12))
        })
        addView(isianNama, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        alat.tombol("Lanjut", utama = true, wadah = this) { pakaiNama(isianNama) }.minHeight = px(48)
    }

    private fun pakaiNama(isian: EditText): Boolean {
        val nama = isian.text.toString().trim()
        if (nama.isEmpty()) { kabar("Isi nama dulu"); return false }
        tutupPapanKetik(isian)
        bersama.gantiNama(nama)
        bersama.sambungkan()
        segarkan()
        return true
    }

    private fun ubahNama() {
        val panel = Panel(layar, "Ubah nama")
        val isian = alat.isian("Nama kamu", bersama.nama, Bersama.PANJANG_NAMA) { if (pakaiNama(it)) panel.tutup() }
        panel.isi.addView(isian)
        panel.tombol("Simpan", utama = true) { if (pakaiNama(isian)) panel.tutup() }
        panel.tombol("Batal") { panel.tutup() }
        panel.tampil()
    }

    // ---- Daftar room ----

    private fun isiDiri() {
        val kotak = kotak()
        val baris = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
        baris.addView(alat.lencanaHuruf(bersama.nama), LayoutParams(px(44), px(44)).apply { marginEnd = px(12) })
        val nama = wadah()
        nama.addView(alat.teks(bersama.nama, 17f).apply { typeface = Typeface.DEFAULT_BOLD })
        nama.addView(
            when (StatusServer.dari(bersama.keadaan, bersama.keterangan)) {
                StatusServer.ONLINE -> alat.teks("● Server online" + if (bersama.online > 1) " · ${bersama.online} orang tersambung" else "", 12f, Perabot.HIJAU)
                StatusServer.OFFLINE -> alat.teks("● Server offline", 12f, MERAH)
                StatusServer.MEMERIKSA -> alat.teks("● Memeriksa server…", 12f, Perabot.JINGGA)
            },
        )
        baris.addView(nama, LayoutParams(0, WRAP_CONTENT, 1f))
        alat.kecil(baris, "Ubah nama", 92) { ubahNama() }
        kotak.addView(baris, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        diri.addView(kotak)
        if (!bersama.tersambung) return
        alat.tombol("Buat room baru", utama = true, wadah = diri) { buatRoom() }.apply {
            textSize = 16f
            minHeight = px(50)
            background = alat.latar(Gaya.UTAMA, 10, Gaya.EMAS)
        }
        diri.addView(alat.teks("Pembuatnya menjadi pemilik room: ia menentukan kerajaan yang ikut, bot, dan kapan mulai.", 12f, Gaya.REDUP).apply {
            gravity = Gravity.CENTER
            setPadding(px(8), px(6), px(8), 0)
        })
    }

    private fun isiDaftar() {
        if (!bersama.tersambung) {
            val sebab = bersama.keterangan
            kosong(when (bersama.keadaan) {
                Keadaan.BERHENTI -> sebab.ifEmpty { "Tidak tersambung ke server." }
                else -> if (sebab.isEmpty()) "Menyambung ke server…" else "$sebab.\nPastikan internet HP menyala. Mencoba lagi…"
            })
            return
        }
        alat.bagian("Room yang tersedia (${bersama.daftar.size})", daftar)
        if (bersama.daftar.isEmpty()) kosong("Belum ada room.\nBuat yang pertama, lalu ajak teman masuk.")
        // Yang masih bisa diikuti bermain tampil lebih dulu.
        for (r in bersama.daftar.sortedWith(compareBy({ it.versi != versi }, { it.bermain }, { it.terbuka == 0 }))) kartuRoom(r)
    }

    private fun kosong(pesan: String) = daftar.addView(kotak().apply {
        gravity = Gravity.CENTER
        setPadding(px(16), px(32), px(16), px(32))
        addView(alat.teks(pesan, 14f, Gaya.REDUP).apply { gravity = Gravity.CENTER })
    })

    private fun kartuRoom(r: RingkasRuang) {
        val kotak = kotak()
        daftar.addView(kotak)
        val atas = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
        atas.addView(alat.teks(r.nama, 17f, Gaya.EMAS).apply { typeface = Typeface.DEFAULT_BOLD }, LayoutParams(0, WRAP_CONTENT, 1f))
        atas.addView(if (r.bermain) alat.cap("Bermain ${r.menit} mnt", BERMAIN) else alat.cap("Menunggu", Perabot.SIAP))
        kotak.addView(atas, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        kotak.addView(alat.teks("Pemilik: ${r.tuan}", 13f).apply { setPadding(0, px(2), 0, 0) })
        val isi = listOfNotNull(
            "Pemain ${r.pemain} dari ${r.slot}".takeIf { !r.bermain } ?: "${r.pemain} pemain",
            "${r.bot} bot".takeIf { r.bot > 0 }, "${r.penonton} penonton".takeIf { r.penonton > 0 },
        )
        kotak.addView(alat.teks(isi.joinToString("  ·  "), 13f, Gaya.REDUP))
        if (r.versi != versi) {
            kotak.addView(alat.teks(if (r.versi > versi) "Room ini memakai versi yang lebih baru. Perbarui game kamu." else "Room ini memakai versi lama.", 13f, Perabot.JINGGA))
            return
        }
        val bisaMain = !r.bermain && r.terbuka > 0
        if (bisaMain) alat.deret(kotak, listOf("Ikut bermain", "Menonton"), nyala = 0, ukuran = 14f) { bersama.server?.masuk(r.kode, penonton = it == 1) }
        else {
            kotak.addView(alat.teks(if (r.bermain) "Permainan sudah berjalan, jadi hanya bisa ditonton." else "Slot pemain sudah penuh.", 12f, Gaya.REDUP).apply { setPadding(0, px(4), 0, 0) })
            alat.tombol("Menonton", wadah = kotak) { bersama.server?.masuk(r.kode, penonton = true) }
        }
    }

    private fun buatRoom() {
        val panel = Panel(layar, "Room baru")
        fun buat(isian: EditText) {
            tutupPapanKetik(isian)
            val kursi = AturanRoom.kursiAwal(kerajaan)
            bersama.server?.buat(isian.text.toString(), kursi, minOf(AturanRoom.SLOT_AWAL, kursi.size), kerajaan)
            panel.tutup()
        }
        panel.isi.addView(panel.teks("Beri nama supaya temanmu mudah menemukannya.", 13f, Gaya.REDUP).apply {
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, px(10))
        })
        val isian = alat.isian("Nama room", "Room ${bersama.nama}", 24) { buat(it) }
        panel.isi.addView(isian)
        panel.tombol("Buat room", utama = true) { buat(isian) }
        panel.tombol("Batal") { panel.tutup() }
        panel.tampil()
    }

    private companion object {
        val BERMAIN = Color.rgb(128, 74, 30)
        val MERAH = Color.rgb(235, 110, 95)
    }
}
