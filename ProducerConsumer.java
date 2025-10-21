import java.util.LinkedList;
import java.util.List;

class SharedBuffer {
    private List<Integer> buffer = new LinkedList<>();

    private int capacity = 5;

    public synchronized void produce() throws InterruptedException {
        while(buffer.size() == capacity) {
            System.out.println("Buffer is full, producer is waiting...");
            wait();
        }
        for(int i = 0; i < capacity; i++) {
            buffer.add(i);
            System.out.println("Produced: " + i);
        }
        notify();
    }

    public synchronized void consume() throws InterruptedException {
        while(buffer.size() < capacity) {
            System.out.println("Buffer is empty, consumer is waiting...");
            wait();
        }

        while(!buffer.isEmpty()) {
            int val = buffer.remove(0);
            System.out.println("Consumed: " + val);
            Thread.sleep(100);
        }
        
        notify();
    }
}

class Consumer implements Runnable {
    private SharedBuffer sharedBuffer;

    public Consumer(SharedBuffer sharedBuffer) {
        this.sharedBuffer = sharedBuffer;
    }

    @Override
    public void run() {
        try {
            while(true){
                this.sharedBuffer.consume();
                Thread.sleep(500);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

class Producer implements Runnable {
    private SharedBuffer sharedBuffer;

    public Producer(SharedBuffer sharedBuffer) {
        this.sharedBuffer = sharedBuffer;
    }

    @Override
    public void run() {
        try {
            while(true){
                this.sharedBuffer.produce();
                Thread.sleep(500);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}


public class ProducerConsumer {

    public static void main(String[] args) {
        SharedBuffer sharedBuffer = new SharedBuffer();
        Thread producerThread = new Thread(new Producer(sharedBuffer));
        Thread consumerThread = new Thread(new Consumer(sharedBuffer));

        producerThread.start();
        consumerThread.start();
    }
    
}
