package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/** Garis pagar atau benteng yang sedang direncanakan pemain, dari titik ke titik. */
class RencanaPagar internal constructor(
    val jenis: JenisBangunan,
    /** Yang akan didirikan, menurut urutan garisnya. */
    val ruas: List<Ruas>,
    /** Sebab ada bagian garis yang dilewati, yaitu di luar kawasan kota; null bila tidak ada. */
    val sebabTerpotong: String? = null,
) {
    val terpotong get() = sebabTerpotong != null

    class Ruas(val x: Int, val y: Int, val jenis: JenisBangunan)

    val kayu get() = ruas.sumOf { it.jenis.kayu }
    val batu get() = ruas.sumOf { it.jenis.batu }
    val gerbang get() = ruas.count { it.jenis.gerbang }
}

/** Pagar, gerbang, menara jaga, dan kentongan kedua pihak. */
internal class Pertahanan(private val p: Permainan) {
    private val peta get() = p.peta

    /**
     * Petak sepanjang garis dari (x0, y0) ke (x1, y1). Ruas yang memotong jalan menjadi gerbang,
     * yang terhalang bangunan atau alam dilewati. Benteng bata boleh menggantikan pagar kayu.
     */
    fun rencana(s: Pihak, jenis: JenisBangunan, x0: Int, y0: Int, x1: Int, y1: Int): RencanaPagar {
        val ruas = ArrayList<RencanaPagar.Ruas>()
        val cari = p.pencari[s.nomor]
        // Celah buntu di hutan atau gunung tidak bisa didatangi tukang, dan tidak perlu dipagari.
        val daratan = s.unit.filter { !it.prajurit }.mapTo(HashSet()) { cari.nomorDaratan(p.petak(it)) }
        fun terjangkau(x: Int, y: Int) = daratan.isEmpty() || (-1..1).any { dy -> (-1..1).any { dx ->
            x + dx in 0 until peta.lebar && y + dy in 0 until peta.tinggi && cari.nomorDaratan((y + dy) * peta.lebar + x + dx).let { it >= 0 && it in daratan }
        } }
        var tadiGerbang = false
        var terpotong: String? = null
        for ((x, y) in garis(x0, y0, x1, y1)) {
            // Pagar yang sudah telanjur berdiri di luar kawasan masih boleh ditingkatkan.
            val sebab = p.tanah.alasan(s, jenis, x, y)
            if (sebab != null && s.gedung.none { !it.runtuh && it.x == x && it.y == y && it.jenis.dinding }) {
                if (terpotong == null) terpotong = sebab
                continue
            }
            val lama = s.gedung.firstOrNull { !it.runtuh && it.x == x && it.y == y && it.jenis.dinding }
            val gerbang = lama?.jenis?.gerbang ?: (y * peta.lebar + x in p.jalanTanah && !tadiGerbang)
            tadiGerbang = false
            val pasang = if (gerbang) jenis.versiGerbang else jenis
            if (!bisaPagar(s, pasang, x, y) || !terjangkau(x, y)) continue
            ruas.add(RencanaPagar.Ruas(x, y, pasang))
            tadiGerbang = gerbang
        }
        return RencanaPagar(jenis, ruas, terpotong)
    }

    /** Garis delapan arah; sambungan serongnya tetap rapat karena orang tidak memotong sudut. */
    private fun garis(x0: Int, y0: Int, x1: Int, y1: Int): List<Pair<Int, Int>> {
        val n = maxOf(abs(x1 - x0), abs(y1 - y0))
        if (n == 0) return listOf(x0 to y0)
        return (0..minOf(n, PAGAR_MAKS - 1)).map { i ->
            x0 + ((x1 - x0) * i / n.toFloat()).roundToInt() to y0 + ((y1 - y0) * i / n.toFloat()).roundToInt()
        }
    }

    private fun bisaPagar(s: Pihak, jenis: JenisBangunan, x: Int, y: Int): Boolean {
        if (peta.depanPintuPagar(x, y)) return false
        if (!peta.adaBangunan(x, y)) return (peta.bisaDilalui(x, y) || peta.adaSumur(x, y)) && !peta.diAlun(x, y)
        // Meningkatkan kayu menjadi bata; yang sudah direncanakan tidak didobel.
        val lama = s.gedung.filter { !it.runtuh && it.x == x && it.y == y && it.jenis.dinding }
        return lama.size == 1 && lama[0].selesai && lama[0].jenis.bahanKayu && !jenis.bahanKayu
    }

