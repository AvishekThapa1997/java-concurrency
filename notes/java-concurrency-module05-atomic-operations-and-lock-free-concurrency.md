# Java Concurrency — Atomic Operations and Atomic APIs

## 1. Why atomic operations are needed

Consider a shared counter:

```java
private int count = 0;

public void increment() {
    count++;
}
```

Although `count++` looks like one operation, it is a read-modify-write sequence:

1. Read the current value.
2. Calculate the incremented value.
3. Write the new value.

If two threads interleave these steps, one update can overwrite the other. This is a **lost update**.

Making the field `volatile` does not solve this problem. `volatile` provides visibility and ordering guarantees, but it does not make a compound operation such as `count++` atomic.

## 2. AtomicInteger

`AtomicInteger` provides atomic operations on an integer value. It is useful when multiple threads need to update or read a shared counter without protecting every operation with an intrinsic monitor.

Example:

```java
private static final AtomicInteger counter = new AtomicInteger();

Runnable task = () -> {
    for (int i = 0; i < 10_000_000; i++) {
        counter.incrementAndGet();
    }
};

Thread t1 = new Thread(task);
Thread t2 = new Thread(task);

t1.start();
t2.start();

t1.join();
t2.join();

System.out.println(counter.get());
```

Expected result: `20000000`.

Both threads share the same `AtomicInteger` instance. `incrementAndGet()` performs an atomic increment, so concurrent updates are not lost.

Prefer `static final` when a single shared counter is intended and the reference should not be reassigned:
- `static` means the field belongs to the class rather than each instance.
- `final` prevents reassignment of the reference.
- It does not make the `AtomicInteger` value immutable.

## 3. Compare-And-Set (CAS)

CAS stands for **Compare-And-Set** (also commonly called Compare-And-Swap).

Conceptually, CAS takes:
- an expected value,
- an update value.

It atomically performs the following:

1. Compare the current value with the expected value.
2. If they match, replace the current value with the update value and return `true`.
3. If they do not match, leave the value unchanged and return `false`.

Example, starting with a value of `10`:

| Operation | Result | Current value |
|---|---|---:|
| `compareAndSet(10, 20)` | `true` | 20 |
| `compareAndSet(10, 30)` | `false` | 20 |
| `compareAndSet(20, 30)` | `true` | 30 |

If two threads both try to change `10` to different values, only one can successfully compare against `10` and update it. The other sees that the current value has changed, so its CAS fails.

The comparison and update must be one atomic operation. This is **not** a correct CAS implementation:

```java
boolean same = expected == value;

if (same) {
    value = newValue;
}

return same;
```

The comparison and assignment are separate operations. Another thread can change `value` between them. `volatile` does not make this check-then-update sequence atomic.

## 4. CAS retry loop

A CAS operation can fail because another thread changed the value after it was read.

For an increment, the general algorithm is:

1. Read the current value.
2. Calculate the next value.
3. Attempt CAS using the value read in step 1 as the expected value.
4. If CAS fails, read the latest value and calculate again.
5. Retry until CAS succeeds.

The important detail is to **reread and recalculate after a failed CAS**. Repeatedly using the same stale expected value can cause the loop to keep failing.

This pattern allows multiple threads to compete safely without using an intrinsic monitor for the update.

## 5. `incrementAndGet()` vs `getAndIncrement()`

Both methods atomically increment the value. Their difference is the value they return.

Assume the current value is `10`:

| Method | Returned value | Value afterward |
|---|---:|---:|
| `incrementAndGet()` | 11 | 11 |
| `getAndIncrement()` | 10 | 11 |

A useful analogy:

- `incrementAndGet()` behaves like prefix increment: `++count`.
- `getAndIncrement()` behaves like postfix increment: `count++`.

Use the method whose return value matches what the caller needs.

## 6. Atomic operations vs `synchronized` vs `volatile`

| Mechanism | Visibility | Atomic compound update | Mutual exclusion |
|---|---|---|---|
| Plain field | No general cross-thread guarantee | No | No |
| `volatile` | Yes, for volatile access | No | No |
| `synchronized` | Yes, through monitor happens-before | Yes, for the protected critical section | Yes |
| `AtomicInteger` | Provides atomic/volatile-style access guarantees | Yes, for its supported atomic operations | Does not use an intrinsic monitor as its normal update mechanism |

Choose based on the operation:
- Use `volatile` for simple shared state where visibility is needed but compound updates are not required.
- Use `AtomicInteger` for independent atomic integer operations such as counters.
- Use `synchronized` or a lock when multiple operations or multiple fields must be protected together as one critical section.

## 7. VarHandle — introduction only

`VarHandle` is a Java API (available since Java 9) for performing controlled and atomic access to variables, including fields.

A handle can be obtained for a field using:

```java
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

private int value;

private static final VarHandle VALUE_HANDLE;

static {
    try {
        VALUE_HANDLE = MethodHandles.lookup()
                .findVarHandle(
                        CustomAtomicInteger.class,
                        "value",
                        int.class
                );
    } catch (NoSuchFieldException | IllegalAccessException e) {
        throw new ExceptionInInitializerError(e);
    }
}
```

The arguments identify:
- the class declaring the field,
- the field name,
- the field type.

The `VarHandle` refers to the actual field; it does not hold a separate copy of the value.

For example, `VALUE_HANDLE.compareAndSet(this, expected, update)` can atomically compare and update the instance field. `VarHandle` also offers access modes such as `getVolatile` and `setVolatile`.

We have only introduced `VarHandle`; implementing a complete custom atomic integer is deferred.

## 8. Practical points to remember

- `volatile` does not make `count++` atomic.
- CAS combines comparison and update into one atomic operation.
- A failed CAS means the expected value was no longer current at the time of the attempt.
- A retry loop must reread the latest value and recalculate.
- `AtomicInteger` is appropriate for simple shared integer operations.
- Use locks or synchronization when correctness depends on a larger group of operations being performed together.
- Atomic operations do not automatically make an entire business workflow or multiple variables transactional.

## Topics deferred

These were not covered in depth and remain for later:
- Completing a custom atomic integer using `VarHandle`.
- ABA problem.
- Atomic references and more advanced atomic classes.
- Deeper CAS implementation details and lock-free algorithms.
