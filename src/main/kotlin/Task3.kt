import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Task 3. cancel() asks the job to stop; delay() checks for cancellation and throws
 * CancellationException, so the loop ends and the finally block still runs.
 * cancelAndJoin() = cancel() + wait until finally has finished.
 */
fun task3() = runBlocking {
    val job = launch {
        try {
            repeat(5) { i ->
                println("tick $i")
                delay(100)
            }
        } finally {
            println("cleanup")
        }
    }
    delay(250)
    job.cancelAndJoin()
    println("isCancelled=${job.isCancelled}")
}

/** Optional part: join() only waits, so all 5 ticks print and the job completes normally. */
fun task3WithJoin() = runBlocking {
    val job = launch {
        try {
            repeat(5) { i ->
                println("tick $i")
                delay(100)
            }
        } finally {
            println("cleanup")
        }
    }
    delay(250)
    job.join()
    println("isCancelled=${job.isCancelled}, isCompleted=${job.isCompleted}")
}
