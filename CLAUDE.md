# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Java Network Chat Room — SWE002 (Concurrent and Real-Time Programming in Java) midterm. Multi-user chat with Swing GUI for both server and client. No build tool (Maven/Gradle); uses `javac` directly. No test suite.

## Build & Run

From the project root (macOS / Linux):

```sh
./compile.sh        # or: javac -d out src/common/*.java src/server/*.java src/client/*.java
./run-server.sh     # or: java -cp out server.ServerMain
./run-client.sh     # or: java -cp out client.ClientMain  (run multiple times for multiple users)
```

Requires JDK 8+ on `PATH`. The README notes the original target machine had only JRE 1.8 — a JDK must be installed to compile.

## Architecture — what's non-obvious

This is a textbook **producer–consumer with a single shared bounded buffer**. The spec for the assignment explicitly **forbids per-client buffers** — preserve this invariant. All design choices flow from it:

- **One queue for everything.** `ChatServer.requestBuffer` (a `BoundedBuffer<RequestEnvelope>`, capacity 100) is the sole funnel for *all* incoming work. `ClientHandler` threads (one per socket) are the producers. **Admin GUI actions (`KICK`, `STOP`) are ALSO produced into this same buffer** via `ChatServer.produceRequest()` — they are not processed inline. Don't add side channels.
- **Worker-per-request.** The single `Dispatcher` thread takes envelopes off the buffer and spawns a **new `Worker` thread per request** to do the actual work (route by request type, mutate state, broadcast). This isolates long broadcast loops from the dispatcher. Don't replace this with a thread pool or inline execution without checking against the spec.
- **Monitor-based BoundedBuffer.** `synchronized` + `wait()` / `notifyAll()` only — no `java.util.concurrent` queues. This is intentional pedagogy; do not "modernize" it to `ArrayBlockingQueue` or `ReentrantLock`.
- **Synthetic LOGOUT on disconnect.** If a socket dies without a `LOGOUT`, `ClientHandler.run()`'s `finally` block produces a `LOGOUT` envelope into the buffer so user-list and notifications stay consistent. Any new disconnect path must do the same.
- **`out.reset()` after every send.** `ObjectOutputStream` caches references; without `reset()` mutated objects appear stale on the receiver and memory grows unbounded. Both sides rely on this.
- **Username uniqueness is atomic** inside `ChatServer.addUser()` under the `activeClients` monitor — don't split the check and insert.
- **Broadcast lock discipline.** `broadcast()` takes a snapshot of handlers under the `activeClients` lock, then releases it before writing to sockets. Each `ClientHandler.send()` is itself `synchronized` on the handler instance. Preserve the snapshot pattern; holding `activeClients` across socket writes will deadlock.
- **GUI thread safety.** Every Swing mutation (server and client) goes through `SwingUtilities.invokeLater`. The receiver thread on the client and worker threads on the server must never touch components directly.

## Threads at a glance

Server: 1 accept thread, 1 ClientHandler per client (producer), 1 Dispatcher (consumer), 1 Worker per request, EDT.
Client: main + EDT, 1 receiver thread reading `ObjectInputStream` and dispatching to `ChatFrame.handleResponse` via `invokeLater`.

## Protocol

`Request` and `Response` (in `src/common/`) are `Serializable` and exchanged via `ObjectOutputStream`/`ObjectInputStream`. Types are enums on each class. When adding a new message type, update both the enum and the corresponding `switch` in `Worker` (server) or `ChatFrame.handleResponse` (client).

## Docs

`docs/server-flow.png` and `docs/client-flow.png` — ASCII equivalents are inline in `README.md` §6.
