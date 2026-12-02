package kz.madaminov.tlschat.client;

import kz.madaminov.tlschat.security.TLSConfigManager;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

public class TLSChatClientGUI extends JFrame {
    private static final String HOST = "localhost";
    private static final int PORT = 8443;

    private JTextArea chatArea;
    private JTextField messageField;
    private JButton sendButton;
    private JLabel statusLabel;

    private SSLSocket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String username;

    public TLSChatClientGUI() {
        // 1. Алдымен пайдаланушының атын сұрайтын терезе шығару
        username = JOptionPane.showInputDialog(
                null,
                "Чатқа қош келдіңіз!\nАтыңызды енгізіңіз:",
                "TLS Қауіпсіз Чат — Кіру",
                JOptionPane.PLAIN_MESSAGE
        );

        if (username == null || username.trim().isEmpty()) {
            System.exit(0);
        }
        username = username.trim();

        // 2. Терезе интерфейсін баптау
        setupUI();

        // 3. TLS серверіне қосылу
        connectToServer();
    }

    private void setupUI() {
        setTitle("TLS Қауіпсіз Чат — " + username);
        setSize(520, 620);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);

        // Терезені жапқанда /exit жіберу
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnectAndExit();
            }
        });

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(12, 12, 12, 12));
        mainPanel.setBackground(new Color(240, 244, 248));

        // Жоғарғы қауіпсіздік панелі
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(25, 42, 86));
        headerPanel.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel titleLabel = new JLabel("🔒 TLS Қауіпсіз Чат (" + username + ")");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 15));

        statusLabel = new JLabel("Қосылуда...");
        statusLabel.setForeground(new Color(255, 211, 42));
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(statusLabel, BorderLayout.EAST);

        // Орталық хабарламалар аймағы
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        chatArea.setBackground(Color.WHITE);
        chatArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(200, 210, 220)));

        // Төменгі хабарлама жазу панелі
        JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
        inputPanel.setOpaque(false);

        messageField = new JTextField();
        messageField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        messageField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(180, 195, 210)),
                new EmptyBorder(8, 10, 8, 10)
        ));
        messageField.addActionListener(e -> sendMessage());

        sendButton = new JButton("Жіберу ➤");
        sendButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        sendButton.setBackground(new Color(0, 151, 230));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.setBorder(new EmptyBorder(8, 16, 8, 16));
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        sendButton.addActionListener(e -> sendMessage());

        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(inputPanel, BorderLayout.SOUTH);

        add(mainPanel);
        setVisible(true);
    }

    private void connectToServer() {
        new Thread(() -> {
            try {
                SSLContext sslContext = TLSConfigManager.createClientSSLContext();
                SSLSocketFactory ssf = sslContext.getSocketFactory();

                socket = (SSLSocket) ssf.createSocket(HOST, PORT);
                socket.startHandshake();

                String protocol = socket.getSession().getProtocol();
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("● " + protocol + " белсенді");
                    statusLabel.setForeground(new Color(76, 209, 55));
                });

                in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

                // Сервердің бірінші сәлемдесуін оқып, атымызды автоматты жіберу
                String firstPrompt = in.readLine();
                if (firstPrompt != null) {
                    out.println(username);
                }

                // Серверден келетін хабарламаларды үздіксіз оқу
                String serverMessage;
                while ((serverMessage = in.readLine()) != null) {
                    final String msg = serverMessage;
                    SwingUtilities.invokeLater(() -> {
                        chatArea.append(msg + "\n");
                        chatArea.setCaretPosition(chatArea.getDocument().getLength());
                    });
                }
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("● Байланыс үзілді");
                    statusLabel.setForeground(new Color(232, 65, 24));
                    chatArea.append("\n[Қате]: Серверге қосылу мүмкін болмады (" + e.getMessage() + ")\n");
                });
            }
        }).start();
    }

    private void sendMessage() {
        String text = messageField.getText().trim();
        if (text.isEmpty() || out == null) return;

        if (text.equalsIgnoreCase("/exit")) {
            disconnectAndExit();
            return;
        }

        out.println(text);
        messageField.setText("");
        messageField.requestFocus();
    }

    private void disconnectAndExit() {
        try {
            if (out != null) {
                out.println("/exit");
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (Exception ignored) {
        }
        dispose();
        System.exit(0);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(TLSChatClientGUI::new);
    }
}
