# Java Multithreading — Thread Creation and Lifecycle

> Revision notes for Java 21

## 1. Process vs. Thread

A **process** is an instance of a running program. It has its own process-level resources and virtual address space. A **thread** is an execution path within a process.

For a typical Java application:
- The operating system starts a process.
- The JVM runs inside that process.
- Starting the same Java application twice normally creates two separate OS processes, each with its own JVM.

Threads in the same JVM process share process resources and the Java heap, but each thread has its own call stack.

| Resource | Shared between threads in one JVM? |
|---|---|
| Heap objects | Yes |
| Loaded classes / class metadata | Yes |
| Thread stack and local method frames | No — each thread has its own |
| Thread execution state | No — each thread has its own |

**Important:** Assigning one object reference to another variable does not copy the object.

```java
Counter first = new Counter();
Counter second = first;
```

Both variables refer to the same `Counter` object. If multiple threads access and modify it, they are accessing shared mutable state.

## 2. Creating a Thread in Java

Java commonly represents a task with `Runnable` and executes it using `Thread`.

### Runnable

`Runnable` represents a unit of work. Its single abstract method is `run()`.

```java
Runnable task = () -> {
    System.out.println("Running on: " + Thread.currentThread().getName());
};
```

A `Runnable` describes **what work should be done**. Creating a `Runnable` does not, by itself, create a new thread.

### Thread

`Thread` represents a thread of execution.

```java
Thread worker = new Thread(task);
worker.start();
```

This separates two responsibilities:
- `Runnable`: defines the task.
- `Thread`: provides the execution mechanism.

A class can implement `Runnable` while extending another class. This is useful because Java classes can extend only one class.

### Reusing one Runnable with multiple Thread objects

```java
Runnable task = () -> {
    System.out.println(Thread.currentThread().getName());
};

Thread first = new Thread(task, "worker-1");
Thread second = new Thread(task, "worker-2");

first.start();
second.start();
```

Both threads execute the same `Runnable` object's `run()` method.

Be careful about state:
- Local variables created inside each invocation of `run()` belong to that invocation.
- Instance fields on the shared `Runnable` object are shared by both threads.
- Concurrently modifying shared mutable state can cause race conditions.

## 3. `start()` vs. `run()`

### Calling `run()` directly

```java
Thread worker = new Thread(() -> {
    System.out.println(Thread.currentThread().getName());
});

worker.run();
```

Calling `run()` directly is an ordinary method call. It does **not** start a new thread. The task executes on the thread that made the call.

### Calling `start()`

```java
Thread worker = new Thread(() -> {
    System.out.println(Thread.currentThread().getName());
});

worker.start();
```

Calling `start()` asks the JVM to start a new thread. That new thread eventually executes the thread's `run()` method.

| `run()` | `start()` |
|---|---|
| Ordinary method invocation | Starts a new thread |
| Runs on the calling thread | Task runs on the newly started thread |
| Does not create a new thread | Initiates a new thread of execution |
| Can be called like an ordinary method | A `Thread` object can be started only once |

Calling `start()` a second time on the same `Thread` object throws `IllegalThreadStateException`.

**Remember:** `start()` does not guarantee that the new thread executes immediately. The scheduler decides when it gets CPU time.

## 4. Waiting for a Thread with `join()`

`join()` makes the calling thread wait until the target thread terminates.

```java
Thread worker = new Thread(() -> {
    System.out.println("Worker is running");
});

worker.start();
worker.join();

System.out.println("Worker has finished; main continues");
```

The main thread waits for `worker` to finish before printing the final message.

With multiple workers:

```java
first.start();
second.start();

first.join();
second.join();

System.out.println("Both workers have finished");
```

The main thread continues only after both joined threads have terminated.

`join()` does **not** decide which worker finishes first. It only makes the calling thread wait for the target thread to finish.

## 5. The Java Thread Lifecycle

Java exposes six thread states through `Thread.State`.

### `NEW`
The `Thread` object has been created, but `start()` has not been called.

```java
Thread worker = new Thread(() -> System.out.println("Work"));
System.out.println(worker.getState()); // NEW
```

### `RUNNABLE`
The thread has been started and is eligible to run. It may be running on a CPU or waiting for CPU time.

Java does not expose a separate `RUNNING` state. Both ready-to-run and currently-running threads are represented as `RUNNABLE`.

### `BLOCKED`
The thread is waiting to acquire a Java monitor lock so it can enter a `synchronized` block or method.

This state specifically concerns monitor-lock acquisition. It does not mean every kind of I/O wait is represented as `BLOCKED`.

### `WAITING`
The thread is waiting indefinitely for another thread to perform an action.

Examples:
- Calling `join()` without a timeout.
- Calling `wait()` without a timeout.

### `TIMED_WAITING`
The thread is waiting for a specified amount of time.

Examples:
- `Thread.sleep(1000)`.
- `join(1000)`.
- `wait(1000)`.

### `TERMINATED`
The thread has completed execution. Its `run()` method has finished, either normally or by completing through an uncaught exception.

A terminated thread cannot be restarted.

### State summary

| State | Meaning | Typical example |
|---|---|---|
| `NEW` | Created, not started | `new Thread(task)` |
| `RUNNABLE` | Started and eligible to run | Executing or waiting for CPU |
| `BLOCKED` | Waiting to acquire a monitor lock | Entering a `synchronized` section |
| `WAITING` | Waiting indefinitely | `join()`, `wait()` |
| `TIMED_WAITING` | Waiting for a time limit | `sleep()`, timed `join()` |
| `TERMINATED` | Execution completed | `run()` has finished |

