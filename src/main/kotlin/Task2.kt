import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

/** Fake server: returns null on the first [failFirst] calls, then "Ada". */
class NameServer(private val failFirst: Int = 2) {
    var calls = 0
        private set

    suspend fun fetchName(): String? {
        delay(100)
        calls++
        return if (calls <= failFirst) null else "Ada"
    }
}

/**
 * Task 2. A suspend function can call other suspend functions (fetchName -> delay).
 * Returns the printed lines so the test can check them.
 */
suspend fun showUser(server: NameServer, n: Int): List<String> {
    val lines = mutableListOf<String>()
    fun say(line: String) { println(line); lines += line }

    for (k in 1..n) {
        val name = server.fetchName()
        if (name != null) {
            say("User: $name")
            return lines
        }
        say("try $k failed")
    }
    say("Server is down, show cached user")
    return lines
}

fun task2(n: Int) = runBlocking {
    showUser(NameServer(), n)
    Unit
}

// Calling it from a normal function does not compile (message pasted in README.md):
// fun showUserBlocking() { NameServer().fetchName() }
