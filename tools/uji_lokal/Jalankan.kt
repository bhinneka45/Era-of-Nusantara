// Menjalankan semua method beranotasi uji di folder kelas yang diberikan. Argumen berikutnya
// (bila ada) menyaring: hanya uji yang "Kelas.method"-nya memuat salah satunya.
import java.io.File

fun main(args: Array<String>) {
    val akar = File(args[0])
    val uji = akar.walk().filter { it.name.endsWith("Test.class") }.flatMap { f ->
        val kelas = Class.forName(f.relativeTo(akar).path.removeSuffix(".class").replace('/', '.'))
        kelas.declaredMethods.filter { it.isAnnotationPresent(kotlin.test.Test::class.java) }.map { kelas to it }
            .filter { (_, m) -> args.size < 2 || args.drop(1).any { it in "${kelas.simpleName}.${m.name}" } }
    }.toList()
    // Tiap uji memakai objeknya sendiri, jadi aman dijalankan bersamaan.
    val gagal = uji.parallelStream().filter { (kelas, m) ->
        try {
            m.invoke(kelas.getDeclaredConstructor().newInstance()); false
        } catch (e: java.lang.reflect.InvocationTargetException) {
            val baris = e.cause?.stackTrace?.firstOrNull { it.className.startsWith(kelas.name) }?.lineNumber
            println("GAGAL ${kelas.simpleName}.${m.name}:$baris: ${e.cause}"); true
        }
    }.count()
    val lulus = uji.size - gagal
    println("$lulus lulus, $gagal gagal")
    if (gagal > 0 || lulus == 0L) kotlin.system.exitProcess(1)
}
