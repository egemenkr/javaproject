# Java Network Chat Room — SWE002 Midterm Project

**Course:** SWE002 — Concurrent and Real-Time Programming in Java
**Instructor:** Asst. Prof. Muhammed Davud

| Field          | Value                                         |
| -------------- | --------------------------------------------- |
| Student Name   | Egemen Kır                                    |
| Student ID     | 210901020                                     |
| Submission     | Java Network Chat Room (Client–Server)        |

---

## 1. Overview

A multi-user network chat room implemented in Java using:

- **Java Socket Programming** (`ServerSocket` / `Socket`, object streams)
- **Multithreading** (accept thread, client handler threads, dispatcher, worker threads, GUI EDT)
- **Producer–Consumer Pattern** with a single shared **bounded buffer**
- **Thread Synchronization** (`synchronized`, `wait()`, `notifyAll()`)
- **Java Swing GUI** for both server and client (no console UI)

---

## 2. How to Run

### Requirements
- **JDK 8 or higher** (the `javac` compiler must be on `PATH`).
  > Install a JDK (e.g. Adoptium Temurin 8/11/17) before compiling. On macOS the easiest way is `brew install --cask temurin` (or `brew install openjdk`).
- Helper scripts (`.sh`) are provided for macOS/Linux.

### Build

From the project root:
```sh
./compile.sh
```

Compiles all sources under `src/` into `out/`.

### Start the server

```sh
./run-server.sh
```

1. Enter a port (default `5000`).
2. Click **Start Server**.

### Start one or more clients

```sh
./run-client.sh
```

1. Enter `Server IP` (e.g. `127.0.0.1` for localhost), `Port`, and a unique `Username`.
2. Click **Login**. The chat window opens on success.

Run the client script multiple times to simulate several users.

### Manual commands (no scripts)

```sh
javac -d out src/common/*.java src/server/*.java src/client/*.java
java  -cp out server.ServerMain
java  -cp out client.ClientMain
```

---

## 3. Project Structure

```
project-root/
├── src/
│   ├── common/
│   │   ├── Request.java        # Client -> server message (Serializable)
│   │   └── Response.java       # Server -> client message (Serializable)
│   ├── server/
│   │   ├── ServerMain.java     # Entry point
│   │   ├── ServerGUI.java      # Swing GUI (port/start/stop/kick/log/users/chat)
│   │   ├── ChatServer.java     # Owns shared state (buffer, active users, socket)
│   │   ├── BoundedBuffer.java  # Monitor-based bounded buffer (synchronized + wait/notifyAll)
│   │   ├── RequestEnvelope.java# Wraps Request + originating ClientHandler
│   │   ├── ClientHandler.java  # PRODUCER thread (one per client)
│   │   ├── Dispatcher.java     # CONSUMER thread (singleton)
│   │   └── Worker.java         # Created per request to perform the action
│   └── client/
│       ├── ClientMain.java     # Entry point
│       ├── LoginFrame.java     # Login screen (IP, Port, Username)
│       ├── ChatFrame.java      # Chat screen (users, chat area, input, send/exit)
│       └── ChatClient.java     # Socket + receiver thread
├── compile.sh                  # Builds into out/
├── run-server.sh               # Runs server.ServerMain
├── run-client.sh               # Runs client.ClientMain
└── README.md                   # This file
```

---

## 4. Concurrency Architecture

### 4.1 Threads on the Server

| Thread                | Count          | Role                                                                  |
| --------------------- | -------------- | --------------------------------------------------------------------- |
| Accept Thread         | 1              | Calls `ServerSocket.accept()` in a loop; spawns ClientHandler threads |
| ClientHandler Thread  | 1 per client   | **Producer**: reads Requests from socket, pushes envelopes to buffer  |
| Dispatcher Thread     | 1              | **Consumer**: takes envelopes, spawns one Worker per request          |
| Worker Thread         | 1 per request  | Decodes the request type and performs the action                      |
| Swing EDT             | 1              | All GUI updates go through `SwingUtilities.invokeLater`               |

### 4.2 The Shared Bounded Buffer

A single `BoundedBuffer<RequestEnvelope>` (capacity = 100) is the only queue for incoming requests. It uses:

```java
synchronized put(item)  -> while (full)  wait();   queue.add(item);  notifyAll();
synchronized take()     -> while (empty) wait();   T it = poll();    notifyAll(); return it;
```

All producers (client handlers AND the admin GUI for `KICK`/`STOP`) push into this single buffer. Per the spec, **per-client buffers are forbidden**.

### 4.3 Synchronized Shared Resources

| Shared resource          | Protection                                       |
| ------------------------ | ------------------------------------------------ |
| Bounded buffer (queue)   | `synchronized` + `wait()` / `notifyAll()`        |
| Active users map         | `synchronized (activeClients)` blocks            |
| Per-handler socket send  | `synchronized` on the `ClientHandler` instance   |
| Broadcast operation      | `synchronized` on `ChatServer`                   |
| GUI state                | Marshalled to EDT via `SwingUtilities.invokeLater` |

---

## 5. Request / Response Protocol

Both messages are `Serializable` and exchanged via `ObjectOutputStream` / `ObjectInputStream`.

