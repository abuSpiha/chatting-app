# 💬 Java WebSocket Chat Application

A real-time LAN chat application built with **Java Swing** and **WebSocket protocol**, featuring password authentication, colored messages, and live user count display.

---

## 📋 Project Overview

This desktop chat application enables multiple devices on the same local network to exchange text messages in real-time. It demonstrates core network programming concepts including WebSocket communication, GUI thread safety, and client-server architecture.

**Key Use Cases:**

- Learning WebSocket protocol implementation
- Understanding client-server architecture patterns
- Exploring Java Swing with thread-safe updates
- Building secure real-time communication systems

---

## ✨ Features

- **Real-time Messaging** — Instant message delivery via WebSocket
- **Password Protection** — Server requires authentication before joining
- **Password Retry** — Unlimited attempts if password is incorrect
- **Multi-client Support** — Unlimited simultaneous connections
- **Live User Count** — See how many users are connected
- **Timestamps** — Each message shows send time (HH:mm)
- **Colored Messages** — Time (gray), name (blue), message (white)
- **Modern Dark UI** — Sleek dark theme interface
- **Cross-platform** — Runs on any system with Java 17+

---

## 🏗️ Architecture

```mermaid
graph TB
    subgraph Server["🖥️ ChatServer (Headless)"]
        WS[WebSocketServer:8887]
        AUTH[Auth Manager]
        BC[Broadcast]
    end

    subgraph Clients["📱 Clients"]
        C1[Client A]
        C2[Client B]
        C3[Client C]
    end

    C1 <-->|WebSocket| WS
    C2 <-->|WebSocket| WS
    C3 <-->|WebSocket| WS

    WS --> AUTH
    AUTH -->|Authenticated| BC
    BC -->|Messages| C1
    BC -->|Messages| C2
    BC -->|Messages| C3
```

### Authentication Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant S as Server

    C->>S: Connect (WebSocket)
    S->>C: __AUTH_REQUIRED__
    C->>S: __AUTH__password

    alt Correct Password
        S->>C: __AUTH_SUCCESS__
        Note over C: Show GUI
        S->>C: __USERCOUNT__N
    else Wrong Password
        S->>C: __AUTH_FAILED__
        Note over C: Prompt retry
        C->>S: __AUTH__newpassword
    end
```

---

## 🛠️ Technology Stack

| Technology     | Version | Purpose                  |
| -------------- | ------- | ------------------------ |
| Java           | 17+     | Core language            |
| Java Swing     | -       | GUI framework            |
| Java-WebSocket | 1.5.4   | WebSocket implementation |
| Maven          | 3.6+    | Build & dependencies     |

### Maven Dependency

```xml
<dependency>
    <groupId>org.java-websocket</groupId>
    <artifactId>Java-WebSocket</artifactId>
    <version>1.5.4</version>
</dependency>
```

---

## 📦 Prerequisites

- **JDK 17+** — `java --version`
- **Maven 3.6+** — `mvn --version`
- **Network** — Devices on same LAN

---

## 🚀 Installation & Setup

### 1. Build

```bash
cd chatting-app
mvn clean compile
```

### 2. Run Server

```bash
mvn exec:java -Dexec.mainClass="com.mycompany.chatting.app.ChatServer"
```

Enter a password when prompted (or leave empty for no auth).

### 3. Run Client

```bash
mvn exec:java -Dexec.mainClass="com.mycompany.chatting.app.ChatClient"
```

Enter: name → server IP → port (8887) → password

---

## ⚙️ How It Works

### WebSocket Handshake

```mermaid
sequenceDiagram
    Client->>Server: HTTP GET (Upgrade: websocket)
    Server->>Client: HTTP 101 Switching Protocols
    Note over Client,Server: Full-duplex connection established
```

The handshake upgrades HTTP to WebSocket using headers:

- `Sec-WebSocket-Key` — Random base64 for auth
- `Sec-WebSocket-Version: 13` — Protocol version

### Message Flow

1. Client sends: `[HH:mm] [Name]: message`
2. Server receives via `onMessage()`
3. Server calls `broadcastToAuthenticated()`
4. All clients receive and display

### Thread Safety

Swing is NOT thread-safe. WebSocket callbacks run on I/O threads:

```java
private void appendMessage(String message) {
    SwingUtilities.invokeLater(() -> {
        // Safe GUI update on Event Dispatch Thread
        chatDoc.insertString(...);
    });
}
```

### User Count Sync

```java
// Server broadcasts on connect/disconnect
broadcastToAuthenticated("__USERCOUNT__" + authenticatedClients.size());

// Client parses and updates status
if (message.startsWith("__USERCOUNT__"))
    updateStatus("Online • " + count + " users");
```

---

## 📁 Project Structure

```
chatting-app/
├── pom.xml                     # Maven config + dependencies
└── src/main/java/com/mycompany/chatting/app/
    ├── ChatServer.java         # Headless WebSocket server
    └── ChatClient.java         # Swing GUI client
```

| Class        | Lines | Description                                |
| ------------ | ----- | ------------------------------------------ |
| `ChatServer` | ~106  | Handles auth, message relay, user tracking |
| `ChatClient` | ~264  | GUI, messaging, styled text display        |

---

## 🔍 Code Walkthrough

### ChatServer — Key Methods

| Method                       | Purpose                                     |
| ---------------------------- | ------------------------------------------- |
| `onOpen()`                   | Send `__AUTH_REQUIRED__` to new connections |
| `handleAuth()`               | Validate password, add to authenticated set |
| `onMessage()`                | Route auth vs chat messages                 |
| `broadcastToAuthenticated()` | Send to all verified clients                |

### ChatClient — Key Methods

| Method              | Purpose                               |
| ------------------- | ------------------------------------- |
| `initializeGUI()`   | Create window after auth success      |
| `sendChatMessage()` | Format with time/name, send to server |
| `appendMessage()`   | Parse and display with colored styles |
| `onMessage()`       | Handle auth flow + chat messages      |

### Message Parsing

```java
// Pattern: [HH:mm] [Name]: message
Pattern MSG_PATTERN = Pattern.compile("^\\[(\\d{2}:\\d{2})\\] \\[([^\\]]+)\\]: (.*)$");

Matcher m = MSG_PATTERN.matcher(message);
if (m.matches()) {
    String time = m.group(1);    // "14:30"
    String name = m.group(2);    // "Alice"
    String content = m.group(3); // "Hello!"
}
```

---

## 🌐 Network Configuration

### Find Your IP

**macOS/Linux:**

```bash
ifconfig | grep "inet " | grep -v 127.0.0.1
```

**Windows:**

```cmd
ipconfig | findstr IPv4
```

### Firewall

Allow port 8887:

```bash
# macOS: System Preferences → Security → Firewall
# Linux
sudo ufw allow 8887/tcp
# Windows
netsh advfirewall firewall add rule name="Chat" dir=in action=allow protocol=tcp localport=8887
```

---

## 🔮 Future Improvements

- [ ] Private messaging between users
- [ ] Multiple chat rooms/channels
- [ ] Message history persistence
- [ ] File/image sharing
- [ ] TLS encryption (wss://)
- [ ] User authentication with accounts
- [ ] Typing indicators
- [ ] Read receipts
- [ ] Desktop notifications
- [ ] Emoji picker

---

## 📄 License

Open-source for educational purposes.

---

**Happy Chatting! 💬**
