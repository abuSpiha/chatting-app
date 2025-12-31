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
    private String serverPassword;
    private Set<WebSocket> authenticatedClients = new HashSet<>();

    public ChatServer(int port, String password) {
        super(new InetSocketAddress(port));
        this.serverPassword = password;
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        String address = conn.getRemoteSocketAddress().toString();
        System.out.println("[+] New connection: " + address + " (awaiting authentication)");

        // Request password from client
        conn.send("__AUTH_REQUIRED__");
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        String address = conn.getRemoteSocketAddress().toString();
        authenticatedClients.remove(conn);
        System.out.println("[-] Disconnected: " + address);
        System.out.println("    Authenticated clients: " + authenticatedClients.size());

        broadcastUserCount();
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
    public void onMessage(WebSocket conn, String message) {
        // Check if this is a password attempt
        if (message.startsWith("__AUTH__")) {
            String password = message.substring("__AUTH__".length());
            if (password.equals(serverPassword)) {
                authenticatedClients.add(conn);
                conn.send("__AUTH_SUCCESS__");
                conn.send("Welcome to the chat!");
                System.out.println("[✓] Client authenticated: " + conn.getRemoteSocketAddress());
                System.out.println("    Authenticated clients: " + authenticatedClients.size());
                broadcastUserCount();
            } else {
                conn.send("__AUTH_FAILED__");
                System.out.println("[✗] Authentication failed (wrong password): " + conn.getRemoteSocketAddress());
                // Don't close - allow retry
            }
            return;
        }

        // Only process messages from authenticated clients
        if (!authenticatedClients.contains(conn)) {
            conn.send("__AUTH_REQUIRED__");
            return;
        }

        // Broadcast to all authenticated clients
        broadcastToAuthenticated(message);
        System.out.println("[MSG] " + message);
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        System.err.println("[ERROR] " + ex.getMessage());
    }

    @Override
    public void onStart() {
        System.out.println("========================================");
        System.out.println("  Chat Server Started");
        System.out.println("  Port: " + getPort());
        System.out.println("  Password: " + (serverPassword.isEmpty() ? "(none)" : "****"));
        System.out.println("  Waiting for connections...");
        System.out.println("========================================");
        setConnectionLostTimeout(30);
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // Get port
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port. Using default: " + DEFAULT_PORT);
            }
        }

        // Get password
        System.out.print("Enter server password (or press Enter for no password): ");
        String password = scanner.nextLine().trim();

        ChatServer server = new ChatServer(port, password);
        server.start();
    }
}
