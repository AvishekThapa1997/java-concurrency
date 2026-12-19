# Java Concurrency --- CompletableFuture Notes (Module 08)

**Java baseline:** Java 21

These notes contain only the CompletableFuture concepts covered in the
recent learning sessions.

## 1. `Runnable` vs `Callable`

Both represent a unit of work that can be executed by another thread,
but they differ in whether the task produces a result.

### `Runnable`

`Runnable` represents a task that does not return a result.

```java
Runnable task = () -> {
    System.out.println("Task is running");
};

Thread thread = new Thread(task);
thread.start();
```

Its functional method is:

```java
void run();
```

Important characteristics:

- It does not return a value.
- `run()` cannot declare checked exceptions.
- It is suitable for work where the caller does not need a result from
  the task.

### `Callable<V>`

`Callable<V>` represents a task that returns a value of type `V`.

```java
Callable<Integer> task = () -> {
    return 10 + 20;
};
```

Its functional method is:

```java
V call() throws Exception;
```

Important characteristics:

- It returns a result.
- `call()` can declare checked exceptions.
- It is useful when an asynchronous task must calculate or fetch a
  value that another part of the program will need.

### Comparison

| Capability | `Runnable` | `Callable<V>` |
|---|---|---|
| Method | `run()` | `call()` |
| Return value | No (`void`) | Yes (`V`) |
| Declares checked exceptions | No | Yes (`Exception`) |
| Typical use | Execute an action | Execute work and produce a result |

**The key distinction:** `Runnable` describes work to perform;
`Callable` describes work that produces a result.

## 2. How `Future` uses `Callable`

`Callable` describes the computation. It does not execute itself.
An `ExecutorService` executes the submitted task.

When we submit a `Callable` to an `ExecutorService`, the executor
schedules it and returns a `Future<V>` representing its eventual result.

```java
ExecutorService executor = Executors.newFixedThreadPool(2);

Callable<Integer> task = () -> {
    Thread.sleep(1000);
    return 100 + 200;
};

Future<Integer> future = executor.submit(task);

// The calling thread waits here if the result is not ready.
Integer result = future.get();

System.out.println(result); // 300
executor.shutdown();
```

The relationship is:

1. `Callable<Integer>` defines the work and its return type.
2. `executor.submit(task)` schedules that work for execution.
3. The executor returns `Future<Integer>` immediately.
4. The worker executes `call()` and eventually produces the result.
5. `future.get()` retrieves the result, waiting if necessary.

`Future` does not execute the `Callable`; the executor does.
`Future` is the handle through which we observe and manage the
computation's outcome.

### What can we do with a `Future`?

- `get()` waits for completion and returns the result.
- `isDone()` checks whether the task has completed, failed, or been
  cancelled.
- `cancel(true)` requests interruption of a running task. Cancellation
  is cooperative; it does not forcibly kill the task.
- `get(timeout, unit)` waits only for the specified duration and throws
  `TimeoutException` if the result is not ready. A timeout does not
  automatically cancel the task.
- If the task fails, `get()` throws `ExecutionException`; its cause is
  the original exception.

## 3. The problem with the basic `Future` API

The main limitation we focused on is that `Future` gives us a way to
retrieve the result, but not a fluent way to define what should happen
next when that result becomes available.

Consider this flow:

```java
Future<Integer> priceFuture = executor.submit(() -> 100);
Integer price = priceFuture.get(); // Blocks while waiting, if needed.

Future<Integer> taxFuture = executor.submit(() -> price / 10);
Integer tax = taxFuture.get();

int total = price + tax;
```

This approach has a few drawbacks:

- Calling `get()` blocks the calling thread until the result is ready.
- We must manually retrieve intermediate results and submit or perform
  the next operation.
- The basic `Future` API does not provide built-in dependent-stage
  chaining such as “when this result arrives, transform it, then use it
  in another operation.”
- Combining multiple asynchronous results requires more manual
  coordination.

This does not make `Future` useless. It is appropriate when we simply
need to submit a task and obtain or manage its result. The limitation
becomes important when we want to build a pipeline of asynchronous
operations.

## 4. Why `CompletableFuture`?

`CompletableFuture<T>` addresses that composition limitation. It
represents an eventual result and lets us register dependent stages
that run when an earlier stage completes.

```java
CompletableFuture<Integer> totalFuture =
    CompletableFuture.supplyAsync(() -> 100)
        .thenApply(price -> price + (price / 10));

System.out.println(totalFuture.join()); // 110
```

We describe the next operation instead of immediately retrieving an
intermediate result with `get()`. The result from one stage is passed
to the next stage.

`CompletableFuture` implements `Future` and also provides the
`CompletionStage` API for composing asynchronous work. It retains
operations such as `get()`, `isDone()`, and cancellation, while adding
methods such as `thenApply()`, `thenCombine()`, `allOf()`,
`exceptionally()`, and `handle()`.

### `Future` vs `CompletableFuture`

