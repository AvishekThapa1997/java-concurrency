# Module 01 — Process and Thread Fundamentals

> **Status:** Foundations covered — sufficient to begin Java multithreading  
> **Scope:** Practical mental models only. This is not a deep operating-systems module.

## Learning goals

By the end of this module, you should be able to explain:

- The difference between a program and a process.
- Where the JVM fits when a Java application starts.
- Why threads in one process can share data.
- The difference between concurrency and parallelism.
- Why a thread may be running, ready to run, or waiting.

These ideas are the minimum foundation needed to reason about Java threads, shared state, and blocking operations.

---

## 1. Program, process, and JVM

- A **program** is code stored on disk. It is passive until executed.
- A **process** is a running instance of a program, with its own process-level resources and virtual address space.
- The **JVM** is the runtime that executes Java bytecode. When you run a command such as `java -jar app.jar`, the operating system starts a Java process and the JVM runs inside it.

Starting the same Java application twice normally creates two separate Java processes, each with its own JVM. In a typical Spring Boot deployment, the application's classes and packages run inside one JVM process; they do not each become separate operating-system processes.

The number of application instances is determined by how the application is launched or deployed—for example, by running multiple commands or configuring multiple containers/replicas.

## 2. Process isolation

Each process has its own virtual address space. This helps isolate one process's memory from another process's memory.

Two processes may use the same virtual address without referring to the same physical memory. The operating system and hardware manage the address translation.

Processes can communicate intentionally through mechanisms such as sockets, pipes, shared memory, or message queues.

**Why this matters:** two separately launched Java applications do not automatically share ordinary Java objects or heap memory.

## 3. Threads, stacks, and the heap

A process can contain multiple threads.

For the Java programs we will write:

- Each thread has its own call stack and its own method-call frames.
- Threads within the same JVM process share the JVM heap.
- Objects are generally allocated on the heap.
- A local variable that holds an object reference belongs to a method's execution context; the referenced object may be shared.

For example:

```java
User first = new User();
User second = first;
```

The variables `first` and `second` refer to the same object. They do not create two copies of the object.

If two threads can access the same mutable object, both may affect that object's state. This is the foundation of shared-state concurrency problems. Whether one thread sees another thread's changes, and in what order, is governed by the Java Memory Model; we will study that when it becomes relevant.

## 4. Concurrency and parallelism

- **Concurrency** means multiple tasks can make progress during overlapping periods. They may take turns on one CPU core.
- **Parallelism** means multiple tasks are executing at the same instant on different execution resources, such as different CPU cores.

A machine with four available CPU cores can execute up to four threads simultaneously under the simple one-thread-per-core model. It can still have far more than four threads: others may be waiting, blocked, or ready to run.

**Why this matters:** creating more threads does not automatically make a program faster. The workload and the resources available matter.

## 5. Scheduling and waiting — only the essentials

The operating system schedules runnable threads onto available CPU execution resources.

At a high level, a thread may:

- Be **running**: currently executing.
- Be **ready/runnable**: able to execute but waiting for CPU time.
- Be **waiting**: unable to proceed until some event or condition occurs.

When a thread waits for an operation such as I/O, another runnable thread may use the CPU. When a running thread is paused so another can run, the operating system saves and restores execution state; this is part of a context switch.

Java also exposes specific thread states. In particular, Java's `BLOCKED` state has a precise meaning: the thread is waiting to acquire a monitor lock. Do not assume every operation that informally blocks—such as a file read—must appear as `Thread.State.BLOCKED`.

We will learn Java's actual thread states in Module 02.

## 6. Blocking and non-blocking I/O

A blocking I/O call typically keeps the calling thread waiting until the operation can complete. The operating system can schedule other threads while that thread waits.

Non-blocking and event-driven approaches let a thread check or receive notification that I/O can progress, rather than dedicating one waiting thread to every operation. Node.js commonly uses an event loop with non-blocking I/O APIs; Java also offers non-blocking I/O through APIs such as NIO.

One important distinction: using `await` in JavaScript does not, by itself, make an underlying operation non-blocking. That depends on the operation and API.

We will revisit I/O models in the later networking modules.

---

## Practical experiment: identify the Java process

Create this file:

`src/main/java/com/learning/module01/process/ProcessInfo.java`

```java
package com.learning.module01.process;

public class ProcessInfo {
    public static void main(String[] args) throws InterruptedException {
        ProcessHandle process = ProcessHandle.current();

        System.out.println("Application started");
        System.out.println("Process ID: " + process.pid());
        System.out.println("Process Info: " + process.info());

        Thread.sleep(60_000);
    }
}
```

Compile and run:

```bash
mvn compile
java -cp target/classes com.learning.module01.process.ProcessInfo
```

In another terminal, inspect the process (replace `<PID>` with the printed process ID):

```bash
ps -p <PID> -o pid,ppid,comm
```

Run the Java command a second time in another terminal. You should see a different process ID. Stop each run with `Ctrl+C`.

## Key takeaways

1. A Java application normally runs inside a JVM process.
2. Separate launches normally create separate processes and separate heaps.
3. Threads in the same JVM share heap objects, while each thread has its own stack.
4. Concurrency is overlapping progress; parallelism is simultaneous execution.
5. Threads can wait or compete for CPU time; creating more threads is not automatically better.
6. Shared mutable state is where many Java concurrency bugs begin.

## What comes next

**Module 02 — Java Thread Fundamentals**

We will move directly into Java code and cover the main thread, creating threads with `Thread` and `Runnable`, `start()` versus `run()`, thread states, interruption, joining, daemon threads, and uncaught exceptions.

We will introduce operating-system details only when they help explain or debug a Java concurrency behavior.
