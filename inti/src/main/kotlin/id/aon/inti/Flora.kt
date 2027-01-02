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
