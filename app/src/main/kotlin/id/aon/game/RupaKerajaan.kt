package id.aon.game

import android.graphics.Bitmap
import android.graphics.Color
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import kotlin.math.sqrt

/**
 * Rupa satu kerajaan. Bangunan pusat, rumah, istana, lumbung, dan baraknya punya gambar sendiri.
 * Orang, kapal, dermaga, menara, benteng, bengkel, balai tabib, dan pasar memakai gambar [rumpun] ("sriwijaya" atau
 * "melayu", juga menentukan musiknya) yang kainnya diganti menjadi [warna]. Satuan khas bergambar sendiri.
 */
class RupaKerajaan private constructor(val kode: String, val rumpun: String, val warna: Int) {
    val pewarna = if (kode == rumpun) null else Pewarna(rumpun, warna)

    /** Nama gambar bangunan [jenis] yang sudah jadi; [ragam] = pilihan rumah, zaman istana dan pasar, menara berisi, atau sisi darat dermaga. */
    fun gedung(jenis: JenisBangunan, ragam: Int = 0): String {
        val nama = jenis.name.lowercase()
        return when (jenis) {
            JenisBangunan.CANDI, JenisBangunan.LUMBUNG, JenisBangunan.BARAK -> "${nama}_$kode"
            JenisBangunan.RUMAH, JenisBangunan.ISTANA -> "${nama}_${kode}_$ragam"
            JenisBangunan.MENARA -> "menara_${rumpun}_$ragam"
            JenisBangunan.BENGKEL, JenisBangunan.BALAI_TABIB, JenisBangunan.BENTENG -> "${nama}_$rumpun"
            JenisBangunan.BALAI_SANDI -> "balai_tabib_$rumpun"
            JenisBangunan.DERMAGA, JenisBangunan.PASAR -> "${nama}_${rumpun}_$ragam"
            JenisBangunan.PAGAR -> "pagar_kayu"
            JenisBangunan.GERBANG_KAYU -> "gerbang_kayu_0_0"
            JenisBangunan.GERBANG_BATA -> "gerbang_${rumpun}_0_0"
            else -> nama // kebun, sawah, kandang
        }
    }

    /** Akhiran nama gambar lantai dan gapura alun-alun: tanah padat di Wanua, lalu bahan khas kerajaannya. */
    fun lantaiAlun(zaman: Int) = if (zaman == 0) "0" else "${if (kode in BERBATA) "bata" else if (kode in BERBATU) "batu" else "karang"}_$zaman"

    /** Bangunan bergambar sendiri sudah memakai warna kerajaannya; yang lain perlu [pewarna]. */
    fun warnaGedung(jenis: JenisBangunan) = pewarna.takeIf { jenis in BERSAMA }

    /** Gambar orang yang sedang diam menghadap pemain. */
    fun orang(jenis: JenisUnit) = jenis.khas?.let { "khas_${it.kerajaan}_0_${Postur.arahIkon(jenis)}" } ?: when (jenis) {
        JenisUnit.WARGA -> "warga_${rumpun}_1_0"
        JenisUnit.PRAJURIT -> "prajurit${if (rumpun == "sriwijaya") "" else "_$rumpun"}_0_1"
        JenisUnit.JAGABAYA -> "pendekar_${rumpun}_0_1"
        JenisUnit.PENYUSUP -> "telik_${rumpun}_0_1"
        // Kapal tampak dari samping; jung dengan layar terkembang.
        JenisUnit.PERAHU, JenisUnit.LANCARAN -> "${jenis.name.lowercase()}_${rumpun}_0_7"
        JenisUnit.JUNG, JenisUnit.JUNG_PERANG -> "${jenis.name.lowercase()}_${rumpun}_1_7"
        else -> "${jenis.name.lowercase()}_${rumpun}_0_1"
    }

