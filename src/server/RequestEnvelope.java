package server;

import common.Request;

/**
 * Server-side wrapper around a Request that also tracks the originating
 * ClientHandler. The Worker needs the source handler when processing LOGIN
 * (to register the username -> handler mapping). Admin-originated requests
 * (KICK, STOP) carry a null source.
 */
public class RequestEnvelope {

    private final Request request;
    private final ClientHandler source;

    public RequestEnvelope(Request request, ClientHandler source) {
        this.request = request;
        this.source = source;
    }

    public Request getRequest() { return request; }
    public ClientHandler getSource() { return source; }
}
