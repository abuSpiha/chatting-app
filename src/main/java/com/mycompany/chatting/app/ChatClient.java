package com.mycompany.chatting.app;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.swing.*;
import java.awt.*;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * ChatClient - A WebSocket client with a modern Swing GUI for real-time chat.
 */
public class ChatClient extends WebSocketClient {

    // ==================== Color Scheme ====================
    private static final Color BG_DARK = new Color(30, 30, 35);
    private static final Color BG_LIGHTER = new Color(45, 45, 50);
    private static final Color TEXT_PRIMARY = new Color(240, 240, 240);
    private static final Color TEXT_SECONDARY = new Color(160, 160, 160);
    private static final Color SEND_BUTTON_COLOR = new Color(88, 166, 255);
    private static final Color ONLINE_COLOR = new Color(76, 175, 80);
    private static final Color OFFLINE_COLOR = new Color(244, 67, 54);

    // ==================== GUI Components ====================
    private JFrame frame;
    private JTextArea chatArea;
    private JTextField messageField;
    private JButton sendButton;
    private JLabel statusLabel;

    // ==================== User Identity ====================
    private String userName;

    public ChatClient(URI serverUri, String userName) {
        super(serverUri);
        this.userName = userName;
        initializeGUI(serverUri.getHost() + ":" + serverUri.getPort());
    }

    private void initializeGUI(String serverAddress) {
        // Set modern look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        // Main frame setup
        frame = new JFrame("💬 Chat - " + userName);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(550, 500);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(BG_DARK);

        // ===== Header Panel =====
        JPanel headerPanel = createHeaderPanel(serverAddress);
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

    private JPanel createHeaderPanel(String serverAddress) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_LIGHTER);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        // Title with user name
        JLabel titleLabel = new JLabel(userName);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(TEXT_PRIMARY);
        panel.add(titleLabel, BorderLayout.WEST);

        // Status and server info
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightPanel.setBackground(BG_LIGHTER);

        statusLabel = new JLabel("● Connecting...");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_SECONDARY);
        rightPanel.add(statusLabel);

        panel.add(rightPanel, BorderLayout.EAST);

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
        sendButton.addActionListener(e -> sendChatMessage());
        messageField.addActionListener(e -> sendChatMessage());

        return panel;
    }

    private void sendChatMessage() {
        String message = messageField.getText().trim();
        if (!message.isEmpty() && isOpen()) {
            send("[" + userName + "]: " + message);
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

    private void setInputEnabled(boolean enabled) {
        SwingUtilities.invokeLater(() -> {
            messageField.setEnabled(enabled);
            sendButton.setEnabled(enabled);
        });
    }

    // ==================== WebSocket Event Handlers ====================

    @Override
    public void onOpen(ServerHandshake handshake) {
        appendMessage("✓ Connected to server!");
        updateStatus("Online", ONLINE_COLOR);
    }

    @Override
    public void onMessage(String message) {
        // Check if this is a user count update from the server
        if (message.startsWith("__USERCOUNT__")) {
            String count = message.substring("__USERCOUNT__".length());
            updateStatus("Online • " + count + " users", ONLINE_COLOR);
        } else {
            appendMessage(message);
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        String closedBy = remote ? "Server" : "You";
        appendMessage("✗ Disconnected by " + closedBy);
        updateStatus("Offline", OFFLINE_COLOR);
        setInputEnabled(false);
    }

    @Override
    public void onError(Exception ex) {
        appendMessage("⚠ Error: " + ex.getMessage());
        updateStatus("Error", OFFLINE_COLOR);
    }

    // ==================== Main Entry Point ====================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // Get username
            String userName = JOptionPane.showInputDialog(
                    null,
                    "Enter your display name:",
                    "User Setup",
                    JOptionPane.QUESTION_MESSAGE);

            if (userName == null || userName.trim().isEmpty()) {
                System.exit(0);
            }
            userName = userName.trim();

            // Get server IP
            String serverIP = JOptionPane.showInputDialog(
                    null,
                    "Enter server IP address:\n(e.g., 192.168.1.100 or localhost)",
                    "Connect to Server",
                    JOptionPane.QUESTION_MESSAGE);

            if (serverIP == null || serverIP.trim().isEmpty()) {
                System.exit(0);
            }

            // Get port
            String portStr = JOptionPane.showInputDialog(null, "Enter port:", "8887");
            int port = 8887;
            try {
                if (portStr != null)
                    port = Integer.parseInt(portStr.trim());
            } catch (NumberFormatException ignored) {
            }

            try {
                URI serverUri = new URI("ws://" + serverIP.trim() + ":" + port);
                ChatClient client = new ChatClient(serverUri, userName);
                client.connect();
            } catch (URISyntaxException e) {
                JOptionPane.showMessageDialog(null, "Invalid address: " + e.getMessage());
                System.exit(1);
            }
        });
    }
}
