package server;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Classic monitor-based bounded buffer using synchronized + wait/notifyAll.
 * Producers block on put() when full; the consumer blocks on take() when empty.
 */
public class BoundedBuffer<T> {

    private final Queue<T> queue = new LinkedList<>();
    private final int capacity;

    public BoundedBuffer(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
    }

    public synchronized void put(T item) throws InterruptedException {
        while (queue.size() == capacity) {
            wait();
        }
        queue.add(item);
        notifyAll();
    }

    public synchronized T take() throws InterruptedException {
        while (queue.isEmpty()) {
            wait();
        }
        T item = queue.poll();
        notifyAll();
        return item;
    }

    public synchronized int size() {
        return queue.size();
    }

    public synchronized int capacity() {
        return capacity;
    }

    public synchronized void clear() {
        queue.clear();
        notifyAll();
    }
}
