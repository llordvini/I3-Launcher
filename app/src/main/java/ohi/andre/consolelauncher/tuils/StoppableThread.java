package ohi.andre.consolelauncher.tuils;

/**
 * Created by francescoandreuzzi on 27/04/2017.
 */

public class StoppableThread extends Thread {

    private volatile boolean stopped = false;
    public StoppableThread() {
        // vale so para esta thread: um erro em segundo plano e registrado e nao fecha o launcher
        setUncaughtExceptionHandler((t, e) -> {
            Tuils.log(e);
            Tuils.toFile(e);
        });
    }

    @Override
    public void interrupt() {
        super.interrupt();

        synchronized (this) {
            stopped = true;
        }
    }

    @Override
    public boolean isInterrupted() {
        boolean b;
        synchronized (this) {
            b = stopped;
        }
        return b || super.isInterrupted();
    }
}