**Request** (client → server, also produced internally for KICK/STOP):
- `LOGIN(username)`
- `MESSAGE(username, content)`
- `LOGOUT(username)`
- `KICK(targetUsername)` — produced by the admin GUI
- `STOP()` — produced by the admin GUI

**Response** (server → client):
- `LOGIN_OK`
- `LOGIN_FAIL(reason)`
- `CHAT(sender, content)`
- `SYSTEM(text)` — joined / left / kicked notifications
- `USER_LIST(users)`
- `KICKED(reason)`
- `SERVER_STOPPED`

---

## 6. Flowcharts

Visual diagrams are in `docs/`. ASCII versions follow below.

| File | Description |
| ---- | ----------- |
| `docs/server-flow.png`  | Server Producer–Consumer architecture |
| `docs/client-flow.png`  | Client architecture + login state flow |

![Server Architecture](docs/server-flow.png)

![Client Architecture and Login Flow](docs/client-flow.png)

### 6.1 Server-side request flow (Producer–Consumer)

```
+-------------------+     Request      +----------------------+
|  Client Socket A  | ---------------> |  ClientHandler A     |  (PRODUCER)
+-------------------+                  +----------+-----------+
                                                  | put(envelope)
+-------------------+     Request      +----------v-----------+
|  Client Socket B  | ---------------> |  ClientHandler B     | -+
+-------------------+                  +----------------------+  |
                                                                 | put(envelope)
+-------------------+   KICK / STOP    +----------------------+  |
|   Admin (GUI)     | ---------------> |   produceRequest()   | -+
+-------------------+                  +----------+-----------+
                                                  v
                                       +--------------------------+
                                       |   Shared BoundedBuffer   |
                                       |  (capacity = 100, FIFO)  |
                                       +-------------+------------+
                                                     | take()
                                                     v
                                       +--------------------------+
                                       |   Dispatcher (CONSUMER)  |
                                       +-------------+------------+
                                                     | new Worker(env)
                                                     v
                                       +--------------------------+
                                       |   Worker (per request)   |
                                       |  decode -> route ->      |
                                       |  update state +          |
                                       |  broadcast Response      |
                                       +-------------+------------+
                                                     | broadcast()
                              +----------------------+----------------------+
                              v                      v                      v
                     +----------------+    +----------------+      +----------------+
                     |   Client A     |    |   Client B     | ...  |   Client N     |
                     +----------------+    +----------------+      +----------------+
```

### 6.2 Client architecture

```
+----------------+    Request    +-----------------+   Request  +-------------+
|  ChatFrame     | ------------> |   ChatClient    | ---------> |   Server    |
|  (Swing EDT)   |               |  (synchronized  |            |             |
|                | <------------ |    send/read)   | <--------- |             |
+----------------+   Response    +--------+--------+  Response  +-------------+
        ^                                 |
        |                  start receiver thread
        |                                 v
        |                 +---------------+---------------+
        +-----------------|  Receiver Thread (loops on    |
       handleResponse via |  in.readObject(), pushes to   |
       SwingUtilities      |  ChatFrame::handleResponse)   |
                          +-------------------------------+
```

### 6.3 Login state flow

```
LoginFrame --> ChatClient.connect() --> sendLogin()
              |
              v
   readResponse()
        |
   +----+-----+
   v          v
LOGIN_OK   LOGIN_FAIL
   |          |
   v          v
ChatFrame   show error,
opens       re-enable Login button
```

---

## 7. Implementation Notes

- **Worker per request:** per the spec, each removed envelope creates a new `Worker` thread. This isolates long actions (broadcast loops) from the dispatcher.
- **Admin actions go through the buffer:** `KICK` and `STOP` are produced by the GUI into the same shared buffer — they are not processed inline. This satisfies the requirement that the buffer is the single funnel.
- **Synthetic LOGOUT on disconnect:** if a client socket dies without sending `LOGOUT`, the `ClientHandler.run()` `finally` block produces a `LOGOUT` envelope so the active users list and notifications stay consistent.
- **`out.reset()` after every send:** prevents `ObjectOutputStream` from caching stale references to mutated objects (and keeps memory bounded for long sessions).
- **GUI thread safety:** every GUI mutation in both apps is wrapped in `SwingUtilities.invokeLater`.
- **Username uniqueness:** enforced atomically inside `ChatServer.addUser()` under the `activeClients` monitor.
- **Server stop:** the `STOP` Worker broadcasts `SERVER_STOPPED`, closes every client socket, closes the `ServerSocket`, interrupts the dispatcher, and re-enables the Start button via a GUI callback.

---

## 8. Sanity Test Plan

1. Start the server on port `5000`.
2. Launch three clients (`Alice`, `Bob`, `Carol`) connecting to `127.0.0.1:5000`.
3. Verify each client sees the others in **Active Users** and "User X has joined" appears in chat.
4. Send messages from each — they appear in real time on every client and in the server's chat area.
5. Click **Exit** on `Bob`: the system message and updated user list propagate.
6. Select `Alice` on the server, click **Kick Selected User**: Alice's window shows a kick dialog and exits; remaining clients see the system message.
7. Click **Stop Server**: all remaining clients show "The server has stopped" and exit.
