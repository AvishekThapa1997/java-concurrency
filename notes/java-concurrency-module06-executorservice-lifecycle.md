# Java Concurrency — ExecutorService Lifecycle

## 1. ExecutorService and thread pools

`ExecutorService` separates task submission from thread management. Instead of creating a new `Thread` for every task, submit `Runnable` or `Callable` tasks to an executor. A thread-pool implementation manages reusable worker threads and assigns submitted tasks to them.

With `Executors.newFixedThreadPool(2)`:
- At most two tasks execute at the same time.
- Other submitted tasks wait in the work queue.
- Worker threads are reused for multiple tasks.
- The fixed pool uses two core workers and an unbounded `LinkedBlockingQueue`.

An unbounded queue can grow if tasks arrive faster than workers can process them, potentially consuming substantial memory.

## 2. Executor, ExecutorService, and ThreadPoolExecutor

- **`Executor`**: basic task execution abstraction. Its key method is `execute(Runnable)`.
- **`ExecutorService`**: extends `Executor` with task submission, result handling, and lifecycle management.
- **`ThreadPoolExecutor`**: a concrete thread-pool implementation that manages workers, a work queue, and rejected tasks.

For example:

```java
ExecutorService executorService =
    Executors.newFixedThreadPool(2);
```

The variable is declared using the `ExecutorService` interface, while `newFixedThreadPool` returns a `ThreadPoolExecutor`. Programming to the interface reduces coupling. Not every `ExecutorService` implementation must be a thread pool.

## 3. `execute()` vs `submit()`

| Feature | `execute(Runnable)` | `submit(Runnable)` |
|---|---|---|
| Return value | `void` | `Future<?>` |
| Accepts `Runnable` | Yes | Yes |
| Accepts `Callable` | No | Yes |
| Retrieve a result | No | Through `Future` |
| Task exception | Can reach worker's uncaught-exception handler | Captured and made available through `Future` |

### Exceptions with `submit()`

If a submitted task throws an exception, the executor captures it in the task's `Future`. Calling `Future.get()` reports the failure by throwing `ExecutionException`; its cause is the original task exception. If nobody inspects the `Future`, the failure may go unnoticed by the submitting code.

### Exceptions with `execute()`

An exception that escapes a task submitted through `execute()` can reach the worker thread's uncaught-exception handler. A `try/catch` around the call to `execute()` does not catch an exception thrown later on a worker thread.

With `ThreadPoolExecutor`, an uncaught exception from an `execute()` task can cause that worker to terminate. The pool can create a replacement worker to maintain its configured core pool size. The executor itself does not automatically shut down because one task failed.

## 4. Executor lifecycle

### `shutdown()`

```java
executorService.shutdown();
```

- Initiates orderly shutdown.
- Rejects new task submissions.
- Allows previously submitted tasks to execute and finish.
- Does not wait for those tasks to finish.

### `shutdownNow()`

```java
List<Runnable> notStarted = executorService.shutdownNow();
```

- Attempts to interrupt tasks that are currently executing.
- Removes tasks that have not started from the work queue and returns them.
- Does not guarantee that running tasks stop; they must respond to interruption.
- Does not wait for worker threads to terminate.

The returned list contains tasks that were awaiting execution and did not start. Those tasks are not executed by the executor after removal.

### `isShutdown()`

Returns `true` once shutdown has been initiated, whether through `shutdown()` or `shutdownNow()`. It does not mean all tasks have finished.

### `isTerminated()`

Returns `true` once shutdown has been initiated and the executor has fully terminated.

Termination means the executor has no active worker tasks and has completed its shutdown. It does **not** mean every submitted task successfully ran. Tasks returned by `shutdownNow()` were removed without execution; their absence does not prevent termination.

### `awaitTermination()`

```java
boolean terminated =
    executorService.awaitTermination(10, TimeUnit.SECONDS);
```

- Waits for the executor to terminate, up to the supplied timeout.
- Must be used after shutdown has been initiated.
- Blocks the calling thread, not the worker threads.
- Returns `true` if the executor terminates within the timeout.
- Returns `false` if the timeout expires first.
- Throws `InterruptedException` if the calling thread is interrupted.

`awaitTermination()` does not initiate shutdown and does not force tasks to finish.

## 5. Typical graceful-shutdown sequence

```java
executorService.shutdown();

try {
    if (!executorService.awaitTermination(10, TimeUnit.SECONDS)) {
        executorService.shutdownNow();
    }
} catch (InterruptedException e) {
    executorService.shutdownNow();
    Thread.currentThread().interrupt();
}
```

This sequence stops accepting new tasks, gives submitted tasks a bounded time to finish, and requests interruption if the timeout expires. If the calling thread is interrupted, it requests immediate shutdown and restores its interrupt status.

## 6. Interruption and task cooperation

Interruption is a cooperative cancellation mechanism. It is not a command that forcibly kills a thread.

```java
try {
    Thread.sleep(10_000);
} catch (InterruptedException e) {
    System.out.println("Task interrupted");
    Thread.currentThread().interrupt();
    return;
}
```

Important details:
- `Thread.sleep()` throws `InterruptedException` when interrupted.
- When `InterruptedException` is thrown, the thread's interrupt status is cleared.
- If the task cannot propagate `InterruptedException`, it should generally restore the status with `Thread.currentThread().interrupt()`.
- The task must then stop or otherwise cooperate with cancellation. Restoring the flag alone does not terminate the task.
- Swallowing the exception and continuing work can make shutdown take longer or prevent termination if the task does not otherwise finish.

## 7. Reading thread-pool state

A `ThreadPoolExecutor` diagnostic message can include values such as:

```text
[Shutting down, pool size = 2, active threads = 2,
 queued tasks = 3, completed tasks = 0]
```

- `pool size`: worker threads currently in the pool.
- `active threads`: workers currently executing tasks.
- `queued tasks`: tasks waiting in the work queue.
- `completed tasks`: tasks that have completed execution.

These values are a snapshot and can change immediately.

## 8. Key distinctions

| Question | Answer |
|---|---|
| Does `shutdown()` stop running tasks immediately? | No. Previously submitted tasks are allowed to finish. |
| Does `shutdownNow()` forcibly kill running threads? | No. It requests interruption. |
| Does `awaitTermination()` initiate shutdown? | No. Shutdown must be initiated first. |
| Does `isShutdown() == true` mean all tasks finished? | No. It means shutdown was initiated. |
| Does `isTerminated() == true` mean every submitted task ran successfully? | No. Tasks removed by `shutdownNow()` need not execute. |
| Can a task exception from `execute()` be caught by a `try/catch` around `execute()`? | No, not if it is thrown later on a worker thread. |
| Can an executor continue after one `execute()` task throws? | Yes. The executor can replace the failed worker and continue processing other tasks. |

## 9. Backend relevance

During application shutdown, background work may still be running. A graceful shutdown strategy can:
- Stop accepting new background tasks.
- Give in-flight tasks a bounded period to finish.
- Request interruption if the grace period expires.
- Preserve interruption signals and allow tasks to clean up.

This matters for Spring Boot applications that use background executors for external API calls, document processing, scheduled work, or other asynchronous tasks.
