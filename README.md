# BlockingQueue - Complete Guide

## Table of Contents
1. [What is BlockingQueue?](#1-what-is-blockingqueue)
2. [Why BlockingQueue?](#2-why-blockingqueue)
3. [Core Operations](#3-core-operations)
4. [Types of BlockingQueue](#4-types-of-blockingqueue)
5. [Implementation Deep Dive](#5-implementation-deep-dive)
6. [Use Cases](#6-use-cases)
7. [Interview Questions](#7-interview-questions)

---

## 1. What is BlockingQueue?

**BlockingQueue** is a thread-safe queue that:
- **Blocks** when trying to dequeue from an empty queue
- **Blocks** when trying to enqueue to a full queue (if bounded)
- Handles all synchronization internally (no explicit locks needed)

```
Producer Thread              BlockingQueue              Consumer Thread
     |                            |                            |
     |------ put(item) -------->  |                            |
     |                         [item1]                         |
     |                         [item2]                         |
     |                         [item3]                         |
     |                            |  <------ take() -----------|
     |                            |  -------- item3 --------->|
```

**Key Characteristics:**
- Thread-safe (multiple producers/consumers)
- FIFO ordering (usually)
- Bounded or unbounded capacity
- Built-in synchronization

---

## 2. Why BlockingQueue?

### Problem: Manual Synchronization is Hard

**❌ Without BlockingQueue (Manual locks):**
```java
class SharedQueue {
    private Queue<Integer> queue = new LinkedList<>();
    private final Object lock = new Object();
    private final int capacity = 10;
    
    public void put(Integer item) throws InterruptedException {
        synchronized (lock) {
            // Wait while queue is full
            while (queue.size() == capacity) {
                lock.wait(); // Release lock and wait
            }
            queue.add(item);
            lock.notifyAll(); // Wake up consumers
        }
    }
    
    public Integer take() throws InterruptedException {
        synchronized (lock) {
            // Wait while queue is empty
            while (queue.isEmpty()) {
                lock.wait(); // Release lock and wait
            }
            Integer item = queue.remove();
            lock.notifyAll(); // Wake up producers
            return item;
        }
    }
}
```

**Issues:**
- Complex synchronization logic
- Easy to make mistakes (deadlocks, missed signals)
- Lots of boilerplate
- Need to handle spurious wakeups

**✅ With BlockingQueue:**
```java
BlockingQueue<Integer> queue = new ArrayBlockingQueue<>(10);

// Producer
queue.put(item); // Blocks if full - that's it!

// Consumer  
Integer item = queue.take(); // Blocks if empty - that's it!
```

**Benefits:**
- Simple API
- Thread-safe by default
- No manual synchronization
- Handles edge cases

---

## 3. Core Operations

### 3.1 Operation Types

BlockingQueue provides **4 types of operations**:

| Type | Throws Exception | Returns Special | Blocks | Times Out |
|------|------------------|-----------------|--------|-----------|
| Insert | `add(e)` | `offer(e)` | `put(e)` | `offer(e, time, unit)` |
| Remove | `remove()` | `poll()` | `take()` | `poll(time, unit)` |
| Examine | `element()` | `peek()` | N/A | N/A |

### 3.2 Detailed Operations

**INSERT Operations:**

```java
// 1. add(e) - Throws exception if full
try {
    queue.add(item);
} catch (IllegalStateException e) {
    // Queue is full
}

// 2. offer(e) - Returns false if full
if (queue.offer(item)) {
    System.out.println("Added successfully");
} else {
    System.out.println("Queue is full");
}

// 3. put(e) - BLOCKS if full (waits indefinitely)
queue.put(item); // Thread waits here if queue full

// 4. offer(e, timeout, unit) - BLOCKS with timeout
if (queue.offer(item, 5, TimeUnit.SECONDS)) {
    System.out.println("Added within 5 seconds");
} else {
    System.out.println("Timeout - couldn't add");
}
```

**REMOVE Operations:**

```java
// 1. remove() - Throws exception if empty
try {
    Integer item = queue.remove();
} catch (NoSuchElementException e) {
    // Queue is empty
}

// 2. poll() - Returns null if empty
Integer item = queue.poll();
if (item == null) {
    System.out.println("Queue is empty");
}

// 3. take() - BLOCKS if empty (waits indefinitely)
Integer item = queue.take(); // Thread waits here if queue empty

// 4. poll(timeout, unit) - BLOCKS with timeout
Integer item = queue.poll(5, TimeUnit.SECONDS);
if (item == null) {
    System.out.println("Timeout - queue was empty");
}
```

**EXAMINE Operations:**

```java
// 1. element() - Throws exception if empty
try {
    Integer head = queue.element(); // Peek without removing
} catch (NoSuchElementException e) {
    // Queue is empty
}

// 2. peek() - Returns null if empty
Integer head = queue.peek(); // Returns null if empty
```

### 3.3 When to Use Which?

**Use `put()` / `take()` when:**
- You want to wait indefinitely
- Producer-consumer pattern
- Thread pools (workers wait for tasks)

**Use `offer()` / `poll()` when:**
- Non-blocking behavior preferred
- Want to check availability immediately
- Implementing rejection policies

**Use `offer(timeout)` / `poll(timeout)` when:**
- Want bounded waiting
- Need to break out after certain time
- Implementing timeouts

---

## 4. Types of BlockingQueue

### 4.1 ArrayBlockingQueue

**Characteristics:**
- Fixed capacity (bounded)
- Backed by array
- FIFO ordering
- Fairness option available

```java
// Create with capacity 100
BlockingQueue<String> queue = new ArrayBlockingQueue<>(100);

// With fairness (FIFO for blocked threads)
BlockingQueue<String> fairQueue = new ArrayBlockingQueue<>(100, true);
```

**Use Case:** Fixed buffer size, predictable memory

**Internal Structure:**
```
Array: [item0, item1, item2, ..., null, null]
        ^head              ^tail
```

### 4.2 LinkedBlockingQueue

**Characteristics:**
- Optionally bounded (default: Integer.MAX_VALUE)
- Backed by linked nodes
- FIFO ordering
- Higher throughput than Array version

```java
// Unbounded (dangerous!)
BlockingQueue<String> unbounded = new LinkedBlockingQueue<>();

// Bounded
BlockingQueue<String> bounded = new LinkedBlockingQueue<>(100);
```

**Use Case:** Variable-sized buffer, high throughput

**Internal Structure:**
```
[Node] -> [Node] -> [Node] -> null
  ^head             ^tail
```

### 4.3 PriorityBlockingQueue

**Characteristics:**
- Unbounded
- Elements ordered by priority (natural or Comparator)
- Not FIFO - highest priority first

```java
// Natural ordering
BlockingQueue<Integer> queue = new PriorityBlockingQueue<>();

// Custom comparator
BlockingQueue<Task> taskQueue = new PriorityBlockingQueue<>(
    10, 
    (t1, t2) -> Integer.compare(t1.priority, t2.priority)
);
```

**Use Case:** Task scheduling, priority-based processing

### 4.4 SynchronousQueue

**Characteristics:**
- **Zero capacity** - no storage!
- Direct handoff between threads
- Each put() must wait for corresponding take()

```java
BlockingQueue<String> queue = new SynchronousQueue<>();

// Producer blocks until consumer takes
queue.put("item"); // Waits here until someone calls take()
```

**Use Case:** Direct thread-to-thread handoff, cached thread pools

**Visualization:**
```
Producer                 SynchronousQueue              Consumer
   |                           |                          |
   |---- put(item) ---->[WAITING]                        |
   |                     [item]  <----- take() -----------|
   |---- returns ------> [empty] ------ returns -------->|
```

### 4.5 DelayQueue

**Characteristics:**
- Unbounded
- Elements available only after delay expires
- Elements must implement `Delayed` interface

```java
class DelayedTask implements Delayed {
    private final long delayMs;
    private final long startTime;
    
    public DelayedTask(long delayMs) {
        this.delayMs = delayMs;
        this.startTime = System.currentTimeMillis();
    }
    
    @Override
    public long getDelay(TimeUnit unit) {
        long elapsed = System.currentTimeMillis() - startTime;
        long remaining = delayMs - elapsed;
        return unit.convert(remaining, TimeUnit.MILLISECONDS);
    }
    
    @Override
    public int compareTo(Delayed o) {
        return Long.compare(this.getDelay(TimeUnit.MILLISECONDS),
                           o.getDelay(TimeUnit.MILLISECONDS));
    }
}

BlockingQueue<DelayedTask> queue = new DelayQueue<>();
```

**Use Case:** Scheduled tasks, cache expiration, rate limiting

### 4.6 Comparison Table

| Type | Bounded | Ordering | Locking | Use Case |
|------|---------|----------|---------|----------|
| `ArrayBlockingQueue` | Yes | FIFO | Single lock | Fixed buffer |
| `LinkedBlockingQueue` | Optional | FIFO | Two locks | High throughput |
| `PriorityBlockingQueue` | No | Priority | Single lock | Task scheduling |
| `SynchronousQueue` | 0 capacity | N/A | CAS | Direct handoff |
| `DelayQueue` | No | Delay | Single lock | Delayed execution |

---

## 5. Implementation Deep Dive

### 5.1 How Blocking Works Internally

**Simplified ArrayBlockingQueue internals:**

```java
public class SimpleBlockingQueue<E> {
    private final E[] items;
    private int count = 0;
    private int putIndex = 0;
    private int takeIndex = 0;
    
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition notEmpty = lock.newCondition();
    private final Condition notFull = lock.newCondition();
    
    public void put(E e) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            // Wait while queue is full
            while (count == items.length) {
                notFull.await(); // Release lock and wait
            }
            
            // Add item
            items[putIndex] = e;
            putIndex = (putIndex + 1) % items.length;
            count++;
            
            // Signal waiting consumers
            notEmpty.signal();
        } finally {
            lock.unlock();
        }
    }
    
    public E take() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            // Wait while queue is empty
            while (count == 0) {
                notEmpty.await(); // Release lock and wait
            }
            
            // Remove item
            E item = items[takeIndex];
            items[takeIndex] = null;
            takeIndex = (takeIndex + 1) % items.length;
            count--;
            
            // Signal waiting producers
            notFull.signal();
            return item;
        } finally {
            lock.unlock();
        }
    }
}
```

**Key Mechanisms:**

1. **ReentrantLock**: Mutual exclusion
2. **Condition Variables**: 
   - `notEmpty` - consumers wait on this
   - `notFull` - producers wait on this
3. **await()**: Release lock and wait for signal
4. **signal()**: Wake up one waiting thread

### 5.2 LinkedBlockingQueue Optimization

**Two-Lock Design:**
```java
class LinkedBlockingQueue<E> {
    private final ReentrantLock takeLock = new ReentrantLock();
    private final ReentrantLock putLock = new ReentrantLock();
    
    // Separate locks allow:
    // - One thread taking
    // - One thread putting
    // - At the same time!
}
```

**Benefit:** Higher throughput (parallel put/take)

---

## 6. Use Cases

### 6.1 Producer-Consumer Pattern

```java
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(100);

// Producer thread
new Thread(() -> {
    while (true) {
        Task task = generateTask();
        queue.put(task); // Blocks if queue full
    }
}).start();

// Consumer thread
new Thread(() -> {
    while (true) {
        Task task = queue.take(); // Blocks if queue empty
        processTask(task);
    }
}).start();
```

### 6.2 Thread Pool Task Queue

```java
class SimpleThreadPool {
    private final BlockingQueue<Runnable> taskQueue;
    
    class WorkerThread extends Thread {
        public void run() {
            while (true) {
                try {
                    Runnable task = taskQueue.take(); // Wait for tasks
                    task.run();
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
    }
}
```

### 6.3 Rate Limiting / Throttling

```java
class RateLimiter {
    private final BlockingQueue<Long> timestamps;
    private final int maxRequests;
    private final long windowMs;
    
    public boolean allowRequest() {
        long now = System.currentTimeMillis();
        
        // Remove old timestamps
        while (!timestamps.isEmpty() && 
               now - timestamps.peek() > windowMs) {
            timestamps.poll();
        }
        
        // Check if under limit
        if (timestamps.size() < maxRequests) {
            timestamps.offer(now);
            return true;
        }
        return false;
    }
}
```

### 6.4 Event Processing Pipeline

```java
class EventPipeline {
    private BlockingQueue<Event> stage1Queue = new LinkedBlockingQueue<>();
    private BlockingQueue<Event> stage2Queue = new LinkedBlockingQueue<>();
    
    // Stage 1: Validation
    new Thread(() -> {
        while (true) {
            Event event = stage1Queue.take();
            if (validate(event)) {
                stage2Queue.put(event);
            }
        }
    }).start();
    
    // Stage 2: Processing
    new Thread(() -> {
        while (true) {
            Event event = stage2Queue.take();
            process(event);
        }
    }).start();
}
```

---

## 7. Interview Questions

### Q1: What happens if you call take() on empty queue?

**Answer:** 
The calling thread **blocks** (waits) until:
- Another thread calls `put()` and adds an item
- The thread is interrupted (throws `InterruptedException`)

### Q2: Difference between poll() and take()?

| Method | Empty Queue | Returns | Blocks |
|--------|-------------|---------|--------|
| `poll()` | Returns null | Immediately | No |
| `take()` | Waits | When available | Yes |

### Q3: Why use BlockingQueue instead of regular Queue with locks?

**Answer:**
1. **Simplicity**: No manual synchronization
2. **Correctness**: Handles edge cases (spurious wakeups, etc.)
3. **Performance**: Optimized implementations (two-lock design)
4. **Safety**: Prevents common concurrency bugs

### Q4: Can BlockingQueue throw exceptions?

**Yes, several:**
- `InterruptedException` - Thread interrupted while waiting
- `IllegalStateException` - `add()` on full bounded queue
- `NoSuchElementException` - `remove()` on empty queue
- `NullPointerException` - Trying to add null (not allowed)

### Q5: What is fairness in BlockingQueue?

**Answer:**
When multiple threads are blocked waiting:
- **Fair**: FIFO order (first to wait gets first access)
- **Unfair**: No guarantees (better performance)

```java
// Fair queue
BlockingQueue<String> fair = new ArrayBlockingQueue<>(10, true);
```

### Q6: How to implement bounded blocking queue from scratch?

**Key points:**
1. Use `ReentrantLock` for mutual exclusion
2. Use `Condition` variables for waiting
3. Use circular array for storage
4. Handle edge cases (empty, full, wraparound)

(See implementation in section 5.1)

### Q7: ArrayBlockingQueue vs LinkedBlockingQueue?

| Aspect | ArrayBlockingQueue | LinkedBlockingQueue |
|--------|-------------------|---------------------|
| Capacity | Fixed | Optional |
| Memory | Pre-allocated array | Node allocation |
| Throughput | Lower | Higher (two locks) |
| GC pressure | Lower | Higher (node objects) |
| Use when | Fixed capacity | Variable load |

### Q8: What are the implications of unbounded queue?

**Risks:**
- **OutOfMemoryError**: Queue grows indefinitely
- **Latency**: Old tasks wait very long
- **Resource exhaustion**: Memory fills up

**Safe usage:**
- Use bounded queues in production
- Monitor queue size
- Implement rejection policies

---

## 8. Best Practices

### ✅ DO:
```java
// Use bounded queues
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(1000);

// Handle InterruptedException properly
try {
    queue.take();
} catch (InterruptedException e) {
    Thread.currentThread().interrupt(); // Restore flag
    // Handle interruption
}

// Use appropriate operation for use case
if (urgent) {
    queue.put(task); // Wait if needed
} else {
    if (!queue.offer(task)) {
        // Handle rejection
    }
}
```

### ❌ DON'T:
```java
// Don't use unbounded in production
BlockingQueue<Task> bad = new LinkedBlockingQueue<>(); // Risky!

// Don't swallow InterruptedException
try {
    queue.take();
} catch (InterruptedException e) {
    // Empty catch - BAD!
}

// Don't add null
queue.put(null); // Throws NullPointerException
```

---

## 9. Summary

**BlockingQueue in 3 sentences:**
1. Thread-safe queue that **blocks** on empty (take) or full (put)
2. Eliminates need for manual synchronization in producer-consumer
3. Multiple implementations for different use cases

**Key Takeaways:**
- `put()`/`take()` for blocking behavior
- `offer()`/`poll()` for non-blocking
- Choose right implementation for your needs
- Always use bounded queues in production
- Handle `InterruptedException` properly

**Most Common Usage:**
```java
// 99% of the time, you'll use this pattern:
BlockingQueue<Task> queue = new LinkedBlockingQueue<>(capacity);

// Producer
queue.put(task);

// Consumer
Task task = queue.take();
```

That's BlockingQueue! Simple API, powerful concurrency primitive. 🚀
