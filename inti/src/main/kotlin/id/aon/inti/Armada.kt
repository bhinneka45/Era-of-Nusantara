package id.aon.inti

/**
 * Kapal-kapal kerajaan yang dijalankan komputer: melatih kapal yang diperlukan, membawa gelombang
 * serangan menyeberang, menjemput pasukan yang tertinggal di pulau lain, dan menjaga laut di depan kota.
 */
internal class Armada(private val permainan: Permainan, private val s: Pihak) {
    private val peta get() = permainan.peta
    private val tingkat get() = s.kesulitan

    enum class Tahap { SIAGA, NAIK, BERLAYAR }
    var tahap = Tahap.SIAGA
    /** Detik permainan saat [tahap] dimulai, dan petak yang dituju rombongannya. */
    var sejak = 0f
    var tujuan = -1

    private val dermaga get() = s.gedung.firstOrNull { it.jenis.pesisir && it.selesai && !it.runtuh }
    private fun kapal(jenis: JenisUnit) = s.unit.filter { it.jenis == jenis && it.nyawa > 0 }
    /** Kapal perang cepatnya: yang khas kerajaannya bila ada. */
    private val gesit = Latihan.khas(s.kerajaan.kode)?.takeIf { it.unit.golongan == JenisUnit.LANCARAN } ?: Latihan.LANCARAN
    private val perang get() = s.unit.filter { it.jenis.laut && it.tempur && it.nyawa > 0 }
    private val pulauSendiri get() = pulau(s)

    private fun pulau(o: Pihak) = peta.pulau(o.kerajaan.y.toInt() * peta.lebar + o.kerajaan.x.toInt())
    fun pulau(w: Warga) = peta.pulau(permainan.petak(w))

    /** Pasukan darat yang berada di pulau sendiri; sisanya sedang menyeberang atau tertinggal. */
    fun diRumah(w: Warga) = w.diKapal == null && pulau(w) == pulauSendiri

    /** Depan pintu pusat kota [o]: tempat penumpang meneruskan perjalanan sesudah mendarat. */
    private fun depanKota(o: Pihak) = permainan.kota.pintu(o.candi) ?: (o.candi.y * peta.lebar + o.candi.x)

    /** Lawan yang diincar ada di seberang laut. */
    private fun seberang(lawan: Pihak?) = lawan != null && !permainan.sedaratan(s, lawan)

    fun perluDermaga(lawan: Pihak?) = s.gedung.none { it.jenis.pesisir && !it.runtuh } &&
        permainan.waktu >= tingkat.seranganPertama * SAAT_DERMAGA && (seberang(lawan) || tingkat.perahu > 0)

    /** Lawannya di seberang, tetapi dermaga atau jungnya belum cukup untuk berangkat. */
    fun butuhKayu(lawan: Pihak?, gelombang: Int) = seberang(lawan) && permainan.waktu >= tingkat.seranganPertama * SAAT_DERMAGA &&
        (dermaga == null || s.unit.count { it.jenis == JenisUnit.JUNG && it.nyawa > 0 } < jungPerlu(gelombang))

    /** Lawannya di seberang dan jung pertamanya belum ada maupun dibayar: kayunya didahulukan untuk itu. */
    fun menungguJung(lawan: Pihak?) = seberang(lawan) && permainan.waktu >= tingkat.seranganPertama * SAAT_DERMAGA &&
        s.unit.none { it.jenis == JenisUnit.JUNG && it.nyawa > 0 } && dermaga?.daftarLatih?.contains(Latihan.JUNG) != true

    /** Lawannya di seberang, tetapi belum ada satu pun kapal perang yang mengawal ke sana. */
    fun tanpaPengawal(lawan: Pihak?) = seberang(lawan) && s.zaman >= gesit.zaman && tingkat.kapalPerang > 0 && dermaga != null && perang.isEmpty()

    private fun jungPerlu(gelombang: Int) = ((gelombang + JenisUnit.JUNG.muat - 1) / JenisUnit.JUNG.muat).coerceIn(1, JUNG_MAKS)

