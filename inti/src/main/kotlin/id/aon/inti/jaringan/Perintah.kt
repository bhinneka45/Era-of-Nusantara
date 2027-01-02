package id.aon.inti.jaringan

/**
 * Satu perintah pemain, cukup kecil untuk dikirim ke semua HP. [unit] dan bangunan ditunjuk dengan
 * id tetapnya; petak dan pilihan lain ada di [angka], urutannya diterangkan di tiap [Jenis].
 */
class Perintah(val jenis: Jenis, val unit: List<Int> = emptyList(), vararg val angka: Int) {
    /** [kode] dipakai di jaringan: jangan mengubah yang sudah ada. [banyak] = banyaknya [angka]. */
    enum class Jenis(val kode: String, val banyak: Int, val perluUnit: Boolean = true) {
        /** x, y */
        JALAN("j", 2),
        /** id unit lawan */
        SERANG_UNIT("su", 1),
        /** id bangunan lawan */
        SERANG_GEDUNG("sg", 1),
        /** x, y */
        KUMPULKAN("k", 2),
        /** x, y */
        BERSIHKAN("b", 2),
        /** id ladang */
        GARAP("g", 1),
        /** jenis bangunan, x, y */
        BANGUN("d", 3),
        /** id bangunan: melanjutkan atau memperbaiki */
        LANJUTKAN("l", 1),
        /** jenis pagar, x0, y0, x1, y1 */
        PAGAR("p", 5),
        /** id menara */
        ISI_MENARA("im", 1),
        /** id menara */
        KOSONGKAN_MENARA("km", 1, false),
        /** id ruas pagar */
        GERBANG("gb", 1, false),
        /** id bangunan */
        BONGKAR("bk", 1, false),
        /** id kandang */
        PINTU("pt", 1, false),
        /** id bangunan, jenis latihan */
        LATIH("lt", 2, false),
        /** id bangunan, x, y */
        TITIK_KUMPUL("tk", 3, false),
        NAIK_ZAMAN("z", 0, false),
        /** jenis ilmu */
        TEMPA("t", 1, false),
        /** 1 = berlindung, 0 = kembali bekerja */
        KENTONGAN("kt", 1, false),
        /** id kapal yang dinaiki */
        NAIK_KAPAL("nk", 1),
        /** kapal-kapal yang menurunkan penumpangnya di pantai terdekat */
        TURUN_KAPAL("tr", 0),
        /** id bangunan, x, y */
        PINDAH("ph", 3, false),
        /** id bangunan, 1 = warga yang menganggur, 0 = yang sudah bertugas */
        TEMPATKAN("tp", 2, false),
        /** x, y sumber atau ladang; 1 = warga yang menganggur, 0 = yang sudah bertugas */
        KERAHKAN("kr", 3, false),
        /** nomor sikap */
        SIKAP("sk", 1),
        /** id bangunan, nomor sikap bawaannya */
        SIKAP_BARAK("sb", 2, false),
        /** jenis sumber daya, satu paket */
        JUAL("jl", 1, false),
        BELI("bl", 1, false),
        /** nomor kampung */
        UPETI("up", 1, false),
        /** nomor wilayah vasal, penjaga yang dikunci (-1 = terdekat) */
        SERBU("sbk", 2),
        /** nomor kampung */
        JALAN_VASAL("jv", 1, false),
        /** id pasar atau dermaga */
        PEDAGANG("pd", 1, false),
        /** 1 = mulai menjelajah, 0 = berhenti */
        JELAJAH("jh", 1),
        /** id kapal asing, jenis sumber yang dijual (-1 = tolak) */
        TAWARAN("tw", 2, false),
    }

    fun tulis() = "${jenis.kode};${unit.joinToString(",")};${angka.joinToString(",")}"

    companion object {
        private const val UNIT_MAKS = 1000
        private val MENURUT_KODE = Jenis.values().associateBy { it.kode }

        /** null bila rusak: perintah dari jaringan tidak pernah dipercaya begitu saja. */
        fun baca(isi: String): Perintah? {
            val bagian = isi.split(';')
            if (bagian.size != 3) return null
            val jenis = MENURUT_KODE[bagian[0]] ?: return null
            val unit = deret(bagian[1]) ?: return null
            val angka = deret(bagian[2]) ?: return null
            if (angka.size != jenis.banyak || unit.size > UNIT_MAKS || unit.isEmpty() && jenis.perluUnit) return null
            return Perintah(jenis, unit.distinct(), *angka.toIntArray())
        }

        private fun deret(s: String): List<Int>? {
            if (s.isEmpty()) return emptyList()
            return s.split(',').map { it.toIntOrNull() ?: return null }
        }
    }
}
