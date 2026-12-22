package id.aon.inti

import kotlin.math.floor
import kotlin.math.hypot

class Warga(var x: Float, var y: Float) {
    var terpilih = false
    internal val jalur = ArrayDeque<Pair<Float, Float>>()
    val berjalan get() = jalur.isNotEmpty()
}

/** Keadaan permainan di satu wilayah. Semua koordinat dalam satuan petak. */
class Permainan(val peta: Peta, jumlahWarga: Int = 6) {
    private val pencari = Jalur(peta)

    val warga: List<Warga> = peta.kerajaan.first().let { kota ->
        val x = kota.x.toInt()
        val y = kota.y.toInt() + 2
        val nomor = pencari.nomorDaratan(kota.y.toInt() * peta.lebar + kota.x.toInt())
        pencari.tujuanSekitar(x, y, nomor, jumlahWarga)
            .map { Warga(it % peta.lebar + 0.5f, it / peta.lebar + 0.5f) }
    }

    val jumlahTerpilih get() = warga.count { it.terpilih }
    val adaYangBerjalan get() = warga.any { it.berjalan }

    /** Pilih hanya warga ini. */
    fun pilih(w: Warga) { warga.forEach { it.terpilih = it === w } }

    fun pilihSemua() { warga.forEach { it.terpilih = true } }

    fun batalPilih() { warga.forEach { it.terpilih = false } }

    /** Pilih semua warga di dalam kotak; urutan sudut bebas. */
    fun pilihKotak(x1: Float, y1: Float, x2: Float, y2: Float) {
        warga.forEach { it.terpilih = it.x in minOf(x1, x2)..maxOf(x1, x2) && it.y in minOf(y1, y2)..maxOf(y1, y2) }
    }

    /** Suruh warga terpilih berjalan ke sekitar (x, y). Mengembalikan jumlah yang berangkat. */
    fun perintahkan(x: Float, y: Float): Int {
        val terpilih = warga.filter { it.terpilih }
        if (terpilih.isEmpty()) return 0
        fun petak(w: Warga) = floor(w.y).toInt() * peta.lebar + floor(w.x).toInt()
        var berangkat = 0
        for ((nomor, rombongan) in terpilih.groupBy { pencari.nomorDaratan(petak(it)) }) {
            val tujuan = pencari.tujuanSekitar(floor(x).toInt(), floor(y).toInt(), nomor, rombongan.size)
            for ((w, t) in rombongan.zip(tujuan)) {
                val awal = petak(w)
                w.jalur.clear()
                // Lewati pusat petak sendiri dulu agar tidak memotong sudut.
                for (p in listOf(awal) + pencari.cari(awal, t))
                    w.jalur.add(p % peta.lebar + 0.5f to p / peta.lebar + 0.5f)
                berangkat++
            }
        }
        return berangkat
    }

    fun perbarui(detik: Float) {
        for (w in warga) {
            var sisa = detik * laju(w)
            while (sisa > 0f && w.jalur.isNotEmpty()) {
                val (tx, ty) = w.jalur.first()
                val jarak = hypot(tx - w.x, ty - w.y)
                if (jarak <= sisa) {
                    w.x = tx; w.y = ty
                    w.jalur.removeFirst()
                    sisa -= jarak
                } else {
                    w.x += (tx - w.x) / jarak * sisa
                    w.y += (ty - w.y) / jarak * sisa
                    sisa = 0f
                }
            }
        }
    }

    private fun laju(w: Warga) = when (peta.medan(w.x.toInt(), w.y.toInt())) {
        Medan.SUNGAI -> 1.2f
        Medan.HUTAN -> 2.2f
        else -> 3f
    }

    /** Posisi semua warga, untuk disimpan saat aplikasi dihentikan sistem. */
    fun simpan() = FloatArray(warga.size * 2) { if (it % 2 == 0) warga[it / 2].x else warga[it / 2].y }

    fun pulihkan(data: FloatArray) {
        if (data.size != warga.size * 2) return
        warga.forEachIndexed { i, w -> w.x = data[i * 2]; w.y = data[i * 2 + 1] }
    }
}
