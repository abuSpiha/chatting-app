package com.mycompany.chatting.app;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.net.InetSocketAddress;
import java.util.HashSet;
import java.util.Scanner;
import java.util.Set;

/**
 * ChatServer - A headless WebSocket server with password protection.
 */
public class ChatServer extends WebSocketServer {

    private static final int DEFAULT_PORT = 8887;
    private final String serverPassword;
    private final Set<WebSocket> authenticatedClients = new HashSet<>();

    public ChatServer(int port, String password) {
        super(new InetSocketAddress(port));
        this.serverPassword = password;
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("[+] New connection: " + conn.getRemoteSocketAddress() + " (awaiting auth)");
        conn.send("__AUTH_REQUIRED__");
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        authenticatedClients.remove(conn);
        System.out.println("[-] Disconnected: " + conn.getRemoteSocketAddress());
        System.out.println("    Authenticated: " + authenticatedClients.size());
        broadcastUserCount();
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        // Handle authentication
        if (message.startsWith("__AUTH__")) {
            handleAuth(conn, message.substring(8));
            return;
        }

        // Only authenticated clients can send messages
        if (!authenticatedClients.contains(conn)) {
            conn.send("__AUTH_REQUIRED__");
            return;
        }

        broadcastToAuthenticated(message);
        System.out.println("[MSG] " + message);
    }

    private void handleAuth(WebSocket conn, String password) {
        if (password.equals(serverPassword)) {
            authenticatedClients.add(conn);
            conn.send("__AUTH_SUCCESS__");
            conn.send("Welcome to the chat!");
            System.out.println("[✓] Authenticated: " + conn.getRemoteSocketAddress());
            broadcastUserCount();
        } else {
            conn.send("__AUTH_FAILED__");
            System.out.println("[✗] Wrong password: " + conn.getRemoteSocketAddress());
        }
    }

    private void broadcastUserCount() {
        broadcastToAuthenticated("__USERCOUNT__" + authenticatedClients.size());
    }

    private void broadcastToAuthenticated(String message) {
        for (WebSocket client : authenticatedClients) {
            client.send(message);
        }
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        System.err.println("[ERROR] " + ex.getMessage());
    }

    @Override
    public void onStart() {
        System.out.println("========================================");
        System.out.println("  Chat Server Started on port " + getPort());
        System.out.println("  Password: " + (serverPassword.isEmpty() ? "(none)" : "****"));
        System.out.println("========================================");
        setConnectionLostTimeout(30);
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port. Using default: " + DEFAULT_PORT);
            }
        }

        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Enter server password (or Enter for none): ");
            String password = scanner.nextLine().trim();
            new ChatServer(port, password).start();
        }
    }
}
