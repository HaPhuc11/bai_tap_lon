package com.uet.auction.server.dao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.uet.auction.common.model.Admin;
import com.uet.auction.common.model.Bidder;
import com.uet.auction.common.model.Seller;
import com.uet.auction.common.model.User;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserDAO {
    private static final String FILE_PATH = "data/users.json";
    private static final UserDAO instance = new UserDAO();
    private final ObjectMapper mapper;
    private final Map<String, User> usersByUsername = new ConcurrentHashMap<>();
    private final Map<String, String> rawPasswords = new ConcurrentHashMap<>();

    private UserDAO() {
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        loadUsers();
        if (usersByUsername.isEmpty()) {
            seedDefaultUsers();
        }
    }

    public static UserDAO getInstance() {
        return instance;
    }

    private void seedDefaultUsers() {
        registerUser(new Seller("seller_uet", "123", "seller@uet.edu.vn"), "123");
        registerUser(new Bidder("bidder1", "123", "bidder1@uet.edu.vn"), "123");
        registerUser(new Bidder("bidder2", "123", "bidder2@uet.edu.vn"), "123");
        registerUser(new Admin("admin", "admin", "admin@uet.edu.vn"), "admin");
    }

    public synchronized boolean registerUser(User user, String rawPassword) {
        if (usersByUsername.containsKey(user.getUsername())) {
            return false;
        }
        usersByUsername.put(user.getUsername(), user);
        rawPasswords.put(user.getUsername(), rawPassword);
        saveUsers();
        return true;
    }

    public User authenticate(String username, String password) {
        User user = usersByUsername.get(username);
        if (user != null && user.checkPassword(password)) {
            return user;
        }
        return null;
    }

    public User findByUsername(String username) {
        return usersByUsername.get(username);
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(usersByUsername.values());
    }

    public synchronized void saveUsers() {
        try {
            File file = new File(FILE_PATH);
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            ArrayNode arrayNode = mapper.createArrayNode();
            for (User u : usersByUsername.values()) {
                ObjectNode node = mapper.createObjectNode();
                node.put("id", u.getId());
                node.put("username", u.getUsername());
                node.put("password", rawPasswords.getOrDefault(u.getUsername(), "123"));
                node.put("email", u.getEmail());
                node.put("role", u.getRole().toUpperCase());
                arrayNode.add(node);
            }
            mapper.writeValue(file, arrayNode);
        } catch (IOException e) {
            System.err.println("Lỗi lưu file users.json: " + e.getMessage());
        }
    }

    public final synchronized void loadUsers() {
        File file = new File(FILE_PATH);
        if (!file.exists()) {
            return;
        }
        try {
            JsonNode root = mapper.readTree(file);
            if (root.isArray()) {
                for (JsonNode node : root) {
                    String username = node.get("username").asText();
                    String password = node.get("password").asText();
                    String email = node.get("email").asText();
                    String role = node.get("role").asText().toUpperCase();

                    User user = switch (role) {
                        case "SELLER" -> new Seller(username, password, email);
                        case "ADMIN" -> new Admin(username, password, email);
                        default -> new Bidder(username, password, email);
                    };
                    usersByUsername.put(username, user);
                    rawPasswords.put(username, password);
                }
            }
        } catch (IOException e) {
            System.err.println("Lỗi đọc file users.json: " + e.getMessage());
        }
    }
}