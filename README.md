# CoroutinesLab — Seminar 12, Coroutines

Kotlin/JVM console project, `kotlinx-coroutines-core` 1.10.2, Kotlin 2.2.10, JDK 17.
One file per task in [`src/main/kotlin`](src/main/kotlin); `main()` calls all of them.

```
./gradlew run    # prints the output shown below
./gradlew test   # 5 tests (Task 2 retries, Task 4 timings in virtual time)
```

- [Part A — theory](#part-a--theory)
- [Part B — tasks and real output](#part-b--tasks)

---

## Part A — theory

### Q1. `newSingleThreadContext` vs `Dispatchers.Unconfined`

`newSingleThreadContext("MyThread")` creates **one new, dedicated thread**. A coroutine started on it always runs
on that thread, before and after every suspension. `Dispatchers.Unconfined` does not choose a thread at all: the
coroutine starts on the caller's thread, and after the first suspension it continues on **whatever thread resumed it**.

```kotlin
launch(Dispatchers.Unconfined) {
    println(Thread.currentThread().name) // main
    delay(50)
    println(Thread.currentThread().name) // kotlinx.coroutines.DefaultExecutor (the thread that runs delay timers)
}
val myThread = newSingleThreadContext("MyThread")
launch(myThread) {
    println(Thread.currentThread().name) // MyThread
    delay(50)
    println(Thread.currentThread().name) // MyThread
}.join()
myThread.close()
```

These thread names are the real output of Task 5. A single-thread context owns a real thread, so you must
**`close()`** it when finished (or use `.use { }`). If you don't, the thread leaks and keeps the JVM from exiting.

### Q2. `async` vs `launch`

| | `launch` | `async` |
|---|---|---|
| Returns | `Job` | `Deferred<T>` (a `Job` that also holds a result) |
| Result | none, it's "fire and forget" | `await()` returns the `T` |
| Waiting | `join()` waits until it finishes, returns `Unit` | `await()` waits **and** returns the value; it rethrows the exception if the coroutine failed |

Use `launch` when you only need something to happen. Use `async` when you need a value back, usually to run
several calls at the same time (Task 4).

### Q3. What is a coroutine? Suspend vs block

A coroutine is a piece of work that can **pause in the middle and continue later** without holding a thread while it
is paused. Thousands of coroutines can share a few threads.

- **Suspend**: the coroutine pauses, but the thread is released and can run other coroutines. `delay()` suspends.
- **Block**: the thread itself is stuck and can't do anything else. `Thread.sleep()` blocks.

Two coroutines on one thread (Task 1, real output): with `delay` the order is `Start, B done, A done` because both waits
overlap. With `Thread.sleep` it is `Start, A done, B done`: A holds the only thread for 200 ms, so B can't start until
A finishes, and the two waits add up.

### Q4. What does `suspend` do?

It marks a function that **may pause**. It does **not** create a new thread; the function runs on whatever thread
its caller's coroutine is on. Only **another suspend function or a coroutine** can call it. Calling it from a normal
function is a compile error (Task 2). The compiler adds a hidden last parameter, a **`Continuation`**, that knows
where to continue when the function resumes. It also turns the function body into a state machine.

### Q5. Concurrency vs parallelism

- **Concurrency**: several tasks are *in progress* at the same time and take turns. One thread is enough.
- **Parallelism**: several tasks *execute at the same instant*. This needs several cores/threads.

Coroutines on one thread (`runBlocking`, `Dispatchers.Main`) give **concurrency**. Parallelism needs a
multi-threaded dispatcher (`Default`, `IO`) **and** several CPU cores.

### Q6. Structured concurrency

Every coroutine is started inside a scope, and a coroutine started inside another becomes its **child**. This makes
a tree:

- **Parent finishes**: it is only complete after **all its children** have completed. `runBlocking` in Task 1
  waits for A and B even though its own code ended at `println("Start")`.
- **Child fails**: the exception cancels the parent, and the parent cancels **all the other children**
  (unless you use `SupervisorJob` / `supervisorScope`).
- **Parent cancelled**: the cancellation goes **down** to all children.

So no coroutine can be "lost" and keep running after the work it belongs to is gone.

### Q7. Builders compared

| Builder | Returns | Suspends or blocks? | Use |
|---|---|---|---|
| `launch` | `Job` | neither, starts and returns at once | fire-and-forget work in a scope |
| `async` | `Deferred<T>` | neither; you `await()` later | concurrent work with a result |
| `runBlocking` | the block's result `T` | **blocks the current thread** until done | `main()` and tests only |
| `withContext(ctx)` | the block's result `T` | suspends | switch dispatcher for a block, e.g. to IO |
| `coroutineScope` | the block's result `T` | suspends until all children finish | group child coroutines inside a suspend fun |

Never use `runBlocking` on the Android UI thread. It freezes the main thread while it waits, so the UI stops drawing
and handling touches. If it lasts about 5 seconds, Android shows "App isn't responding" (ANR). If the block
needs the main thread itself, it deadlocks.

### Q8. `CoroutineScope` and `CoroutineContext`

- **`CoroutineScope`** is **when**: it defines the lifetime. Coroutines launched in it are cancelled when the scope is
  cancelled (`viewModelScope` → `onCleared()`, `lifecycleScope` → destroyed).
- **`CoroutineContext`** is the set of settings a coroutine runs with: `Job`, `CoroutineDispatcher` (**where**, i.e. which
  thread), `CoroutineName`, `CoroutineExceptionHandler`. A scope is basically a wrapper around a context.

If you specify nothing, `launch`/`async` **inherit the dispatcher of their scope** (Task 5: `launch` without a
dispatcher inside `runBlocking` ran on `main`). If the scope has no dispatcher either (`GlobalScope`,
`CoroutineScope(Job())`), **`Dispatchers.Default`** is used.

### Q9. When to use `Default`, `IO`, `Main`

| Dispatcher | Good for | Avoid |
|---|---|---|
| `Default` (threads = CPU cores) | CPU work: sorting a big list, parsing JSON, image filters | blocking I/O: it would occupy the few CPU threads while just waiting |
| `IO` (up to 64 threads, shares the pool with Default) | blocking I/O: files, Room/SQLite, network with blocking APIs | heavy CPU loops: extra threads don't add cores |
| `Main` (Android UI thread) | updating UI/state, calling suspend functions that switch threads themselves | anything slow or blocking (`Thread.sleep`, disk, network): it freezes the UI |

In Task 5 both `Default` and `IO` printed `DefaultDispatcher-worker-1`. They share one thread pool, which is why
switching between them is cheap.

### Q10. `viewModelScope.launch { withContext(Dispatchers.IO) { ... } }` line by line

```kotlin
viewModelScope.launch {              // 1
    // code here                     // 2
    val data = withContext(Dispatchers.IO) {   // 3
        repository.readFromDisk()    // 4
    }
    _state.value = data              // 5
}
```

1. `viewModelScope.launch` starts a coroutine in a scope tied to the ViewModel. `viewModelScope` uses
   `Dispatchers.Main.immediate`, so the coroutine starts on the **main thread**.
2. Code before `withContext` runs on the **main thread**.
3. `withContext(Dispatchers.IO)` **suspends** the coroutine (the main thread is free again) and runs the block on an
   **IO worker thread**.
4. The blocking work runs on the **IO thread**.
5. When the block returns, the coroutine **resumes on the main thread** with the result, so updating UI state is safe.

When the ViewModel is cleared (screen closed for good), `viewModelScope` is **cancelled**, and with it this coroutine.
The coroutine stops at the next suspension point with a `CancellationException`, and `finally` blocks run. A
blocking call already running inside `withContext` isn't interrupted mid-way, but its result is discarded and line 5
never runs.

---

## Part B — tasks

Real output of `./gradlew run` (Windows 11, JDK 17):

### Task 1 — [`Task1.kt`](src/main/kotlin/Task1.kt)

```
=== Task 1. runBlocking, launch, delay
Start
B done
A done

=== Task 1 (optional). Thread.sleep instead of delay
Start
A done
B done
```

**Why the order changes with `Thread.sleep`:** `Thread.sleep()` blocks the only thread `runBlocking` has, so A keeps it
for 200 ms and B can't start until A is done. `delay()` suspends and lets B run during A's wait.

### Task 2 — [`Task2.kt`](src/main/kotlin/Task2.kt)

```
=== Task 2. showUser with n = 3
try 1 failed
try 2 failed
User: Ada

=== Task 2. showUser with n = 2
try 1 failed
try 2 failed
Server is down, show cached user
```

Calling `fetchName()` from a normal function:

```kotlin
fun showUserBlocking() {
    NameServer().fetchName()
}
```

```
e: src/main/kotlin/Errors.kt:2:18 Suspend function 'suspend fun fetchName(): String?' can only be called from a coroutine or another suspend function.
```

### Task 3 — [`Task3.kt`](src/main/kotlin/Task3.kt)

```
=== Task 3. cancelAndJoin after 250 ms
tick 0
tick 1
tick 2
cleanup
isCancelled=true

=== Task 3 (optional). join instead of cancelAndJoin
tick 0
tick 1
tick 2
tick 3
tick 4
cleanup
isCancelled=false, isCompleted=true
```

Ticks happen at 0, 100 and 200 ms. At 250 ms the job is cancelled while it is inside `delay()`. `delay` throws
`CancellationException`, the loop stops, and `finally` prints `cleanup`. `cancelAndJoin()` waits for that `finally`
to finish before `isCancelled=true` is printed.

### Task 4 — [`Task4.kt`](src/main/kotlin/Task4.kt)

```
=== Task 4. sequential vs async
one by one: 219 ms
async, await later: 103 ms
await right after async: 218 ms
```

**Why `await()` right after each `async` is ~200 ms again:** `await()` suspends until that result is ready. The second
`async` is on the next line, so it isn't even started until the first one has finished. The two loaders run one after
the other again, as in the sequential version. To get ~100 ms, start **both** first, then await.

*Note:* the very first run in a fresh JVM measured 438 / 252 / 400 ms, because class loading and JIT were added to the
time. `task4()` now does one untimed warm-up run first. The tests check the same thing in virtual time: exactly
200 / 100 / 200 ms.

### Task 5 — [`Task5.kt`](src/main/kotlin/Task5.kt)

```
=== Task 5. threads of the dispatchers
Default:            DefaultDispatcher-worker-1
IO:                 DefaultDispatcher-worker-1
Unconfined before:  main
Unconfined after:   kotlinx.coroutines.DefaultExecutor
MyThread before:    MyThread
MyThread after:     MyThread
no dispatcher:      main
```

- `Default` and `IO` → `DefaultDispatcher-worker-n` (same shared pool; here both got worker 1).
- `Unconfined` → `main` until the first suspension. After `delay()` it continued on `DefaultExecutor`, the thread that
  fired the timer.
- `newSingleThreadContext("MyThread")` → `MyThread` before and after `delay()`, then `close()`.
- `launch` without a dispatcher → inherits `main` from `runBlocking`.
