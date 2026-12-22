// Tiruan kecil kotlin.test, hanya untuk tools/uji_lokal.sh (tanpa akses Maven).
package kotlin.test

@Retention(AnnotationRetention.RUNTIME)
annotation class Test

fun assertTrue(nilai: Boolean, pesan: String? = null) { if (!nilai) throw AssertionError(pesan ?: "harus benar") }
fun <T> assertEquals(harap: T, nyata: T, pesan: String? = null) {
    if (harap != nyata) throw AssertionError(pesan ?: "harap $harap, nyata $nyata")
}
fun <T> assertNotEquals(bukan: T, nyata: T, pesan: String? = null) {
    if (bukan == nyata) throw AssertionError(pesan ?: "tidak boleh $nyata")
}
