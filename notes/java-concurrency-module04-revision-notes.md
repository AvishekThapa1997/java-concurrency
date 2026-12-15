# Java Concurrency — Module 04 Revision Notes

## Race Conditions, Shared Mutable State, Synchronization, and Locks

**Java version:** 21  
**Suggested repository location:** `docs/module04-race-conditions-and-synchronization.md`

## 1. Race conditions and shared mutable state

### 2.1 Shared mutable state

A state is **shared** when multiple threads can access the same data, and **mutable** when that data can change.

```java
public class Counter {
    private int count = 0;

    public void increment() {
        count++;
    }

    public int getCount() {
        return count;
    }
}
```

If two threads share the same `Counter` instance, both can modify the same `count` field.

Shared mutable state is not automatically incorrect. The problem occurs when concurrent access is not coordinated correctly.

### 2.2 Why `count++` is not atomic

Although `count++` looks like one operation, conceptually it involves:
1. Reading the current value.
2. Incrementing the value.
3. Writing the new value.

Two threads can interleave these steps. If `count` starts at 10, both threads might read 10, calculate 11, and write 11. The final value is 11, not 12. One update has been lost.

This is a **race condition**; this particular outcome is called a **lost update**.

### 2.3 Experiment: unsynchronized shared counter

File:

```text
src/main/java/com/learning/module04/SharedCounterExperiment.java
```

The experiment used one shared `Counter`, one `Runnable` shared by two `Thread` objects, and two loops of 1,000,000 increments. Both threads were started before the main thread called `join()` on each.

Expected result: `2,000,000`.

One observed run:

```text
Thread-0 thread fetching counter value 1004600
Thread-1 thread fetching counter value 1004600
main thread fetching counter value 1004600
```

The actual value is not guaranteed to be the same on every run. It may occasionally equal the expected value. A race condition means the code has no guarantee of a correct result; it does not mean every execution must visibly fail.

### 2.4 Why `join()` does not prevent the race

```java
t1.start();
t2.start();

t1.join();
t2.join();
```

Both workers start before the main thread waits. `join()` means the **calling thread** waits until the target thread terminates. It does not coordinate the two worker threads with each other.

By contrast:

```java
t1.start();
t1.join();

t2.start();
t2.join();
```

Thread 2 starts only after Thread 1 has terminated. The increments are sequential, so there is no concurrent modification in this experiment. But this removes concurrency rather than making concurrent execution safe.

### 2.5 Backend examples

Race conditions can occur when concurrent requests update shared business data:
- Two customers attempt to book the same seat.
- Two orders reduce the same inventory quantity.
- Two requests update the same account balance.
- Concurrent operations update a shared price or stock value.

In a multi-instance application, Java object locks are not enough to coordinate updates across different JVMs. Database transactions and suitable database locking may be needed.

## 2. `synchronized` and intrinsic monitor locks

### 3.1 Synchronizing the increment operation

```java
public synchronized void increment() {
    count++;
}
```

For an instance synchronized method, Java uses the current object's monitor (`this`). Only one thread at a time can hold that object's monitor. A second thread trying to enter another synchronized region guarded by the same monitor must wait.

The JVM handles monitor acquisition and release automatically. Conceptually, this instance method is equivalent to:

```java
public void increment() {
    synchronized (this) {
        count++;
    }
}
```

The monitor is released when execution leaves the synchronized region, including when it exits by throwing an exception.

### 3.2 What the lock protects

```java
public synchronized void increment() {
    count++;
}

public int getCount() {
    return count;
}
```

`increment()` acquires the object's monitor, but `getCount()` does not. The getter can read the field while another thread is updating it. It does not participate in the same mutual-exclusion protocol.

### 3.3 Synchronizing the getter

```java
public synchronized int getCount() {
    return count;
}
```

Now both methods use the same object's monitor. The getter cannot execute its synchronized region while another thread holds that same monitor.

However, this does **not** guarantee that every worker prints `2,000,000`. Each worker prints after finishing its own loop, but the other worker may still be incrementing.

An observed run:

