package com.equitylens.stock_service.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
@Slf4j
public class StockWebSocketHandler extends TextWebSocketHandler {

    @Value("${finnhub.api.key}")
    private String finnhubApiKey;

    @Value("${finnhub.websocket.url}")
    private String finnhubWsUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Connected frontend clients
    private final Set<WebSocketSession> clientSessions = new CopyOnWriteArraySet<>();

    // Track subscriptions: symbol -> set of sessions
    private final Map<String, Set<WebSocketSession>> subscriptions = new ConcurrentHashMap<>();

    // Finnhub WebSocket client
    private WebSocketClient finnhubClient;

    @PostConstruct
    public void init() {
        connectToFinnhub();
    }

    @PreDestroy
    public void cleanup() {
        if (finnhubClient != null) {
            finnhubClient.close();
        }
    }

    private void connectToFinnhub() {
        try {
            String url = finnhubWsUrl + "?token=" + finnhubApiKey;
            log.info("Connecting to Finnhub WebSocket: {}", finnhubWsUrl);

            finnhubClient = new WebSocketClient(new URI(url)) {
                @Override
                public void onOpen(ServerHandshake handshake) {
                    log.info(" Connected to Finnhub WebSocket");
                }

                @Override
                public void onMessage(String message) {
                    handleFinnhubMessage(message);
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    log.warn("Finnhub WebSocket closed: {} - {}", code, reason);
                    // Reconnect after 5 seconds
                    new Thread(() -> {
                        try {
                            Thread.sleep(5000);
                            connectToFinnhub();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }).start();
                }

                @Override
                public void onError(Exception ex) {
                    log.error("Finnhub WebSocket error: {}", ex.getMessage());
                }
            };

            finnhubClient.connect();

        } catch (Exception e) {
            log.error("Failed to connect to Finnhub: {}", e.getMessage());
        }
    }

    private void handleFinnhubMessage(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            String type = root.path("type").asText();

            if ("trade".equals(type)) {
                JsonNode dataArray = root.path("data");

                for (JsonNode trade : dataArray) {
                    String symbol = trade.path("s").asText();
                    double price = trade.path("p").asDouble();
                    long timestamp = trade.path("t").asLong();
                    double volume = trade.path("v").asDouble();

                    // Create message for clients
                    String clientMessage = objectMapper.writeValueAsString(Map.of(
                            "type", "price",
                            "symbol", symbol,
                            "price", price,
                            "timestamp", timestamp,
                            "volume", volume));

                    // Send to subscribed clients
                    broadcastToSubscribers(symbol, clientMessage);
                }
            }
        } catch (Exception e) {
            log.error("Error processing Finnhub message: {}", e.getMessage());
        }
    }

    private void broadcastToSubscribers(String symbol, String message) {
        Set<WebSocketSession> subscribers = subscriptions.get(symbol);
        if (subscribers != null) {
            for (WebSocketSession session : subscribers) {
                try {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(message));
                    }
                } catch (Exception e) {
                    log.error("Error sending to client: {}", e.getMessage());
                }
            }
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        clientSessions.add(session);
        log.info("Client connected: {}", session.getId());
    }

    // Client disconnected
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        clientSessions.remove(session);

        // Remove from all subscriptions
        subscriptions.forEach((symbol, sessions) -> {
            if (sessions.remove(session) && sessions.isEmpty()) {
                // Unsubscribe from Finnhub if no clients watching
                unsubscribeFromFinnhub(symbol);
            }
        });

        log.info("Client disconnected: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            JsonNode json = objectMapper.readTree(message.getPayload());
            String type = json.path("type").asText();
            String symbol = json.path("symbol").asText().toUpperCase();

            if ("subscribe".equals(type)) {
                subscribe(session, symbol);
            } else if ("unsubscribe".equals(type)) {
                unsubscribe(session, symbol);
            }

        } catch (Exception e) {
            log.error("Error handling client message: {}", e.getMessage());
        }
    }

    private void subscribe(WebSocketSession session, String symbol) {
        subscriptions.computeIfAbsent(symbol, k -> new CopyOnWriteArraySet<>()).add(session);

        // Subscribe to Finnhub if first subscriber
        if (subscriptions.get(symbol).size() == 1) {
            subscribeToFinnhub(symbol);
        }

        log.info("Client {} subscribed to {}", session.getId(), symbol);
    }

    private void unsubscribe(WebSocketSession session, String symbol) {
        Set<WebSocketSession> subscribers = subscriptions.get(symbol);
        if (subscribers != null) {
            subscribers.remove(session);

            if (subscribers.isEmpty()) {
                unsubscribeFromFinnhub(symbol);
            }
        }

        log.info("Client {} unsubscribed from {}", session.getId(), symbol);
    }

    private void subscribeToFinnhub(String symbol) {
        if (finnhubClient != null && finnhubClient.isOpen()) {
            String msg = "{\"type\":\"subscribe\",\"symbol\":\"" + symbol + "\"}";
            finnhubClient.send(msg);
            log.info("Subscribed to Finnhub: {}", symbol);
        }
    }

    private void unsubscribeFromFinnhub(String symbol) {
        if (finnhubClient != null && finnhubClient.isOpen()) {
            String msg = "{\"type\":\"unsubscribe\",\"symbol\":\"" + symbol + "\"}";
            finnhubClient.send(msg);
            log.info("Unsubscribed from Finnhub: {}", symbol);
        }
    }
}