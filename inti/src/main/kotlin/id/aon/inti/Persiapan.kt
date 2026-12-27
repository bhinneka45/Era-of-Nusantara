package id.aon.inti

/**
 * Pilihan sebelum bermain: kerajaan sendiri, kerajaan mana yang dimainkan komputer, dan tingkatnya.
 * Layarnya ada di app; di sini hanya aturannya, dan bentuk tulisannya untuk diingat HP.
 */
class Persiapan(saya: String = "sriwijaya", lawan: Map<String, Kesulitan> = mapOf("melayu" to Kesulitan.MUDAH)) {
    var saya = saya
        private set
    private val isiLawan = LinkedHashMap(lawan)
    /** Kerajaan lawan dan tingkat komputernya, menurut urutan dipilih. */
    val lawan: Map<String, Kesulitan> get() = isiLawan
    /** Tingkat untuk lawan yang baru ditambahkan. */
    var tingkat = lawan.values.lastOrNull() ?: Kesulitan.MUDAH
        private set

    /** Mainkan [kode]. Bila tadinya lawan, kerajaan lama menggantikan tempatnya. */
    fun mainkan(kode: String) {
        if (kode == saya || DaftarKerajaan.dari(kode) == null) return
        val lama = isiLawan.remove(kode)
        if (lama != null) isiLawan[saya] = lama
        saya = kode
    }

    fun tambahLawan(kode: String) {
        if (kode != saya && DaftarKerajaan.dari(kode) != null) isiLawan.putIfAbsent(kode, tingkat)
    }

    fun buangLawan(kode: String) { isiLawan.remove(kode) }

    fun aturTingkat(kode: String, t: Kesulitan) {
        if (kode !in isiLawan) return
        isiLawan[kode] = t
        tingkat = t
    }

    fun aturSemuaTingkat(t: Kesulitan) {
        tingkat = t
        for (kode in isiLawan.keys.toList()) isiLawan[kode] = t
    }

    fun tanpaLawan() = isiLawan.clear()

    fun semuaSepulau() {
        isiLawan.keys.retainAll(sepulau(saya).toSet())
        sepulau(saya).forEach(::tambahLawan)
    }

    fun semuaKerajaan() = DaftarKerajaan.semua.forEach { tambahLawan(it.kode) }

    /** Lawan yang bisa didatangi lewat darat. */
    val terjangkau get() = isiLawan.keys.filter { it in sepulau(saya) }

    /** Yang perlu diketahui pemain sebelum mulai, atau null. */
    fun peringatan(): String? {
        val pulau = DaftarKerajaan.dari(saya)!!.pulau
        return when {
            isiLawan.isEmpty() -> "Tanpa lawan (Sandbox): bebas membangun, tidak ada yang menyerang."
            terjangkau.isEmpty() -> "Tidak ada lawan di $pulau. Kapal belum ada, jadi kerajaanmu dan lawan belum bisa saling menyerang."
            terjangkau.size < isiLawan.size ->
                "${isiLawan.size - terjangkau.size} lawan ada di pulau lain dan belum bisa didatangi karena kapal belum ada."
            else -> null
        }
    }

    fun susunan() = Susunan(
        listOf(Peserta(saya, Kendali.MANUSIA)) + isiLawan.map { (kode, t) -> Peserta(kode, Kendali.KOMPUTER, t) },
    )

    fun tulis() = (listOf(saya) + isiLawan.map { (kode, t) -> "$kode:${t.kode}" }).joinToString(",")

    companion object {
        /** Kebalikan [tulis]; yang tidak dikenal dilewati. */
        fun dari(tulisan: String?): Persiapan {
            val ruas = tulisan?.split(',') ?: return Persiapan()
            val saya = ruas[0].takeIf { DaftarKerajaan.dari(it) != null } ?: return Persiapan()
            val lawan = LinkedHashMap<String, Kesulitan>()
            for (r in ruas.drop(1)) {
                val kode = r.substringBefore(':')
                val t = Kesulitan.values().firstOrNull { it.kode.toString() == r.substringAfter(':') } ?: continue
                if (kode != saya && DaftarKerajaan.dari(kode) != null) lawan[kode] = t
            }
            return Persiapan(saya, lawan)
        }

        /** Kerajaan lain di pulau yang sama dengan [kode]. */
        fun sepulau(kode: String): List<String> {
            val pulau = DaftarKerajaan.dari(kode)?.pulau
            return DaftarKerajaan.semua.filter { it.pulau == pulau && it.kode != kode }.map { it.kode }
        }
    }
}