| Capability | `Future` | `CompletableFuture` |
|---|---|---|
| Represents an eventual result | Yes | Yes |
| Retrieve result with `get()` | Yes | Yes |
| Check completion with `isDone()` | Yes | Yes |
| Request cancellation | Yes | Yes |
| Timed `get()` | Yes | Yes |
| Chain dependent stages | Not with the basic `Future` API | Yes |
| Combine asynchronous results | Requires manual coordination | Yes, e.g. `thenCombine()` and `allOf()` |
| Handle/recover from failure in a pipeline | No built-in stage methods | Yes, e.g. `exceptionally()` and `handle()` |

**Core distinction:** `Future` lets us obtain and manage the outcome of
a submitted task. `CompletableFuture` lets us compose what should happen
next when that outcome becomes available.

### JavaScript Promise comparison

`CompletableFuture` is closer in purpose to a JavaScript `Promise` than
a basic Java `Future` is, because both support dependent operations and
failure handling.

Their execution models are different:

- Java `CompletableFuture` stages execute on Java threads, according to
  completion timing and executor selection.
- JavaScript Promise callbacks are scheduled through the event-loop
  microtask mechanism.
- Java `get()` and `join()` block the calling Java thread when the
  result is not ready. JavaScript `await` suspends the async function
  without blocking the JavaScript event loop.

## 5. Starting asynchronous work

-   `runAsync()` starts an asynchronous action that does not produce a
    result.
-   `supplyAsync()` starts an asynchronous computation that produces a
    result.
-   Without an explicit executor, these methods normally use
    `ForkJoinPool.commonPool()`.
-   `supplyAsync()` accepts a `Supplier<T>`, not a `Callable<T>`.
-   `Supplier<T>` does not declare checked exceptions. Checked
    exceptions must be handled inside the supplier; unchecked exceptions
    can be thrown and cause exceptional completion.

``` java
CompletableFuture<Integer> future =
    CompletableFuture.supplyAsync(() -> {
        System.out.println(Thread.currentThread().getName());
        return 10;
    });

System.out.println("Main thread continues");

Integer result = future.get();
System.out.println(result);
```

The asynchronous task can run on a common-pool worker while the main
thread continues. Calling `get()` blocks the main thread only if the
result is not ready yet.

## 6. Core continuation methods

  ---------------------------------------------------------------------
  Method                             What it does
  ---------------------------------- ----------------------------------
  `thenApply()`                      Receives the previous result,
                                     transforms it, and returns a new
                                     result

  `thenAccept()`                     Receives and consumes the previous
                                     result; returns
                                     `CompletableFuture<Void>`

  `thenRun()`                        Runs an action after normal
                                     completion without receiving the
                                     previous result

  `thenCombine()`                    Combines the results of two
                                     independent futures

  `allOf()`                          Creates a future that completes
                                     when all supplied futures complete
  ---------------------------------------------------------------------

### `thenApply()`

Transforms the previous stage's successful result:

``` java
CompletableFuture<Integer> future =
    CompletableFuture.supplyAsync(() -> 10)
        .thenApply(value -> value * 2);
```

### `thenAccept()`

Consumes the previous result but does not produce a meaningful result of
its own. Its resulting type is `CompletableFuture<Void>`.

### `thenRun()`

Runs an action after the previous stage completes normally. It does not
receive the previous stage's value.

### `thenCombine()`

Use it when two independent computations produce results that need to be
combined:

``` java
CompletableFuture<Integer> f1 =
    CompletableFuture.supplyAsync(() -> 100);

CompletableFuture<Integer> f2 =
    CompletableFuture.supplyAsync(() -> 200);

CompletableFuture<Integer> combined =
    f1.thenCombine(f2, (a, b) -> a + b);
```

`thenCombine()` does not start the two operations; the two
`supplyAsync()` calls start them independently. The combine stage waits
for both results.

### `allOf()`

`CompletableFuture.allOf(f1, f2, f3)` returns `CompletableFuture<Void>`.
It signals completion of all supplied futures; it does not return their
results as a collection.

``` java
CompletableFuture<Void> all =
    CompletableFuture.allOf(f1, f2, f3);

all.join(); // Wait until all have completed

Integer first = f1.join();
Integer second = f2.join();
Integer third = f3.join();
```

If one or more supplied futures complete exceptionally, the `allOf()`
future also completes exceptionally. It does not automatically cancel
the other futures. A normal-success continuation after `allOf()` will
not run if `allOf()` completed exceptionally.

## 7. `get()` vs `join()`

Both wait for completion and block the calling Java thread if the future
is not ready.

  ---------------------------------------------------------------------
  `get()`                            `join()`
  ---------------------------------- ----------------------------------
  Throws checked                     Throws unchecked
  `InterruptedException` and         `CompletionException` for
  `ExecutionException`               exceptional completion

  Has a timed overload               Has no timed overload
  ---------------------------------------------------------------------

JavaScript comparison: Java `get()` and `join()` block the calling
thread. JavaScript `await` suspends the async function without blocking
the JavaScript event loop.

## 8. Exception handling

If a stage completes exceptionally, normal continuations such as
`thenApply()` are skipped. The exceptional completion propagates to
later stages unless it is handled.

