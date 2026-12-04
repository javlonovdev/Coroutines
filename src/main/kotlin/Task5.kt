import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking

private fun thread() = Thread.currentThread().name

@OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
fun task5() = runBlocking {
    launch(Dispatchers.Default) { println("Default:            ${thread()}") }.join()
    launch(Dispatchers.IO) { println("IO:                 ${thread()}") }.join()

    launch(Dispatchers.Unconfined) {
        println("Unconfined before:  ${thread()}")
        delay(50)
        // Unconfined resumes on whatever thread resumed it — here the thread that runs delay timers.
        println("Unconfined after:   ${thread()}")
    }.join()

    val myThread = newSingleThreadContext("MyThread")
    launch(myThread) {
        println("MyThread before:    ${thread()}")
        delay(50)
        println("MyThread after:     ${thread()}")
    }.join()
    myThread.close() // it owns a real thread; without close() that thread keeps the JVM busy

    launch { println("no dispatcher:      ${thread()}") }.join() // inherits runBlocking's thread
}