    fun alasan(s: Pihak, r: RencanaPagar): String? = when {
        r.ruas.isEmpty() -> r.sebabTerpotong ?: "Tidak bisa dibangun di sini"
        s.zaman < r.jenis.zaman -> "Perlu Zaman ${r.jenis.zaman.nama}"
        p.gratis(s) -> null
        p.punya(s, Sumber.KAYU) < r.kayu -> "Kayu kurang (perlu ${r.kayu})"
        p.punya(s, Sumber.BATU) < r.batu -> "Batu kurang (perlu ${r.batu})"
        else -> null
    }

    /** Letakkan semua fondasinya dan bagi pekerjaannya kepada [regu]. */
    fun bangun(s: Pihak, r: RencanaPagar, regu: List<Warga>): Boolean {
        if (alasan(s, r) != null) return false
        if (!p.gratis(s)) {
            p.bayar(s, Sumber.KAYU, r.kayu)
            p.bayar(s, Sumber.BATU, r.batu)
        }
        val baru = r.ruas.map { u -> Bangunan(u.jenis, u.x, u.y, s.nomor).also { it.kemajuan = 0f; p.dirikan(it) } }
        val tukang = regu.filter { !it.prajurit }
        // Tersebar sepanjang garis, supaya tidak berebut ruas yang sama.
        for ((i, w) in tukang.sortedBy { hypot(it.x - baru[0].x, it.y - baru[0].y) }.withIndex()) {
            p.suruhLanjutkan(listOf(w), baru[i * baru.size / tukang.size])
        }
        return true
    }

    /** Sesudah satu ruas selesai, tukangnya meneruskan ke ruas terdekat yang belum jadi. */
    fun ruasBerikut(w: Warga, dari: Bangunan): Bangunan? {
        val s = p.pihak[w.pihak]
        fun jauh(b: Bangunan) = hypot((b.x - dari.x).toFloat(), (b.y - dari.y).toFloat())
        return s.gedung.filter { it.jenis.dinding && !it.selesai && !it.runtuh && jauh(it) <= JARI_RUAS }
            .sortedBy { b -> jauh(b) + if (s.unit.any { it !== w && it.proyek === b }) JARI_RUAS else 0f }
            .firstOrNull { p.bisaDidatangi(w, it) }
    }

    /** Pertahanan lain di petak yang sama: pagar kayu yang sedang ditingkatkan, atau fondasi penggantinya. */
    fun sepetak(b: Bangunan) = p.pihak[b.pihak].gedung.firstOrNull { it !== b && !it.runtuh && it.x == b.x && it.y == b.y && it.jenis.pertahanan }

    // ---------- menara ----------

    fun majukanMenara(detik: Float) {
        for (s in p.pihak) for (b in s.gedung) {
            if (b.jenis != JenisBangunan.MENARA || b.runtuh || !b.selesai) continue
            b.lamaTembak = minOf(JEDA_MENARA, b.lamaTembak + detik)
            if (b.lamaTembak < JEDA_MENARA) continue
            val jangkau = jangkauan(b, s.nomor)
            val cx = b.x + 0.5f
            val cy = b.y + 0.5f
            val sasaran = ArrayList<Warga>()
            p.lawanSekitar(s.nomor, cx, cy, jangkau) { o, _ -> sasaran.add(o) }
            // Yang bersenjata lebih dulu, lalu yang terdekat.
            sasaran.sortWith(compareBy<Warga> { hypot(it.x - cx, it.y - cy) + if (it.tempur) 0f else jangkau }.thenBy { it.id })
            if (sasaran.isEmpty()) continue
            b.lamaTembak = 0f
            // Yang sudah pasti tumbang oleh panah yang masih melayang tidak dibidik lagi.
            for (i in 0..b.orangDalam.size) {
                val sisa = sasaran.filter { !p.akanGugur(it) }.ifEmpty { sasaran }
                p.panahMenara(b, sisa[i % sisa.size], i)
            }
        }
    }

    fun jangkauan(b: Bangunan?, nomor: Int) = JANGKAU_MENARA + p.pihak[nomor].kelebihan.jangkauMenara + if (b == null || b.orangDalam.isEmpty()) 0f else JANGKAU_TAMBAHAN