### `exceptionally()`

Runs only when the previous stage fails. It can recover by returning a
fallback value:

``` java
CompletableFuture<Integer> future =
    CompletableFuture.supplyAsync(() -> {
        throw new RuntimeException("Something went wrong");
    })
    .exceptionally(exception -> {
        return 0;
    })
    .thenApply(value -> value * 10);

System.out.println(future.join()); // 0
```

-   `exceptionally()` does not always return `0`; it returns whatever
    fallback value the callback provides.
-   If the previous stage succeeds, `exceptionally()` is skipped and the
    original result passes through unchanged.
-   Once recovery succeeds, the next normal continuation can execute.

JavaScript analogy: Promise `.catch()`.

### `handle()`

Runs whether the previous stage succeeds or fails. It receives both the
result and the exception, and returns a new result:

``` java
CompletableFuture<Integer> future =
    CompletableFuture.supplyAsync(() -> 100)
        .handle((result, exception) -> {
            if (exception != null) {
                return 0;
            }

            return result * 2;
        });
```

-   On success, `result` contains the value and `exception` is `null`.
-   On failure, `result` is normally `null` and `exception` contains the
    failure.
-   It can transform a successful result or recover from a failure.

JavaScript analogy: conceptually similar to
`.then(onFulfilled, onRejected)`.

### `whenComplete()`

Runs whether the previous stage succeeds or fails. It receives the
result and exception and is intended for observing the outcome, such as
logging or metrics.

``` java
CompletableFuture<Integer> future =
    CompletableFuture.supplyAsync(() -> 100)
        .whenComplete((result, exception) -> {
            if (exception != null) {
                System.out.println("Operation failed: " + exception);
            } else {
                System.out.println("Operation succeeded: " + result);
            }
        });
```

-   It is not intended to transform the result or recover from a
    failure.
-   If the original stage fails, the resulting stage normally preserves
    that exceptional completion, provided the callback itself does not
    throw.

JavaScript analogy: conceptually similar to `.finally()`, although
Java's callback receives the result and exception.

### Comparison

  API                   Runs on success   Runs on failure Main purpose
  ------------------- ----------------- ----------------- -------------------------------------------
  `exceptionally()`                  No               Yes Recover with a fallback
  `handle()`                        Yes               Yes Transform success or recover from failure
  `whenComplete()`                  Yes               Yes Observe/log the outcome

## 9. Which thread executes a continuation?

For non-async methods such as `thenApply()`, `thenAccept()`, `handle()`,
and `whenComplete()`:

-   If the previous stage is still running when the continuation is
    registered, the thread completing that stage may execute the
    continuation.
-   If the previous stage has already completed, the thread registering
    the continuation may execute it.
-   Do not rely on a particular thread for a non-async continuation.

The same general execution rule applies to these non-async continuation
methods.

Async variants such as `thenApplyAsync()` schedule the continuation
through an executor. Without an explicit executor, the default async
executor is normally the common pool.

## 10. Custom executors --- the essential idea

An executor can be supplied to `supplyAsync()`:

``` java
ExecutorService executor =
    Executors.newFixedThreadPool(3);

CompletableFuture<Integer> future =
    CompletableFuture.supplyAsync(() -> 100, executor);
```

Passing a custom executor to `supplyAsync()` does not guarantee that
later non-async continuations will run on that executor. They follow the
continuation-thread rules above.

Use an async continuation with an explicit executor when you need to
choose where that continuation is scheduled:

``` java
.thenApplyAsync(value -> value * 2, processingExecutor);
```

We covered the basic distinction between non-async and async
continuations; detailed scheduling behaviour and executor tuning are
deferred until a concrete Spring/backend use case requires them.

## 11. JavaScript Promise comparisons

  ------------------------------------------------------------------------
  Java `CompletableFuture`         Closest JavaScript Promise concept
  -------------------------------- ---------------------------------------
  `supplyAsync()`                  Starting an asynchronous operation that
                                   produces a value

  `thenApply()`                    `.then(value => transformedValue)`

  `thenAccept()`                   `.then(value => { consume(value); })`

  `thenRun()`                      `.then(() => action())`

  `thenCombine()`                  Conceptually `Promise.all()` for two
                                   results, followed by combining them

  `allOf()`                        Waits for all, but unlike
                                   `Promise.all()` does not return an
                                   array of results

  `exceptionally()`                `.catch()`

  `handle()`                       Conceptually
                                   `.then(onFulfilled, onRejected)`

  `whenComplete()`                 Conceptually `.finally()`
  ------------------------------------------------------------------------

These are conceptual comparisons, not identical execution models. Java
continuations may execute on different Java threads depending on
completion timing and executor selection. JavaScript Promise callbacks
use the event-loop/microtask model.

## 12. What we are deferring

We are not studying every `CompletableFuture` API now. We will revisit
additional APIs, executor tuning, and advanced concurrency only when a
concrete Spring Boot/backend requirement makes them useful.

The current foundation is sufficient to move on to Spring Core and
Spring Boot backend engineering.
