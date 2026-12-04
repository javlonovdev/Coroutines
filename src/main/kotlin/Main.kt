/** CoroutinesLab — one function per task, all called from main(). Output is in README.md. */
fun main() {
    section("Task 1. runBlocking, launch, delay") { task1() }
    section("Task 1 (optional). Thread.sleep instead of delay") { task1WithSleep() }
    section("Task 2. showUser with n = 3") { task2(n = 3) }
    section("Task 2. showUser with n = 2") { task2(n = 2) }
    section("Task 3. cancelAndJoin after 250 ms") { task3() }
    section("Task 3 (optional). join instead of cancelAndJoin") { task3WithJoin() }
    section("Task 4. sequential vs async") { task4() }
    section("Task 5. threads of the dispatchers") { task5() }
}

private fun section(title: String, block: () -> Unit) {
    println("=== $title")
    block()
    println()
}
