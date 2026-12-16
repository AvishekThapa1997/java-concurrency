# Java Concurrency — Memory Visibility and Happens-Before

## 1. Memory visibility

When multiple threads access the same shared variable, Java does not automatically guarantee that one thread will observe another thread's update. This is a memory visibility problem.

### Experiment: shared flag without `volatile`

File: `src/main/java/com/learning/module04/MemoryVisibilityExperiment.java`

```java
private static boolean running = true;

Thread worker = new Thread(() -> {
    while (running) {
        // Keep checking
    }
    System.out.println("Worker stopped");
});

Thread stopper = new Thread(() -> {
    try {
        Thread.sleep(1000);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return;
    }
    running = false;
});

worker.start();
stopper.start();
worker.join();
stopper.join();
```

In the experiment, the worker continued running after the stopper assigned `false`. Without a synchronization relationship, Java does not guarantee that the worker observes the update. Behavior can vary with JVM execution and optimization; one successful run does not prove thread safety.

## 2. `volatile`

Declaring the flag as:

```java
private static volatile boolean running = true;
```

provides visibility and ordering guarantees for accesses to that variable.

`volatile`:
- Makes writes visible to subsequent reads under the Java Memory Model's happens-before rules.
- Provides ordering guarantees for volatile accesses.
- Makes each individual read or write of that variable atomic.

`volatile` does not:
- Provide mutual exclusion.
- Prevent multiple threads from executing code simultaneously.
- Make compound operations such as `count++` atomic.
- Force one thread to execute before another.

A simple shared shutdown flag is a common use case when no compound state update needs protection.

## 3. `volatile` versus `synchronized`

| Property | `volatile` | `synchronized` |
|---|---|---|
| Visibility | Yes | Yes, when using the same monitor |
| Mutual exclusion | No | Yes |
| Protects a critical section | No | Yes |
| Makes `count++` atomic | No | Yes, when all competing accesses use the same lock |
| Monitor acquisition / waiting | No | Threads may wait for the monitor |

Example using `volatile`:

```java
private volatile boolean running = true;

public void stop() {
    running = false;
}

public void work() {
    while (running) {
        // Work
    }
}
```

Example using `synchronized`:

```java
private boolean running = true;

public synchronized void stop() {
    running = false;
}

public synchronized boolean isRunning() {
    return running;
}
```

Both synchronized methods use the same object's monitor. This gives mutual exclusion and visibility between monitor release and a subsequent acquisition of that same monitor.

### A synchronized loop can prevent the stopper from acquiring the lock

```java
public synchronized void work() {
    while (running) {
        // Keep working
    }
}
```

If `stop()` is also synchronized on the same object, `work()` holds the monitor for the entire loop. The stopper cannot acquire the monitor to change `running`. This can prevent the worker from leaving the loop.

By contrast, if the worker repeatedly calls a short synchronized getter, the monitor is released when each call returns. The stopper can acquire it between calls.

## 4. Shared mutable state and atomicity

Sharing data between threads does not automatically mean the variable should be `volatile`. The required mechanism depends on the operations performed on the shared state.

### Account withdrawal example

```java
class Account {
    private int balance = 1000;

    public void withdraw(int amount) {
        balance = balance - amount;
    }
}
```

If two threads simultaneously withdraw 500, both may read 1000, calculate 500, and write 500.

- Expected balance: `0`
- Possible actual balance: `500`

One update is lost. This is a race condition. Declaring `balance` volatile does not fix it because the complete read-calculate-write operation is not atomic.

Protect the operation:

```java
public synchronized void withdraw(int amount) {
    balance = balance - amount;
}
```

The entire method executes under the object's monitor. Another thread calling a synchronized method using the same monitor cannot enter until the current thread releases it.

Precision: synchronization does not turn subtraction or `count++` into an intrinsically atomic CPU instruction. It prevents competing threads using the same lock from interfering with the protected operation.

## 5. Critical sections and lock granularity

A critical section is a unit of work that accesses shared state and must be protected from concurrent interference.

It can be an entire method:

```java
public synchronized void withdraw(int amount) {
    balance -= amount;
}
```

Or a smaller block:

