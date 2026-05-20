package common;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Response implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type {
        LOGIN_OK,
        LOGIN_FAIL,
        CHAT,
        SYSTEM,
        USER_LIST,
        KICKED,
        SERVER_STOPPED
    }

    private final Type type;
    private final String sender;
    private final String content;
    private final List<String> userList;

    private Response(Type type, String sender, String content, List<String> userList) {
        this.type = type;
        this.sender = sender;
        this.content = content;
        this.userList = userList == null ? null : new ArrayList<>(userList);
    }

    public static Response loginOk() {
        return new Response(Type.LOGIN_OK, null, null, null);
    }

    public static Response loginFail(String reason) {
        return new Response(Type.LOGIN_FAIL, null, reason, null);
    }

    public static Response chat(String sender, String content) {
        return new Response(Type.CHAT, sender, content, null);
    }

    public static Response system(String content) {
        return new Response(Type.SYSTEM, null, content, null);
    }

    public static Response userList(List<String> users) {
        return new Response(Type.USER_LIST, null, null, users);
    }

    public static Response kicked(String reason) {
        return new Response(Type.KICKED, null, reason, null);
    }

    public static Response serverStopped() {
        return new Response(Type.SERVER_STOPPED, null, null, null);
    }

    public Type getType() { return type; }
    public String getSender() { return sender; }
    public String getContent() { return content; }
    public List<String> getUserList() { return userList; }
}