    companion object {
        private val BERSAMA = setOf(
            JenisBangunan.MENARA, JenisBangunan.BENGKEL, JenisBangunan.BALAI_TABIB, JenisBangunan.BALAI_SANDI, JenisBangunan.BENTENG, JenisBangunan.GERBANG_BATA,
            JenisBangunan.DERMAGA, JenisBangunan.PASAR,
        )
        /** Bahan alun-alunnya, sama dengan LANTAI di tools/gambar_kota.py; yang tidak disebut memakai batu karang. */
        private val BERBATA = setOf("sriwijaya", "melayu", "majapahit", "pajajaran", "bali", "selaparang", "tanjungpura", "dipa", "kutai", "gowa")
        private val BERBATU = setOf("mataram", "bima", "larantuka", "luwu", "sahulau", "umalulu")
        private val semua = listOf(
            RupaKerajaan("pasai", "melayu", Color.rgb(84, 150, 58)),
            RupaKerajaan("melayu", "melayu", Color.rgb(36, 128, 112)),
            RupaKerajaan("sriwijaya", "sriwijaya", Color.rgb(196, 44, 50)),
            RupaKerajaan("pajajaran", "sriwijaya", Color.rgb(58, 118, 196)),
            RupaKerajaan("mataram", "sriwijaya", Color.rgb(176, 108, 46)),
            RupaKerajaan("majapahit", "sriwijaya", Color.rgb(150, 44, 112)),
            RupaKerajaan("bali", "sriwijaya", Color.rgb(224, 216, 196)),
            RupaKerajaan("selaparang", "sriwijaya", Color.rgb(116, 84, 184)),
            RupaKerajaan("bima", "melayu", Color.rgb(44, 66, 142)),
            RupaKerajaan("umalulu", "sriwijaya", Color.rgb(116, 62, 40)),
            RupaKerajaan("larantuka", "melayu", Color.rgb(74, 172, 178)),
            RupaKerajaan("wehali", "sriwijaya", Color.rgb(226, 104, 78)),
            RupaKerajaan("tanjungpura", "melayu", Color.rgb(108, 116, 48)),
            RupaKerajaan("dipa", "melayu", Color.rgb(206, 128, 172)),
            RupaKerajaan("kutai", "sriwijaya", Color.rgb(232, 190, 52)),
            RupaKerajaan("gowa", "melayu", Color.rgb(212, 58, 122)),
            RupaKerajaan("luwu", "melayu", Color.rgb(230, 130, 32)),
            RupaKerajaan("ternate", "melayu", Color.rgb(30, 86, 62)),
            RupaKerajaan("jailolo", "melayu", Color.rgb(164, 186, 58)),
            RupaKerajaan("sahulau", "sriwijaya", Color.rgb(92, 104, 122)),
            RupaKerajaan("onin", "sriwijaya", Color.rgb(58, 54, 56)),
        ).associateBy { it.kode }

        fun dari(kode: String) = semua.getValue(kode)
    }
}

/**
 * Mengganti warna kain sebuah [rumpun] (merah Sriwijaya atau hijau Melayu) dengan [ke]. Gelap
 * terangnya dipertahankan, dan warna lain seperti kulit, kayu, dan emas tidak tersentuh.
 */
class Pewarna(rumpun: String, private val ke: Int) {
    /** Arah warna yang dicari, dan kecerahannya di tempat terang. */
    private val r: Float
    private val g: Float
    private val b: Float
    private val terang: Float

    init {
        val c = if (rumpun == "sriwijaya") floatArrayOf(178f, 42f, 48f) else floatArrayOf(39f, 111f, 94f)
        terang = sqrt(c[0] * c[0] + c[1] * c[1] + c[2] * c[2])
        r = c[0] / terang
        g = c[1] / terang
        b = c[2] / terang
    }

    fun ubah(asal: Bitmap): Bitmap {
        val piksel = IntArray(asal.width * asal.height)
        asal.getPixels(piksel, 0, asal.width, 0, 0, asal.width, asal.height)
        val kr = Color.red(ke) / terang
        val kg = Color.green(ke) / terang
        val kb = Color.blue(ke) / terang
        for (i in piksel.indices) {
            val p = piksel[i]
            if (p ushr 24 < 40) continue
            val pr = (p shr 16 and 255).toFloat()
            val pg = (p shr 8 and 255).toFloat()
            val pb = (p and 255).toFloat()
            val n = sqrt(pr * pr + pg * pg + pb * pb)
            if (n < 24f) continue
            val dr = pr / n - r
            val dg = pg / n - g
            val db = pb / n - b
            val jauh = sqrt(dr * dr + dg * dg + db * db)
            if (jauh >= LEPAS) continue
            // Di tepi kain warnanya bercampur dengan sekitarnya, jadi peralihannya dihaluskan.
            val w = ((LEPAS - jauh) / (LEPAS - PENUH)).coerceAtMost(1f)
            fun campur(lama: Float, baru: Float) = (lama + (baru - lama) * w).coerceIn(0f, 255f).toInt()
            piksel[i] = (p and 0xff000000.toInt()) or (campur(pr, n * kr) shl 16) or (campur(pg, n * kg) shl 8) or campur(pb, n * kb)
        }
        return Bitmap.createBitmap(piksel, asal.width, asal.height, Bitmap.Config.ARGB_8888)
    }

    private companion object {
        /** Jarak arah warna yang diganti seluruhnya, dan yang mulai dibiarkan. */
        const val PENUH = 0.16f
        const val LEPAS = 0.26f
    }
}
