import sync.CyclicBarrier;

public class BarrierTest {

    public static void main(String[] args) throws InterruptedException {
        int N = 2;
        CyclicBarrier barrier = new CyclicBarrier(N);

        Thread[] threads = new Thread[N];
        for (int i = 0; i < N; i++) {
            threads[i] = new Thread(() -> {
                try {
                    barrier.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        System.out.println("done");
    }
}