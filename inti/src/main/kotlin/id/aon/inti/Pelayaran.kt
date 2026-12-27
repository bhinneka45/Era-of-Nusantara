package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor

/** Dermaga, naik dan turun kapal, dan nasib penumpang kapal yang karam. */
internal class Pelayaran(private val p: Permainan) {
    private val peta get() = p.peta
    private val lebar = p.peta.lebar

    /** Tempat kapal merapat: petak [laut] yang bersebelahan dengan petak [darat]. */
    class Rapat(val laut: Int, val darat: Int)

    private fun x(t: Int) = t % lebar + 0.5f
    private fun y(t: Int) = t / lebar + 0.5f

    // ---------- dermaga ----------

    /**
     * Dermaga berdiri di tepi laut: seluruh tapaknya di air atau pasir pantai, sebagian besar di air,
     * salah satu sisinya bisa didatangi dari kota, dan sisi lainnya terbuka ke laut lepas.
     */
    fun bisaDermaga(bx: Int, by: Int, nomor: Int): Boolean {
        val r = JenisBangunan.DERMAGA.setengah
        var air = 0
        for (dy in -r..r) for (dx in -r..r) {
            val tx = bx + dx
            val ty = by + dy
            if (tx !in 0 until lebar || ty !in 0 until peta.tinggi || peta.adaBangunan(tx, ty)) return false
            when (peta.medan(tx, ty)) {
                Medan.LAUT -> { if (peta.sumberDi(tx, ty) != null || peta.tunasDi(tx, ty) != null) return false; air++ }
                Medan.PANTAI -> if (!peta.bisaDilalui(tx, ty)) return false
                else -> return false
            }
        }
        if (air < AIR_DERMAGA) return false
        val cari = p.pencari[nomor]
        val kota = p.kota.pintu(p.pihak[nomor].candi)?.let(cari::nomorDaratan) ?: return false
        var laut = 0
        var darat = 0
        for (dy in -r - 1..r + 1) for (dx in -r - 1..r + 1) {
            if (abs(dx) <= r && abs(dy) <= r) continue
            val tx = bx + dx
            val ty = by + dy
            if (tx !in 0 until lebar || ty !in 0 until peta.tinggi) continue
            // Tidak menempel bangunan lain, supaya dermaga kedua tidak menutup yang pertama.
            if (peta.adaBangunan(tx, ty) && !peta.adaPertahanan(tx, ty)) return false
            val t = ty * lebar + tx
            if (p.perairan.nomorDaratan(t) == p.perairan.utama) laut++
            if (cari.nomorDaratan(t) == kota) darat++
        }
        if (laut < LAUT_DERMAGA || darat < DARAT_DERMAGA) return false
        // Tidak menimpa orang atau kapal.
        p.sekitar(bx + 0.5f, by + 0.5f, r + 1f) { w ->
            if (!w.tidur && abs(floor(w.x).toInt() - bx) <= r && abs(floor(w.y).toInt() - by) <= r) return false
        }
        return true
    }

    // ---------- merapat ----------

    /**
     * Tempat merapat yang paling murah menurut [nilai], di perairan [laut], dengan darat yang [cocok].
     * [hindari] = petak laut yang sudah dituju kapal lain.
     */
    fun cariRapat(
        laut: Int, nomor: Int, hindari: List<Int> = emptyList(), batas: Float = Float.MAX_VALUE,
        cocok: (Int) -> Boolean, nilai: (Float, Float) -> Float,
    ): Rapat? {
        val cari = p.pencari[nomor]
        var terbaik: Rapat? = null
        var biaya = batas
        for (t in p.perairan.tepi) {
            val n = nilai(x(t), y(t))
            if (n >= biaya || p.perairan.nomorDaratan(t) != laut) continue
            if (hindari.any { hypot(x(it) - x(t), y(it) - y(t)) < JARAK_RAPAT }) continue
            for (i in TETANGGA_X.indices) {
                val tx = t % lebar + TETANGGA_X[i]
                val ty = t / lebar + TETANGGA_Y[i]
                if (tx !in 0 until lebar || ty !in 0 until peta.tinggi) continue
                val d = ty * lebar + tx
                if (cari.nomorDaratan(d) < 0 || !cocok(d)) continue
                biaya = n
                terbaik = Rapat(t, d)
                break
            }
        }
        return terbaik
    }

    private fun perairan(kapal: Warga) = p.perairan.nomorDaratan(p.petak(kapal))

    // ---------- naik ----------

    /** Ruang yang terisi atau sudah dipesan orang yang sedang menuju [kapal], di luar [kecuali]. */
    private fun terpakai(kapal: Warga, kecuali: List<Warga>) = kapal.isiKapal +
        p.pihak[kapal.pihak].unit.sumOf { if (it.naikKe === kapal && it !in kecuali) it.jenis.tempat else 0 }

