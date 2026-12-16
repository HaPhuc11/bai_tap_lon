package com.uet.auction.server.dao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class DatabaseConnection {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConnection.class);
    private static final String DB_URL = "jdbc:sqlite:data/auction.db";
    private static final DatabaseConnection instance = new DatabaseConnection();

    private DatabaseConnection() {
        File dataDir = new File("data");
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
        initializeSchema();
    }

    public static DatabaseConnection getInstance() {
        return instance;
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    private void initializeSchema() {
        try (InputStream is = getClass().getResourceAsStream("/db_scripts/init.sql")) {
            if (is == null) {
                logger.warn("Không tìm thấy /db_scripts/init.sql");
                return;
            }
            String sql = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))
                    .lines()
                    .collect(Collectors.joining("\n"));

            try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
                for (String statement : sql.split(";")) {
                    String trimmed = statement.trim();
                    if (!trimmed.isEmpty()) {
                        stmt.execute(trimmed);
                    }
                }
                ensureAuctionColumns(conn);
                logger.info("Khởi tạo schema SQLite thành công tại data/auction.db");
            }
        } catch (Exception e) {
            logger.error("Lỗi khởi tạo schema SQLite: {}", e.getMessage(), e);
        }
    }

    private void ensureAuctionColumns(Connection conn) throws SQLException {
        Set<String> cols = new HashSet<>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(auctions)")) {
            while (rs.next()) {
                cols.add(rs.getString("name").toLowerCase());
            }
        }
        try (Statement stmt = conn.createStatement()) {
            if (!cols.contains("image_path")) {
                stmt.execute("ALTER TABLE auctions ADD COLUMN image_path TEXT");
            }
            if (!cols.contains("image_data")) {
                stmt.execute("ALTER TABLE auctions ADD COLUMN image_data TEXT");
            }
        }
    }
}