package id.aon.game

import android.app.Activity
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import id.aon.inti.JenisBangunan
import id.aon.inti.Kendali
import id.aon.inti.Kesulitan
import id.aon.inti.Nusantara
import id.aon.inti.Permainan
import id.aon.inti.Peserta
import id.aon.inti.Susunan
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

private const val TEGAK = "w420dp-h920dp-port-xhdpi"
private const val DATAR = "w920dp-h420dp-land-xhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class Pratinjau {
    private val folder = File("build/pratinjau").apply { mkdirs() }

    private fun diam() {
        repeat(3) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(300)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun potret(v: View, nama: String, l: Int = v.resources.displayMetrics.widthPixels, t: Int = v.resources.displayMetrics.heightPixels) {
        v.measure(View.MeasureSpec.makeMeasureSpec(l, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(t, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, l, t)
        diam()
        val b = Bitmap.createBitmap(l, t, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(b))
        File(folder, "$nama.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun dialog(): Dialog = ShadowDialog.getLatestDialog()
    private fun potretDialog(nama: String) {
        diam()
        potret(dialog().window!!.decorView, nama)
    }

    private fun cari(v: View, tulisan: String): View? {
        if (v is TextView && v.text.toString() == tulisan) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) cari(v.getChildAt(i), tulisan)?.let { return it }
        return null
    }

    private fun tekan(tulisan: String): Boolean {
        var v: View? = cari(dialog().window!!.decorView, tulisan) ?: return false
        while (v != null && !v.hasOnClickListeners()) v = v.parent as? View
        v?.performClick()
        diam()
        return v != null
    }

    private fun gulir(v: View): android.widget.ScrollView? {
        if (v is android.widget.ScrollView) return v
        if (v is ViewGroup) for (i in 0 until v.childCount) gulir(v.getChildAt(i))?.let { return it }
        return null
    }

    private fun persiapan(akhiran: String) {
        val a = layar()
        val v = LayarPersiapan(a, adaLama = false, mulai = {}, bersama = {}, kembali = {})
        a.setContentView(v)
        potret(v, "persiapan-$akhiran")
    }

    private fun jeda(akhiran: String) {
        val panel = Panel(layar(), "Permainan dijeda")
        panel.tombol("Lanjutkan", utama = true) {}
        for (t in listOf("Simpan permainan", "Cara bermain", "Pengaturan", "Simpan dan keluar ke peta")) panel.tombol(t) {}
        panel.tampil()
        potretDialog("jeda-$akhiran")
    }

    private fun layar(): Activity = Robolectric.buildActivity(Activity::class.java).also {
        it.get().setTheme(android.R.style.Theme_Material_NoActionBar_Fullscreen)
    }.setup().get()

    private fun awal(akhiran: String) {
        // Pemutar musik tidak bisa ditiru Robolectric.
        org.robolectric.RuntimeEnvironment.getApplication().getSharedPreferences("suara", 0).edit().putBoolean("musik", false).commit()
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        diam()
        potret(a.window.decorView, "awal-$akhiran")
        fun cari(v: View): TampilanPeta? = v as? TampilanPeta
            ?: (v as? android.view.ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { cari(g.getChildAt(it)) } }
        cari(a.window.decorView)?.let {
            it.lanjutan = "Majapahit, Zaman Kerajaan, 12 menit"
            potret(a.window.decorView, "awal-lanjut-$akhiran")
        }
    }

    private fun panduan(akhiran: String) {
        PanelPanduan(layar(), "sriwijaya").tampilkan()
        potretDialog("panduan-daftar-$akhiran")
        gulir(dialog().window!!.decorView)?.fullScroll(View.FOCUS_DOWN)
        potretDialog("panduan-daftar-bawah-$akhiran")
        for ((i, bab) in listOf("Menang dan kalah", "Langkah awal", "Bangunan", "Pasukan", "Tingkat lawan").withIndex()) {
            if (!tekan(bab)) continue
            potretDialog("panduan-$i-$akhiran")
            tekan("Daftar isi")
        }
    }

    private fun permainan(akhiran: String) {
        val a = layar()
        val p = Permainan(
            Nusantara.buat(),
            Susunan(listOf(Peserta("majapahit", Kendali.MANUSIA), Peserta("pajajaran", Kendali.KOMPUTER, Kesulitan.MUDAH))),
        )
        val v = TampilanWilayah(a, Gambar(a.assets), Suara(a), p, menu = {}, keluar = {}, mainLagi = {})
        v.dijeda = true
        a.setContentView(v)
        potret(v, "main-biasa-$akhiran")
        potret(v, "main-biasa-$akhiran")
        p.pilihYang { !it.prajurit }
        // Peta kecil dilukis di utas latar; tunggu sebentar lalu potret ulang.
        repeat(12) {
            Thread.sleep(700)
            potret(v, "main-biasa-$akhiran")
        }
        // Pesisir terdekat dari ibu kota, untuk melihat laut.
        val k = p.kerajaan
        val peta = v.peta
        var pantai = k.x.toInt() to k.y.toInt()
        cari@ for (r in 1..120) for (dy in -r..r) for (dx in -r..r) {
            val x = k.x.toInt() + dx
            val y = k.y.toInt() + dy
            if (x in 1 until peta.lebar - 1 && y in 1 until peta.tinggi - 1 && peta.medan(x, y) == id.aon.inti.Medan.LAUT && peta.medan(x - 1, y) != id.aon.inti.Medan.LAUT) {
                pantai = x to y
                break@cari
            }
        }
        v.kamera.atur(pantai.first.toFloat(), pantai.second.toFloat(), v.kamera.skala)
        repeat(12) {
            Thread.sleep(700)
            potret(v, "main-pantai-$akhiran")
        }
        v.kamera.atur(pantai.first.toFloat(), pantai.second.toFloat(), v.kamera.skala * 0.5f)
        repeat(12) {
            Thread.sleep(700)
            potret(v, "main-pantaijauh-$akhiran")
        }
        v.kamera.atur(k.x, k.y + 1f, v.kamera.skala * 2f)
        // Majukan jam sampai rombongan kuntul ada di tengah lintasannya.
        val kini = android.os.SystemClock.uptimeMillis()
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(17_000L - kini % 17_000L + 8_600L))
        potret(v, "main-burung-$akhiran")
        v.petaBesar.terbuka = true
        potret(v, "main-petabesar-$akhiran")
        v.petaBesar.terbuka = false
        potret(v, "main-warga-$akhiran")
        v.gulirBangun.geser(9999f)
        potret(v, "main-wargagulir-$akhiran")
        v.gulirBangun.keAwal()
        p.batalPilih()
        v.gedungPilihan = p.bangunan.first { it.jenis == JenisBangunan.CANDI }
        potret(v, "main-candi-$akhiran")
        v.gedungPilihan = null
        p.tambahPasukan(id.aon.inti.JenisUnit.PRAJURIT, 4)
        p.batalPilih()
        p.pilihYang { it.prajurit }
        potret(v, "main-sikap-$akhiran")
        potret(v, "main-sikap-$akhiran")
    }

    /** Kota yang sama pada beberapa jam, untuk melihat cahayanya. */
    private fun cahaya(akhiran: String) {
        val a = layar()
        val p = Permainan(
            Nusantara.buat(),
            Susunan(listOf(Peserta("majapahit", Kendali.MANUSIA), Peserta("pajajaran", Kendali.KOMPUTER, Kesulitan.MUDAH))),
        )
        val v = TampilanWilayah(a, Gambar(a.assets), Suara(a), p, menu = {}, keluar = {}, mainLagi = {})
        v.dijeda = true
        a.setContentView(v)
        potret(v, "jam-awal-$akhiran")
        v.kamera.atur(p.kerajaan.x, p.kerajaan.y + 1f, v.kamera.skala)
        for ((nama, detik) in listOf("0730" to 18.75f, "1200" to 75f, "1630" to 131f, "1745" to 147f, "1845" to 155.6f, "2200" to 180f, "0500" to 232.5f, "0600" to 240f)) {
            while (p.waktu < detik) p.perbarui(0.1f)
            v.kamera.atur(p.candi.x + 1f, p.candi.y + 2f, v.kamera.skala)
            repeat(6) {
                Thread.sleep(700)
                potret(v, "jam-$nama-$akhiran")
            }
        }
    }

    @Test @Config(sdk = [34], qualifiers = TEGAK) fun cahayaTegak() = cahaya("tegak")
    @Test @Config(sdk = [34], qualifiers = DATAR) fun cahayaDatar() = cahaya("datar")

    private fun dialogLain(akhiran: String) {
        val a = layar()
        Pengaturan(a, Suara(a), diAwal = true, { null }).tampilkan()
        potretDialog("pengaturan-$akhiran")
    }

    @Test @Config(sdk = [34], qualifiers = TEGAK) fun awalTegak() = awal("tegak")
    @Test @Config(sdk = [34], qualifiers = DATAR) fun awalDatar() = awal("datar")
    @Test @Config(sdk = [34], qualifiers = TEGAK) fun panduanTegak() = panduan("tegak")
    @Test @Config(sdk = [34], qualifiers = DATAR) fun panduanDatar() = panduan("datar")
    @Test @Config(sdk = [34], qualifiers = TEGAK) fun mainTegak() = permainan("tegak")
    @Test @Config(sdk = [34], qualifiers = DATAR) fun mainDatar() = permainan("datar")
    @Test @Config(sdk = [34], qualifiers = TEGAK) fun aturTegak() = dialogLain("tegak")
    @Test @Config(sdk = [34], qualifiers = TEGAK) fun jedaTegak() = jeda("tegak")
    @Test @Config(sdk = [34], qualifiers = TEGAK) fun persiapanTegak() = persiapan("tegak")
}
