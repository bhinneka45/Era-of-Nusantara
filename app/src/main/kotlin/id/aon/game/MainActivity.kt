package id.aon.game

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.os.Build
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kendali
import id.aon.inti.Nusantara
import id.aon.inti.Permainan
import id.aon.inti.Persiapan
import id.aon.inti.Susunan
import id.aon.inti.jaringan.DuniaPermainan

class MainActivity : Activity() {
    private lateinit var nusantara: TampilanPeta
    private var wilayah: TampilanWilayah? = null
    private var persiapan: LayarPersiapan? = null
    private enum class Tampak { NUSANTARA, PERSIAPAN, WILAYAH, ROOM, BERSAMA }
    private var tampak = Tampak.NUSANTARA
    private val diWilayah get() = tampak == Tampak.WILAYAH
    // Sprite dimuat sekali saja, juga saat memulai permainan baru.
    private val gambar by lazy { Gambar(assets) }
    private val simpanan by lazy { BerkasSimpan(this) }
    private val suara by lazy { Suara(this) }

    /** Multiplayer; ada sejak "Main bersama" dibuka sampai pemain kembali ke layar persiapan. */
    private var bersama: Bersama? = null
    private var layarRoom: LayarRoom? = null
    /** Permainan bersama yang sedang berjalan; tidak pernah menyentuh simpanan permainan sendiri. */
    private var wilayahBersama: TampilanWilayah? = null
    /** Jendela obrolan yang sedang terbuka, di room maupun di permainan. */
    private var panelObrolan: PanelObrolan? = null

    // Simpan berkala, berjaga bila aplikasi mati mendadak.
    private val berkala = Handler(Looper.getMainLooper())
    private val simpanBerkala: Runnable = Runnable {
        simpanGame()
        berkala.postDelayed(simpanBerkala, SELANG_SIMPAN)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pakaiRefreshTertinggi()
        nusantara = TampilanPeta(this, { lanjutkan() }, { siapkan() }, { bukaPanduan() }) {
            Pengaturan(this, suara, diAwal = true, { muatWilayah()?.permainan }).tampilkan()
        }
        savedInstanceState?.getFloatArray("kamera")?.let { nusantara.pulihkan(it) }
        if (savedInstanceState?.getBoolean("diWilayah") == true && muatWilayah() != null) lanjutkan() else bukaNusantara()
    }

    override fun onResume() {
        super.onResume()
        // Permainan yang sudah tamat tidak memutar musik lagi.
        val layar = if (tampak == Tampak.BERSAMA) wilayahBersama else wilayah.takeIf { diWilayah }
        val jalan = layar?.takeIf { !it.tamat }
        when {
            jalan != null -> putarMusik(jalan)
            layar != null -> suara.putarMusik(null)
            else -> suara.putarMusik(musikLayar())
        }
        berkala.postDelayed(simpanBerkala, SELANG_SIMPAN)
    }

    override fun onPause() {
        berkala.removeCallbacks(simpanBerkala)
        suara.putarMusik(null)
        simpanGame()
        super.onPause()
    }

