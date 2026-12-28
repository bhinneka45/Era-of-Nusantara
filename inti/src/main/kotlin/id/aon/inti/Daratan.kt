package id.aon.inti

/**
 * Petak mana saja yang saling tersambung lewat darat. Dihitung sekali untuk semua kerajaan dengan
 * gerbang dianggap tertutup; gerbang milik suatu pihak lalu menyambung daratan di kedua sisinya
 * hanya bagi pihak itu. Perubahan kecil (pohon habis, bangunan berdiri) hanya menghitung ulang
 * yang perlu, sebab petanya besar.
 */
internal class Daratan(private val peta: Peta) {
    private val lebar = peta.lebar
    private val n = peta.lebar * peta.tinggi
    private val dasar = IntArray(n) { -1 }
    private var berikut = 0
    private val antre = IntArray(n)
    /** Dinaikkan tiap kali [dasar] atau gerbang berubah. */
    private var versi = 1

    /** Gabungan daratan lewat gerbang, per pihak: nomor daratan (atau n + petak gerbang) ke induknya. */
    private class Sambungan {
        var versi = 0
        val induk = HashMap<Int, Int>()
        fun akar(i: Int): Int {
            var a = i
            while (true) a = induk[a] ?: return a
        }
    }
    private val sambungan = ArrayList<Sambungan>()

    init { hitung() }

    private fun bisa(x: Int, y: Int) = peta.bisaDilaluiSemua(x, y)

    private inline fun tetangga(p: Int, aksi: (Int) -> Unit) {
        val x = p % lebar
        val y = p / lebar
        for (dy in -1..1) for (dx in -1..1) {
            if (dx == 0 && dy == 0 || !bisa(x + dx, y + dy) || !peta.tembusPagar(x, y, x + dx, y + dy)) continue
            if (dx != 0 && dy != 0 && (!bisa(x + dx, y) || !bisa(x, y + dy))) continue
            aksi((y + dy) * lebar + x + dx)
        }
    }

    /** Hitung semuanya dari awal. */
    fun hitung() {
        versi++
        dasar.fill(-1)
        berikut = 0
        for (awal in 0 until n) if (dasar[awal] < 0 && bisa(awal % lebar, awal / lebar)) isi(awal)
    }

    /** Beri nomor baru kepada semua petak yang tersambung dengan [awal]. */
    private fun isi(awal: Int) {
        val nomor = berikut++
        var depan = 0
        var belakang = 0
        antre[belakang++] = awal
        dasar[awal] = nomor
        while (depan < belakang) tetangga(antre[depan++]) { t ->
            if (dasar[t] != nomor) { dasar[t] = nomor; antre[belakang++] = t }
        }
    }

    fun nomor(petak: Int, pihak: Int): Int {
        val d = dasar[petak]
        if (!peta.adaGerbangBerdiri) return d
        while (sambungan.size <= pihak) sambungan.add(Sambungan())
        val s = sambungan[pihak]
        if (s.versi != versi) sambung(s, pihak)
        if (d >= 0) return if (s.induk.isEmpty()) d else s.akar(d)
        return if (peta.pemilikGerbang(petak) == pihak) s.akar(n + petak) else -1
    }

    private fun sambung(s: Sambungan, pihak: Int) {
        s.versi = versi
        s.induk.clear()
        for (g in peta.daftarGerbang) {
            if (peta.pemilikGerbang(g) != pihak) continue
            val x = g % lebar
            val y = g / lebar
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0 || !peta.bisaDilalui(x + dx, y + dy, pihak)) continue
                if (dx != 0 && dy != 0 && (!peta.bisaDilalui(x + dx, y, pihak) || !peta.bisaDilalui(x, y + dy, pihak))) continue
                if (!peta.tembusPagar(x, y, x + dx, y + dy)) continue
                val t = (y + dy) * lebar + x + dx
                val a = s.akar(n + g)
                val b = s.akar(if (dasar[t] >= 0) dasar[t] else n + t)
                if (a != b) s.induk[maxOf(a, b)] = minOf(a, b)
            }
        }
    }

    /** Petak [p] baru terbuka: masuk ke daratan tetangganya, dan menyatukan yang jadi tersambung. */
    fun buka(p: Int) {
        if (!bisa(p % lebar, p / lebar)) return
        versi++
        var nomor = dasar[p]
        var lain: IntArray? = null
        var banyak = 0
        tetangga(p) { t ->
            val d = dasar[t]
            if (d >= 0 && d != nomor) {
                if (nomor < 0) nomor = d
                else {
                    val l = lain ?: IntArray(8).also { lain = it }
                    if ((0 until banyak).none { l[it] == d }) l[banyak++] = d
                }
            }
        }
        dasar[p] = if (nomor >= 0) nomor else berikut++
        if (banyak == 0) return
        val l = lain!!
        for (i in 0 until n) {
            val d = dasar[i]
            if (d < 0 || d == nomor) continue
            for (k in 0 until banyak) if (l[k] == d) { dasar[i] = nomor; break }
        }
    }

    /** Petak di kotak ini berubah: tertutup bangunan, dipagari, atau terbuka lagi. */
    fun ubah(x0: Int, y0: Int, x1: Int, y1: Int) {
        versi++
        val a0 = maxOf(0, x0 - 1)
        val a1 = minOf(lebar - 1, x1 + 1)
        val b0 = maxOf(0, y0 - 1)
        val b1 = minOf(peta.tinggi - 1, y1 + 1)
        // Yang tertutup keluar dulu, supaya sisanya diperiksa apakah masih tersambung.
        for (y in y0..y1) for (x in x0..x1) if (x in 0 until lebar && y in 0 until peta.tinggi && !bisa(x, y)) dasar[y * lebar + x] = -1
        // Petak di dalam dan di tepi kotak yang masih bernomor sama harus tetap saling terjangkau.
        val sisa = ArrayList<Int>()
        for (y in b0..b1) for (x in a0..a1) if (dasar[y * lebar + x] >= 0) sisa.add(y * lebar + x)
        val dilihat = HashSet<Int>()
        val tunggu = ArrayDeque<Int>()
        val beres = HashSet<Int>()
        for (awal in sisa) {
            if (awal in dilihat) continue
            val nomor = dasar[awal]
            if (nomor in beres) {
                // Sekelompok lain bernomor sama yang tidak tersambung di sekitar sini.
                isi(awal)
                for (p in sisa) if (dasar[p] == dasar[awal]) dilihat.add(p)
                beres.add(dasar[awal])
                continue
            }
            beres.add(nomor)
            tunggu.add(awal)
            dilihat.add(awal)
            while (tunggu.isNotEmpty()) tetangga(tunggu.removeFirst()) { t ->
                val x = t % lebar
                val y = t / lebar
                if (dasar[t] == nomor && x in x0 - 4..x1 + 4 && y in y0 - 4..y1 + 4 && dilihat.add(t)) tunggu.add(t)
            }
        }
        // Yang baru terbuka disambungkan ke sekitarnya.
        for (y in y0..y1) for (x in x0..x1) if (x in 0 until lebar && y in 0 until peta.tinggi) buka(y * lebar + x)
    }
}