```java
public void withdraw(int amount) {
    // Other work can happen concurrently.

    synchronized (this) {
        balance -= amount;
    }

    // More work can happen concurrently.
}
```

Only the synchronized section is protected by that monitor.

### Instance monitors

An instance synchronized method locks the current object (`this`).

```java
Account accountA = new Account();
Account accountB = new Account();
```

A thread calling a synchronized method on `accountA` and another thread calling it on `accountB` use different monitors. They do not block each other merely because the methods have the same declaration.

If both threads call the method on the same instance, they compete for that instance's monitor.

Choose locks based on the shared state that needs coordination. Avoid unnecessarily using one coarse-grained lock for unrelated state.

## 6. Happens-before

The Java Memory Model defines **happens-before** as a relationship that provides visibility and ordering guarantees.

If action A happens-before action B, the effects of A are guaranteed to be visible to B.

Happens-before does not mean one thread must execute completely before another. Threads can still execute concurrently.

### 6.1 `Thread.start()`

All actions in the thread that calls `start()` happen-before actions in the newly started thread.

```java
int value = 10;

Thread worker = new Thread(() -> {
    System.out.println(value);
});

value = 20;
worker.start();
```

The worker is guaranteed to see at least the write of `20`, because that write happens before `start()`.

A write after `start()` is not covered by this guarantee:

```java
int value = 10;

Thread worker = new Thread(() -> {
    System.out.println(value);
});

value = 20;
worker.start();

value = 30;
```

The worker may observe `20` or `30`, depending on execution and visibility. The `start()` rule guarantees visibility of actions before `start()`, not later actions.

### 6.2 `Thread.join()`

All actions performed by a worker happen-before another thread successfully returns from `join()` on that worker.

```java
private static int result = 0;

public static void main(String[] args) throws InterruptedException {
    Thread worker = new Thread(() -> result = 100);

    worker.start();
    worker.join();

    System.out.println(result); // Guaranteed to print 100
}
```

Without `join()`, main may read `0` or `100`, because it has not established the join happens-before relationship.

`join()` makes the calling thread wait for the target to terminate; it does not prevent concurrent execution before termination.

### 6.3 Monitor locking with `synchronized`

An unlock of a monitor happens-before every subsequent lock of that same monitor.

```java
class SharedData {
    private int value = 0;

    public synchronized void update() {
        value = 100;
    }

    public synchronized int read() {
        return value;
    }
}
```

If Thread A completes `update()` and releases the monitor, and Thread B subsequently acquires the same monitor by calling `read()`, Thread B is guaranteed to see `100`, assuming no intervening write.

Synchronizing on two different objects does not establish this monitor-based happens-before relationship.

## 7. Happens-before rules covered

| Mechanism | Guarantee |
|---|---|
| `Thread.start()` | Actions before `start()` happen-before actions in the started thread. |
| `Thread.join()` | Actions in the worker happen-before actions after another thread successfully returns from `join()`. |
| `synchronized` | An unlock happens-before a subsequent lock of the same monitor. |
| `volatile` | A volatile write happens-before a subsequent read of that same variable. |

## 8. Key distinctions

- **Visibility:** Whether one thread is guaranteed to observe another thread's update.
- **Atomicity:** Whether an operation happens as one indivisible unit with respect to competing threads.
- **Mutual exclusion:** Whether only one thread at a time can enter a protected critical section using the same lock.
- **Ordering:** Constraints on the order in which actions are observed under the Java Memory Model.
- **Race condition:** A correctness problem where the result depends on the timing or interleaving of concurrent operations.

### Why `volatile count++` is not thread-safe

```java
private volatile int count = 0;

public void increment() {
    count++;
}
```

`count++` is a read-modify-write operation:
1. Read the current value.
2. Add one.
3. Write the result.

Two threads can both read the same old value and then both write the same incremented value. `volatile` does not make the whole operation atomic.

Using a synchronized method protects the complete operation:

```java
public synchronized void increment() {
    count++;
}
```

The same monitor must be used by all competing operations that need protection.

## 9. Topics left for later

- More detailed Java Memory Model and happens-before rules.
- `AtomicInteger` and compare-and-set (CAS).
- Lock-free updates and the ABA problem.
- Other concurrency utilities.

These topics will be documented separately as they are covered.