    fun daya(b: Bangunan) = DAYA_MENARA + 2 * p.pihak[b.pihak].zaman.ordinal

    // ---------- masuk dan keluar bangunan ----------

    fun masuk(w: Warga, b: Bangunan): Boolean {
        if (b.runtuh || !b.selesai || b.orangDalam.size >= b.jenis.tampung) return false
        w.didalam = b
        w.masukKe = null
        w.terpilih = false
        w.jalur.clear()
        b.orangDalam.add(w)
        return true
    }

    /** Keluar ke petak tempatnya tadi masuk. */
    fun keluar(w: Warga) {
        w.didalam?.orangDalam?.remove(w)
        w.didalam = null
    }

    fun kosongkan(b: Bangunan) {
        for (w in b.orangDalam.toList()) keluar(w)
    }

    /** Berjalan ke bangunan yang dituju lalu masuk; bila sudah penuh atau roboh, cari yang lain. */
    fun menujuBangunan(w: Warga) {
        val s = p.pihak[w.pihak]
        val b = w.masukKe ?: if (w.lindung) perlindungan(s, w).also { w.masukKe = it } else null
        if (b == null) return
        if (abs(floor(w.x).toInt() - b.x) <= b.setengahX + 1 && abs(floor(w.y).toInt() - b.y) <= b.setengahY + 1) {
            if (!masuk(w, b)) w.masukKe = null
            return
        }
        val t = petakMasuk(w, b)
        if (b.runtuh || t == null) w.masukKe = null else p.tuju(w, t)
    }

    /** Petak di tepi [b] yang terdekat dan bisa dicapai; boleh beramai-ramai karena langsung masuk. */
    private fun petakMasuk(w: Warga, b: Bangunan): Int? {
        var terbaik: Int? = null
        var nilai = Float.MAX_VALUE
        for (dy in -b.setengahY - 1..b.setengahY + 1) for (dx in -b.setengahX - 1..b.setengahX + 1) {
            if (abs(dx) <= b.setengahX && abs(dy) <= b.setengahY || !p.bisaKe(w, b.x + dx, b.y + dy)) continue
            val jarak = hypot(b.x + dx + 0.5f - w.x, b.y + dy + 0.5f - w.y)
            if (jarak < nilai) { nilai = jarak; terbaik = (b.y + dy) * peta.lebar + b.x + dx }
        }
        return terbaik
    }

    private fun perlindungan(s: Pihak, w: Warga): Bangunan? {
        // Tempat yang sudah dituju orang lain dihitung terisi.
        fun sisa(b: Bangunan) = b.jenis.tampung - b.orangDalam.size - s.unit.count { it !== w && it.masukKe === b }
        return s.gedung.filter { it.selesai && !it.runtuh && it.jenis.tampung > 0 }
            .sortedBy { hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) }
            .firstOrNull { sisa(it) > 0 && petakMasuk(w, it) != null }
    }

    // ---------- kentongan ----------

    /** Warga berlindung ke bangunan terdekat, atau kembali ke pekerjaan semula. */
    fun kentongan(s: Pihak, nyala: Boolean) {
        if (s.berlindung == nyala) return
        s.berlindung = nyala
        s.unit.filter { !it.prajurit && !it.pegawai }.forEach { w ->
            if (nyala) {
                if (w.didalam != null) return@forEach
                w.lindung = true
                w.asalLindung = w.jalur.lastOrNull()?.let { (x, y) -> y.toInt() * peta.lebar + x.toInt() } ?: p.petak(w)
                w.masukKe = null
                w.terpilih = false
                p.hentikan(w)
            } else if (w.lindung) {
                w.lindung = false
                w.masukKe = null
                w.jalur.clear()
                keluar(w)
                // Yang tadinya hanya berdiri atau berjalan kembali ke tempatnya.
                if (p.tanpaTugas(w) && w.asalLindung >= 0) p.pergiKe(w, w.asalLindung)
            }
        }
    }

    companion object {
        /** Panjang garis pagar sekali tarik. */
        const val PAGAR_MAKS = 60
        private const val JARI_RUAS = 25f
        const val JANGKAU_MENARA = 6f
        /** Tambahan jangkauan bila ada orang di menara. */
        const val JANGKAU_TAMBAHAN = 2f
        const val JEDA_MENARA = 1.5f
        const val DAYA_MENARA = 6
    }
}
