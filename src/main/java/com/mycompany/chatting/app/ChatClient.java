package com.mycompany.chatting.app;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.swing.*;
import java.awt.*;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * ChatClient - A WebSocket client with a Swing GUI for real-time chat.
 * 
 * This class demonstrates how to:
 * 1. Connect to a WebSocket server using the Java-WebSocket library
 * 2. Handle the client-side of the WebSocket handshake
 * 3. Send and receive messages in real-time
 * 4. Integrate with Java Swing for a graphical interface
 * 
 * WebSocket Client Handshake:
 * 1. Client sends HTTP GET with these required headers:
 * - Upgrade: websocket
 * - Connection: Upgrade
 * - Sec-WebSocket-Key: random base64 string
 * - Sec-WebSocket-Version: 13
 * 2. Server responds with HTTP 101 and Sec-WebSocket-Accept header
 * 3. If headers match, connection is upgraded to WebSocket
 */
public class ChatClient extends WebSocketClient {

    // ==================== GUI Components ====================
    private JFrame frame; // Main application window
    private JTextArea chatArea; // Displays chat history (read-only)
    private JTextField messageField; // Input field for typing messages
    private JButton sendButton; // Button to send messages

    // ==================== User Identity ====================
    private String userName; // Display name for this client

    /**
     * Constructor - Initializes the WebSocket client with the server URI.
     * 
     * The URI format for WebSocket connections:
     * - ws://host:port/path (unencrypted)
     * - wss://host:port/path (encrypted with TLS)
     * 
     * For LAN connections, use the server's local IP address:
     * - Example: ws://192.168.1.100:8887
     * 
     * @param serverUri The URI of the WebSocket server to connect to
     * @param userName  The display name for this client
     */
    public ChatClient(URI serverUri, String userName) {
        super(serverUri);

        // Store the user's display name
        this.userName = userName;

        // Initialize the GUI components
        initializeGUI(serverUri.toString(), userName);
    }