    /** Kapal berikutnya yang perlu dilatih; null bila sudah cukup. [gelombang] = banyaknya prajurit yang akan dikirim. */
    private fun perluKapal(lawan: Pihak?, gelombang: Int): Latihan? {
        val b = dermaga ?: return null
        fun ada(l: Latihan) = s.unit.count { it.jenis == l.unit && it.nyawa > 0 } + b.daftarLatih.count { it == l }
        val menyeberang = seberang(lawan)
        val terdampar = terdampar().isNotEmpty()
        val jung = when {
            menyeberang -> jungPerlu(gelombang)
            terdampar -> 1
            else -> 0
        }
        val musuhLaut = lawan != null && lawan.unit.any { it.jenis.laut && it.tempur }
        val pengawal = if (menyeberang || musuhLaut) tingkat.kapalPerang else minOf(1, tingkat.kapalPerang)
        val berat = if (s.zaman >= Latihan.JUNG_PERANG.zaman && menyeberang) tingkat.kapalPerang / 3 else 0
        return when {
            ada(Latihan.JUNG) < minOf(1, jung) -> Latihan.JUNG
            ada(Latihan.PERAHU) < minOf(1, tingkat.perahu) -> Latihan.PERAHU
            ada(Latihan.JUNG) < jung -> Latihan.JUNG
            ada(Latihan.PERAHU) < tingkat.perahu -> Latihan.PERAHU
            s.zaman >= gesit.zaman && ada(gesit) < pengawal -> gesit
            ada(Latihan.JUNG_PERANG) < berat -> Latihan.JUNG_PERANG
            else -> null
        }
    }

    /**
     * Latih satu kapal bila perlu, atau bila [hanyaKayu] hanya yang tidak memakan sumber lain.
     * true = biayanya sedang dikumpulkan, latihan lain ditahan dulu.
     */
    fun latih(lawan: Pihak?, gelombang: Int, hanyaKayu: Boolean = false): Boolean {
        val b = dermaga ?: return false
        if (b.antrean > 0) return false
        val l = perluKapal(lawan, gelombang) ?: return false
        if (hanyaKayu && l.biaya.any { it.first != Sumber.KAYU }) return false
        if (permainan.latih(b, l)) return false
        // Jung ditunggu, sebab tanpanya pasukan yang sudah siap tidak bisa berangkat; begitu pula pengawal pertamanya.
        return (l == Latihan.JUNG || l == gesit && tanpaPengawal(lawan)) && s.unit.count { it.tempur && !it.jenis.laut } >= gelombang && s.terisi + l.unit.tempat <= s.kapasitas
    }

    /** Pasukan yang tertinggal di pulau yang bukan pulaunya dan bukan pulau kerajaan yang sedang diserang. */
    fun terdampar(): List<Warga> = s.unit.filter {
        it.tempur && !it.jenis.laut && it.nyawa > 0 && !it.pegawai && it.diKapal == null && it.naikKe == null && it.incaran == null && it.incaranGedung == null &&
            pulau(it) != pulauSendiri && permainan.pihak.none { o -> o !== s && !o.kalah && pulau(o) == pulau(it) }
    }

    private fun jungLowong() = kapal(JenisUnit.JUNG).filter { it.mendarat < 0 && it.dalamKapal.isEmpty() }

    /** Pasukan [siaga] naik ke jung dan berlayar ke kota [lawan]. true = berangkat. */
    fun kirim(siaga: List<Warga>, lawan: Pihak): Boolean {
        if (tahap != Tahap.SIAGA) return false
        return muatkan(siaga, depanKota(lawan))
    }

    private fun muatkan(pasukan: List<Warga>, ke: Int): Boolean {
        val kapal = jungLowong()
        if (kapal.isEmpty() || pasukan.isEmpty()) return false
        val sisa = ArrayList(pasukan)
        var naik = 0
        for (k in kapal) {
            if (sisa.isEmpty()) break
            naik += permainan.pelayaran.naik(sisa, k)
            sisa.removeAll { it.naikKe != null }
        }
        if (naik == 0) return false
        for (w in pasukan) if (w.naikKe != null) { w.menyerbu = true; w.mundur = false }
        tahap = Tahap.NAIK
        sejak = permainan.waktu
        tujuan = ke
        return true
    }

