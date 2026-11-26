package kz.madaminov.tlschat.storage;

import kz.madaminov.tlschat.model.Message;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

public class MessageRepository {
    private final Path filePath;

    public MessageRepository(String fileName) {
        this.filePath = Paths.get(fileName);
        initFile();
    }

    // Егер файл әлі жоқ болса, жаңа CSV файл ашып, бағана тақырыптарын жазады
    private void initFile() {
        try {
            if (!Files.exists(filePath)) {
                Files.write(filePath, List.of("\"Timestamp\",\"Sender\",\"Content\""), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            System.err.println("CSV файлын құру қатесі: " + e.getMessage());
        }
    }

    // Жаңа хабарламаны файлдың соңына қосып сақтайды (synchronized — бірнеше адам қатар жазғанда файл бүлінбеуі үшін)
    public synchronized void saveMessage(Message message) {
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8, StandardOpenOption.APPEND)) {
            writer.write(message.toCsvRow());
            writer.newLine();
        } catch (IOException e) {
            System.err.println("Хабарламаны сақтау қатесі: " + e.getMessage());
        }
    }

    // Сақталған соңғы хабарламаларды оқып алады
    public synchronized List<String> loadLastMessages(int limit) {
        List<String> result = new ArrayList<>();
        try {
            if (!Files.exists(filePath)) return result;
            List<String> allLines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
            int start = Math.max(1, allLines.size() - limit); // 0-ші жол — тақырып, соны аттап өтеміз
            for (int i = start; i < allLines.size(); i++) {
                result.add(allLines.get(i));
            }
        } catch (IOException e) {
            System.err.println("Тарихты оқу қатесі: " + e.getMessage());
        }
        return result;
    }
}