    /**
     * Sets up the Swing GUI for the chat client.
     * 
     * @param serverUri The server URI being connected to (displayed in the title)
     * @param userName  The user's display name
     */
    private void initializeGUI(String serverUri, String userName) {
        // Create the main application window
        frame = new JFrame("Chat Client [" + userName + "] - Connected to " + serverUri);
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
        sendButton.addActionListener(e -> sendChatMessage());

        // Send message when Enter key is pressed in the text field
        messageField.addActionListener(e -> sendChatMessage());

        // Center the window on screen and make it visible
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /**
     * Sends a message to the server.
     * This is called when the user types a message and presses Send or Enter.
     */
    private void sendChatMessage() {
        String message = messageField.getText().trim();

        if (!message.isEmpty()) {
            // Check if the connection is still open before sending
            if (isOpen()) {
                // Prefix message with user's name and send to server
                // The message is automatically framed as a WebSocket text frame
                send("[" + userName + "]: " + message);

                // Clear the input field for the next message
                messageField.setText("");
            } else {
                appendMessage("!!! Cannot send - Not connected to server");
            }
        }
    }

    /**
     * Appends a message to the chat area in a thread-safe manner.
     * 
     * IMPORTANT: Swing is NOT thread-safe!
     * - WebSocket callbacks run on the client's I/O threads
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
     * Called when the WebSocket handshake is successfully completed.
     * 
     * The handshake parameter contains:
     * - HTTP status code (should be 101 Switching Protocols)
     * - HTTP headers from the server's response
     * 
     * @param handshake Contains the server's handshake response data
     */
    @Override
    public void onOpen(ServerHandshake handshake) {
        // Get the HTTP status from the handshake
        short httpStatus = handshake.getHttpStatus();
        String httpMessage = handshake.getHttpStatusMessage();

        appendMessage("=== Connected to server! ===");
        appendMessage("=== Handshake completed: " + httpStatus + " " + httpMessage + " ===");
        appendMessage("=== You can now start chatting! ===");
    }

    /**
     * Called when a text message is received from the server.
     * 
     * Messages can include:
     * - Chat messages from other users
     * - System notifications (user joined/left)
     * - Server broadcasts
     * 
     * @param message The text message content from the server
     */
    @Override
    public void onMessage(String message) {
        // Display the received message in the chat area
        // The server handles formatting, so we just display as-is
        appendMessage(message);
    }

    /**
     * Called when the WebSocket connection is closed.
     * 
     * Common close codes:
     * - 1000: Normal closure
     * - 1001: Going away (browser/tab closed)
     * - 1006: Abnormal closure (no close frame received)
     * 
     * @param code   The closing code
     * @param reason A human-readable reason for closing
     * @param remote True if the server initiated the close
     */
    @Override
    public void onClose(int code, String reason, boolean remote) {
        String closedBy = remote ? "Server" : "Client";

        appendMessage("=== Connection closed by " + closedBy + " ===");
        appendMessage("=== Code: " + code + ", Reason: " + reason + " ===");

        // Disable input since we're disconnected
        SwingUtilities.invokeLater(() -> {
            messageField.setEnabled(false);
            sendButton.setEnabled(false);
            frame.setTitle(frame.getTitle() + " [DISCONNECTED]");
        });
    }

    /**
     * Called when an error occurs on the WebSocket connection.
     * 
     * Common errors include:
     * - Connection refused (server not running)
     * - Network unreachable
     * - Protocol violations
     * 
     * @param ex The exception that was thrown
     */
    @Override
    public void onError(Exception ex) {
        appendMessage("!!! Error: " + ex.getMessage());

        // Print stack trace for debugging
        ex.printStackTrace();
    }

    // ==================== Main Entry Point ====================

    /**
     * Main method - Entry point for the chat client application.
     * 
     * Prompts the user for the server's IP address and port,
     * then establishes a WebSocket connection.
     * 
     * @param args Command line arguments (not used)
     */
    public static void main(String[] args) {
        // Ensure GUI creation happens on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            // Prompt for user's display name first
            String userName = JOptionPane.showInputDialog(
                    null,
                    "Enter your display name:",
                    "User Setup",
                    JOptionPane.QUESTION_MESSAGE);

            // Exit if user cancelled or entered nothing
            if (userName == null || userName.trim().isEmpty()) {
                System.out.println("Setup cancelled by user.");
                System.exit(0);
            }
            userName = userName.trim();

            // Prompt user for server IP address
            String serverIP = JOptionPane.showInputDialog(
                    null,
                    "Enter the server's IP address:\n" +
                            "(e.g., 192.168.1.100 for LAN, localhost for same machine)",
                    "Connect to Chat Server",
                    JOptionPane.QUESTION_MESSAGE);

            // Exit if user cancelled or entered nothing
            if (serverIP == null || serverIP.trim().isEmpty()) {
                System.out.println("Connection cancelled by user.");
                System.exit(0);
            }

            // Prompt user for server port
            String portString = JOptionPane.showInputDialog(
                    null,
                    "Enter the server's port number:",
                    "8887" // Default port
            );

            // Exit if user cancelled
            if (portString == null) {
                System.out.println("Connection cancelled by user.");
                System.exit(0);
            }

            int port;
            try {
                port = Integer.parseInt(portString.trim());
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(
                        null,
                        "Invalid port number. Using default port 8887.",
                        "Warning",
                        JOptionPane.WARNING_MESSAGE);
                port = 8887;
            }

            try {
                // Construct the WebSocket URI
                // Format: ws://host:port
                URI serverUri = new URI("ws://" + serverIP.trim() + ":" + port);

                System.out.println("Connecting to: " + serverUri);

                // Create the WebSocket client with the user's name
                ChatClient client = new ChatClient(serverUri, userName.trim());

                // connect() initiates the WebSocket handshake
                // This runs asynchronously - onOpen() is called when complete
                client.connect();

            } catch (URISyntaxException e) {
                JOptionPane.showMessageDialog(
                        null,
                        "Invalid server address: " + e.getMessage(),
                        "Connection Error",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