    /** Orang dan [kapal] bertemu di pantai yang paling dekat bagi keduanya. Mengembalikan jumlah yang berangkat. */
    fun naik(calon: List<Warga>, kapal: Warga): Int {
        if (kapal.jenis.muat == 0 || kapal.nyawa <= 0) return 0
        val laut = perairan(kapal)
        val darat = calon.filter { it.pihak == kapal.pihak && !it.jenis.laut && !it.pegawai && it.nyawa > 0 && it.diKapal == null }
        // Yang terpencar di pulau lain ditinggal; rombongan terbesar yang dijemput.
        val rombongan = darat.groupBy { p.daratan(it) }.filterKeys { it >= 0 }.values.maxByOrNull { it.size } ?: return 0
        var sisa = kapal.jenis.muat - terpakai(kapal, darat)
        val ikut = ArrayList<Warga>()
        for (w in rombongan.sortedBy { hypot(it.x - kapal.x, it.y - kapal.y) }) if (w.jenis.tempat <= sisa) {
            sisa -= w.jenis.tempat
            ikut.add(w)
        }
        if (ikut.isEmpty()) return 0
        val nomor = p.daratan(ikut[0])
        val cx = ikut.map { it.x }.average().toFloat()
        val cy = ikut.map { it.y }.average().toFloat()
        val cari = p.pencari[kapal.pihak]
        // Bila sudah ditunggu orang lain, kapalnya sebisa mungkin tetap di sana.
        val ditunggu = p.pihak[kapal.pihak].unit.any { it.naikKe === kapal && it !in ikut }
        val (kx, ky) = kapal.jalur.lastOrNull() ?: (kapal.x to kapal.y)
        val temu = cariRapat(laut, kapal.pihak, cocok = { cari.nomorDaratan(it) == nomor }) { tx, ty ->
            hypot(tx - cx, ty - cy) + (if (ditunggu) 5f else BIAYA_KAPAL) * hypot(tx - kx, ty - ky)
        } ?: return 0
        kapal.mendarat = -1
        kapal.jalur.clear()
        if (temu.laut != p.petak(kapal)) p.tuju(kapal, temu.laut)
        for ((w, t) in p.bagikan(ikut, temu.darat % lebar, temu.darat / lebar, nomor)) {
            p.batalkan(w)
            w.naikKe = kapal
            w.tunda = 0f
            p.tuju(w, t)
        }
        return ikut.size
    }

    /** Berjalan ke kapal yang menunggu di pantai, lalu naik begitu cukup dekat. */
    fun majukanNaik(w: Warga, detik: Float) {
        val k = w.naikKe ?: return
        if (k.nyawa <= 0 || penuh(k, w)) { w.naikKe = null; w.jalur.clear(); return }
        if (!k.berjalan && hypot(k.x - w.x, k.y - w.y) <= JARAK_NAIK) return muat(w, k)
        if (w.berjalan || k.berjalan) return
        w.tunda -= detik
        if (w.tunda > 0f) return
        w.tunda = JEDA_CARI
        val t = p.pencari[w.pihak].tujuanSekitar(k.x.toInt(), k.y.toInt(), p.daratan(w), 1).firstOrNull()
        // Kapalnya berhenti di tempat yang tidak bisa didatangi.
        if (t == null || t == p.petak(w) || hypot(x(t) - k.x, y(t) - k.y) > JARAK_NAIK) w.naikKe = null else p.tuju(w, t)
    }

    private fun penuh(k: Warga, w: Warga) = k.isiKapal + w.jenis.tempat > k.jenis.muat

    private fun muat(w: Warga, k: Warga) {
        w.naikKe = null
        w.diKapal = k
        w.terpilih = false
        w.jalur.clear()
        w.x = k.x
        w.y = k.y
        k.dalamKapal.add(w)
    }

    // ---------- turun ----------

    /**
     * Berlayar ke pantai terdekat dari petak (tx, ty) lalu menurunkan semua penumpang, yang meneruskan
     * perjalanan ke sana. false bila tidak ada pantai yang bisa didarati di pulau itu.
     */
    fun mendarat(kapal: Warga, tx: Int, ty: Int, hindari: List<Int> = emptyList()): Boolean {
        val laut = perairan(kapal)
        val cari = p.pencari[kapal.pihak]
        val tujuan = ty * lebar + tx
        val nomor = cari.nomorDaratan(tujuan)
        val nilai = { ax: Float, ay: Float -> hypot(ax - x(tujuan), ay - y(tujuan)) + 0.05f * hypot(ax - kapal.x, ay - kapal.y) }
        // Kota berpagar rapat atau puncak gunung: cukup mendarat di pulaunya.
        val pulau = pulauSekitar(tx, ty)
        val rapat = (if (nomor < 0) null else cariRapat(laut, kapal.pihak, hindari, cocok = { cari.nomorDaratan(it) == nomor }, nilai = nilai))
            ?: (if (pulau < 0) null else cariRapat(laut, kapal.pihak, hindari, cocok = { peta.pulau(it) == pulau }, nilai = nilai)) ?: return false
        berlabuh(kapal, rapat, tujuan)
        return true
    }

