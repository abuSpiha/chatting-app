package com.mycompany.chatting.app;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.net.InetSocketAddress;

/**
 * ChatServer - A WebSocket server with a modern Swing GUI for real-time chat.
 */
public class ChatServer extends WebSocketServer {

    // ==================== Color Scheme ====================
    private static final Color BG_DARK = new Color(30, 30, 35);
    private static final Color BG_LIGHTER = new Color(45, 45, 50);
    private static final Color ACCENT = new Color(88, 166, 255);
    private static final Color TEXT_PRIMARY = new Color(240, 240, 240);
    private static final Color TEXT_SECONDARY = new Color(160, 160, 160);
    private static final Color SEND_BUTTON_COLOR = new Color(76, 175, 80);

    // ==================== GUI Components ====================
    private JFrame frame;
    private JTextArea chatArea;
    private JTextField messageField;
    private JButton sendButton;
    private JLabel statusLabel;

    // ==================== User Identity ====================
    private String serverName;

    // ==================== Server Configuration ====================
    private static final int DEFAULT_PORT = 8887;

    public ChatServer(int port, String serverName) {
        super(new InetSocketAddress(port));
        this.serverName = serverName;
        initializeGUI(port);
    }

    private void initializeGUI(int port) {
        // Set modern look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        // Main frame setup
        frame = new JFrame("💬 Chat Server - Port " + port);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(550, 500);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(BG_DARK);

        // ===== Header Panel =====
        JPanel headerPanel = createHeaderPanel();
        frame.add(headerPanel, BorderLayout.NORTH);

        // ===== Chat Area =====
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        chatArea.setBackground(BG_DARK);
        chatArea.setForeground(TEXT_PRIMARY);
        chatArea.setCaretColor(TEXT_PRIMARY);
        chatArea.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_DARK);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        frame.add(scrollPane, BorderLayout.CENTER);

        // ===== Input Panel =====
        JPanel inputPanel = createInputPanel();
        frame.add(inputPanel, BorderLayout.SOUTH);

        // Center and show
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_LIGHTER);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        // Title
        JLabel titleLabel = new JLabel("Server: " + serverName);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(TEXT_PRIMARY);
        panel.add(titleLabel, BorderLayout.WEST);

        // Status
        statusLabel = new JLabel("● Starting...");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_SECONDARY);
        panel.add(statusLabel, BorderLayout.EAST);

        return panel;
    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBackground(BG_LIGHTER);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        // Message field
        messageField = new JTextField();
        messageField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        messageField.setBackground(BG_DARK);
        messageField.setForeground(TEXT_PRIMARY);
        messageField.setCaretColor(TEXT_PRIMARY);
        messageField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 60, 65), 1),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)));
        panel.add(messageField, BorderLayout.CENTER);

        // Send button
        sendButton = new JButton("Send");
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sendButton.setBackground(SEND_BUTTON_COLOR);
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.setBorderPainted(false);
        sendButton.setPreferredSize(new Dimension(80, 40));
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        panel.add(sendButton, BorderLayout.EAST);

        // Event listeners
        sendButton.addActionListener(e -> sendMessageToAll());
        messageField.addActionListener(e -> sendMessageToAll());

        return panel;
    }

    private void sendMessageToAll() {
        String message = messageField.getText().trim();
        if (!message.isEmpty()) {
            String serverMessage = "[" + serverName + "]: " + message;
            broadcast(serverMessage);
            appendMessage(serverMessage);
            messageField.setText("");
        }
    }

    private void appendMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(message + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    private void updateStatus(String status, Color color) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("● " + status);
            statusLabel.setForeground(color);
        });
    }

    // ==================== WebSocket Event Handlers ====================

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        appendMessage(">>> A new user has connected");
        conn.send("Welcome to the chat server!");
        updateStatus("Online - " + getConnections().size() + " connected", SEND_BUTTON_COLOR);
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        appendMessage("<<< A user has disconnected");
        updateStatus("Online - " + getConnections().size() + " connected", SEND_BUTTON_COLOR);
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        appendMessage(message);
        broadcast(message);
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        appendMessage("⚠ Error: " + ex.getMessage());
        ex.printStackTrace();
    }

    @Override
    public void onStart() {
        appendMessage("✓ Server started successfully!");
        appendMessage("✓ Waiting for connections...");
        updateStatus("Online - 0 connected", SEND_BUTTON_COLOR);
        setConnectionLostTimeout(30);
    }

    // ==================== Main Entry Point ====================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String serverName = JOptionPane.showInputDialog(
                    null,
                    "Enter your display name:",
                    "Server Setup",
                    JOptionPane.QUESTION_MESSAGE);

            if (serverName == null || serverName.trim().isEmpty()) {
                serverName = "Server Admin";
            }

            ChatServer server = new ChatServer(DEFAULT_PORT, serverName.trim());
            server.start();
            System.out.println("Chat server started on port " + DEFAULT_PORT);
        });
    }
}