```text
Thread-0 thread fetching counter value 1927986
Thread-1 thread fetching counter value 2000000
main thread fetching counter value 2000000
```

The main thread printed after joining both workers, so both workers had completed.

Important distinctions:
- `synchronized` provides mutual exclusion for code using the same monitor.
- `synchronized` also provides memory-visibility guarantees.
- It does not make one worker wait for another worker's entire task to finish.
- `join()` provides the completion guarantee for the thread being joined.

### 3.4 Same object means same monitor

```java
public synchronized void increment() {
    count++;
}

public synchronized void printCount() {
    System.out.println(count);
}
```

Both methods use the same monitor when invoked on the same object. If one thread holds the object's monitor inside `increment()`, another thread cannot enter `printCount()` on that same object until the monitor is released.

The lock belongs to the object, not permanently to a particular thread.

## 3. Synchronized blocks and lock granularity

### 4.1 Synchronized method versus synchronized block

Synchronized method:

```java
public synchronized void increment() {
    count++;
}
```

Synchronized block:

```java
public void increment() {
    synchronized (this) {
        count++;
    }
}
```

Both use the same object's monitor in this example. A synchronized block lets us protect only a selected critical section, leaving unrelated work outside the lock.

### 4.2 Experiment: synchronized block counter

File:

```text
src/main/java/com/learning/module04/SynchronizedBlockExperiment.java
```

The increment operation used `synchronized (this)` and the getter was synchronized. With two threads each performing 1,000,000 increments, the final value was `2,000,000`.

One observed run:

```text
Thread-1 thread fetching counter value 1661326
Thread-0 thread fetching counter value 2000000
main thread fetching counter value 2000000
```

This is valid. A worker can finish its own increments before the other worker has finished all of its increments.

### 4.3 Coarse-grained locking

```java
public class BankService {
    private int accountA = 1000;
    private int accountB = 2000;

    public void updateAccountA() {
        synchronized (this) {
            accountA += 100;
            // Slow operation
        }
    }

    public void updateAccountB() {
        synchronized (this) {
            accountB += 100;
            // Slow operation
        }
    }
}
```

Both methods lock the same `BankService` object, even though they update different accounts. This is **coarse-grained locking**: unrelated operations contend for one lock.

### 4.4 Experiment: coarse-grained lock

File:

```text
src/main/java/com/learning/module04/LockGranularityExperiment.java
```

The experiment created one `BankService` instance, started one thread to update Account A and another to update Account B, and put a 2-second sleep inside each `synchronized (this)` block.

Observed output:

```text
Updating Account A started
Updating Account B started
Finished after 4 seconds.
Main Thread finished
```

The start messages were printed before entering the synchronized blocks. The protected operations then ran one after another because both used the same monitor.

### 4.5 Fine-grained locking

If the account updates are independent, separate lock objects can allow them to proceed concurrently:

```java
private final Object accountALock = new Object();
private final Object accountBLock = new Object();

public void updateAccountA() {
    synchronized (accountALock) {
        accountA += 100;
        // Work for Account A
    }
}

public void updateAccountB() {
    synchronized (accountBLock) {
        accountB += 100;
        // Work for Account B
    }
}
```

Each operation uses a different monitor, so they do not block each other merely because they belong to the same service object.

**Principle:** Choose locks based on which shared data must be protected together, not based simply on the number of methods.

### 4.6 Many accounts: a lock registry

A map can associate account IDs with lock objects:

```java
private final Map<Long, Object> accountLocks = new ConcurrentHashMap<>();

private Object getLock(Long accountId) {
    return accountLocks.computeIfAbsent(accountId, id -> new Object());
}

public void updateAccount(Long accountId) {
    synchronized (getLock(accountId)) {
        // Update this account
    }
}
```

This is an illustrative in-memory technique, not a complete production design.

Considerations:
- The map can grow indefinitely if IDs continually accumulate.
- Lock lifecycle and cleanup need thought.
- All operations on the same account must obtain the same lock.
- Different locks for operations that modify the same account can reintroduce races.
- This only coordinates threads within the same JVM.

For multiple application instances, use an appropriate cross-instance consistency mechanism, commonly database transactions and row-level locking for database-backed state.

