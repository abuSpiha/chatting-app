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
 * ChatClient - WebSocket chat client with password auth and modern GUI.
 */
public class ChatClient extends WebSocketClient {

    // Colors
    private static final Color BG_DARK = new Color(30, 30, 35);
    private static final Color BG_LIGHTER = new Color(45, 45, 50);
    private static final Color TEXT_PRIMARY = new Color(240, 240, 240);
    private static final Color ACCENT = new Color(88, 166, 255);
    private static final Color SUCCESS = new Color(76, 175, 80);
    private static final Color ERROR = new Color(244, 67, 54);

    // GUI
    private JFrame frame;
    private JTextPane chatPane;
    private StyledDocument chatDoc;
    private JTextField messageField;
    private JButton sendButton;
    private JLabel statusLabel;

    // State
    private final String userName;
    private String password;
    private boolean guiInitialized = false;

    private static final Pattern MSG_PATTERN = Pattern.compile("^\\[(\\d{2}:\\d{2})\\] \\[([^\\]]+)\\]: (.*)$");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public ChatClient(URI serverUri, String userName, String password) {
        super(serverUri);
        this.userName = userName;
        this.password = password;
    }

    // ==================== GUI ====================

    private void initializeGUI() {
        if (guiInitialized)
            return;
        guiInitialized = true;

        SwingUtilities.invokeLater(() -> {
            frame = new JFrame("💬 Chat - " + userName);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(550, 500);
            frame.setLayout(new BorderLayout());
            frame.getContentPane().setBackground(BG_DARK);

            frame.add(createHeaderPanel(), BorderLayout.NORTH);
            frame.add(createChatArea(), BorderLayout.CENTER);
            frame.add(createInputPanel(), BorderLayout.SOUTH);

            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            appendMessage("✓ Connected and authenticated!");
        });
    }

    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_LIGHTER);
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel(userName);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_PRIMARY);
        panel.add(title, BorderLayout.WEST);

        statusLabel = new JLabel("● Online");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(SUCCESS);
        panel.add(statusLabel, BorderLayout.EAST);

        return panel;
    }

    private JScrollPane createChatArea() {
        chatPane = new JTextPane();
        chatPane.setEditable(false);
        chatPane.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        chatPane.setBackground(BG_DARK);
        chatPane.setForeground(TEXT_PRIMARY);
        chatPane.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        chatDoc = chatPane.getStyledDocument();

        addStyle("time", new Color(120, 120, 130), false);
        addStyle("name", ACCENT, true);
        addStyle("message", TEXT_PRIMARY, false);
        addStyle("system", SUCCESS, false);

        JScrollPane scroll = new JScrollPane(chatPane);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BG_DARK);
        return scroll;
    }

    private void addStyle(String name, Color color, boolean bold) {
        Style style = chatDoc.addStyle(name, null);
        StyleConstants.setForeground(style, color);
        StyleConstants.setFontFamily(style, "Segoe UI");
        StyleConstants.setFontSize(style, 14);
        StyleConstants.setBold(style, bold);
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
        messageField.addActionListener(e -> sendChatMessage());
        panel.add(messageField, BorderLayout.CENTER);

        sendButton = new JButton("Send");
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        sendButton.setBackground(ACCENT);
        sendButton.setForeground(Color.WHITE);
        sendButton.setOpaque(true);
        sendButton.setContentAreaFilled(true);
        sendButton.setFocusPainted(false);
        sendButton.setBorderPainted(false);
        sendButton.setPreferredSize(new Dimension(80, 40));
        sendButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        sendButton.addActionListener(e -> sendChatMessage());
        panel.add(sendButton, BorderLayout.EAST);

        return panel;
    }

    // ==================== Messaging ====================

    private void sendChatMessage() {
        String msg = messageField.getText().trim();
        if (!msg.isEmpty() && isOpen()) {
            send("[" + LocalTime.now().format(TIME_FMT) + "] [" + userName + "]: " + msg);
            messageField.setText("");
        }
    }

    private void appendMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            if (chatDoc == null)
                return;
            try {
                Matcher m = MSG_PATTERN.matcher(message);
                if (m.matches()) {
                    chatDoc.insertString(chatDoc.getLength(), "[" + m.group(1) + "] ", chatDoc.getStyle("time"));
                    chatDoc.insertString(chatDoc.getLength(), "[" + m.group(2) + "]: ", chatDoc.getStyle("name"));
                    chatDoc.insertString(chatDoc.getLength(), m.group(3) + "\n", chatDoc.getStyle("message"));
                } else {
                    chatDoc.insertString(chatDoc.getLength(), message + "\n", chatDoc.getStyle("system"));
                }
                chatPane.setCaretPosition(chatDoc.getLength());
            } catch (BadLocationException ignored) {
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

    // ==================== WebSocket Handlers ====================

    @Override
    public void onOpen(ServerHandshake handshake) {
        // Wait for auth request
    }

    @Override
    public void onMessage(String message) {
        switch (message) {
            case "__AUTH_REQUIRED__" -> send("__AUTH__" + password);
            case "__AUTH_SUCCESS__" -> initializeGUI();
            case "__AUTH_FAILED__" -> promptPasswordRetry();
            default -> handleChatMessage(message);
        }
    }

    private void promptPasswordRetry() {
        SwingUtilities.invokeLater(() -> {
            String newPass = JOptionPane.showInputDialog(null,
                    "Incorrect password! Try again:", "Auth Failed", JOptionPane.WARNING_MESSAGE);
            if (newPass == null) {
                close();
                System.exit(0);
            } else {
                password = newPass;
                send("__AUTH__" + password);
            }
        });
    }

    private void handleChatMessage(String message) {
        if (message.startsWith("__USERCOUNT__")) {
            updateStatus("Online • " + message.substring(13) + " users", SUCCESS);
        } else if (!message.equals("Welcome to the chat!")) {
            appendMessage(message);
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        if (guiInitialized) {
            appendMessage("✗ Disconnected by " + (remote ? "Server" : "You"));
            updateStatus("Offline", ERROR);
            SwingUtilities.invokeLater(() -> {
                if (messageField != null)
                    messageField.setEnabled(false);
                if (sendButton != null)
                    sendButton.setEnabled(false);
            });
        }
    }

    @Override
    public void onError(Exception ex) {
        if (guiInitialized) {
            appendMessage("⚠ Error: " + ex.getMessage());
            updateStatus("Error", ERROR);
        } else {
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(null, "Connection error: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            });
        }
    }

    // ==================== Main ====================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String name = prompt("Enter your display name:", "User Setup");
            if (name == null)
                System.exit(0);

            String ip = prompt("Enter server IP (e.g., localhost):", "Connect");
            if (ip == null)
                System.exit(0);

            String portStr = JOptionPane.showInputDialog(null, "Enter port:", "8887");
            int port = parsePort(portStr);

            String pass = JOptionPane.showInputDialog(null,
                    "Enter password (or leave empty):", "Auth", JOptionPane.QUESTION_MESSAGE);
            if (pass == null)
                pass = "";

            try {
                new ChatClient(new URI("ws://" + ip.trim() + ":" + port), name, pass).connect();
            } catch (URISyntaxException e) {
                JOptionPane.showMessageDialog(null, "Invalid address");
                System.exit(1);
            }
        });
    }

    private static String prompt(String message, String title) {
        String input = JOptionPane.showInputDialog(null, message, title, JOptionPane.QUESTION_MESSAGE);
        return (input == null || input.trim().isEmpty()) ? null : input.trim();
    }

    private static int parsePort(String s) {
        try {
            return (s != null) ? Integer.parseInt(s.trim()) : 8887;
        } catch (NumberFormatException e) {
            return 8887;
        }
    }
}
