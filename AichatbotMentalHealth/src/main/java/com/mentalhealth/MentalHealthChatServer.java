package com.mentalhealth;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MentalHealthChatServer {
    private static final Gson gson = new Gson();
    private static final Map<String, List<Message>> conversations = new ConcurrentHashMap<>();
    private static final List<String> responses = Arrays.asList(
            "I'm here to listen. What's been on your mind?",
            "It's okay to feel this way. Can you tell me more?",
            "You're not alone in this. Many people feel similar emotions.",
            "Take a deep breath. Let's work through this together.",
            "Your feelings are valid. What's one thing bothering you most?",
            "Sometimes talking helps. I'm listening without judgment.",
            "This sounds really tough. How are you coping right now?",
            "I'm proud of you for reaching out. That's a brave step.",
            "Let's focus on one thing at a time. What's most urgent for you?",
            "You deserve support and understanding."
    );

    private static final String[] professionalHelp = {
            "🌙 National Suicide Prevention Lifeline: 988 (24/7)",
            "📱 Crisis Text Line: Text HOME to 741741",
            "🆘 SAMHSA Helpline: 1-800-662-HELP (4357)",
            "💻 BetterHelp.com - Online professional counseling",
            "🌍 International: befrienders.org (global helplines)"
    };

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/chat", new ChatHandler());
        server.createContext("/api/conversations", new ConversationsHandler());
        server.createContext("/api/help", new HelpHandler());

        server.setExecutor(null);
        server.start();

        System.out.println("🚀 Mental Health Chat Server running on http://localhost:8080");
        System.out.println("Press Ctrl+C to stop");
    }

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";

            File file = new File("src/main/resources/static" + path);
            if (file.exists()) {
                byte[] fileBytes = Files.readAllBytes(file.toPath());
                String contentType = getContentType(path);

                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(200, fileBytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(fileBytes);
                }
            } else {
                exchange.sendResponseHeaders(404, -1);
            }
        }

        private String getContentType(String path) {
            if (path.endsWith(".html")) return "text/html";
            if (path.endsWith(".css")) return "text/css";
            if (path.endsWith(".js")) return "application/javascript";
            return "text/plain";
        }
    }

    static class ChatHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equals(exchange.getRequestMethod())) {
                String sessionId = exchange.getRequestHeaders().getFirst("session-id");
                if (sessionId == null) sessionId = UUID.randomUUID().toString();

                String requestBody = new String(exchange.getRequestBody().readAllBytes());
                JsonObject requestJson = gson.fromJson(requestBody, JsonObject.class);
                String userMessage = requestJson.get("message").getAsString();

                String botResponse = generateResponse(userMessage);
                Message userMsg = new Message(sessionId, "user", userMessage, getCurrentTime());
                Message botMsg = new Message(sessionId, "bot", botResponse, getCurrentTime());

                conversations.computeIfAbsent(sessionId, k -> new ArrayList<>());
                conversations.get(sessionId).add(userMsg);
                conversations.get(sessionId).add(botMsg);

                JsonObject response = new JsonObject();
                response.addProperty("message", botResponse);
                response.addProperty("sessionId", sessionId);
                response.addProperty("needsProfessionalHelp", shouldRecommendProfessional(userMessage));

                String responseBody = gson.toJson(response);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(200, responseBody.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(responseBody.getBytes());
                }
            }
        }
    }

    static class ConversationsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = exchange.getRequestHeaders().getFirst("session-id");
            if (sessionId != null && conversations.containsKey(sessionId)) {
                JsonArray messages = new JsonArray();
                for (Message msg : conversations.get(sessionId)) {
                    messages.add(gson.toJsonTree(msg));
                }

                String responseBody = gson.toJson(messages);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(200, responseBody.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(responseBody.getBytes());
                }
            } else {
                exchange.sendResponseHeaders(404, -1);
            }
        }
    }

    static class HelpHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            JsonArray helpResources = new JsonArray();
            for (String resource : professionalHelp) {
                helpResources.add(resource);
            }

            String responseBody = gson.toJson(helpResources);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(200, responseBody.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBody.getBytes());
            }
        }
    }

    private static String generateResponse(String userMessage) {
        String lowerMsg = userMessage.toLowerCase();
        if (lowerMsg.contains("suicide") || lowerMsg.contains("kill") || lowerMsg.contains("end it")) {
            return "🆘 This sounds very serious. Please contact emergency services IMMEDIATELY:\n\n988 (US Suicide Prevention Lifeline)\nText HOME to 741741\n\nYou are valuable. Help is available 24/7.";
        }
        if (lowerMsg.contains("anxious") || lowerMsg.contains("panic") || lowerMsg.contains("anxiety")) {
            return "🌬️ Anxiety breathing exercise:\n1. Inhale 4 seconds\n2. Hold 4 seconds\n3. Exhale 4 seconds\n\nRepeat 5 times. I'm here with you.";
        }
        if (lowerMsg.contains("sad") || lowerMsg.contains("depressed") || lowerMsg.contains("down")) {
            return "💙 I'm sorry you're hurting. One small step: What's something that usually brings you a tiny bit of comfort?";
        }
        if (lowerMsg.contains("angry") || lowerMsg.contains("mad") || lowerMsg.contains("frustrated")) {
            return "🔥 Anger is valid. Try writing down what triggered it, then tear up the paper. What happened?";
        }
        return responses.get(new Random().nextInt(responses.size()));
    }

    private static boolean shouldRecommendProfessional(String message) {
        String lower = message.toLowerCase();
        return lower.contains("suicide") || lower.contains("harm") || lower.contains("kill") || lower.contains("crisis");
    }

    private static String getCurrentTime() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    static class Message {
        String sessionId, sender, message, timestamp;
        Message(String sessionId, String sender, String message, String timestamp) {
            this.sessionId = sessionId; this.sender = sender;
            this.message = message; this.timestamp = timestamp;
        }
    }
}
