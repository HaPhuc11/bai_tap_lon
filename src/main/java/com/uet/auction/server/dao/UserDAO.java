package com.uet.auction.server.dao;

import com.uet.auction.common.model.Admin;
import com.uet.auction.common.model.Bidder;
import com.uet.auction.common.model.Seller;
import com.uet.auction.common.model.User;
import com.uet.auction.common.util.BloomFilter;
import com.uet.auction.common.util.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserDAO implements IUserRepository {
    private static final Logger logger = LoggerFactory.getLogger(UserDAO.class);
    private static final UserDAO instance = new UserDAO();

    private final Map<String, User> usersByUsername = new ConcurrentHashMap<>();
    private final Map<String, String> passwordHashes = new ConcurrentHashMap<>();
    private final BloomFilter usernameFilter = new BloomFilter(4096, 3);

    private UserDAO() {
        DatabaseConnection.getInstance();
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

    @Override
    public synchronized boolean registerUser(User user, String rawPassword) {
        if (usernameFilter.mightContain(user.getUsername()) && usersByUsername.containsKey(user.getUsername())) {
            return false;
        }
        String hash = PasswordHasher.hash(rawPassword);
        String sql = "INSERT INTO users(id, username, password_hash, email, role, created_at) VALUES(?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getId());
            ps.setString(2, user.getUsername());
            ps.setString(3, hash);
            ps.setString(4, user.getEmail());
            ps.setString(5, user.getRole().toUpperCase());
            ps.setString(6, LocalDateTime.now().toString());
            ps.executeUpdate();

            usersByUsername.put(user.getUsername(), user);
            passwordHashes.put(user.getUsername(), hash);
            usernameFilter.add(user.getUsername());
            logger.info("Đăng ký thành công người dùng: {} [{}]", user.getUsername(), user.getRole());
            return true;
        } catch (SQLException e) {
            logger.warn("Không thể đăng ký người dùng {}: {}", user.getUsername(), e.getMessage());
            return false;
        }
    }

    @Override
    public User authenticate(String username, String password) {
        if (!usernameFilter.mightContain(username)) {
            return null;
        }
        User user = usersByUsername.get(username);
        String storedHash = passwordHashes.get(username);
        if (user != null && PasswordHasher.verify(password, storedHash)) {
            return user;
        }
        return null;
    }

    @Override
    public User findByUsername(String username) {
        if (!usernameFilter.mightContain(username)) {
            return null;
        }
        return usersByUsername.get(username);
    }

    @Override
    public List<User> getAllUsers() {
        return new ArrayList<>(usersByUsername.values());
    }

    public final synchronized void loadUsers() {
        String sql = "SELECT username, password_hash, email, role FROM users";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String username = rs.getString("username");
                String passwordHash = rs.getString("password_hash");
                String email = rs.getString("email");
                String role = rs.getString("role").toUpperCase();

                User user = switch (role) {
                    case "SELLER" -> new Seller(username, passwordHash, email);
                    case "ADMIN" -> new Admin(username, passwordHash, email);
                    default -> new Bidder(username, passwordHash, email);
                };
                usersByUsername.put(username, user);
                passwordHashes.put(username, passwordHash);
                usernameFilter.add(username);
            }
            logger.info("Đã nạp {} tài khoản từ SQLite", usersByUsername.size());
        } catch (SQLException e) {
            logger.error("Lỗi đọc bảng users: {}", e.getMessage(), e);
        }
    }
}