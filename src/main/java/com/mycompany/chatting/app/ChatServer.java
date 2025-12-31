package com.mycompany.chatting.app;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import javax.swing.*;
import java.awt.*;
import java.net.InetSocketAddress;

/**
 * ChatServer - A WebSocket server with a Swing GUI for real-time chat.
 * 
 * This class demonstrates how to:
 * 1. Create a WebSocket server using the Java-WebSocket library
 * 2. Handle the WebSocket handshake and connection lifecycle
 * 3. Broadcast messages to all connected clients
 * 4. Integrate with Java Swing for a graphical interface
 * 
 * WebSocket Protocol Overview:
 * - WebSocket provides full-duplex communication over a single TCP connection
 * - The handshake starts with an HTTP upgrade request from client to server
 * - Once established, both parties can send messages at any time
 * - Messages are framed with opcodes (text, binary, ping, pong, close)
 */
public class ChatServer extends WebSocketServer {

    // ==================== GUI Components ====================
    private JFrame frame; // Main application window
    private JTextArea chatArea; // Displays chat history (read-only)
    private JTextField messageField; // Input field for typing messages
    private JButton sendButton; // Button to send messages

    // ==================== User Identity ====================
    private String serverName; // Display name for the server operator

    // ==================== Server Configuration ====================
    private static final int DEFAULT_PORT = 8887; // Default WebSocket port

    /**
     * Constructor - Initializes the WebSocket server on the specified port.
     * 
     * The WebSocket handshake process:
     * 1. Client sends HTTP GET request with "Upgrade: websocket" header
     * 2. Server responds with HTTP 101 "Switching Protocols"
     * 3. Both sides switch from HTTP to WebSocket protocol
     * 4. Connection is now persistent and bidirectional
     * 
     * @param port       The port number to listen on
     * @param serverName The display name for the server operator
     */
    public ChatServer(int port, String serverName) {
        // InetSocketAddress binds the server to all available network interfaces
        super(new InetSocketAddress(port));

        // Store the server operator's display name
        this.serverName = serverName;

        // Initialize the GUI components
        initializeGUI(port);
    }

