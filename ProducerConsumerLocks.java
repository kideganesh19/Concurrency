import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

class Worker{
    private Lock lock = new ReentrantLock();
    private Condition condition = lock.newCondition();


    public void produce() throws InterruptedException {
        lock.lock();
        try{
            System.out.println("Producing item...");
            condition.await();
        } finally {
            lock.unlock();
        }
    }

    public void consume() throws InterruptedException {
        Thread.sleep(2000);
        lock.lock();
        try{
            System.out.println("Consuming item...");
            condition.signal();
        } finally {
            lock.unlock();
        }
    }
}


public class ProducerConsumerLocks {



    public static void main(String[] args) {

        Worker worker = new Worker();
         Thread t1 = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    worker.produce();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
         });

        Thread t2 = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    worker.consume();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        t1.start();
        t2.start();

        try {
            t1.join();
            t2.join();
        } catch (InterruptedException e) {
            e.printStackTrace();    
        }
    }
}
