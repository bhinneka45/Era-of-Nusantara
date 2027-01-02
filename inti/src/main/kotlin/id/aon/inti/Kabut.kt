package id.aon.inti

/**
 * Kabut wilayah satu pihak. Petak yang belum pernah dilihat gelap; yang pernah dilihat tetapi sedang tidak
 * terpantau berkabut tipis, dan lawan di sana tidak tampak. Hanya kerajaan pemain yang berkabut; komputer
 * tidak memakainya. [jelajah] ikut tersimpan, sedangkan yang terpantau dihitung ulang dari letak unit.
 */
class Kabut(val lebar: Int, val tinggi: Int) {
    internal val jelajah = BooleanArray(lebar * tinggi)
    private val saat = IntArray(lebar * tinggi)
    private var giliran = 1
    /** Naik tiap kali dihitung ulang, supaya layar tahu kapan melukisnya lagi. */
    var ubah = 0
        private set

    private fun ada(x: Int, y: Int) = x in 0 until lebar && y in 0 until tinggi
    fun dijelajahi(x: Int, y: Int) = ada(x, y) && jelajah[y * lebar + x]
    fun terpantau(x: Int, y: Int) = ada(x, y) && saat[y * lebar + x] == giliran

    internal fun mulaiHitung() {
        giliran++
        ubah++
    }

    /** Petak sejauh [jari] dari (x, y) terpantau; [tandai] = sekaligus tercatat sudah dijelajahi. */
    internal fun lihat(x: Int, y: Int, jari: Int, tandai: Boolean) {
        val batas = jari * jari + jari
        for (dy in -jari..jari) for (dx in -jari..jari) {
            if (dx * dx + dy * dy > batas || !ada(x + dx, y + dy)) continue
            val i = (y + dy) * lebar + x + dx
            saat[i] = giliran
            if (tandai) jelajah[i] = true
        }
    }

    /** Panjang ruas berselang-seling, dimulai dari yang belum dijelajahi. */
    internal fun tulis(k: Penulis) {
        val ruas = ArrayList<Int>()
        var nilai = false
        var n = 0
        for (b in jelajah) {
            if (b != nilai) {
                ruas.add(n)
                nilai = b
                n = 0
            }
            n++
        }
        ruas.add(n)
        k.daftar(ruas)
    }

    internal fun baca(k: Pembaca) {
        var i = 0
        var nilai = false
        for (n in k.daftar()) {
            jelajah.fill(nilai, i.coerceAtMost(jelajah.size), (i + n).coerceAtMost(jelajah.size))
            i += n
            nilai = !nilai
        }
    }

    companion object {
        /** Jarak pandang dalam petak. */
        const val PANDANG_ORANG = 7
        const val PANDANG_KAPAL = 9
        const val PANDANG_TELIK = 12
        const val PANDANG_JAGABAYA = 10
        const val PANDANG_GEDUNG = 6
        const val PANDANG_PAGAR = 3
        const val PANDANG_MENARA = 11
        const val PANDANG_WILAYAH = 10
    }
}

/** Hitung ulang yang terpantau tiap pihak pemain; [tandai] = sekaligus menambah yang sudah dijelajahi. */
internal fun Permainan.segarkanKabut(tandai: Boolean = true) {
    segarkanIntai()
    for (s in pihak) {
        val k = s.kabut ?: continue
        k.mulaiHitung()
        for (w in s.unit) k.lihat(w.x.toInt(), w.y.toInt(), when {
            w.jenis.laut -> Kabut.PANDANG_KAPAL
            w.jenis == JenisUnit.TELIK -> Kabut.PANDANG_TELIK
            w.jenis == JenisUnit.JAGABAYA -> Kabut.PANDANG_JAGABAYA
            else -> Kabut.PANDANG_ORANG
        }, tandai)
        for (b in s.gedung) {
            if (b.runtuh) continue
            val jari = when {
                b.jenis == JenisBangunan.MENARA || b.jenis == JenisBangunan.CANDI -> Kabut.PANDANG_MENARA
                b.jenis.dinding -> Kabut.PANDANG_PAGAR
                else -> Kabut.PANDANG_GEDUNG
            }
            k.lihat(b.x, b.y, jari, tandai)
        }
        // Wilayah vasal sendiri terpantau seperti kerajaan sendiri.
        for (v in semuaStatusKampung()) if (v.tuan == s.nomor) k.lihat(v.kampung.x, v.kampung.y, Kabut.PANDANG_WILAYAH, tandai)
    }
}

/** Kabut kerajaan di layar ini; null bila semuanya tampak (menonton, kalah, atau permainan sudah usai). */
val Permainan.kabutLayar: Kabut?
    get() = if (penonton || hasil != null || kalah(sudut)) null else saya.kabut

fun Permainan.terpantau(x: Int, y: Int) = kabutLayar?.terpantau(x, y) ?: true

fun Permainan.dijelajahi(x: Int, y: Int) = kabutLayar?.dijelajahi(x, y) ?: true

/** Orang sendiri selalu tampak; lawan hanya bila petaknya terpantau, dan pengintainya bila ketahuan. */
fun Permainan.tampak(w: Warga) = w.pihak == sudut ||
    terpantau(w.x.toInt(), w.y.toInt()) && (kabutLayar == null || w.dilihat(sudut))

/** Bangunan lawan tetap tampak sesudah pernah dilihat. */
fun Permainan.tampak(b: Bangunan) = b.pihak == sudut || kabutLayar?.let { k ->
    (-b.setengahY..b.setengahY).any { dy -> (-b.setengahX..b.setengahX).any { dx -> k.dijelajahi(b.x + dx, b.y + dy) } }
} ?: true
