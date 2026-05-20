package server;

import common.Request;
import common.Response;

/**
 * One worker per request. Decodes the request type and performs the
 * corresponding action (update shared state, broadcast, etc).
 */
public class Worker extends Thread {

    private final RequestEnvelope env;
    private final ChatServer server;

    public Worker(RequestEnvelope env, ChatServer server) {
        super("Worker-" + env.getRequest().getType());
        this.env = env;
        this.server = server;
    }

    @Override
    public void run() {
        Request r = env.getRequest();
        switch (r.getType()) {
            case LOGIN:   handleLogin(r);   break;
            case MESSAGE: handleMessage(r); break;
            case LOGOUT:  handleLogout(r);  break;
            case KICK:    handleKick(r);    break;
            case STOP:    handleStop();     break;
            default: break;
        }
    }

    private void handleLogin(Request r) {
        String username = r.getUsername();
        ClientHandler handler = env.getSource();
        if (handler == null) return;

        if (username == null || username.trim().isEmpty()) {
            handler.send(Response.loginFail("Username cannot be empty"));
            handler.close();
            return;
        }

        boolean added = server.addUser(username, handler);
        if (!added) {
            handler.send(Response.loginFail("Username already in use"));
            handler.close();
            return;
        }

        handler.send(Response.loginOk());
        server.broadcast(Response.system("User " + username + " has joined the chat"));
        server.broadcast(Response.userList(server.getUsernames()));

        server.getGUI().appendLog("LOGIN: " + username);
        server.getGUI().appendChat("[System] User " + username + " has joined the chat");
    }

    private void handleMessage(Request r) {
        String username = r.getUsername();
        if (username == null || server.getHandler(username) == null) return;
        server.broadcast(Response.chat(username, r.getContent()));
        server.getGUI().appendChat(username + ": " + r.getContent());
    }

    private void handleLogout(Request r) {
        String username = r.getUsername();
        if (username == null) return;

        ClientHandler handler = server.getHandler(username);
        if (handler == null) return;

        server.removeUser(username);
        handler.close();

        server.broadcast(Response.system("User " + username + " has left the chat"));
        server.broadcast(Response.userList(server.getUsernames()));

        server.getGUI().appendLog("LOGOUT: " + username);
        server.getGUI().appendChat("[System] User " + username + " has left the chat");
    }

    private void handleKick(Request r) {
        String target = r.getTargetUsername();
        if (target == null) return;

        ClientHandler handler = server.getHandler(target);
        if (handler == null) {
            server.getGUI().appendLog("KICK failed: " + target + " not found");
            return;
        }

        handler.send(Response.kicked("You were removed by the server"));
        server.removeUser(target);
        handler.close();

        server.broadcast(Response.system("User " + target + " was removed by the server"));
        server.broadcast(Response.userList(server.getUsernames()));

        server.getGUI().appendLog("KICK: " + target);
        server.getGUI().appendChat("[System] User " + target + " was removed by the server");
    }

    private void handleStop() {
        server.getGUI().appendLog("STOP requested");
        server.stop();
    }
}
