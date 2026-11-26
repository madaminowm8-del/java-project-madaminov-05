package kz.madaminov.tlschat.server;

import kz.madaminov.tlschat.model.Message;
import kz.madaminov.tlschat.security.TLSConfigManager;
import kz.madaminov.tlschat.storage.MessageRepository;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class TLSChatServer {
    private static final int PORT = 8443;
    private final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();
    private final MessageRepository repository = new MessageRepository("chat_history.csv");

    public void start() {
        try {
            SSLContext sslContext = TLSConfigManager.createServerSSLContext();
            SSLServerSocketFactory ssf = sslContext.getServerSocketFactory();

            try (SSLServerSocket serverSocket = (SSLServerSocket) ssf.createServerSocket(PORT)) {
                System.out.println("=== TLS Чат Сервері " + PORT + " портында іске қосылды ===");
                System.out.println("Клиенттердің қосылуын күтуде...");

                while (true) {
                    SSLSocket clientSocket = (SSLSocket) serverSocket.accept();
                    ClientHandler handler = new ClientHandler(clientSocket, this);
                    clients.add(handler);
                    new Thread(handler).start();
                }
            }
        } catch (Exception e) {
            System.err.println("Сервер қатесі: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Хабарламаны CSV-ге сақтайды және барлық қосылған клиенттерге таратады
    public void broadcast(Message message, ClientHandler exclude) {
        repository.saveMessage(message);
        String formatted = message.formatForChat();
        System.out.println(formatted);

        for (ClientHandler client : clients) {
            if (client != exclude) {
                client.sendMessage(formatted);
            }
        }
    }

    public List<String> getRecentHistory(int limit) {
        return repository.loadLastMessages(limit);
    }

    public void removeClient(ClientHandler client) {
        clients.remove(client);
    }

    public static void main(String[] args) {
        new TLSChatServer().start();
    }
}
