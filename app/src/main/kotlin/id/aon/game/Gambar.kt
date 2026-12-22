package id.aon.game

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import id.aon.inti.Medan
import id.aon.inti.Sumber

/** Sprite dari assets/gambar (dibuat oleh tools/buat_gambar.py). */
class Gambar(private val aset: AssetManager) {
    class Sprite(val bitmap: Bitmap, val jangkarX: Int, val jangkarY: Int)

    private fun muat(nama: String) = aset.open("gambar/$nama.png").use { BitmapFactory.decodeStream(it)!! }

    private val sprite: Map<String, Sprite> =
        aset.open("gambar/jangkar.txt").bufferedReader().useLines { baris ->
            baris.filter { it.isNotBlank() }.associate {
                val (nama, x, y) = it.split(' ')
                nama to Sprite(muat(nama), x.toInt(), y.toInt())
            }
        }

    operator fun get(nama: String) = sprite.getValue(nama)

    // Animasi disusun sekali di awal, supaya tidak merangkai nama berkas tiap bingkai.
    private fun deret(bingkai: Int, nama: (Int, Int) -> String) =
        Array(bingkai) { fase -> Array(8) { arah -> this[nama(fase, arah)] } }

    private val pakaian = listOf("sriwijaya", "melayu").associateWith { k -> deret(9) { f, a -> "warga_${k}_${a}_$f" } }

    /** [fase][arah]; fase 0 = diam, 1..8 = melangkah. */
    fun warga(kerajaan: String) = pakaian.getValue(kerajaan.lowercase())
    val prajurit = deret(9) { f, a -> "prajurit_${f}_$a" }

    /** Menurut urutan [Sumber]. */
    val bawa = Sumber.values().map { s -> deret(9) { f, a -> "bawa_${s.name.lowercase()}_${f}_$a" } }
    val taruh = Sumber.values().map { s -> deret(3) { f, a -> "taruh_${s.name.lowercase()}_${f}_$a" } }
    val tebang = deret(8) { f, a -> "kerja_tebang_${f}_$a" }
    val petik = deret(8) { f, a -> "kerja_petik_${f}_$a" }
    val tambang = deret(8) { f, a -> "kerja_tambang_${f}_$a" }
    val bangun = deret(8) { f, a -> "kerja_bangun_${f}_$a" }

    val pohon = Array(3) { this["pohon_$it"] }
    val kelapa = Array(3) { this["kelapa_$it"] }
    val gunung = Array(3) { this["gunung_$it"] }
    val gunungEmas = Array(3) { this["gunung_emas_$it"] }

    val petak = Medan.values().map { m -> Array(3) { muat("petak_${m.name.lowercase()}_$it") } }
    val tepi = Medan.values().map { m ->
        listOf("xm", "xp", "ym", "yp").map { muat("tepi_${m.name.lowercase()}_$it") }.toTypedArray()
    }
}
