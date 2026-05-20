package server;

/**
 * Single consumer thread. Continuously takes a request from the shared
 * bounded buffer and spawns a fresh Worker thread to process it.
 */
public class Dispatcher extends Thread {

    private final ChatServer server;
    private volatile boolean running = true;

    public Dispatcher(ChatServer server) {
        super("Dispatcher");
        this.server = server;
    }

    @Override
    public void run() {
        while (running) {
            try {
                RequestEnvelope env = server.getBuffer().take();
                Worker worker = new Worker(env, server);
                worker.start();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public void shutdown() {
        running = false;
        this.interrupt();
    }
}
