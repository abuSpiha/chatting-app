package com.mycompany.chatting.app;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.*;

/**
 * ChatClient - A WebSocket client with password authentication and modern GUI.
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

    private static final Color TIME_COLOR = new Color(120, 120, 130);
    private static final Color NAME_COLOR = new Color(88, 166, 255);
    private static final Color MESSAGE_COLOR = new Color(240, 240, 240);
    private static final Color SYSTEM_COLOR = new Color(76, 175, 80);

    // ==================== GUI Components ====================
    private JFrame frame;
    private JTextPane chatPane;
    private StyledDocument chatDoc;
    private JTextField messageField;
    private JButton sendButton;
    private JLabel statusLabel;

    // ==================== User Identity ====================
    private String userName;
    private String password;
    private String serverAddress;
    private boolean guiInitialized = false;

    private static final Pattern MESSAGE_PATTERN = Pattern.compile("^\\[(\\d{2}:\\d{2})\\] \\[([^\\]]+)\\]: (.*)$");

    public ChatClient(URI serverUri, String userName, String password) {
        super(serverUri);
        this.userName = userName;
        this.password = password;
        this.serverAddress = serverUri.getHost() + ":" + serverUri.getPort();
        // GUI is NOT initialized here - only after authentication
    }

    private void initializeGUI() {
        if (guiInitialized)
            return;
        guiInitialized = true;

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            frame = new JFrame("💬 Chat - " + userName);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(550, 500);
            frame.setLayout(new BorderLayout());
            frame.getContentPane().setBackground(BG_DARK);

            JPanel headerPanel = createHeaderPanel();
            frame.add(headerPanel, BorderLayout.NORTH);

            chatPane = new JTextPane();
            chatPane.setEditable(false);
            chatPane.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            chatPane.setBackground(BG_DARK);
            chatPane.setForeground(TEXT_PRIMARY);
            chatPane.setCaretColor(TEXT_PRIMARY);
            chatPane.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
            chatDoc = chatPane.getStyledDocument();
            createStyles();

            JScrollPane scrollPane = new JScrollPane(chatPane);
            scrollPane.setBorder(BorderFactory.createEmptyBorder());
            scrollPane.getViewport().setBackground(BG_DARK);
            scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
            frame.add(scrollPane, BorderLayout.CENTER);

            JPanel inputPanel = createInputPanel();
            frame.add(inputPanel, BorderLayout.SOUTH);

            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            appendMessage("✓ Connected and authenticated!");
        });
    }

    private void createStyles() {
        Style timeStyle = chatDoc.addStyle("time", null);
        StyleConstants.setForeground(timeStyle, TIME_COLOR);
        StyleConstants.setFontFamily(timeStyle, "Segoe UI");
        StyleConstants.setFontSize(timeStyle, 14);

        Style nameStyle = chatDoc.addStyle("name", null);
        StyleConstants.setForeground(nameStyle, NAME_COLOR);
        StyleConstants.setFontFamily(nameStyle, "Segoe UI");
        StyleConstants.setFontSize(nameStyle, 14);
        StyleConstants.setBold(nameStyle, true);

        Style messageStyle = chatDoc.addStyle("message", null);
        StyleConstants.setForeground(messageStyle, MESSAGE_COLOR);
        StyleConstants.setFontFamily(messageStyle, "Segoe UI");
        StyleConstants.setFontSize(messageStyle, 14);

        Style systemStyle = chatDoc.addStyle("system", null);
        StyleConstants.setForeground(systemStyle, SYSTEM_COLOR);
        StyleConstants.setFontFamily(systemStyle, "Segoe UI");
        StyleConstants.setFontSize(systemStyle, 14);
    }

    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_LIGHTER);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel titleLabel = new JLabel(userName);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(TEXT_PRIMARY);
        panel.add(titleLabel, BorderLayout.WEST);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightPanel.setBackground(BG_LIGHTER);

        statusLabel = new JLabel("● Online");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(ONLINE_COLOR);
        rightPanel.add(statusLabel);

        panel.add(rightPanel, BorderLayout.EAST);
        return panel;
    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBackground(BG_LIGHTER);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        messageField = new JTextField();
        messageField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        messageField.setBackground(BG_DARK);
        messageField.setForeground(TEXT_PRIMARY);
        messageField.setCaretColor(TEXT_PRIMARY);
        messageField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 60, 65), 1),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)));
        panel.add(messageField, BorderLayout.CENTER);

        sendButton = new JButton("Send");
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sendButton.setBackground(SEND_BUTTON_COLOR);
        sendButton.setForeground(Color.WHITE);
        sendButton.setOpaque(true);
        sendButton.setContentAreaFilled(true);
        sendButton.setFocusPainted(false);
        sendButton.setBorderPainted(false);
        sendButton.setPreferredSize(new Dimension(80, 40));
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        panel.add(sendButton, BorderLayout.EAST);

        sendButton.addActionListener(e -> sendChatMessage());
        messageField.addActionListener(e -> sendChatMessage());

        return panel;
    }

    private void sendChatMessage() {
        String message = messageField.getText().trim();
        if (!message.isEmpty() && isOpen()) {
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            send("[" + time + "] [" + userName + "]: " + message);
            messageField.setText("");
        }
    }

    private void appendMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            if (chatDoc == null)
                return;
            try {
                Matcher matcher = MESSAGE_PATTERN.matcher(message);
                if (matcher.matches()) {
                    String time = matcher.group(1);
                    String name = matcher.group(2);
                    String content = matcher.group(3);

                    chatDoc.insertString(chatDoc.getLength(), "[" + time + "] ", chatDoc.getStyle("time"));
                    chatDoc.insertString(chatDoc.getLength(), "[" + name + "]: ", chatDoc.getStyle("name"));
                    chatDoc.insertString(chatDoc.getLength(), content + "\n", chatDoc.getStyle("message"));
                } else {
                    chatDoc.insertString(chatDoc.getLength(), message + "\n", chatDoc.getStyle("system"));
                }
                chatPane.setCaretPosition(chatDoc.getLength());
            } catch (BadLocationException e) {
                e.printStackTrace();
            }
        });
    }

    private void updateStatus(String status, Color color) {
        SwingUtilities.invokeLater(() -> {
            if (statusLabel != null) {
                statusLabel.setText("● " + status);
                statusLabel.setForeground(color);
            }
        });
    }

    private void setInputEnabled(boolean enabled) {
        SwingUtilities.invokeLater(() -> {
            if (messageField != null)
                messageField.setEnabled(enabled);
            if (sendButton != null)
                sendButton.setEnabled(enabled);
        });
    }

    // ==================== WebSocket Event Handlers ====================

    @Override
    public void onOpen(ServerHandshake handshake) {
        // Wait for server to request authentication
    }

    @Override
    public void onMessage(String message) {
        // Handle authentication
        if (message.equals("__AUTH_REQUIRED__")) {
            send("__AUTH__" + password);
            return;
        }
        if (message.equals("__AUTH_SUCCESS__")) {
            // Authentication successful - NOW show the GUI
            initializeGUI();
            return;
        }
        if (message.equals("__AUTH_FAILED__")) {
            // Prompt for password again
            SwingUtilities.invokeLater(() -> {
                String newPassword = JOptionPane.showInputDialog(
                        null,
                        "Incorrect password! Please try again:",
                        "Authentication Failed",
                        JOptionPane.WARNING_MESSAGE);

                if (newPassword == null) {
                    // User cancelled - disconnect and exit
                    close();
                    System.exit(0);
                } else {
                    // Try again with new password
                    password = newPassword;
                    send("__AUTH__" + password);
                }
            });
            return;
        }

        // Handle user count
        if (message.startsWith("__USERCOUNT__")) {
            String count = message.substring("__USERCOUNT__".length());
            updateStatus("Online • " + count + " users", ONLINE_COLOR);
        } else if (!message.equals("Welcome to the chat!")) {
            appendMessage(message);
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        if (guiInitialized) {
            String closedBy = remote ? "Server" : "You";
            appendMessage("✗ Disconnected by " + closedBy);
            updateStatus("Offline", OFFLINE_COLOR);
            setInputEnabled(false);
        }
    }

    @Override
    public void onError(Exception ex) {
        if (guiInitialized) {
            appendMessage("⚠ Error: " + ex.getMessage());
            updateStatus("Error", OFFLINE_COLOR);
        } else {
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(
                        null,
                        "Connection error: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            });
        }
    }

    // ==================== Main Entry Point ====================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String userName = JOptionPane.showInputDialog(
                    null, "Enter your display name:", "User Setup",
                    JOptionPane.QUESTION_MESSAGE);

            if (userName == null || userName.trim().isEmpty()) {
                System.exit(0);
            }
            userName = userName.trim();

            String serverIP = JOptionPane.showInputDialog(
                    null, "Enter server IP address:\n(e.g., 192.168.1.100 or localhost)",
                    "Connect to Server", JOptionPane.QUESTION_MESSAGE);

            if (serverIP == null || serverIP.trim().isEmpty()) {
                System.exit(0);
            }

            String portStr = JOptionPane.showInputDialog(null, "Enter port:", "8887");
            int port = 8887;
            try {
                if (portStr != null)
                    port = Integer.parseInt(portStr.trim());
            } catch (NumberFormatException ignored) {
            }

            String password = JOptionPane.showInputDialog(
                    null, "Enter server password:\n(Leave empty if no password)",
                    "Authentication", JOptionPane.QUESTION_MESSAGE);
            if (password == null)
                password = "";

            try {
                URI serverUri = new URI("ws://" + serverIP.trim() + ":" + port);
                ChatClient client = new ChatClient(serverUri, userName, password);
                client.connect();
            } catch (URISyntaxException e) {
                JOptionPane.showMessageDialog(null, "Invalid address: " + e.getMessage());
                System.exit(1);
            }
        });
    }
}