    fun pikir(lawan: Pihak?) {
        when (tahap) {
            Tahap.SIAGA -> {
                val tertinggal = terdampar()
                if (tertinggal.isNotEmpty() && jungLowong().isNotEmpty()) {
                    // Cukup banyak: langsung ke sasaran berikutnya. Kalau tidak, pulang dulu.
                    val ke = if (lawan != null && seberang(lawan) && tertinggal.size >= ROMBONGAN) lawan else s
                    muatkan(tertinggal, depanKota(ke))
                }
            }
            Tahap.NAIK -> {
                val menunggu = s.unit.any { it.naikKe != null && it.nyawa > 0 }
                if (menunggu && permainan.waktu - sejak < LAMA_NAIK) return
                for (w in s.unit) if (w.naikKe != null) { w.naikKe = null; w.menyerbu = false; w.jalur.clear() }
                berlayar()
            }
            Tahap.BERLAYAR -> {
                val masih = kapal(JenisUnit.JUNG).filter { it.dalamKapal.isNotEmpty() }
                if (masih.isNotEmpty() && permainan.waktu - sejak < LAMA_BERLAYAR) {
                    // Tempat mendaratnya tertutup: coba lagi.
                    for (k in masih) if (k.mendarat < 0 && !k.berjalan) permainan.pelayaran.mendarat(k, tujuan % peta.lebar, tujuan / peta.lebar)
                    return
                }
                tahap = Tahap.SIAGA
                pulang(kapal(JenisUnit.JUNG))
            }
        }
        jagaLaut(lawan)
    }

    private fun berlayar() {
        val berangkat = kapal(JenisUnit.JUNG).filter { it.dalamKapal.isNotEmpty() }
        if (berangkat.isEmpty()) { tahap = Tahap.SIAGA; return }
        val dituju = ArrayList<Int>()
        for (k in berangkat) {
            if (!permainan.pelayaran.mendarat(k, tujuan % peta.lebar, tujuan / peta.lebar, dituju)) permainan.pelayaran.turun(k)
            k.jalur.lastOrNull()?.let { (x, y) -> dituju.add(y.toInt() * peta.lebar + x.toInt()) }
        }
        val kawal = perang
        if (kawal.isNotEmpty()) permainan.berangkatkan(kawal, tujuan % peta.lebar, tujuan / peta.lebar)
        for (w in kawal) w.menyerbu = true
        tahap = Tahap.BERLAYAR
        sejak = permainan.waktu
    }

    private fun pulang(kapal: List<Warga>) {
        val b = dermaga ?: return
        val jauh = kapal.filter { it.mendarat < 0 && hypot(it.x - b.x, it.y - b.y) > JARI_LABUH }
        if (jauh.isNotEmpty()) permainan.berangkatkan(jauh, b.x, b.y)
    }

    /** Kapal perang yang senggang menembaki kota yang diserang dari laut, atau kembali berjaga di depan dermaga. */
    private fun jagaLaut(lawan: Pihak?) {
        val b = dermaga
        for (w in perang) {
            if (w.berjalan || w.incaran != null || w.incaranGedung != null) continue
            if (w.menyerbu) {
                val sasaran = if (lawan == null || !seberang(lawan) || w.nyawa * 3 < w.nyawaPenuh || hypot(w.x - lawan.candi.x, w.y - lawan.candi.y) > JARI_KEPUNG) null
                    else lawan.gedung.filter { !it.runtuh && !it.jenis.dinding && hypot(it.x - w.x, it.y - w.y) <= JARI_KEPUNG && permainan.bisaDiserbu(w, it) }
                        .minWithOrNull(compareBy<Bangunan> { hypot(it.x - w.x, it.y - w.y) }.thenBy { it.id })
                // Selama pasukannya masih bertempur di sana, kapalnya menunggu.
                if (sasaran != null) { permainan.suruhSerang(listOf(w), null, sasaran); w.menyerbu = true; continue }
                if (tahap == Tahap.BERLAYAR) continue
                w.menyerbu = false
            }
            if (b == null) continue
            w.posX = b.x + 0.5f
            w.posY = b.y + 0.5f
            if (hypot(w.x - b.x, w.y - b.y) > JARI_LABUH) permainan.berangkatkan(listOf(w), b.x, b.y)
        }
    }

    companion object {
        /** Bagian dari waktu serangan pertama ketika dermaga mulai dibangun. */
        private const val SAAT_DERMAGA = 0.45f
        private const val JUNG_MAKS = 3
        private const val LAMA_NAIK = 45f
        private const val LAMA_BERLAYAR = 420f
        private const val ROMBONGAN = 5
        private const val JARI_LABUH = 8f
        private const val JARI_KEPUNG = 32f
    }
}
