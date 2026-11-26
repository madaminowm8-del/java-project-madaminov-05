package kz.madaminov.tlschat.client;

import kz.madaminov.tlschat.security.TLSConfigManager;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class TLSChatClient {
    private static final String HOST = "localhost";
    private static final int PORT = 8443;

    public void start() {
        try {
            SSLContext sslContext = TLSConfigManager.createClientSSLContext();
            SSLSocketFactory ssf = sslContext.getSocketFactory();

            try (SSLSocket socket = (SSLSocket) ssf.createSocket(HOST, PORT);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                 Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {

                // TLS Handshake процесін бастау
                socket.startHandshake();
                System.out.println("Шифрланған TLS байланыс орнатылды: " + socket.getSession().getProtocol());

                // Серверден келетін хабарламаларды бөлек ағында (Thread) оқып отыру
                Thread listenerThread = new Thread(() -> {
                    try {
                        String serverMessage;
                        while ((serverMessage = in.readLine()) != null) {
                            System.out.println(serverMessage);
                        }
                    } catch (IOException e) {
                        System.out.println("Сервермен байланыс аяқталды.");
                    }
                });
                listenerThread.setDaemon(true);
                listenerThread.start();

                // Пернетақтадан жазған мәтінді серверге жіберу
                while (scanner.hasNextLine()) {
                    String userInput = scanner.nextLine();
                    out.println(userInput);
                    if ("/exit".equalsIgnoreCase(userInput.trim())) {
                        break;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Клиент қатесі: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        new TLSChatClient().start();
    }
}
