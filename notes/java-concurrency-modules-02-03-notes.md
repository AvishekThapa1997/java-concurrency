# Java Concurrency — Learning Notes (Modules 02–03)

> These notes capture the concepts and hands-on work completed so far.
>
> **Intentionally excluded:** `synchronized`, monitor locking, lock contention, `AtomicInteger`, CAS, and other locking/atomic solutions. We will revisit those topics separately.

---

# Module 02 — Java Thread Fundamentals

## 1. What is a thread?

A **thread** is an independent path of execution within a process.

A Java application normally runs inside a JVM process. The JVM starts an initial thread that invokes the application's `main()` method. This initial thread is conventionally named `main`.

```java
public class MainThreadDemo {
    public static void main(String[] args) {
        Thread current = Thread.currentThread();

        System.out.println("Name: " + current.getName());
        System.out.println("ID: " + current.threadId());
        System.out.println("State: " + current.getState());
    }
}
```

File: `src/main/java/com/learning/module02/MainThreadDemo.java`

Key points:
- The JVM needs a thread to execute Java code.
- The `main()` method runs on the initial `main` thread.
- A Java application can create additional threads.
- `main` is the conventional name of the initial Java thread, not a special operating-system thread type.

## 2. Does the JVM terminate when the main thread finishes?

No. The JVM does not necessarily terminate as soon as `main()` returns.

The JVM continues running while at least one **non-daemon thread** is alive. Therefore, a worker thread can keep the application alive after the main thread has finished.

```java
public class Main {
    public static void main(String[] args) {
        Thread worker = new Thread(() -> {
            try {
                Thread.sleep(5_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            System.out.println("Worker finished");
        });

        worker.start();
        System.out.println("Main finished");
    }
}
```

The main thread may print `Main finished` before the worker finishes. The JVM remains alive until the non-daemon worker terminates.

## 3. `Thread` and `Runnable`

These represent two different responsibilities:

- `Runnable` describes **the task** to execute.
- `Thread` represents **a thread of execution** that can execute a task.

`Runnable` is a functional interface:

```java
@FunctionalInterface
public interface Runnable {
    void run();
}
```

A task can be represented independently of the thread that executes it:

```java
Runnable task = () -> {
    System.out.println(
        "Executing on: " + Thread.currentThread().getName()
    );
};

Thread worker = new Thread(task);
worker.start();
```

### Why have `Runnable` separately?

1. **Separation of concerns:** task logic is separate from thread management.
2. **Single inheritance:** a class can implement `Runnable` while extending another class. Java classes cannot extend multiple classes.
3. **Reuse:** the same task implementation can be given to different threads or later submitted to an executor.

A `Runnable` describes work; it does not itself create a new thread.

## 4. `start()` versus `run()`

These calls are not interchangeable.

### Calling `run()` directly

```java
Thread worker = new Thread(() -> {
    System.out.println(Thread.currentThread().getName());
});

worker.run();
```

`run()` is an ordinary method call. It executes on the calling thread. In this example, the output thread name is `main`. No new thread is started.

### Calling `start()`

```java
Thread worker = new Thread(() -> {
    System.out.println(Thread.currentThread().getName());
});

worker.start();
```

`start()` initiates a new thread of execution. The new thread then executes the task associated with that `Thread`.

Remember:
- `start()` starts a new thread.
- The new thread executes `run()`.
- Calling `run()` yourself does not start a new thread.
- A `Thread` object can be started only once; attempting to start it again throws `IllegalThreadStateException`.

## 5. One `Runnable`, multiple threads

The same `Runnable` instance can be passed to more than one `Thread`.

```java
Runnable task = () -> {
    System.out.println(
        "Task executing on: " + Thread.currentThread().getName()
    );
};

Thread t1 = new Thread(task);
Thread t2 = new Thread(task);

t1.start();
t2.start();
```

This creates:
- One `Runnable` object.
- Two `Thread` objects.
- Two independent thread executions that invoke the task's `run()` method.

The order of output is not guaranteed. Either thread may execute first.

### Hands-on: `RunnableExecutionExperiment`

File: `src/main/java/com/learning/module02/RunnableExecutionExperiment.java`

The experiment used one `Runnable` instance with two threads and called `start()` on both. It also used:

```java
t1.join();
t2.join();
```

## 6. What does `join()` do?

`join()` makes the calling thread wait until the target thread terminates.

```java
t1.start();
t2.start();

t1.join();
t2.join();

System.out.println("Main finished");
```

