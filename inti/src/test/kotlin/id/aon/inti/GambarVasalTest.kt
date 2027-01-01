package id.aon.inti

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class GambarVasalTest {
    /** Layar memuat gambar wilayah vasal menurut kodenya: semuanya harus ada. */
    @Test fun tiapWilayahVasalPunyaGambarnya() {
        val akar = generateSequence(File(".").absoluteFile) { it.parentFile }.first { File(it, "app/src/main/assets/gambar").isDirectory }
        val jangkar = File(akar, "app/src/main/assets/gambar/jangkar.txt").readLines().map { it.substringBefore(' ') }.toSet()
        for (k in Nusantara.buat().kampung) for (n in listOf("pusat", "rumah_0", "rumah_1", "lumbung")) {
            val nama = "vasal_${k.kode}_$n"
            assertTrue(nama in jangkar && File(akar, "app/src/main/assets/gambar/$nama.webp").isFile, nama)
        }
    }
}
