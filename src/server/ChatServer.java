package server;

import common.Request;
import common.Response;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Owns all shared server state: the bounded request buffer, the active
 * users map, and the ServerSocket. Provides synchronized accessors and
 * broadcast helpers used by Worker threads.
 */
public class ChatServer {

    private static final int BUFFER_CAPACITY = 100;

    private final int port;
    private final ServerGUI gui;
    private final BoundedBuffer<RequestEnvelope> requestBuffer = new BoundedBuffer<>(BUFFER_CAPACITY);
    private final Map<String, ClientHandler> activeClients = new LinkedHashMap<>();

    private ServerSocket serverSocket;
    private Thread acceptThread;
    private Dispatcher dispatcher;
    private volatile boolean running = false;

    public ChatServer(int port, ServerGUI gui) {
        this.port = port;
        this.gui = gui;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        dispatcher = new Dispatcher(this);
        dispatcher.start();
        acceptThread = new Thread(this::acceptLoop, "AcceptThread");
        acceptThread.start();
        gui.appendLog("Server started on port " + port);
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket, this);
                handler.start();
                gui.appendLog("Connection accepted: " + socket.getRemoteSocketAddress());
            } catch (IOException e) {
                if (running) {
                    gui.appendLog("Accept error: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Tears down the server: notifies clients, closes sockets, stops the
     * dispatcher. Called from the Worker that processes a STOP request.
     */
    public void stop() {
        if (!running) return;
        running = false;

        broadcast(Response.serverStopped());

        List<ClientHandler> snapshot;
        synchronized (activeClients) {
            snapshot = new ArrayList<>(activeClients.values());
            activeClients.clear();
        }
        for (ClientHandler h : snapshot) {
            h.close();
        }

        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            gui.appendLog("Stop error: " + e.getMessage());
        }

        if (dispatcher != null) {
            dispatcher.shutdown();
        }

        gui.updateUserList(getUsernames());
        gui.appendLog("Server stopped");
        gui.notifyServerStopped();
    }

    public boolean addUser(String username, ClientHandler handler) {
        synchronized (activeClients) {
            if (activeClients.containsKey(username)) return false;
            activeClients.put(username, handler);
        }
        gui.updateUserList(getUsernames());
        return true;
    }

    public void removeUser(String username) {
        synchronized (activeClients) {
            activeClients.remove(username);
        }
        gui.updateUserList(getUsernames());
    }

    public ClientHandler getHandler(String username) {
        synchronized (activeClients) {
            return activeClients.get(username);
        }
    }

    public List<String> getUsernames() {
        synchronized (activeClients) {
            return new ArrayList<>(activeClients.keySet());
        }
    }

    /**
     * Broadcast under a snapshot to avoid holding the activeClients lock
     * while writing to sockets. Each handler synchronizes its own send.
     */
    public synchronized void broadcast(Response r) {
        List<ClientHandler> snapshot;
        synchronized (activeClients) {
            snapshot = new ArrayList<>(activeClients.values());
        }
        for (ClientHandler h : snapshot) {
            h.send(r);
        }
    }

    /**
     * Single entry point for any producer (ClientHandler or admin GUI)
     * to push a request into the shared buffer.
     */
    public void produceRequest(RequestEnvelope env) {
        try {
            requestBuffer.put(env);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public BoundedBuffer<RequestEnvelope> getBuffer() { return requestBuffer; }
    public ServerGUI getGUI() { return gui; }
    public boolean isRunning() { return running; }
}
