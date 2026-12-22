package id.aon.game

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import id.aon.inti.Medan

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

    private val pakaian = listOf("sriwijaya", "melayu").associateWith { k ->
        Array(8) { arah -> Array(5) { fase -> this["warga_${k}_${arah}_$fase"] } }
    }

    fun warga(kerajaan: String) = pakaian.getValue(kerajaan.lowercase())
    val petak = Medan.values().map { m -> Array(3) { muat("petak_${m.name.lowercase()}_$it") } }
    val tepi = Medan.values().map { m ->
        listOf("xm", "xp", "ym", "yp").map { muat("tepi_${m.name.lowercase()}_$it") }.toTypedArray()
    }
}
