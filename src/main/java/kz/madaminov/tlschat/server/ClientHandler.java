package kz.madaminov.tlschat.server;

import kz.madaminov.tlschat.model.Message;
import kz.madaminov.tlschat.model.User;

import javax.net.ssl.SSLSocket;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ClientHandler implements Runnable {
    private final SSLSocket socket;
    private final TLSChatServer server;
    private PrintWriter out;
    private BufferedReader in;
    private User user;

    public ClientHandler(SSLSocket socket, TLSChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            // 1. Қолданушыдан атын сұрау
            out.println("SERVER: Чатқа қош келдіңіз! Атыңызды жазыңыз:");
            String username = in.readLine();
            if (username == null || username.trim().isEmpty()) {
                username = "Қонақ_" + socket.getPort();
            }
            this.user = new User(username.trim(), "USER");

            // 2. Алдыңғы хабарламалар тарихын көрсету
            List<String> history = server.getRecentHistory(5);
            if (!history.isEmpty()) {
                out.println("--- Соңғы хабарламалар тарихы ---");
                for (String row : history) {
                    out.println(row);
                }
                out.println("----------------------------------");
            }

            // 3. Барлығына жаңа адам қосылғанын хабарлау
            server.broadcast(new Message("SYSTEM", user.getUsername() + " чатқа қосылды!"), this);
            out.println("SERVER: Сіз сәтті қосылдыңыз (TLS шифрлау белсенді). Шығу үшін /exit жазыңыз.");

            // 4. Хабарламаларды қабылдау циклі
            String line;
            while ((line = in.readLine()) != null) {
                if ("/exit".equalsIgnoreCase(line.trim())) {
                    break;
                }
                if (!line.trim().isEmpty()) {
                    Message msg = new Message(user.getUsername(), line);
                    server.broadcast(msg, null);
                }
            }
        } catch (IOException e) {
            System.out.println("Байланыс үзілді: " + (user != null ? user.getUsername() : "белгісіз"));
        } finally {
            disconnect();
        }
    }

    public void sendMessage(String text) {
        if (out != null) {
            out.println(text);
        }
    }

    private void disconnect() {
        server.removeClient(this);
        if (user != null) {
            server.broadcast(new Message("SYSTEM", user.getUsername() + " чаттан шықты."), this);
        }
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