    /**
     * Sets up the Swing GUI for the chat server.
     * 
     * @param port The port number being used (displayed in the title)
     */
    private void initializeGUI(int port) {
        // Create the main application window
        frame = new JFrame("Chat Server - Port " + port);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(500, 400);
        frame.setLayout(new BorderLayout(10, 10));

        // ===== Chat History Area (Center) =====
        // JTextArea wrapped in JScrollPane for scrollable chat history
        chatArea = new JTextArea();
        chatArea.setEditable(false); // Read-only: users can't edit chat history
        chatArea.setLineWrap(true); // Wrap long lines
        chatArea.setWrapStyleWord(true); // Wrap at word boundaries
        chatArea.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Chat History"));
        frame.add(scrollPane, BorderLayout.CENTER);

        // ===== Message Input Panel (Bottom) =====
        JPanel inputPanel = new JPanel(new BorderLayout(5, 5));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));

        // Text field for typing messages
        messageField = new JTextField();
        messageField.setFont(new Font("SansSerif", Font.PLAIN, 14));

        // Send button
        sendButton = new JButton("Send");
        sendButton.setPreferredSize(new Dimension(80, 30));

        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        frame.add(inputPanel, BorderLayout.SOUTH);

        // ===== Event Listeners =====
        // Send message when button is clicked
        sendButton.addActionListener(e -> sendMessageToAll());

        // Send message when Enter key is pressed in the text field
        messageField.addActionListener(e -> sendMessageToAll());

        // Center the window on screen and make it visible
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /**
     * Sends the server's message to all connected clients.
     * This is called when the server operator types a message.
     */
    private void sendMessageToAll() {
        String message = messageField.getText().trim();

        if (!message.isEmpty()) {
            // Prefix the message with the server operator's name
            String serverMessage = "[" + serverName + " (Server)]: " + message;

            // Broadcast to all connected WebSocket clients
            // The broadcast() method is provided by WebSocketServer
            broadcast(serverMessage);

            // Also display the message in the server's own chat area
            appendMessage(serverMessage);

            // Clear the input field for the next message
            messageField.setText("");
        }
    }

    /**
     * Appends a message to the chat area in a thread-safe manner.
     * 
     * IMPORTANT: Swing is NOT thread-safe!
     * - WebSocket callbacks run on the server's worker threads
     * - GUI updates must happen on the Event Dispatch Thread (EDT)
     * - SwingUtilities.invokeLater() queues the update on the EDT
     * 
     * @param message The message to append to the chat history
     */
    private void appendMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(message + "\n");
            // Auto-scroll to the bottom to show the latest message
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    // ==================== WebSocket Event Handlers ====================

    /**
     * Called when a new client successfully completes the WebSocket handshake.
     * 
     * The handshake parameter contains:
     * - HTTP headers from the client's upgrade request
     * - Resource descriptor (the path in the WebSocket URL)
     * 
     * @param conn      The WebSocket connection for the new client
     * @param handshake Contains the handshake data from the client
     */
    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        // Get client's address for logging
        String clientAddress = conn.getRemoteSocketAddress().toString();

        appendMessage(">>> Client connected: " + clientAddress);

        // Send a welcome message to the newly connected client
        conn.send("Welcome to the chat server!");

        // Notify all other clients about the new connection
        broadcast(">>> New user joined: " + clientAddress);
    }

    /**
     * Called when a client disconnects from the server.
     * 
     * Disconnection can happen due to:
     * - Client closing the connection gracefully
     * - Network issues
     * - Server closing the connection
     * 
     * @param conn   The WebSocket connection that was closed
     * @param code   The closing code (1000 = normal closure)
     * @param reason A human-readable reason for closing
     * @param remote True if the client initiated the close
     */
    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        String clientAddress = conn.getRemoteSocketAddress().toString();

        appendMessage("<<< Client disconnected: " + clientAddress +
                " (Code: " + code + ", Reason: " + reason + ")");

        // Notify remaining clients about the disconnection
        broadcast("<<< User left: " + clientAddress);
    }

    /**
     * Called when a text message is received from a client.
     * 
     * WebSocket messages can be:
     * - Text frames (UTF-8 encoded strings) - handled here
     * - Binary frames (raw bytes) - handled by onMessage(WebSocket, ByteBuffer)
     * 
     * @param conn    The WebSocket connection that sent the message
     * @param message The text message content
     */
    @Override
    public void onMessage(WebSocket conn, String message) {
        // Get the sender's address for identification
        String senderAddress = conn.getRemoteSocketAddress().toString();

        // Format the message with sender identification
        String formattedMessage = "[" + senderAddress + "]: " + message;

        // Display the message on the server's GUI
        appendMessage(formattedMessage);

        // Broadcast the message to ALL connected clients (including sender)
        // This ensures everyone sees the same chat history
        broadcast(formattedMessage);
    }

    /**
     * Called when an error occurs on a WebSocket connection.
     * 
     * Common errors include:
     * - Connection refused
     * - Protocol violations
     * - I/O exceptions
     * 
     * @param conn The WebSocket connection where the error occurred (may be null)
     * @param ex   The exception that was thrown
     */
    @Override
    public void onError(WebSocket conn, Exception ex) {
        String errorSource = (conn != null) ? conn.getRemoteSocketAddress().toString() : "Server";

        appendMessage("!!! Error from " + errorSource + ": " + ex.getMessage());

        // Print stack trace for debugging
        ex.printStackTrace();
    }

    /**
     * Called when the WebSocket server starts successfully.
     * This indicates the server is ready to accept connections.
     */
    @Override
    public void onStart() {
        appendMessage("=== Chat Server started successfully! ===");
        appendMessage("=== Waiting for clients to connect... ===");
        appendMessage("=== Share your IP address with clients ===");

        // Set connection lost timeout (how long to wait before closing dead
        // connections)
        setConnectionLostTimeout(30); // 30 seconds
    }

    // ==================== Main Entry Point ====================

    /**
     * Main method - Entry point for the chat server application.
     * 
     * @param args Command line arguments (not used)
     */
    public static void main(String[] args) {
        // Ensure GUI creation happens on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            // Prompt for server operator's display name
            String serverName = JOptionPane.showInputDialog(
                    null,
                    "Enter your display name:",
                    "Server Setup",
                    JOptionPane.QUESTION_MESSAGE);

            // Use default name if cancelled or empty
            if (serverName == null || serverName.trim().isEmpty()) {
                serverName = "Server Admin";
            }

            // Create and start the WebSocket server with the operator's name
            ChatServer server = new ChatServer(DEFAULT_PORT, serverName.trim());

            // start() begins listening for incoming connections
            // This runs in a separate thread, so the GUI remains responsive
            server.start();

            System.out.println("Chat server started on port " + DEFAULT_PORT);
            System.out.println("Share your LAN IP address with clients to connect.");
        });
    }
}
