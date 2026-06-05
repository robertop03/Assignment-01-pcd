package sync;

/**
 * Barriera ciclica implementata con monitor custom (wait/notifyAll).
 *
 * Permette a N thread di sincronizzarsi a un punto comune.
 * Quando tutti i partecipanti hanno chiamato await(), la barriera
 * si apre e tutti ripartono. Poi si resetta automaticamente per il
 * frame successivo.
 *
 * NOTA: non usa java.util.concurrent.CyclicBarrier
 */
public class CyclicBarrier {

    private final int parties;       // numero totale di thread che devono arrivare
    private int waiting;             // quanti hanno già chiamato await() in questa fase
    private int generation;          // cambia ad ogni apertura, evita spurious wakeup inter-generazione

    public CyclicBarrier(int parties) {
        if (parties <= 0) throw new IllegalArgumentException("parties must be > 0");
        this.parties = parties;
        this.waiting = 0;
        this.generation = 0;
    }

    /**
     * Blocca il thread chiamante finché tutti gli altri partecipanti
     * non hanno raggiunto la barriera, poi li sveglia tutti.
     *
     * @throws InterruptedException se il thread viene interrotto in attesa
     */
    public synchronized void await() throws InterruptedException {
        int arrivalGeneration = generation;

        waiting++;

        if (waiting == parties) {
            // Ultimo arrivato: apre la barriera per tutti
            waiting = 0;
            generation++;           // nuova generazione → il ciclo successivo ricomincia
            notifyAll();
        } else {
            // Non ancora tutti → aspetta questa generazione
            try{
                while (generation == arrivalGeneration) {
                    wait();
                }
            }catch(InterruptedException e){
                waiting--;
                throw e;
            }
        }
    }
}