### Important lifecycle observations

- A thread does not necessarily visit every state.
- A short-lived thread may move from `NEW` to `RUNNABLE` to `TERMINATED` too quickly for every intermediate observation to be visible.
- `Thread.getState()` provides a snapshot; the state may change immediately after it is read.
- `RUNNABLE` does not prove that the thread is currently executing on a CPU.
- `BLOCKED` specifically means waiting for a monitor lock, not simply “the thread is doing nothing.”

## 6. Thread Lifecycle Diagram

The following diagram gives a visual view of the transitions between the lifecycle states. It uses the traditional **Ready to Run / Running / Non-Runnable** terminology to explain scheduling and waiting.

![Java thread lifecycle diagram](https://www.baeldung.com/wp-content/uploads/2018/02/Life_cycle_of_a_Thread_in_Java.jpg)

### How to read the diagram

1. **NEW → RUNNABLE (`start()`)**  
   A newly created thread enters the runnable state when `start()` is called. The JVM/OS scheduler determines when it gets CPU time.

2. **Ready to Run ↔ Running (scheduling)**  
   The diagram separates *Ready to Run* and *Running* to explain scheduling:
   - Ready to Run: eligible to execute but not currently using a CPU.
   - Running: currently executing on a CPU.
   - A scheduler may pre-empt a running thread, returning it to the ready queue.

   **Java API detail:** `Thread.State` does not expose separate `READY` and `RUNNING` states. Both correspond to Java's `RUNNABLE` state.

3. **RUNNABLE → TIMED_WAITING**  
   A thread can enter timed waiting through operations such as `Thread.sleep(timeout)`, `wait(timeout)`, or `join(timeout)`. The diagram also shows `parkNanos()` and `parkUntil()`; these are lower-level parking operations.

4. **TIMED_WAITING → RUNNABLE**  
   The thread becomes eligible to run again when its timeout expires. For timed `wait()`, notification can also wake it before the timeout expires.

5. **RUNNABLE → WAITING**  
   A thread can wait indefinitely through `wait()`, `join()` without a timeout, or `LockSupport.park()`.

6. **WAITING → RUNNABLE**  
   The waiting condition can be released by events such as `notify()` / `notifyAll()` for `Object.wait()`, completion of the thread being joined, or `LockSupport.unpark()` for a parked thread.

   **Important monitor detail:** after `notify()` or `notifyAll()`, a thread waiting in `Object.wait()` must reacquire the object's monitor before it can continue. If another thread still owns that monitor, the awakened thread can be in `BLOCKED` state while trying to reacquire it.

7. **RUNNABLE → BLOCKED → RUNNABLE**  
   A thread enters `BLOCKED` when it tries to enter a `synchronized` block or method but another thread owns that object's monitor. Once the monitor is acquired, it can proceed and is represented as `RUNNABLE`.

8. **RUNNABLE → TERMINATED**  
   The thread terminates when its `run()` method completes, either normally or due to an uncaught exception.

### Diagram terminology vs. Java's official states

The diagram is a conceptual scheduling diagram, not a literal picture of the six values returned by `Thread.getState()`.

| Diagram label | Java `Thread.State` |
|---|---|
| New | `NEW` |
| Ready to Run | `RUNNABLE` |
| Running | `RUNNABLE` |
| Timed Waiting | `TIMED_WAITING` |
| Waiting | `WAITING` |
| Blocked | `BLOCKED` |
| Terminated | `TERMINATED` |
| Non-Runnable | Not a single Java enum value; a grouping used by the diagram |

The diagram includes `parkNanos()` and `parkUntil()` as examples of timed parking, and `park()` as an example of indefinite parking. These are `LockSupport` APIs, rather than methods on `Thread`.

---

## 7. Inspecting the Current Thread

Use `Thread.currentThread()` to get the thread executing the current code.

```java
System.out.println(Thread.currentThread().getName());
```

The JVM starts the application's `main` method on a thread commonly named `main`.

You can inspect its name and state:

```java
Thread current = Thread.currentThread();

System.out.println("Name: " + current.getName());
System.out.println("State: " + current.getState());
```

## 8. Revision Questions

Try answering these without looking at the notes.

1. What is the difference between a process and a thread?
2. Which memory area is shared by threads in the same JVM, and which execution memory is per-thread?
3. Does creating a `Runnable` create a new thread?
4. What is the responsibility of `Runnable` compared with `Thread`?
5. What happens when `run()` is called directly?
6. What happens when `start()` is called?
7. Can the same `Thread` object be started twice?
8. What does `join()` make the calling thread do?
9. Does `join()` guarantee which worker finishes first?
10. What are the six values of `Thread.State`?
11. Does Java expose a separate `RUNNING` state?
12. What does `BLOCKED` mean specifically?
13. Give one example each of `WAITING` and `TIMED_WAITING`.
14. Can a terminated thread be restarted?

## 9. Key Takeaways

- A process can contain multiple threads.
- Threads in one JVM share heap objects, while each thread has its own stack.
- `Runnable` describes a task; `Thread` provides a way to execute it on a thread.
- Calling `run()` directly does not create a new thread.
- Calling `start()` initiates a new thread of execution.
- `join()` waits for a target thread to terminate.
- Java defines six thread states: `NEW`, `RUNNABLE`, `BLOCKED`, `WAITING`, `TIMED_WAITING`, and `TERMINATED`.
- Thread state observations are snapshots, not guarantees about what the thread will be doing a moment later.
