package com.uet.auction.client.network;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.uet.auction.common.dto.SocketMessage;
import com.uet.auction.common.model.*;
import com.uet.auction.common.util.ImageStorageUtil;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class AuctionSocketClient {
    private static final Logger logger = LoggerFactory.getLogger(AuctionSocketClient.class);
    private static final String HOST = System.getenv().getOrDefault("AUCTION_HOST", "mainline.proxy.rlwy.net");
    private static final int PORT = Integer.parseInt(System.getenv().getOrDefault("AUCTION_PORT", "59912"));
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final AuctionSocketClient instance = new AuctionSocketClient();

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Consumer<SocketMessage> onMessageCallback;
    private volatile boolean connected = false;
    private final ConcurrentHashMap<String, CompletableFuture<SocketMessage>> pendingResponses = new ConcurrentHashMap<>();

    private AuctionSocketClient() {
    }

    public static AuctionSocketClient getInstance() {
        return instance;
    }

    public synchronized boolean connect() {
        return connect(HOST, PORT);
    }

    public synchronized boolean connect(String host, int port) {
        if (connected) return true;
        try {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            connected = true;

            Thread listenerThread = new Thread(this::listenLoop, "Socket-Client-Listener");
            listenerThread.setDaemon(true);
            listenerThread.start();
            logger.info("Đã kết nối tới AuctionServer {}:{}", host, port);
            return true;
        } catch (IOException e) {
            connected = false;
            logger.debug("Không thể kết nối tới Server (chế độ Local): {}", e.getMessage());
            return false;
        }
    }

    private String pendingKey(String type, String auctionId) {
        return (auctionId != null && !auctionId.isEmpty()) ? type + ":" + auctionId : type;
    }

    private void listenLoop() {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                SocketMessage msg = SocketMessage.fromJson(line);
                if (msg == null) continue;

                CompletableFuture<SocketMessage> waiter = pendingResponses.remove(pendingKey(msg.getType(), msg.getAuctionId()));
                if (waiter == null) {
                    waiter = pendingResponses.remove(msg.getType());
                }
                if (waiter != null) {
                    waiter.complete(msg);
                    continue;
                }
                if (onMessageCallback != null) {
                    Platform.runLater(() -> onMessageCallback.accept(msg));
                }
            }
        } catch (IOException e) {
            connected = false;
            pendingResponses.values().forEach(f -> f.complete(null));
            pendingResponses.clear();
            logger.info("Ngắt kết nối khỏi AuctionServer");
        }
    }

    private SocketMessage sendAndWait(SocketMessage req, String expectedResponseType) {
        return sendAndWait(req, expectedResponseType, 5);
    }

    private SocketMessage sendAndWait(SocketMessage req, String expectedResponseType, long timeoutSeconds) {
        if (!connected && !connect()) return null;
        String key = pendingKey(expectedResponseType, req.getAuctionId());
        CompletableFuture<SocketMessage> future = new CompletableFuture<>();
        pendingResponses.put(key, future);
        out.println(req.toJson());
        try {
            return future.get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            pendingResponses.remove(key);
            return null;
        }
    }

    public User login(String username, String password) {
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("username", username);
            payload.put("password", password);
            SocketMessage req = new SocketMessage(SocketMessage.TYPE_LOGIN_REQUEST, "", username, 0, "", "");
            req.setPayload(MAPPER.writeValueAsString(payload));

            SocketMessage resp = sendAndWait(req, SocketMessage.TYPE_LOGIN_RESPONSE);
            if (resp != null && "OK".equals(resp.getMessage()) && resp.getPayload() != null) {
                JsonNode u = MAPPER.readTree(resp.getPayload());
                String email = u.get("email").asText();
                String role = u.get("role").asText("BIDDER");
                return switch (role.toUpperCase()) {
                    case "SELLER" -> new Seller(username, password, email);
                    case "ADMIN" -> new Admin(username, password, email);
                    default -> new Bidder(username, password, email);
                };
            }
        } catch (Exception e) {
            logger.error("Lỗi login qua Socket: {}", e.getMessage());
        }
        return null;
    }

    public boolean register(String username, String password, String email, String role) {
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("username", username);
            payload.put("password", password);
            payload.put("email", email);
            payload.put("role", role);
            SocketMessage req = new SocketMessage(SocketMessage.TYPE_REGISTER_REQUEST, "", username, 0, "", "");
            req.setPayload(MAPPER.writeValueAsString(payload));

            SocketMessage resp = sendAndWait(req, SocketMessage.TYPE_REGISTER_RESPONSE);
            return resp != null && "OK".equals(resp.getMessage());
        } catch (Exception e) {
            return false;
        }
    }

    public List<Auction> fetchAuctions() {
        SocketMessage req = new SocketMessage(SocketMessage.TYPE_LIST_AUCTIONS_REQUEST, "", "", 0, "", "");
        SocketMessage resp = sendAndWait(req, SocketMessage.TYPE_LIST_AUCTIONS_RESPONSE);
        if (resp == null || resp.getPayload() == null) return null;

        List<Auction> list = new ArrayList<>();
        try {
            JsonNode arr = MAPPER.readTree(resp.getPayload());
            if (arr.isArray()) {
                for (JsonNode n : arr) {
                    String id = n.get("id").asText();
                    String type = n.get("itemType").asText("ELECTRONICS");
                    String name = n.get("itemName").asText();
                    String desc = n.get("itemDesc").asText("");
                    double startPrice = n.get("startPrice").asDouble();
                    double currentBid = n.get("currentHighestBid").asDouble();
                    String sellerUser = n.get("sellerUsername").asText("seller_uet");
                    String leaderUser = n.get("leaderUsername").asText("");
                    String status = n.get("status").asText("RUNNING");
                    LocalDateTime start = LocalDateTime.parse(n.get("startTime").asText());
                    LocalDateTime end = LocalDateTime.parse(n.get("endTime").asText());
                    String imgPath = n.has("imagePath") ? n.get("imagePath").asText("") : "";

                    Object defaultExtra = "ART".equalsIgnoreCase(type) ? "Khuyết danh" : 12;
                    Item item = ItemFactory.createItem(type, name, desc, startPrice, defaultExtra);
                    if (!imgPath.isBlank()) item.setImagePath(imgPath);

                    Seller seller = new Seller(sellerUser, "123", sellerUser + "@uet.edu.vn");
                    Bidder leader = leaderUser.isBlank() ? null : new Bidder(leaderUser, "123", leaderUser + "@uet.edu.vn");
                    list.add(new Auction(id, item, seller, start, end, currentBid, leader, status));
                }
            }
        } catch (Exception e) {
            logger.error("Lỗi parse danh sách phiên từ Server: {}", e.getMessage());
            return null;
        }
        return list;
    }

    public List<User> fetchUsers() {
        SocketMessage req = new SocketMessage(SocketMessage.TYPE_LIST_USERS_REQUEST, "", "", 0, "", "");
        SocketMessage resp = sendAndWait(req, SocketMessage.TYPE_LIST_USERS_RESPONSE);
        if (resp == null || resp.getPayload() == null) return null;

        List<User> list = new ArrayList<>();
        try {
            JsonNode arr = MAPPER.readTree(resp.getPayload());
            if (arr.isArray()) {
                for (JsonNode n : arr) {
                    String username = n.get("username").asText();
                    String email = n.get("email").asText();
                    String role = n.get("role").asText("BIDDER").toUpperCase();
                    User u = switch (role) {
                        case "SELLER" -> new Seller(username, "123", email);
                        case "ADMIN" -> new Admin(username, "123", email);
                        default -> new Bidder(username, "123", email);
                    };
                    list.add(u);
                }
            }
        } catch (Exception e) {
            logger.error("Lỗi parse danh sách người dùng từ Server: {}", e.getMessage());
            return null;
        }
        return list;
    }

    public boolean createAuction(String type, String name, String desc, double price, String extra,
                                 int durationMinutes, String sellerUsername, String imagePath) {
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("type", type);
            payload.put("name", name);
            payload.put("desc", desc);
            payload.put("price", price);
            payload.put("extra", extra != null ? extra : "");
            payload.put("durationMinutes", durationMinutes);
            payload.put("sellerUsername", sellerUsername);
            String normalizedPath = ImageStorageUtil.normalizePath(imagePath);
            payload.put("imagePath", normalizedPath != null ? normalizedPath : "");
            String imageData = ImageStorageUtil.encodeFileToBase64(imagePath);
            if (imageData != null) {
                payload.put("imageData", imageData);
            }

            SocketMessage req = new SocketMessage(SocketMessage.TYPE_CREATE_AUCTION_REQUEST, "", sellerUsername, price, "", "");
            req.setPayload(MAPPER.writeValueAsString(payload));

            SocketMessage resp = sendAndWait(req, SocketMessage.TYPE_CREATE_AUCTION_RESPONSE, 10);
            return resp != null && "OK".equals(resp.getMessage());
        } catch (Exception e) {
            return false;
        }
    }

    public boolean updateAuction(String auctionId, String username, String name, String desc, double price, String imagePath) {
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("auctionId", auctionId);
            payload.put("name", name);
            payload.put("desc", desc);
            payload.put("price", price);
            String normalizedPath = ImageStorageUtil.normalizePath(imagePath);
            payload.put("imagePath", normalizedPath != null ? normalizedPath : "");
            String imageData = ImageStorageUtil.encodeFileToBase64(imagePath);
            if (imageData != null) {
                payload.put("imageData", imageData);
            }

            SocketMessage req = new SocketMessage(SocketMessage.TYPE_UPDATE_AUCTION_REQUEST, auctionId, username, price, "", "");
            req.setPayload(MAPPER.writeValueAsString(payload));

            SocketMessage resp = sendAndWait(req, SocketMessage.TYPE_UPDATE_AUCTION_RESPONSE, 10);
            return resp != null && "OK".equals(resp.getMessage());
        } catch (Exception e) {
            return false;
        }
    }

    public String fetchImage(String auctionId, String imagePath) {
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            String normalizedPath = ImageStorageUtil.normalizePath(imagePath);
            payload.put("imagePath", normalizedPath != null ? normalizedPath : "");

            SocketMessage req = new SocketMessage(SocketMessage.TYPE_GET_IMAGE_REQUEST, auctionId != null ? auctionId : "", "", 0, "", "");
            req.setPayload(MAPPER.writeValueAsString(payload));

            SocketMessage resp = sendAndWait(req, SocketMessage.TYPE_GET_IMAGE_RESPONSE, 10);
            if (resp != null && "OK".equals(resp.getMessage()) && resp.getPayload() != null) {
                JsonNode data = MAPPER.readTree(resp.getPayload());
                String serverPath = data.path("imagePath").asText("");
                String imageData = data.path("imageData").asText("");
                String targetName = ImageStorageUtil.extractSafeFileName(!serverPath.isBlank() ? serverPath : imagePath);
                return ImageStorageUtil.saveBase64Image(imageData, targetName);
            }
        } catch (Exception e) {
            logger.debug("Không thể tải ảnh từ Server cho phiên {}: {}", auctionId, e.getMessage());
        }
        return null;
    }

    public void sendBidRequest(String auctionId, String username, double amount) {
        if (!connected && !connect()) return;
        SocketMessage req = new SocketMessage(SocketMessage.TYPE_BID_REQUEST, auctionId, username, amount, "", "");
        out.println(req.toJson());
    }

    public void sendAutoBidRequest(String auctionId, String username, double maxBid, double increment) {
        if (!connected && !connect()) return;
        try {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("maxBid", maxBid);
            payload.put("increment", increment);
            SocketMessage req = new SocketMessage(SocketMessage.TYPE_AUTO_BID_REQUEST, auctionId, username, maxBid, "", "");
            req.setPayload(MAPPER.writeValueAsString(payload));
            out.println(req.toJson());
        } catch (Exception e) {
            logger.error("Lỗi gửi yêu cầu Auto-Bid: {}", e.getMessage());
        }
    }

    public void sendChatMessage(String auctionId, String username, String text) {
        if (!connected && !connect()) return;
        SocketMessage chat = new SocketMessage(SocketMessage.TYPE_CHAT_MESSAGE, auctionId, username, 0, "", text);
        out.println(chat.toJson());
    }

    public synchronized void disconnect() {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {
        }
    }

    public void setOnMessageCallback(Consumer<SocketMessage> callback) {
        this.onMessageCallback = callback;
    }

    public boolean isConnected() {
        return connected;
    }
}