### 4.7 Same account, same lock

If both `updateBalance(accountId)` and `deductBalance(accountId)` modify the same account, they should use the same lock for that account in this in-memory design.

Operations on account 101 should coordinate with other operations on account 101. Operations on account 202 can use a different lock.

## 4. Locking around blocking I/O

Consider:

```java
public synchronized void processOrder() {
    callExternalApi(); // Could take several seconds
    updateSharedState();
}
```

The thread holds the object's monitor for the entire method, including while waiting for the HTTP response.

During that wait:
- The thread is blocked waiting for I/O.
- It still owns the monitor.
- Other threads that need the same monitor cannot enter their synchronized regions.

A possible design is:

```java
public void processOrder() {
    callExternalApi();

    synchronized (this) {
        updateSharedState();
    }
}
```

Now the HTTP call does not hold the monitor. However, moving I/O outside the lock is safe only if the business operation remains correct under concurrent execution. If the external call and state update must behave as one atomic business operation, the design needs a suitable consistency strategy.

**Principle:** Avoid holding a lock during slow I/O unless correctness genuinely requires it.

## 5. Reentrant locks

### 6.1 What does reentrant mean?

A lock is reentrant when a thread that already owns it can acquire the same lock again without blocking itself.

Java's intrinsic monitor locks used by `synchronized` are also reentrant. `ReentrantLock` is an explicit lock implementation from `java.util.concurrent.locks`.

### 6.2 Example

```java
ReentrantLock lock = new ReentrantLock();

public void methodA() {
    lock.lock();
    try {
        methodB();
    } finally {
        lock.unlock();
    }
}

public void methodB() {
    lock.lock();
    try {
        System.out.println("Executing methodB");
    } finally {
        lock.unlock();
    }
}
```

The same thread acquires the lock in `methodA()`, then acquires it again in `methodB()`.

### 6.3 Hold count

| Event | Hold count |
|---|---:|
| `methodA()` calls `lock()` | 1 |
| `methodB()` calls `lock()` | 2 |
| `methodB()` calls `unlock()` | 1 |
| `methodA()` calls `unlock()` | 0 |

Other threads can acquire the lock only after the hold count reaches zero.

### 6.4 Why `finally` matters

Every successful `lock.lock()` must have a corresponding `unlock()` by the owning thread.

Bug example:

```java
public void methodA() {
    lock.lock(); // Hold count = 1
    try {
        methodB();
    } finally {
        lock.unlock();
    }
}

public void methodB() {
    lock.lock(); // Hold count = 2
    try {
        System.out.println("Inside methodB");
    } finally {
        // Bug: forgot lock.unlock()
    }
}
```

After `methodB()` exits, the hold count remains 2. `methodA()` then unlocks once, leaving the count at 1. The lock remains owned by that thread, so other threads cannot acquire it.

Standard pattern:

```java
lock.lock();
try {
    // Critical section
} finally {
    lock.unlock();
}
```

Only the owning thread can unlock a `ReentrantLock`.

### 6.5 `synchronized` versus `ReentrantLock`

| Feature | `synchronized` | `ReentrantLock` |
|---|---|---|
| Reentrant | Yes | Yes |
| Lock acquisition/release | Automatic | Explicit |
| Release on exceptional exit | Automatic | Use `finally` |
| Non-blocking acquisition attempt | Not directly | `tryLock()` |
| Explicit lock controls | Limited | More control |

### 6.6 Checking lock ownership or availability

`Thread.holdsLock(object)` checks whether the **current thread** owns that object's intrinsic monitor:

```java
synchronized (counter) {
    System.out.println(Thread.holdsLock(counter)); // true
}
```

It does not tell you whether another thread owns the monitor.

For `ReentrantLock`:
- `tryLock()` attempts to acquire the lock immediately and returns whether acquisition succeeded.
- `isLocked()` reports whether the lock is currently held by any thread.

Do not check whether a lock is available and then separately enter a synchronized block. The state can change between checking and acquiring; this is a time-of-check/time-of-use race.

## 6. Instance synchronized versus static synchronized

