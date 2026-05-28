import sync.CyclicBarrier;

public class MasterWorkerTest {

    static final int N_WORKERS = 3;
    static final int N_CYCLES  = 2;  // simula 1 frame

    // simulano il task eseguito dai worker
    static int[] results = new int[N_WORKERS];

    public static void main(String[] args) throws InterruptedException {
        CyclicBarrier startBarrier = new CyclicBarrier(N_WORKERS + 1);
        CyclicBarrier endBarrier   = new CyclicBarrier(N_WORKERS + 1);

        Thread[] workers = new Thread[N_WORKERS];
        for (int i = 0; i < N_WORKERS; i++) {
            final int id = i;
            workers[i] = new Thread(() -> {
                try {
                    for (int cycle = 0; cycle < N_CYCLES; cycle++) {
                        startBarrier.await();   // aspetta il via dal master
                        results[id]++;          // simula il task
                        endBarrier.await();     // segnala fine al master
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        for (Thread w : workers) w.start();

        // master esegue N_CYCLES cicli
        for (int cycle = 0; cycle < N_CYCLES; cycle++) {
            startBarrier.await();  // apre i worker
            endBarrier.await();    // aspetta che tutti finiscano
        }

        // verifica che ogni worker abbia eseguito esattamente N_CYCLES task
        for (int i = 0; i < N_WORKERS; i++) {
            assert results[i] == N_CYCLES : "Worker " + i + " ha eseguito " + results[i] + " task invece di " + N_CYCLES;
        }

        System.out.println("done");
    }
}