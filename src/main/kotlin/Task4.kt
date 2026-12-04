import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.system.measureTimeMillis

suspend fun loadName(): String {
    delay(100)
    return "Ada"
}

suspend fun loadAge(): Int {
    delay(100)
    return 36
}

/** One by one: the second call starts only after the first returns → ~200 ms. */
suspend fun sequential(): Pair<String, Int> = Pair(loadName(), loadAge())

/** Both started first, awaited later → they wait at the same time → ~100 ms. */
suspend fun concurrent(): Pair<String, Int> = coroutineScope {
    val name = async { loadName() }
    val age = async { loadAge() }
    Pair(name.await(), age.await())
}

/** await() right after each async: we wait for the first before even starting the second → ~200 ms. */
suspend fun awaitRightAway(): Pair<String, Int> = coroutineScope {
    val name = async { loadName() }.await()
    val age = async { loadAge() }.await()
    Pair(name, age)
}

fun task4() = runBlocking {
    // Warm-up: the very first run includes JVM class loading and JIT (we measured 438 / 252 / 400 ms
    // without it). One untimed run of each makes the numbers show only the waiting.
    sequential(); concurrent(); awaitRightAway()

    val t1 = measureTimeMillis { sequential() }
    println("one by one: $t1 ms")
    val t2 = measureTimeMillis { concurrent() }
    println("async, await later: $t2 ms")
    val t3 = measureTimeMillis { awaitRightAway() }
    println("await right after async: $t3 ms")
}
