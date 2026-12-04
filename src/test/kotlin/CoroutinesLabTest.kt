import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.currentTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks the task results with virtual time (runTest skips delays but counts them). */
class CoroutinesLabTest {

    @Test fun task2_succeeds_on_third_try_when_n_is_3() = runTest {
        val server = NameServer()
        assertEquals(listOf("try 1 failed", "try 2 failed", "User: Ada"), showUser(server, 3))
        assertEquals(3, server.calls)
    }

    @Test fun task2_gives_up_after_two_tries_when_n_is_2() = runTest {
        val server = NameServer()
        assertEquals(listOf("try 1 failed", "try 2 failed", "Server is down, show cached user"), showUser(server, 2))
        assertEquals(2, server.calls)
    }

    @Test fun task4_sequential_takes_200_virtual_ms() = runTest {
        sequential()
        assertEquals(200, currentTime)
    }

    @Test fun task4_async_then_await_takes_100_virtual_ms() = runTest {
        assertEquals(Pair("Ada", 36), concurrent())
        assertEquals(100, currentTime)
    }

    @Test fun task4_await_right_after_async_takes_200_virtual_ms() = runTest {
        awaitRightAway()
        assertEquals(200, currentTime)
    }
}
