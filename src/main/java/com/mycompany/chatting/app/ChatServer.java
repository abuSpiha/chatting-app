package com.mycompany.chatting.app;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.net.InetSocketAddress;

/**
 * ChatServer - A headless WebSocket server that relays messages between
 * clients.
 * 
 * This server has no user interface - it simply:
 * 1. Accepts client connections
 * 2. Broadcasts received messages to all connected clients
 * 3. Logs events to the console
 */
public class ChatServer extends WebSocketServer {

    private static final int DEFAULT_PORT = 8887;

    public ChatServer(int port) {
        super(new InetSocketAddress(port));
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        String address = conn.getRemoteSocketAddress().toString();
        System.out.println("[+] New connection: " + address);
        System.out.println("    Total clients: " + getConnections().size());

        // Welcome the new client
        conn.send("Welcome to the chat!");

        // Broadcast updated user count to all clients
        broadcastUserCount();
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        String address = conn.getRemoteSocketAddress().toString();
        System.out.println("[-] Disconnected: " + address);
        System.out.println("    Total clients: " + getConnections().size());

        // Broadcast updated user count to all clients
        broadcastUserCount();
    }

    /**
     * Broadcasts the current user count to all connected clients.
     * Uses a special prefix so clients can identify this as a system message.
     */
    private void broadcastUserCount() {
        broadcast("__USERCOUNT__" + getConnections().size());
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        // Broadcast the message to all connected clients
        broadcast(message);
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
        System.out.println("  Waiting for connections...");
        System.out.println("========================================");

        setConnectionLostTimeout(30);
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;

        // Allow port override via command line argument
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port. Using default: " + DEFAULT_PORT);
            }
        }

        ChatServer server = new ChatServer(port);
        server.start();
    }
}