Here, the main thread waits for `t1` to finish and then waits for `t2` to finish. Therefore, `Main finished` is printed only after both worker threads have terminated.

`join()` does **not** guarantee which worker finishes first. It only establishes that the calling thread waits for each joined thread to terminate.

---

# Module 03 — Race Conditions and Shared Mutable State

## 1. Shared `Runnable` state

A `Runnable` can be an object with instance fields. If the same instance is passed to multiple threads, those threads share the same instance fields.

```java
class Task implements Runnable {
    private int count;

    @Override
    public void run() {
        ++count;

        System.out.println(
            "Thread: " + Thread.currentThread().getName()
        );
        System.out.println("Count: " + count);
    }
}
```

Use one instance:

```java
Runnable task = new Task();

Thread t1 = new Thread(task);
Thread t2 = new Thread(task);

t1.start();
t2.start();
```

There is one `Task` object and one `count` field. Both thread executions access that same field.

Important distinction:
- Each thread has its own execution stack.
- The `Task` object is shared.
- The object's instance fields are shared when accessed through that same object.

## 2. Shared state is not automatically a race condition

Sharing an object does not automatically mean a race condition exists.

For example, concurrent read-only access is generally not a lost-update problem:

```java
System.out.println(count);
```

The risk arises when multiple threads access shared mutable state concurrently and at least one of them modifies it without suitable coordination.

Visibility and ordering can introduce additional concerns when one thread writes while another reads. Those guarantees are covered by the Java Memory Model and will be studied separately.

## 3. What is a race condition?

A **race condition** occurs when a program's result depends on the timing or interleaving of operations performed by multiple threads.

A common example is two threads incrementing the same shared counter:

```java
++count;
```

It is tempting to think of this as one indivisible operation. Conceptually, however, an increment involves:
1. Reading the current value.
2. Calculating the incremented value.
3. Writing the new value.

If two threads interleave these steps, one update can overwrite the other.

## 4. Lost update example

Suppose the shared counter starts at `0`.

| Step | Thread 1 | Thread 2 | Counter |
|---|---|---|---:|
| 1 | Reads `0` | | 0 |
| 2 | | Reads `0` | 0 |
| 3 | Calculates `1` | | 0 |
| 4 | | Calculates `1` | 0 |
| 5 | Writes `1` | | 1 |
| 6 | | Writes `1` | 1 |

Both threads performed an increment, but the final value is `1`, not `2`.

This particular race-condition outcome is called a **lost update**.

An individual `int` read or write is not torn, but the compound operation `++count` is not guaranteed to be atomic.

## 5. Stress experiment

The stress experiment increases the likelihood of observing lost updates by having two threads increment one shared counter many times.

Expected total when each thread performs one million increments:

\[
1,000,000 + 1,000,000 = 2,000,000
\]

The final value may be lower because some updates can be lost.

### Hands-on: `SharedRunnableStateStressExperiment`

File: `src/main/java/com/learning/module03/SharedRunnableStateStressExperiment.java`

Experiment requirements:
1. Create one shared task/counter object.
2. Start two threads using that same object.
3. Have each thread increment the shared counter one million times.
4. Call `join()` on both threads.
5. Read and print the final counter after both threads terminate.
6. Run the experiment multiple times and record the results.

For a clean final observation, expose the counter through a getter and print it in `main()` after both `join()` calls. Printing inside each worker's `run()` method only shows the value at that worker's print time; the other thread may still be incrementing.

```java
Task task = new Task();

Thread t1 = new Thread(task);
Thread t2 = new Thread(task);

t1.start();
t2.start();

t1.join();
t2.join();

System.out.println("Final count: " + task.getCount());
```

Do not assume every run must produce the same incorrect value. Thread scheduling and operation interleaving can vary. A particular run producing the expected value does not prove the code is thread-safe.

## 6. Key takeaways

1. A Java application normally begins execution on a thread named `main`.
2. The JVM can remain alive after `main()` finishes if non-daemon threads are still running.
3. `Runnable` represents a task; `Thread` provides a thread of execution.
4. Calling `start()` starts a new thread; calling `run()` directly is an ordinary method call.
5. The same `Runnable` instance can be executed by multiple threads.
6. Those executions share the `Runnable` object's instance fields.
7. Shared mutable state needs careful handling when accessed concurrently.
8. A race condition is about timing-dependent behavior; a lost update is one example.
9. `join()` lets a thread wait for another thread to terminate.



## Next learning checkpoint

Continue with the remaining Java Thread Fundamentals and then return to thread safety in a structured way. Keep each hands-on experiment in its own Java file and in the appropriate module package.
