package id.aon.game

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import id.aon.inti.Pembaruan
import java.io.File
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** Dialog Pengaturan: memeriksa, mengunduh, dan memasang APK terbaru dari rilis uji di GitHub. */
class Pengaturan(private val layar: Activity) {
    private companion object {
        const val RILIS = "https://github.com/bhinneka45/Era-of-Nusantara/releases/download/uji"
    }

    private val terpasang: Long = layar.packageManager.getPackageInfo(layar.packageName, 0).let {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong()
    }
    private var sibuk = false
    private lateinit var dialog: AlertDialog

    fun tampilkan() {
        dialog = AlertDialog.Builder(layar)
            .setTitle("Pengaturan")
            .setMessage("Versi terpasang: build $terpasang")
            .setPositiveButton("Periksa pembaruan", null)
            .setNegativeButton("Tutup", null)
            .show()
        // Dipasang setelah show() supaya tombol tidak menutup dialog.
        tombol("Periksa pembaruan") { periksa() }
    }

    private fun tombol(teks: String, aksi: () -> Unit) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).apply {
            text = teks
            isEnabled = true
            setOnClickListener { aksi() }
        }
    }

    private fun tulis(pesan: String) = dialog.setMessage("Versi terpasang: build $terpasang\n\n$pesan")

    /** Jalankan [kerja] di utas latar; hasilnya diolah di utas tampilan. */
    private fun <T> latar(pesan: String, kerja: () -> T, selesai: (T) -> Unit) {
        if (sibuk) return
        sibuk = true
        tulis(pesan)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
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
        Pembaruan.nomor(isi) ?: error("versi.txt tidak terbaca")
    }) { rilis ->
        if (Pembaruan.adaBaru(terpasang, rilis)) {
            tulis("Tersedia build $rilis.\nAplikasi akan ditutup saat dipasang, dan permainan yang sedang berjalan hilang.")
            tombol("Unduh dan pasang") { unduh() }
        } else {
            tulis("Sudah versi terbaru.")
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
