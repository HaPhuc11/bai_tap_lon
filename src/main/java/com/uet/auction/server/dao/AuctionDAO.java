package com.uet.auction.server.dao;

import com.uet.auction.common.model.*;
import com.uet.auction.common.util.ImageStorageUtil;
import com.uet.auction.server.service.AuctionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

public class AuctionDAO implements IAuctionRepository {
    private static final Logger logger = LoggerFactory.getLogger(AuctionDAO.class);
    private static final AuctionDAO instance = new AuctionDAO();

    private AuctionDAO() {
        UserDAO.getInstance();
        loadAuctions();
        if (AuctionManager.getInstance().getAllAuctions().isEmpty()) {
            seedDefaultAuctions();
        }
    }

    public static AuctionDAO getInstance() {
        return instance;
    }

    private void seedDefaultAuctions() {
        User u = UserDAO.getInstance().findByUsername("seller_uet");
        Seller seller = (u instanceof Seller s) ? s : new Seller("seller_uet", "123", "seller@uet.edu.vn");

        Item item1 = ItemFactory.createItem("ELECTRONICS", "Card RTX 4090 ROG", "Card đồ họa fullbox BH 36 tháng", 1000.0, 36);
        Item item2 = ItemFactory.createItem("ART", "Tranh Sơn Dầu Phố Cổ", "Tranh vẽ tay nghệ thuật", 500.0, "Bùi Xuân Phái");
        seller.addItem(item1);
        seller.addItem(item2);

        Auction a1 = new Auction(item1, seller, LocalDateTime.now().minusMinutes(10), LocalDateTime.now().plusMinutes(15));
        a1.startAuction();
        Auction a2 = new Auction(item2, seller, LocalDateTime.now().minusMinutes(5), LocalDateTime.now().plusMinutes(30));
        a2.startAuction();

        AuctionManager.getInstance().addAuction(a1);
        AuctionManager.getInstance().addAuction(a2);
        saveAuctions();
    }

    @Override
    public synchronized void saveAuctions() {
        String sql = """
            INSERT INTO auctions(id, item_name, item_desc, item_type, start_price, current_highest_bid,
                                 seller_username, leader_username, status, start_time, end_time, image_path, image_data)
            VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                item_name = excluded.item_name,
                item_desc = excluded.item_desc,
                start_price = excluded.start_price,
                current_highest_bid = excluded.current_highest_bid,
                leader_username = excluded.leader_username,
                status = excluded.status,
                end_time = excluded.end_time,
                image_path = excluded.image_path,
                image_data = COALESCE(excluded.image_data, auctions.image_data)
            """;

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Auction a : AuctionManager.getInstance().getAllAuctions()) {
                ps.setString(1, a.getId());
                ps.setString(2, a.getItem().getName());
                ps.setString(3, a.getItem().getDescription());
                ps.setString(4, a.getItem().getType().toUpperCase());
                ps.setDouble(5, a.getItem().getStartPrice());
                ps.setDouble(6, a.getCurrentHighestBid());
                ps.setString(7, a.getSeller().getUsername());
                ps.setString(8, a.getCurrentLeader() != null ? a.getCurrentLeader().getUsername() : null);
                ps.setString(9, String.valueOf(a.getStatus()));
                ps.setString(10, a.getStartTime().toString());
                ps.setString(11, a.getEndTime().toString());
                ps.setString(12, ImageStorageUtil.normalizePath(a.getItem().getImagePath()));
                ps.setString(13, a.getItem().getImageData());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            logger.error("Lỗi lưu bảng auctions: {}", e.getMessage(), e);
        }
    }

    @Override
    public synchronized void saveBidTransaction(String auctionId, String bidderUsername, double amount) {
        String sql = "INSERT INTO bid_transactions(id, auction_id, bidder_username, amount, created_at) VALUES(?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, UUID.randomUUID().toString());
            ps.setString(2, auctionId);
            ps.setString(3, bidderUsername);
            ps.setDouble(4, amount);
            ps.setString(5, LocalDateTime.now().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("Lỗi lưu giao dịch bid: {}", e.getMessage(), e);
        }
    }

    @Override
    public final synchronized void loadAuctions() {
        String sql = "SELECT id, item_name, item_desc, item_type, start_price, current_highest_bid, seller_username, leader_username, status, start_time, end_time, image_path, image_data FROM auctions";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            int count = 0;
            while (rs.next()) {
                String type = rs.getString("item_type");
                String name = rs.getString("item_name");
                String desc = rs.getString("item_desc");
                double startPrice = rs.getDouble("start_price");
                String sellerUser = rs.getString("seller_username");

                User u = UserDAO.getInstance().findByUsername(sellerUser);
                Seller seller = (u instanceof Seller s) ? s : new Seller(sellerUser, "123", sellerUser + "@uet.edu.vn");

                Object defaultExtra = "ART".equalsIgnoreCase(type) ? "Khuyết danh" : 12;
                Item item = ItemFactory.createItem(type, name, desc, startPrice, defaultExtra);
                String imgPath = ImageStorageUtil.normalizePath(rs.getString("image_path"));
                String imgData = rs.getString("image_data");
                item.setImagePath(imgPath);
                item.setImageData(imgData);
                if (imgData != null && !imgData.isBlank() && ImageStorageUtil.resolveLocalFile(imgPath) == null) {
                    String restored = ImageStorageUtil.saveBase64Image(imgData, ImageStorageUtil.extractSafeFileName(imgPath));
                    if (restored != null) {
                        item.setImagePath(restored);
                    }
                }
                LocalDateTime start = LocalDateTime.parse(rs.getString("start_time"));
                LocalDateTime end = LocalDateTime.parse(rs.getString("end_time"));


                String id = rs.getString("id");
                double currentHighest = rs.getDouble("current_highest_bid");
                String leaderUser = rs.getString("leader_username");
                String statusName = rs.getString("status");

                Bidder leader = null;
                if (leaderUser != null && !leaderUser.isBlank()) {
                    User lu = UserDAO.getInstance().findByUsername(leaderUser);
                    leader = (lu instanceof Bidder b) ? b : new Bidder(leaderUser, "123", leaderUser + "@uet.edu.vn");
                }

                Auction auction = new Auction(id, item, seller, start, end,
                    currentHighest, leader, statusName);
                if (end.isAfter(LocalDateTime.now())) {
                    auction.startAuction();
                }
                AuctionManager.getInstance().addAuction(auction);
                count++;
            }
            logger.info("Đã nạp {} phiên đấu giá từ SQLite", count);
        } catch (Exception e) {
            logger.error("Lỗi đọc bảng auctions: {}", e.getMessage(), e);
        }
    }
}