package common;

import java.io.Serializable;

public class Request implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type { LOGIN, MESSAGE, LOGOUT, KICK, STOP }

    private final Type type;
    private final String username;
    private final String content;
    private final String targetUsername;

    private Request(Type type, String username, String content, String targetUsername) {
        this.type = type;
        this.username = username;
        this.content = content;
        this.targetUsername = targetUsername;
    }

    public static Request login(String username) {
        return new Request(Type.LOGIN, username, null, null);
    }

    public static Request message(String username, String content) {
        return new Request(Type.MESSAGE, username, content, null);
    }

    public static Request logout(String username) {
        return new Request(Type.LOGOUT, username, null, null);
    }

    public static Request kick(String targetUsername) {
        return new Request(Type.KICK, "[ADMIN]", null, targetUsername);
    }

    public static Request stop() {
        return new Request(Type.STOP, "[ADMIN]", null, null);
    }

    public Type getType() { return type; }
    public String getUsername() { return username; }
    public String getContent() { return content; }
    public String getTargetUsername() { return targetUsername; }

    @Override
    public String toString() {
        return "Request{" + type + ", user=" + username +
               (content != null ? ", content=" + content : "") +
               (targetUsername != null ? ", target=" + targetUsername : "") + "}";
    }
}