    /** Minta refresh rate tertinggi layar (mis. 120 Hz), pada resolusi yang sama. */
    @Suppress("DEPRECATION")
    private fun pakaiRefreshTertinggi() {
        val layar = windowManager.defaultDisplay
        val kini = layar.mode
        val terbaik = layar.supportedModes
            .filter { it.physicalWidth == kini.physicalWidth && it.physicalHeight == kini.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply { preferredDisplayModeId = terbaik.modeId }
    }

    /** Lagu layar di luar permainan. */
    private fun musikLayar() = when {
        tampak == Tampak.NUSANTARA -> MUSIK_MENU
        panelObrolan != null -> MUSIK_OBROLAN
        else -> MUSIK_BERSIAP
    }

    private fun putarMusik(layar: TampilanWilayah) {
        val kode = layar.permainan.kerajaan.kode
        suara.putarMusik(kode, RupaKerajaan.dari(kode).rumpun)
    }

    private fun buatWilayah(susunan: Susunan) = TampilanWilayah(
        this, gambar, suara, Permainan(Nusantara.buat(), susunan),
        menu = { bukaMenu() }, keluar = { bukaNusantara() }, mainLagi = { siapkan() },
    )

    /** Permainan yang sedang ada di memori, atau dimuat dari simpanan; null bila belum pernah main. */
    private fun muatWilayah(): TampilanWilayah? {
        wilayah?.let { return it }
        val isi = simpanan.baca() ?: return null
        return buatWilayah(isi.susunan).takeIf { it.pulihkan(isi) }.also { wilayah = it }
    }

    /** Permainan yang belum berjalan tidak disimpan; yang sudah tamat dibuang simpanannya. */
    private fun simpanGame(): Boolean {
        val layar = wilayah ?: return false
        if (layar.tamat) {
            simpanan.hapus()
            return false
        }
        if (layar.permainan.waktu == 0f) return false
        return simpanan.tulis(layar.letakKamera, layar.permainan)
    }

    override fun onDestroy() {
        suara.lepas()
        panelObrolan?.tutup()
        bersama?.putuskan()
        super.onDestroy()
    }

    private fun lanjutkan() {
        val layar = muatWilayah()?.takeIf { !it.tamat } ?: return siapkan()
        bukaWilayah(layar)
    }

    // Layar wilayah tetap di memori, sehingga permainan tidak hilang saat kembali ke peta.
    private fun bukaWilayah(layar: TampilanWilayah) {
        tampak = Tampak.WILAYAH
        persiapan = null
        layar.dijeda = false
        setContentView(layar)
        putarMusik(layar)
    }

    /** Menu jeda: permainan berhenti selama menu terbuka. */
    private fun bukaMenu() {
        val layar = wilayah ?: return
        layar.dijeda = true
        val panel = Panel(this, "Permainan dijeda")
        fun pilihan(judul: String, utama: Boolean = false, aksi: () -> Unit) =
            panel.tombol(judul, utama) {
                panel.tutup()
                aksi()
            }
        pilihan("Lanjutkan", utama = true) { layar.dijeda = false }
        pilihan("Simpan permainan") {
            layar.beriTahu(if (simpanGame()) "Permainan disimpan" else "Gagal menyimpan")
            layar.dijeda = false
        }
        pilihan("Cara bermain") { bukaPanduan { bukaMenu() } }
        pilihan("Pengaturan") {
            Pengaturan(this, suara, diAwal = false, { layar.permainan }, ditutup = { bukaMenu() }).tampilkan()
        }
        pilihan("Permainan baru") { siapkan() }
        pilihan("Simpan dan keluar ke peta") {
            simpanGame()
            bukaNusantara()
        }
        panel.dialog.setOnCancelListener { layar.dijeda = false }
        panel.tampil()
    }

    /** Panduan bergambar kerajaan yang sedang dimainkan. */
    private fun bukaPanduan(ditutup: () -> Unit = {}) =
        PanelPanduan(this, (wilayahBersama ?: wilayah)?.permainan?.kerajaan?.kode ?: "sriwijaya", ditutup).tampilkan()

    /** Layar sebelum bermain. Permainan yang sedang ada baru diganti sesudah tombol mulai ditekan. */
    private fun siapkan() {
        val dariWilayah = diWilayah && wilayah?.tamat == false
        simpanGame()
        tampak = Tampak.PERSIAPAN
        suara.putarMusik(MUSIK_BERSIAP)
        persiapan = LayarPersiapan(
            this, adaLama = judulLanjutan() != null,
            mulai = { susunan ->
                simpanan.hapus()
                bukaWilayah(buatWilayah(susunan).also { wilayah = it })
            },
            bersama = { mainBersama() },
            kembali = { if (dariWilayah) lanjutkan() else bukaNusantara() },
        )
        setContentView(persiapan)
    }

    /** Bermain dengan pemain lain lewat internet: daftar room, isi room, lalu permainannya. */
    private fun mainBersama() {
        @Suppress("DEPRECATION")
        val versi = packageManager.getPackageInfo(packageName, 0).versionCode
        val b = Bersama(this, versi) { m, potret -> DuniaPermainan.buat(m, potret, Nusantara.buat()) }
        b.pendengar = object : Bersama.Pendengar {
            override fun berubah() {
                // Room ditutup server, mis. karena server dinyalakan ulang.
                if (tampak == Tampak.BERSAMA && b.ruang == null && wilayahBersama?.permainan?.hasil == null) {
                    bukaRoom()
                    layarRoom?.kabar("Permainannya sudah tidak ada di server")
                } else if (tampak == Tampak.ROOM) layarRoom?.susun()
                else wilayahBersama?.invalidate()
            }

            override fun kabar(pesan: String) {
                if (tampak == Tampak.BERSAMA) wilayahBersama?.beriTahu(pesan) else layarRoom?.kabar(pesan)
            }

            override fun dimulai() = bukaBersama(b)
            override fun tamat(pemenang: Int) = Unit
            override fun obrolan() {
                panelObrolan?.segarkan()
                if (tampak == Tampak.ROOM) layarRoom?.obrolanBerubah() else wilayahBersama?.invalidate()
            }
        }
        bersama = b
        val awal = Persiapan.dari(getSharedPreferences("persiapan", MODE_PRIVATE).getString("terakhir", null))
        layarRoom = LayarRoom(this, b, awal.saya, versi, obrolan = { bukaObrolan() }) { tutupBersama() }
        bukaRoom()
        b.sambungkan()
    }

    private fun bukaObrolan() {
        val b = bersama ?: return
        if (panelObrolan != null) return
        panelObrolan = PanelObrolan(this, b) {
            panelObrolan = null
            if (tampak == Tampak.ROOM) suara.putarMusik(musikLayar())
            if (tampak == Tampak.ROOM) layarRoom?.obrolanBerubah() else wilayahBersama?.invalidate()
        }.also { it.tampilkan() }
        // Selama permainan, musik kerajaan tidak diganti.
        if (tampak == Tampak.ROOM) suara.putarMusik(MUSIK_OBROLAN)
    }

    private fun bukaRoom() {
        val layar = layarRoom ?: return
        tampak = Tampak.ROOM
        persiapan = null
        wilayahBersama = null
        suara.putarMusik(musikLayar())
        setContentView(layar)
        layar.susun()
    }

    private fun tutupBersama() {
        panelObrolan?.tutup()
        bersama?.putuskan()
        bersama = null
        layarRoom = null
        siapkan()
    }

    /** Permainan bersama siap dimainkan: baru dimulai, atau dimuat ulang sesudah sambungan terputus. */
    private fun bukaBersama(b: Bersama) {
        val dunia = b.main.dunia as? DuniaPermainan ?: return
        val lama = wilayahBersama?.takeIf { tampak == Tampak.BERSAMA && it.permainan.hasil == null }
        lama?.let { dunia.teruskanPilihan(it.permainan) }
        // Permainan yang baru dimulai langsung tampak.
        if (lama == null) panelObrolan?.tutup()
        // Permainan sendiri tidak ikut memakan memori; nanti dimuat lagi dari simpanannya.
        simpanGame()
        wilayah = null
        val layar = TampilanWilayah(
            this, gambar, suara, dunia.permainan,
            menu = { menuBersama() }, keluar = { selesaiBersama() }, mainLagi = {}, bersama = b, obrolan = { bukaObrolan() },
        )
        lama?.let(layar::teruskan)
        wilayahBersama = layar
        tampak = Tampak.BERSAMA
        setContentView(layar)
        putarMusik(layar)
    }

    /** Menu saat bermain bersama; permainannya tetap berjalan. */
    private fun menuBersama() {
        val panel = Panel(this, "Permainan tetap berjalan")
        fun pilihan(judul: String, utama: Boolean = false, aksi: () -> Unit) = panel.tombol(judul, utama) { panel.tutup(); aksi() }
        pilihan("Kembali bermain", utama = true) {}
        pilihan("Obrolan") { bukaObrolan() }
        pilihan("Cara bermain") { bukaPanduan { menuBersama() } }
        pilihan("Pengaturan") {
            Pengaturan(this, suara, diAwal = false, { null }, ditutup = { menuBersama() }, bolehCheat = false).tampilkan()
        }
        pilihan("Keluar dari permainan") { tanyaKeluarBersama() }
        panel.tampil()
    }

    private fun tanyaKeluarBersama() {
        val p = wilayahBersama?.permainan ?: return
        if (p.penonton || p.kalah(p.sudut) || p.hasil != null) return selesaiBersama()
        val panel = Panel(this, "Keluar dari permainan?")
        panel.isi.addView(panel.teks("Kerajaan ${p.kerajaan.nama} akan diteruskan komputer, dan kamu tidak bisa memainkannya lagi."))
        panel.tombol("Keluar", utama = true) { panel.tutup(); selesaiBersama() }
        panel.tombol("Tetap bermain") { panel.tutup() }
        panel.tampil()
    }

    /** Kembali ke room bila permainannya selesai; selain itu keluar dari roomnya. */
    private fun selesaiBersama() {
        val belumSelesai = wilayahBersama?.permainan?.hasil == null
        bukaRoom()
        if (belumSelesai) bersama?.keluarRoom()
    }

    /** Keterangan permainan yang bisa dilanjutkan, atau null. */
    private fun judulLanjutan(): String? {
        val layar = wilayah
        if (layar != null) {
            val p = layar.permainan
            return if (!layar.tamat && p.waktu > 0f) keterangan(p.susunan, p.waktu) else null
        }
        val isi = simpanan.baca() ?: return null
        return keterangan(isi.susunan, isi.waktu)
    }

    private fun keterangan(s: Susunan, detik: Float): String {
        val saya = s.peserta[s.saya.coerceAtLeast(0)]
        val lawan = s.peserta.filter { it !== saya }
        val siapa = when (lawan.size) {
            0 -> "tanpa lawan"
            1 -> "melawan ${DaftarKerajaan.nama(lawan[0].kerajaan)}" + if (lawan[0].kendali == Kendali.KOMPUTER) " (${lawan[0].kesulitan.nama})" else ""
            else -> "melawan ${lawan.size} kerajaan"
        }
        return "${DaftarKerajaan.nama(saya.kerajaan)} $siapa, ${(detik / 60).toInt()} menit"
    }

    private fun bukaNusantara() {
        tampak = Tampak.NUSANTARA
        persiapan = null
        suara.putarMusik(MUSIK_MENU)
        nusantara.lanjutan = judulLanjutan()
        setContentView(nusantara)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        when (tampak) {
            Tampak.WILAYAH -> if (wilayah?.tutupPeta() != true) bukaMenu()
            Tampak.BERSAMA -> if (wilayahBersama?.tutupPeta() != true) if (wilayahBersama?.tamat == true) selesaiBersama() else menuBersama()
            Tampak.ROOM -> layarRoom?.mundur()
            Tampak.PERSIAPAN -> persiapan?.kembali?.invoke()
            Tampak.NUSANTARA -> super.onBackPressed()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putFloatArray("kamera", nusantara.simpan())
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

    private companion object {
        const val MUSIK_MENU = "menu"
        const val MUSIK_BERSIAP = "room"
        const val MUSIK_OBROLAN = "chat"
        const val SELANG_SIMPAN = 60_000L
    }
}
