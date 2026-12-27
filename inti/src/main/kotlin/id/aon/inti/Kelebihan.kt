package id.aon.inti

/**
 * Kelebihan khas satu kerajaan. Semua angka adalah pengali (1 = biasa) kecuali disebut lain.
 * [teks] = penjelasannya untuk pemain, satu baris tiap kelebihan.
 */
class Kelebihan internal constructor(
    val teks: List<String>,
    /** Kecepatan mengambil dari alam: pohon, semak, dan tambang. */
    kumpul: Map<Sumber, Float> = emptyMap(),
    /** Kecepatan panen di kebun, sawah, atau kandang. */
    panen: Map<JenisBangunan, Float> = emptyMap(),
    internal val bangun: Float = 1f,
    /** Nyawa semua bangunan, dan khusus pagar, benteng, serta menara. */
    internal val nyawaBangunan: Float = 1f,
    internal val nyawaPertahanan: Float = 1f,
    /** Tambahan jangkauan menara, dalam petak. */
    internal val jangkauMenara: Float = 0f,
    /** Tiap [JenisUnit.golongan]; berlaku juga untuk satuan khas kerajaannya. */
    nyawa: Map<JenisUnit, Float> = emptyMap(),
    daya: Map<JenisUnit, Float> = emptyMap(),
    laju: Map<JenisUnit, Float> = emptyMap(),
    /** Lama melatih di barak. */
    internal val lamaLatih: Float = 1f,
    internal val lajuSungai: Float = 1f,
    /** true = tidak melambat di hutan. */
    internal val paham: Boolean = false,
    /** Tambahan tempat tinggal sejak awal. */
    internal val kapasitas: Int = 0,
    internal val pajak: Float = 1f,
    /** Kecepatan pasukan pulih. */
    internal val pulih: Float = 1f,
    /** Lama dan biaya menempa di bengkel. */
    internal val tempa: Float = 1f,
    /** Emas yang ikut disetor tiap 10 makanan dari kebun. */
    internal val rempah: Int = 0,
) {
    private val kumpulan = FloatArray(Sumber.values().size) { kumpul[Sumber.values()[it]] ?: 1f }
    private val panenan = FloatArray(JenisBangunan.values().size) { panen[JenisBangunan.values()[it]] ?: 1f }
    private val nyawaUnit = FloatArray(JenisUnit.values().size) { nyawa[JenisUnit.values()[it]] ?: 1f }
    private val dayaUnit = FloatArray(JenisUnit.values().size) { daya[JenisUnit.values()[it]] ?: 1f }
    private val lajuUnit = FloatArray(JenisUnit.values().size) { laju[JenisUnit.values()[it]] ?: 1f }

    internal fun kumpul(s: Sumber) = kumpulan[s.ordinal]
    internal fun panen(b: JenisBangunan) = panenan[b.ordinal]
    internal fun nyawa(j: JenisUnit) = nyawaUnit[j.golongan.ordinal]
    internal fun daya(j: JenisUnit) = dayaUnit[j.golongan.ordinal]
    internal fun laju(j: JenisUnit) = lajuUnit[j.golongan.ordinal]
    internal fun nyawa(b: JenisBangunan) = if (b.pertahanan) nyawaBangunan * nyawaPertahanan else nyawaBangunan

    companion object {
        val BIASA = Kelebihan(emptyList())
    }
}
