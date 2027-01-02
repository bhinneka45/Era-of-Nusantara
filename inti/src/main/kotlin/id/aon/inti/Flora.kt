package id.aon.inti

/** Tanaman yang digambar (berkas flora_<berkas>_<ragam>, dibuat tools/gambar_flora.py). */
enum class Tanaman(val berkas: String, val ragam: Int = 2, val tinggi: Boolean = true) {
    KELAPA("kelapa"), LONTAR("lontar"), AREN("aren"), NIPAH("nipah"), BAKAU("bakau"), KETAPANG("ketapang"),
    BERINGIN("beringin"), JATI("jati"), MERANTI("meranti"), RANDU("randu"), BAMBU("bambu"), PAKIS("pakis"), PINUS("pinus"),

    PISANG("pisang", 1), SUKUN("sukun", 1), NANGKA("nangka", 1), DURIAN("durian", 1), MANGGA("mangga", 1),
    RAMBUTAN("rambutan", 1), SAGU("sagu", 1),
    TALAS("talas", 1, false), UWI("uwi", 1, false), GEMBILI("gembili", 1, false), SUWEG("suweg", 1, false),
}

/** Bagian kepulauan pada peta permainan [Nusantara], untuk memilih tanaman yang cocok. */
enum class Bentang { SUMATRA, JAWA, KALIMANTAN, NUSA_TENGGARA, SULAWESI, MALUKU, PAPUA }

/**
 * Memilih rupa tanaman menurut bentang alam. Hanya urusan gambar: aturan permainan tetap
 * mengenal kayu dan makanan saja. Hasilnya sama untuk petak yang sama.
 */
object Flora {
    fun bentang(x: Int, y: Int): Bentang = when {
        x >= 625 && y < 235 -> Bentang.PAPUA
        x >= 336 && y >= 210 -> Bentang.NUSA_TENGGARA
        x >= 468 -> Bentang.MALUKU
        x >= 345 -> Bentang.SULAWESI
        x >= 160 && y >= 185 -> Bentang.JAWA
        x >= 190 -> Bentang.KALIMANTAN
        else -> Bentang.SUMATRA
    }

    private fun dekat(peta: Peta, x: Int, y: Int, medan: Medan, jauh: Int): Boolean {
        for (dy in -jauh..jauh) for (dx in -jauh..jauh) {
            val tx = x + dx
            val ty = y + dy
            if (tx in 0 until peta.lebar && ty in 0 until peta.tinggi && peta.medan(tx, ty) == medan) return true
        }
        return false
    }

    /** Satu rumpun 4 x 4 petak umumnya sejenis, sesekali diselingi jenis lain. */
    private fun pilih(daftar: List<Tanaman>, x: Int, y: Int): Tanaman {
        val selang = Peta.acak(x + 101, y + 57)
        val benih = if (selang % 100 < 25) selang / 100 else Peta.acak(x / 4 + 31, y / 4 + 17)
        return daftar[benih % daftar.size]
    }

    /** Pohon kayu di petak ini. */
    fun pohon(peta: Peta, x: Int, y: Int): Tanaman {
        val bentang = bentang(x, y)
        // Beringin besar dan jarang.
        if (Peta.acak(x + 5, y + 91) % 100 < 2) return Tanaman.BERINGIN
        val daftar = when {
            dekat(peta, x, y, Medan.LAUT, 2) -> listOf(Tanaman.BAKAU, Tanaman.NIPAH, Tanaman.KETAPANG, Tanaman.KELAPA)
            dekat(peta, x, y, Medan.SUNGAI, 1) -> listOf(Tanaman.BAMBU, Tanaman.AREN, Tanaman.NIPAH)
            dekat(peta, x, y, Medan.GUNUNG, 2) ->
                if (bentang == Bentang.SUMATRA) listOf(Tanaman.PINUS, Tanaman.PAKIS, Tanaman.PINUS)
                else listOf(Tanaman.PAKIS, Tanaman.BAMBU, Tanaman.AREN)
            else -> when (bentang) {
                Bentang.SUMATRA, Bentang.KALIMANTAN -> listOf(Tanaman.MERANTI, Tanaman.MERANTI, Tanaman.AREN, Tanaman.BAMBU)
                Bentang.JAWA -> listOf(Tanaman.JATI, Tanaman.JATI, Tanaman.RANDU, Tanaman.AREN, Tanaman.BAMBU)
                Bentang.NUSA_TENGGARA -> listOf(Tanaman.LONTAR, Tanaman.LONTAR, Tanaman.JATI, Tanaman.RANDU)
                Bentang.SULAWESI -> listOf(Tanaman.MERANTI, Tanaman.AREN, Tanaman.BAMBU, Tanaman.RANDU)
                Bentang.MALUKU, Bentang.PAPUA -> listOf(Tanaman.MERANTI, Tanaman.PAKIS, Tanaman.AREN)
            }
        }
        return pilih(daftar, x, y)
    }

    /** Pohon hiasan di petak pantai kosong. */
    fun pantai(x: Int, y: Int): Tanaman = if (Peta.acak(x + 3, y + 29) % 100 < 75) Tanaman.KELAPA else Tanaman.KETAPANG

