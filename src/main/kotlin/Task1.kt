import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Task 1. runBlocking makes one coroutine on the main thread and waits for all its children.
 * launch only *schedules* A and B, so "Start" prints first. delay() suspends without blocking the
 * thread, so both delays run at the same time and B (100 ms) finishes before A (200 ms).
 */
fun task1() = runBlocking {
    launch {
        delay(200)
        println("A done")
    }
    launch {
        delay(100)
        println("B done")
    }
    println("Start")
}

/**
 * Optional part. Thread.sleep() blocks the only thread runBlocking has. A cannot give the thread
 * back while sleeping, so B can't even start until A is finished: order becomes Start, A done, B done.
 */
fun task1WithSleep() = runBlocking {
    launch {
        Thread.sleep(200)
        println("A done")
    }
    launch {
        Thread.sleep(100)
        println("B done")
    }
    println("Start")
}
