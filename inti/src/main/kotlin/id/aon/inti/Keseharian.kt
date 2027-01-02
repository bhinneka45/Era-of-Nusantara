package id.aon.inti

/* Percakapan di kota, dan kabar tentang warga yang berhenti bekerja. */

/** Sebab seorang warga berhenti bekerja, untuk dikabarkan kepada pemain. */
enum class AlasanDiam(val teks: String) {
    BELUM_DIBERI("belum diberi tugas"),
    SUDAH_SAMPAI("sudah sampai dan menunggu perintah"),
    SUMBER_HABIS("sumber di sekitarnya habis atau tidak terjangkau"),
    SELESAI_BANGUN("bangunannya sudah selesai"),
    SELESAI_BERSIH("selesai membersihkan"),
    BANGUNAN_ROBOH("tempat kerjanya roboh"),
    TIDAK_TERJANGKAU("tidak bisa mencapai tempat kerjanya"),
    TIDAK_ADA_SETORAN("tidak ada tempat menaruh hasil yang bisa dicapai"),
}

/** Mencatat sebab warga pemain yang baru saja cukup lama menganggur; malam hari memang waktunya beristirahat. */
internal fun Permainan.kabariYangDiam(detik: Float): List<AlasanDiam> {
    if (petang) return emptyList()
    var kabar: ArrayList<AlasanDiam>? = null
    for (w in pihak[sudut].unit) {
        if (w.prajurit || w.pegawai || w.jelajah) continue
        if (!tanpaTugas(w)) {
            w.lamaNganggur = 0f
            // Kembali bekerja atau berjalan: kalau berhenti lagi, dikabarkan lagi.
            w.sudahDikabari = false
            continue
        }
        w.lamaNganggur += detik
        if (w.sudahDikabari || w.lamaNganggur < DETIK_KABAR_DIAM) continue
        w.sudahDikabari = true
        (kabar ?: ArrayList<AlasanDiam>().also { kabar = it }).add(w.alasanDiam)
    }
    return kabar ?: emptyList()
}

/** Menganggur selama ini sebelum pemain diberi tahu. */
const val DETIK_KABAR_DIAM = 5f

/**
 * Sampai di rumah: mengobrol sebentar bila ada teman di dekatnya. Selama itu tetap terhitung meronda
 * supaya tidak kembali bekerja. true = belum waktunya tidur.
 */
internal fun Permainan.ngobrolDulu(w: Warga): Boolean {
    if (w.mulaiNgobrol < 0f) w.mulaiNgobrol = waktu
    fun lain(jarak: Float) = pihak[w.pihak].unit.firstOrNull {
        it !== w && !it.pegawai && !it.prajurit && !it.tidur && !it.lindung && hypot(it.x - w.x, it.y - w.y) < jarak
    }
    // Menunggu sebentar bila masih ada yang berjalan pulang; mengobrol bila sudah berdekatan.
    if (waktu - w.mulaiNgobrol >= DETIK_NGOBROL_MALAM || lain(JARI_TUNGGU_TEMAN) == null) {
        w.mengobrol = false
        return false
    }
    w.mengobrol = true
    w.meronda = true
    lain(JARAK_CAKAP)?.let { w.arah = arahKe(it.x - w.x, it.y - w.y) }
    return true
}

private const val DETIK_NGOBROL_MALAM = 6f
private const val JARI_TUNGGU_TEMAN = 8f
private const val JARAK_CAKAP = 2f

/**
 * Menandai siapa yang sedang bercakap: perempuan dan anak, warga sepulang kerja, pengunjung pasar,
 * serta pegawai yang berdiri di dekat mereka. Pengunjung pasar menghadap orang terdekat.
 */
internal fun Permainan.tandaiIsyarat() {
    for (i in kota.insan) i.berisyarat = !i.tidur && i.kegiatan == Kegiatan.NGOBROL
    for (s in pihak) {
        for (w in s.unit) w.berisyarat = w.mengobrol && !w.tidur && w.jalur.isEmpty() &&
            s.unit.any { it !== w && !it.tidur && hypot(it.x - w.x, it.y - w.y) < JARAK_CAKAP }
        for (b in s.gedung) if (b.jenis == JenisBangunan.PASAR && b.selesai && !b.runtuh) ramaikan(s, b)
        if (s.unit.none { it.berisyarat }) continue
        val bercakap = s.unit.filter { it.berisyarat }
        for (w in s.unit) if (w.pegawai && !w.tidur && !w.menyapu && !w.membangun && w.jalur.isEmpty() &&
            bercakap.any { hypot(it.x - w.x, it.y - w.y) < JARAK_CAKAP }
        ) w.berisyarat = true
    }
}

private fun Permainan.ramaikan(s: Pihak, b: Bangunan) {
    val orang = kota.insan.filter { !it.tidur && b.diLapak(it.x, it.y) }
    val unit = s.unit.filter { !it.tidur && b.diLapak(it.x, it.y) }
    val letak = orang.map { it.x to it.y } + unit.map { it.x to it.y }
    fun arahTeman(x: Float, y: Float) = letak.filter { hypot(it.first - x, it.second - y) in 0.05f..1.2f }
        .minByOrNull { hypot(it.first - x, it.second - y) }?.let { arahKe(it.first - x, it.second - y) }
    // Tanpa teman di dekatnya pun ia menawar ke pedagang.
    for (i in orang) if (!i.berjalan) {
        i.berisyarat = true
        arahTeman(i.x, i.y)?.let { i.arah = it }
    }
    for (w in unit) if (!w.berjalan && !w.tempur && tanpaTugas(w)) {
        w.berisyarat = true
        arahTeman(w.x, w.y)?.let { w.arah = it }
    }
}
