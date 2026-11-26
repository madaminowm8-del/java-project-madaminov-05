package kz.madaminov.tlschat.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Message {
    private String sender;
    private String content;
    private LocalDateTime timestamp;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Message(String sender, String content) {
        this.sender = sender;
        this.content = content;
        this.timestamp = LocalDateTime.now();
    }

    public String formatForChat() {
        return String.format("[%s] %s: %s", timestamp.format(FORMATTER), sender, content);
    }

    public String toCsvRow() {
        String safeContent = content.replace("\"", "\"\"");
        return String.format("\"%s\",\"%s\",\"%s\"", timestamp.format(FORMATTER), sender, safeContent);
    }
}