### 7.1 Instance synchronized method

```java
public synchronized void update() {
    // Critical section
}
```

The lock is the current object (`this`). Two different instances have different object monitors:

```java
BankService first = new BankService();
BankService second = new BankService();
```

An instance synchronized method called on `first` does not automatically block an instance synchronized method called on `second`.

### 7.2 Static synchronized method

```java
public static synchronized void updateGlobal() {
    // Critical section
}
```

The lock is the class object: `BankService.class`.

All static synchronized methods of the same class use that same class monitor.

Equivalent locking form:

```java
public static void updateGlobal() {
    synchronized (BankService.class) {
        // Critical section
    }
}
```

### 7.3 Class object in a synchronized block

A class object can be used as the monitor:

```java
synchronized (BankService.class) {
    // Critical section
}
```

Two threads using this block contend for the same class monitor, even if they are working through different instances.

### 7.4 Instance lock versus class lock

```java
public synchronized void instanceMethod() {
    // Locks this
}

public static synchronized void staticMethod() {
    // Locks BankService.class
}
```

These use different monitors. An instance synchronized method and a static synchronized method can execute concurrently.

Two static synchronized methods of the same class cannot execute their synchronized regions simultaneously because they use the same class monitor.

**Scope caveat:** A class object's monitor is shared within the relevant class loader in one JVM. It is not a distributed lock across multiple JVMs or server instances.

## 7. Multiple server instances and lock scope

Suppose an application runs five Spring Boot instances, each with 50 Tomcat request threads.

If each JVM has one shared service object and a synchronized instance method:
- Each JVM has its own service object.
- Each object has its own monitor.
- One thread at a time can execute that method on that object's monitor.
- Up to five threads can execute the method simultaneously across the five JVMs—one per JVM.

The 50 request threads per server do not mean 50 threads can enter the same synchronized method on the same object.

If the servers update the same database record, JVM-local `synchronized` cannot coordinate those updates across all five instances. Use database transactions and suitable database locking, or another distributed coordination mechanism appropriate to the use case.

### Tomcat thread-pool distinction

If Tomcat has a maximum of 50 request-processing threads:
- At most 50 requests per instance can be actively processed by those request threads at a time, under the usual synchronous request-processing model.
- Additional requests may wait in the connector's queue/backlog or eventually time out or be rejected, depending on configuration.
- Asynchronous request processing changes the model because a request can release its request thread while waiting for an asynchronous operation.

Thread-pool capacity and synchronized-lock capacity are separate constraints.

## 8. Experiment inventory

| Experiment | File | Status |
|---|---|---|
| Unsynchronized shared counter | `SharedCounterExperiment.java` | Completed |
| Synchronized counter method | `SynchronizedCounterExperiment.java` | Completed |
| Synchronized block counter | `SynchronizedBlockExperiment.java` | Completed |
| Coarse-grained locking | `LockGranularityExperiment.java` | Completed |
| Fine-grained locking | `FineGrainedLockExperiment.java` | Assigned; result not recorded |
| Static synchronized methods | `StaticSynchronizedExperiment.java` | Discussed; hands-on result not recorded |

## 9. Key takeaways

1. `count++` is a read-modify-write operation, not an atomic increment.
2. Shared mutable state needs a coordination strategy when accessed concurrently.
3. `join()` waits for a target thread to finish; it does not make two worker threads mutually exclusive.
4. An instance synchronized method locks `this`.
5. A static synchronized method locks the class object.
6. A synchronized block locks the object specified in its parentheses.
7. Threads must use the same lock to coordinate access to the same protected state.
8. Coarse-grained locking can unnecessarily serialize independent work.
9. Fine-grained locking can improve concurrency, but the lock design must preserve correctness.
10. A thread waiting for I/O can still hold a monitor lock.
11. Intrinsic monitors and `ReentrantLock` are reentrant.
12. Every successful `ReentrantLock.lock()` must be balanced by an `unlock()` from the owning thread.
13. Java monitor locks are JVM-local; they do not coordinate separate application instances.
14. Locking and thread-pool capacity are separate constraints.