    /** Menurunkan penumpang di pantai terdekat dari tempat [kapal] sekarang. */
    fun turun(kapal: Warga): Boolean {
        if (kapal.penumpang.isEmpty()) return false
        val rapat = cariRapat(perairan(kapal), kapal.pihak, cocok = { true }) { ax, ay -> hypot(ax - kapal.x, ay - kapal.y) } ?: return false
        berlabuh(kapal, rapat, rapat.darat)
        return true
    }

    private fun berlabuh(kapal: Warga, rapat: Rapat, tujuan: Int) {
        p.batalkan(kapal)
        kapal.jalur.clear()
        kapal.mendarat = tujuan
        kapal.titikDarat = rapat.darat
        kapal.lamaTurun = 0f
        if (rapat.laut != p.petak(kapal)) p.tuju(kapal, rapat.laut)
    }

    private fun pulauSekitar(tx: Int, ty: Int): Int {
        for (r in 0..6) for (dy in -r..r) for (dx in -r..r) {
            if (maxOf(abs(dx), abs(dy)) != r || tx + dx !in 0 until lebar || ty + dy !in 0 until peta.tinggi) continue
            val pulau = peta.pulau((ty + dy) * lebar + tx + dx)
            if (pulau >= 0) return pulau
        }
        return -1
    }

    /** Kapal yang sudah merapat menurunkan penumpangnya satu per satu. */
    fun majukanTurun(kapal: Warga, detik: Float) {
        if (kapal.penumpang.isEmpty()) { kapal.mendarat = -1; return }
        kapal.lamaTurun += detik
        if (kapal.lamaTurun < DETIK_TURUN) return
        kapal.lamaTurun = 0f
        val darat = kapal.titikDarat
        if (p.pencari[kapal.pihak].nomorDaratan(darat) < 0 || hypot(x(darat) - kapal.x, y(darat) - kapal.y) > JARAK_NAIK) {
            // Pantainya keburu tertutup bangunan, atau jalannya terputus: cari tempat lain.
            val rapat = cariRapat(perairan(kapal), kapal.pihak, cocok = { true }) { ax, ay -> hypot(ax - kapal.x, ay - kapal.y) }
            if (rapat == null) kapal.mendarat = -1 else berlabuh(kapal, rapat, kapal.mendarat)
            return
        }
        val w = kapal.penumpang[0]
        val t = lahanTurun(w, darat, JARI_TURUN) ?: return
        turunkan(w, t)
        if (kapal.mendarat != darat) p.berangkatkan(listOf(w), kapal.mendarat % lebar, kapal.mendarat / lebar)
    }

    private fun lahanTurun(w: Warga, darat: Int, jari: Float): Int? =
        p.tempatLapang(w, darat % lebar, darat / lebar, p.pencari[w.pihak].nomorDaratan(darat))
            ?.takeIf { hypot(x(it) - x(darat), y(it) - y(darat)) <= jari }

    private fun turunkan(w: Warga, t: Int) {
        w.diKapal?.dalamKapal?.remove(w)
        w.diKapal = null
        w.x = x(t)
        w.y = y(t)
        w.posX = w.x
        w.posY = w.y
    }

    /** Kapal karam: yang dekat pantai berenang ke darat dengan separuh nyawa, yang di laut lepas ikut tenggelam. */
    fun karam(kapal: Warga) {
        if (kapal.penumpang.isEmpty()) return
        val rapat = cariRapat(perairan(kapal), kapal.pihak, batas = JARAK_RENANG, cocok = { true }) { ax, ay -> hypot(ax - kapal.x, ay - kapal.y) }
        for (w in kapal.penumpang.toList()) {
            val t = rapat?.let { lahanTurun(w, it.darat, JARI_TURUN * 2) }
            if (t == null) w.nyawa = 0 else {
                turunkan(w, t)
                w.nyawa = maxOf(1, w.nyawa / 2)
            }
        }
        kapal.dalamKapal.clear()
    }

    companion object {
        /** Dari sembilan petak dermaga, paling sedikit sekian di air. */
        private const val AIR_DERMAGA = 5
        /** Petak di sekelilingnya yang harus laut lepas, dan yang harus tersambung ke kota. */
        private const val LAUT_DERMAGA = 4
        private const val DARAT_DERMAGA = 2
        /** Dari kapal ke orang yang naik atau petak pendaratan. */
        const val JARAK_NAIK = 3.4f
        private const val JEDA_CARI = 0.5f
        /** Berlayar lebih cepat daripada berjalan: kapal yang lebih banyak mendekat. */
        private const val BIAYA_KAPAL = 0.45f
        const val DETIK_TURUN = 0.25f
        private const val JARI_TURUN = 5f
        /** Kapal yang karam sedekat ini dari pantai: penumpangnya selamat. */
        const val JARAK_RENANG = 4f
        /** Dua kapal yang disuruh mendarat bersama merapat sejauh ini. */
        private const val JARAK_RAPAT = 2.5f
        // Sisi lurus lebih dulu, supaya kapal tampak benar-benar merapat.
        private val TETANGGA_X = intArrayOf(1, -1, 0, 0, 1, -1, 1, -1)
        private val TETANGGA_Y = intArrayOf(0, 0, 1, -1, 1, 1, -1, -1)
    }
}
