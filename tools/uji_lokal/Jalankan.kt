// Menjalankan semua method beranotasi uji di folder kelas yang diberikan.
import java.io.File

fun main(args: Array<String>) {
    val akar = File(args[0])
    var lulus = 0
    var gagal = 0
    for (f in akar.walk().filter { it.name.endsWith("Test.class") }) {
        val kelas = Class.forName(f.relativeTo(akar).path.removeSuffix(".class").replace('/', '.'))
        for (m in kelas.declaredMethods.filter { it.isAnnotationPresent(kotlin.test.Test::class.java) }) {
            try {
                m.invoke(kelas.getDeclaredConstructor().newInstance()); lulus++
            } catch (e: java.lang.reflect.InvocationTargetException) {
                gagal++; println("GAGAL ${kelas.simpleName}.${m.name}: ${e.cause}")
            }
        }
    }
    println("$lulus lulus, $gagal gagal")
    if (gagal > 0 || lulus == 0) kotlin.system.exitProcess(1)
}
