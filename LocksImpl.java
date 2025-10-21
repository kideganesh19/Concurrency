import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class LocksImpl {

    private static int count = 0;

    private static Lock lock = new ReentrantLock(true);//false default


    private static void increment() {

        try {
            lock.lock();
            count++;
        } finally {
            lock.unlock();
        }
    }

    public static void main(String[] args) {
        
        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 1000; i++) {
                increment();
            }
        });

        Thread t2 = new Thread(() -> {
            for (int i = 0; i < 1000; i++) {
                increment();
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
        System.out.println("Final count: " + count);
    }
}
