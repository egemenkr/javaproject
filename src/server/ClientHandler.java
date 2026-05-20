package server;

import common.Request;
import common.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Producer thread. Reads Request objects from one client socket and
 * pushes them (wrapped in a RequestEnvelope) into the shared bounded
 * buffer. Never processes requests itself.
 */
public class ClientHandler extends Thread {

    private final Socket socket;
    private final ChatServer server;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private volatile String username;
    private volatile boolean alive = true;

    public ClientHandler(Socket socket, ChatServer server) {
        super("ClientHandler-" + socket.getRemoteSocketAddress());
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());

            while (alive) {
                Request r;
                try {
                    r = (Request) in.readObject();
                } catch (IOException | ClassNotFoundException e) {
                    break;
                }
                if (r == null) break;

                if (r.getType() == Request.Type.LOGIN) {
                    this.username = r.getUsername();
                }

                server.produceRequest(new RequestEnvelope(r, this));

                if (r.getType() == Request.Type.LOGOUT) {
                    alive = false;
                    break;
                }
            }
        } catch (IOException e) {
            server.getGUI().appendLog("ClientHandler IO error: " + e.getMessage());
        } finally {
            // Generate a synthetic LOGOUT only if the user is still active
            // (i.e. socket dropped without a clean LOGOUT and not via KICK/STOP).
            if (username != null && server.getHandler(username) == this) {
                server.produceRequest(new RequestEnvelope(Request.logout(username), this));
            }
            close();
        }
    }

    public synchronized void send(Response r) {
        if (out == null) return;
        try {
            out.writeObject(r);
            out.flush();
            out.reset();
        } catch (IOException e) {
            // Socket likely closed; ignore.
        }
    }

    public void close() {
        alive = false;
        try { if (in != null) in.close(); } catch (IOException ignored) {}
        try { if (out != null) out.close(); } catch (IOException ignored) {}
        try { if (socket != null && !socket.isClosed()) socket.close(); } catch (IOException ignored) {}
    }

    public String getUsername() { return username; }
}