    /**
     * Hiasan tanah di petak ini, rumput dulu lalu semak atau bunga. Hanya melihat medan, karena
     * dipanggil dari utas yang menggambar tanah.
     */
    fun hiasan(peta: Peta, x: Int, y: Int): List<Hijauan> {
        val medan = peta.medan(x, y)
        if (medan != Medan.DATARAN && medan != Medan.HUTAN && medan != Medan.PANTAI) return emptyList()
        var a = Peta.acak(x * 3 + 1, y * 5 + 2)
        fun lagi(i: Int): Int {
            a = Peta.acak(a, i)
            return a
        }
        val rumpun = Peta.acak(x / 3 + 43, y / 3 + 7)
        val hasil = ArrayList<Hijauan>(5)
        if (medan == Medan.PANTAI) {
            if (lagi(1) % 100 < 7) hasil.add(Hijauan.PANDAN)
            return hasil
        }
        val hutan = medan == Medan.HUTAN
        val kering = bentang(x, y) == Bentang.NUSA_TENGGARA
        repeat(1 + a % 3) { hasil.add(if (kering && lagi(it) % 4 != 0) Hijauan.KERING else Hijauan.PENDEK) }
        // Rumput tinggi tumbuh berumpun, menurut dekat tidaknya air.
        if (rumpun % 100 < 22 && lagi(5) % 100 < 45) {
            hasil.add(
                when {
                    dekat(peta, x, y, Medan.SUNGAI, 1) -> Hijauan.GELAGAH
                    dekat(peta, x, y, Medan.LAUT, 2) -> Hijauan.PURUN
                    kering -> Hijauan.KERING
                    hutan || rumpun / 100 % 2 == 0 -> Hijauan.TEKI
                    else -> Hijauan.ALANG
                }
            )
        }
        val acak = lagi(7) % 100
        val pilih = rumpun / 1000
        if (hutan) {
            if (acak < 12) {
                val semak = if (dekat(peta, x, y, Medan.SUNGAI, 2)) listOf(Hijauan.KELADI, Hijauan.SUPLIR)
                else listOf(Hijauan.RIMBA, Hijauan.SUPLIR, Hijauan.RIMBA, Hijauan.KELADI)
                hasil.add(semak[pilih % semak.size])
            } else if (acak < 18) hasil.add(Hijauan.HARENDONG)
        } else {
            if (acak < 15) {
                val bunga = listOf(Hijauan.TEMBELEKAN, Hijauan.HARENDONG, Hijauan.MELATI, Hijauan.SEPATU, Hijauan.SOKA)
                hasil.add(bunga[pilih % bunga.size])
            } else if (acak < 19) {
                val semak = listOf(Hijauan.PURING, Hijauan.HANJUANG, Hijauan.RIMBA)
                hasil.add(semak[pilih % semak.size])
            } else if (acak == 19) hasil.add(Hijauan.KAMBOJA)
        }
        return hasil
    }

    /** Tanaman pangan di petak ini; null = semak buah. */
    fun pangan(peta: Peta, x: Int, y: Int): Tanaman? {
        if (peta.medan(x, y) == Medan.LAUT) return null
        val daftar = when (bentang(x, y)) {
            Bentang.SUMATRA -> listOf(null, Tanaman.PISANG, Tanaman.DURIAN, Tanaman.RAMBUTAN, Tanaman.TALAS, Tanaman.NANGKA)
            Bentang.JAWA -> listOf(null, Tanaman.PISANG, Tanaman.NANGKA, Tanaman.MANGGA, Tanaman.GEMBILI, Tanaman.UWI, Tanaman.SUWEG)
            Bentang.KALIMANTAN -> listOf(null, Tanaman.DURIAN, Tanaman.RAMBUTAN, Tanaman.TALAS, Tanaman.PISANG)
            Bentang.NUSA_TENGGARA -> listOf(null, Tanaman.MANGGA, Tanaman.UWI, Tanaman.GEMBILI, Tanaman.SUWEG)
            Bentang.SULAWESI -> listOf(null, Tanaman.SAGU, Tanaman.SUKUN, Tanaman.PISANG, Tanaman.TALAS)
            Bentang.MALUKU, Bentang.PAPUA -> listOf(null, Tanaman.SAGU, Tanaman.SUKUN, Tanaman.TALAS, Tanaman.UWI, Tanaman.PISANG)
        }
        return daftar[Peta.acak(x / 4 + 13, y / 4 + 71) % daftar.size]
    }
}

/** Hiasan tanah (berkas hijau_<berkas>_<ragam>): tidak bisa dipanen dan tidak menghalangi. */
enum class Hijauan(val berkas: String, val ragam: Int = 1) {
    PENDEK("pendek", 3), ALANG("alang", 2), TEKI("teki", 2), GELAGAH("gelagah", 2), PURUN("purun", 2), KERING("kering", 3),
    SEPATU("sepatu"), MELATI("melati"), HARENDONG("harendong"), TEMBELEKAN("tembelekan"), SOKA("soka"), KAMBOJA("kamboja"),
    PANDAN("pandan"), KELADI("keladi"), SUPLIR("suplir"), PURING("puring"), HANJUANG("hanjuang"), RIMBA("rimba"),
}
