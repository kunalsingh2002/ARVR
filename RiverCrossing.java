import java.util.concurrent.Semaphore;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.BrokenBarrierException;

/**
 * River Crossing Problem Solution
 * 
 * Problem: A boat can hold exactly 4 people. To guarantee safety, it must have:
 * - 4 hackers, OR
 * - 4 serfs, OR
 * - 2 hackers and 2 serfs
 * 
 * No other combinations are allowed. One person must be designated as captain
 * to row the boat.
 */
public class RiverCrossing {
    
    private final CyclicBarrier barrier = new CyclicBarrier(4);
    private final Semaphore mutex = new Semaphore(1);
    private int hackers = 0;
    private int serfs = 0;
    private final Semaphore hackerQueue = new Semaphore(0);
    private final Semaphore serfQueue = new Semaphore(0);
    
    // ThreadLocal to track if current thread is captain
    private final ThreadLocal<Boolean> isCaptain = ThreadLocal.withInitial(() -> false);
    
    public void hackerArrives() throws InterruptedException, BrokenBarrierException {
        mutex.acquire();
        hackers++;
        
        if (hackers == 4) {
            // 4 hackers ready - signal all 4
            hackerQueue.release(4);
            hackers = 0;
            isCaptain.set(true);
            // Captain keeps the mutex
        } else if (hackers == 2 && serfs >= 2) {
            // 2 hackers and 2 serfs ready
            hackerQueue.release(2);
            serfQueue.release(2);
            serfs -= 2;
            hackers = 0;
            isCaptain.set(true);
            // Captain keeps the mutex
        } else {
            // Not enough people yet, release mutex and wait
            mutex.release();
        }
        
        // Wait for permission to board
        hackerQueue.acquire();
        
        board();
        
        // Wait for all 4 passengers to board
        barrier.await();
        
        if (isCaptain.get()) {
            rowBoat();
            mutex.release(); // Captain releases the mutex after rowing
            isCaptain.set(false);
        }
    }
    
    public void serfArrives() throws InterruptedException, BrokenBarrierException {
        mutex.acquire();
        serfs++;
        
        if (serfs == 4) {
            // 4 serfs ready - signal all 4
            serfQueue.release(4);
            serfs = 0;
            isCaptain.set(true);
            // Captain keeps the mutex
        } else if (serfs == 2 && hackers >= 2) {
            // 2 serfs and 2 hackers ready
            serfQueue.release(2);
            hackerQueue.release(2);
            hackers -= 2;
            serfs = 0;
            isCaptain.set(true);
            // Captain keeps the mutex
        } else {
            // Not enough people yet, release mutex and wait
            mutex.release();
        }
        
        // Wait for permission to board
        serfQueue.acquire();
        
        board();
        
        // Wait for all 4 passengers to board
        barrier.await();
        
        if (isCaptain.get()) {
            rowBoat();
            mutex.release(); // Captain releases the mutex after rowing
            isCaptain.set(false);
        }
    }
    
    private void board() {
        System.out.println(Thread.currentThread().getName() + " is boarding");
    }
    
    private void rowBoat() {
        System.out.println(Thread.currentThread().getName() + " (Captain) is rowing the boat!");
    }
    
    // Test the solution
    public static void main(String[] args) {
        RiverCrossing crossing = new RiverCrossing();
        
        // Create 4 hackers and 4 serfs
        for (int i = 0; i < 4; i++) {
            final int id = i;
            new Thread(() -> {
                try {
                    crossing.hackerArrives();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, "Hacker-" + id).start();
            
            new Thread(() -> {
                try {
                    crossing.serfArrives();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, "Serf-" + id).start();
        }
    }
}
