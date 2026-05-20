package client;

import common.Request;
import common.Response;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * Client-side networking. Owns the socket and the two object streams,
 * provides synchronous send for Requests and an asynchronous receiver
 * thread that pushes incoming Responses to a handler.
 */
public class ChatClient {

    private final Socket socket;
    private final ObjectOutputStream out;
    private final ObjectInputStream in;
    private final String username;

    private Thread receiverThread;
    private volatile boolean running = true;

    public ChatClient(String host, int port, String username) throws IOException {
        this.username = username;
        this.socket = new Socket(host, port);
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.out.flush();
        this.in = new ObjectInputStream(socket.getInputStream());
    }

    public void sendLogin() throws IOException {
        send(Request.login(username));
    }

    public void sendMessage(String content) throws IOException {
        send(Request.message(username, content));
    }

    public void sendLogout() {
        try { send(Request.logout(username)); } catch (IOException ignored) {}
    }

    private synchronized void send(Request r) throws IOException {
        out.writeObject(r);
        out.flush();
        out.reset();
    }

    public Response readResponse() throws IOException, ClassNotFoundException {
        return (Response) in.readObject();
    }

    public void startReceiver(Consumer<Response> onResponse, Runnable onDisconnect) {
        receiverThread = new Thread(() -> {
            try {
                while (running) {
                    Response r = readResponse();
                    if (r == null) break;
                    onResponse.accept(r);
                }
            } catch (Exception e) {
                // disconnected
            } finally {
                if (onDisconnect != null) onDisconnect.run();
            }
        }, "ClientReceiver-" + username);
        receiverThread.setDaemon(true);
        receiverThread.start();
    }

    public void close() {
        running = false;
        try { socket.close(); } catch (IOException ignored) {}
    }

    public String getUsername() { return username; }
}
