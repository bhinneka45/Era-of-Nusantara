package id.aon.game

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import id.aon.inti.Pembaruan
import id.aon.inti.Permainan
import java.io.File
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Pengaturan, sama di layar awal dan di dalam permainan: audio dan cheat. Pembaruan aplikasi
 * (memeriksa, mengunduh, dan memasang APK dari rilis uji di GitHub) hanya di layar awal ([diAwal]).
 */
class Pengaturan(
    private val layar: Activity,
    private val suara: Suara,
    private val diAwal: Boolean,
    private val permainan: () -> Permainan?,
    private val ditutup: () -> Unit = {},
) {
    private companion object {
        const val RILIS = "https://github.com/bhinneka45/Era-of-Nusantara/releases/download/uji"
        const val KREDIT = "Alat musik dan efek suara: rekaman CC0 (VCSL, Kenney, dan kawan-kawan)."
        // Kode cheat permintaan pemilik; bukan rahasia keamanan.
        const val SANDI_CHEAT = "1234"
    }

    private val terpasang: Long = layar.packageManager.getPackageInfo(layar.packageName, 0).let {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong()
    }
    private var sibuk = false
    /** Catatan rilis yang dibawa APK ini. */
    private val catatan: String by lazy {
        layar.assets.open("catatan_rilis.txt").bufferedReader().use { it.readText() }.trim()
    }
    private val panel = Panel(layar, "Pengaturan")
    private lateinit var keterangan: TextView
    private lateinit var tombolBaru: Button

    fun tampilkan() {
        panel.bagian("Audio")
        panel.isi.addView(panelAudio(layar, suara))
        panel.bagian("Cheat")
        val cheat = LinearLayout(layar).apply { orientation = LinearLayout.VERTICAL }
        panel.isi.addView(cheat)
        panel.tombol("Buka cheat", wadah = cheat) { mintaSandi(cheat) }
        if (diAwal) {
            panel.bagian("Pembaruan")
            keterangan = panel.teks("", 12f, Gaya.REDUP)
            keterangan.text = "Versi terpasang: build $terpasang"
            panel.isi.addView(keterangan)
            tombolBaru = panel.tombol("Periksa pembaruan") { periksa() }
            panel.bagian("Catatan rilis")
            panel.isi.addView(panel.teks("$catatan\n\n$KREDIT", 12f, Gaya.REDUP))
        }
        panel.tombol(if (diAwal) "Tutup" else "Kembali", utama = true) {
            panel.tutup()
            ditutup()
        }
        panel.dialog.setOnCancelListener { ditutup() }
        panel.tampil()
    }

    private fun mintaSandi(wadah: LinearLayout) {
        if (permainan() == null) {
            Toast.makeText(layar, "Mulai permainan dulu", Toast.LENGTH_SHORT).show()
            return
        }
        wadah.removeAllViews()
        val isian = EditText(layar).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Kata sandi"
            setTextColor(Gaya.TEKS)
            setHintTextColor(Gaya.REDUP)
        }
        wadah.addView(isian)
        panel.tombol("Masuk", wadah = wadah) {
            if (isian.text.toString() == SANDI_CHEAT) menuCheat(wadah)
            else Toast.makeText(layar, "Kata sandi salah", Toast.LENGTH_SHORT).show()
        }
    }

    private fun menuCheat(wadah: LinearLayout) {
        val p = permainan() ?: return
        wadah.removeAllViews()
        fun saklar(teks: String, nyala: Boolean, ubah: (Boolean) -> Unit) = wadah.addView(
            CheckBox(layar).apply {
                text = teks
                isChecked = nyala
                setTextColor(Gaya.TEKS)
                buttonTintList = ColorStateList.valueOf(Gaya.EMAS)
                setOnCheckedChangeListener { _, v -> ubah(v) }
            },
        )
        fun tambah(teks: String, prajurit: Boolean) = panel.tombol(teks, wadah = wadah) {
            val n = p.tambahPasukan(prajurit, 5)
            val apa = if (prajurit) "prajurit" else "warga"
            val pesan = if (n > 0) "+$n $apa (total ${p.penduduknya} unit)" else "Sudah maksimum"
            Toast.makeText(layar, pesan, Toast.LENGTH_SHORT).show()
        }
        saklar("Sumber daya tak terbatas", p.sumberTakTerbatas) { p.sumberTakTerbatas = it }
        saklar("Bangun gratis", p.bangunGratis) { p.bangunGratis = it }
        tambah("Tambah 5 warga", false)
        tambah("Tambah 5 prajurit", true)
    }

    private fun tombol(teks: String, aksi: () -> Unit) {
        tombolBaru.apply {
            text = teks
            isEnabled = true
            setOnClickListener { aksi() }
        }
    }

    private fun tulis(pesan: String) {
        keterangan.text = "Versi terpasang: build $terpasang\n\n$pesan"
    }

    /** Jalankan [kerja] di utas latar; hasilnya diolah di utas tampilan. */
    private fun <T> latar(pesan: String, kerja: () -> T, selesai: (T) -> Unit) {
        if (sibuk) return
        sibuk = true
        tulis(pesan)
        tombolBaru.isEnabled = false
        thread {
            val hasil = runCatching(kerja)
            layar.runOnUiThread {
                sibuk = false
                if (layar.isDestroyed) return@runOnUiThread
                hasil.onSuccess(selesai).onFailure {
                    tulis(
                        if (it is FileNotFoundException) "Info versi belum tersedia di rilis."
                        else "Gagal. Periksa koneksi internet, lalu coba lagi.",
                    )
                    tombol("Coba lagi") { periksa() }
                }
            }
        }
    }

    private fun buka(nama: String) = (URL("$RILIS/$nama").openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        useCaches = false
    }

    private fun periksa(): Unit = latar("Memeriksa...", {
        val isi = buka("versi.txt").inputStream.bufferedReader().use { it.readText() }
        val nomor = Pembaruan.nomor(isi) ?: error("versi.txt tidak terbaca")
        // Rilis lama tidak punya catatan, jadi kegagalannya diabaikan.
        nomor to runCatching {
            buka("catatan.txt").inputStream.bufferedReader().use { it.readText() }.trim()
        }.getOrNull()
    }) { (rilis, baru) ->
        if (Pembaruan.adaBaru(terpasang, rilis)) {
            tulis(
                "Tersedia build $rilis.\nAplikasi akan ditutup saat dipasang, tetapi permainanmu disimpan dan bisa dilanjutkan." +
                    (baru?.let { "\n\n$it" } ?: ""),
            )
            tombol("Unduh dan pasang") { unduh() }
        } else {
            tulis("Sudah versi terbaru.\n\n$catatan")
            tombol("Periksa lagi") { periksa() }
        }
    }

    private fun unduh() {
        // Android mewajibkan izin "pasang aplikasi tidak dikenal" untuk aplikasi ini.
        if (!layar.packageManager.canRequestPackageInstalls()) {
            tulis("Izinkan dulu pemasangan dari aplikasi ini, kembali ke game, lalu tekan Unduh lagi.")
            tombol("Unduh dan pasang") { unduh() }
            layar.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${layar.packageName}")),
            )
            return
        }
        latar("Mengunduh...", {
            val berkas = File(layar.cacheDir, "pembaruan.apk")
            val sambungan = buka("AgeOfNusantara.apk")
            sambungan.inputStream.use { masuk -> berkas.outputStream().use { masuk.copyTo(it) } }
            val panjang = sambungan.contentLength
            check(panjang < 0 || berkas.length() == panjang.toLong()) { "unduhan terpotong" }
            pasang(berkas)
        }) {
            tulis("Ikuti konfirmasi pemasangan dari Android.")
            tombol("Unduh ulang") { unduh() }
        }
    }

    private fun pasang(berkas: File) {
        val pemasang = layar.packageManager.packageInstaller
        val parameter = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        parameter.setAppPackageName(layar.packageName)
        val nomor = pemasang.createSession(parameter)
        pemasang.openSession(nomor).use { sesi ->
            sesi.openWrite("apk", 0, berkas.length()).use { keluar ->
                berkas.inputStream().use { it.copyTo(keluar) }
                sesi.fsync(keluar)
            }
            // Harus mutable: sistem menambahkan status pemasangan ke intent ini.
            val bendera = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val balasan = PendingIntent.getBroadcast(layar, nomor, Intent(layar, HasilPasang::class.java), bendera)
            sesi.commit(balasan.intentSender)
        }
        berkas.delete()
    }
}

/** Menerima status dari pemasang Android. */
class HasilPasang : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val konfirmasi = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                context.startActivity(konfirmasi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> {}
            else -> Toast.makeText(context, "Pemasangan gagal", Toast.LENGTH_LONG).show()
        }
    }
}
