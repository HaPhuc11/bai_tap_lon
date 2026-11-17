package com.uet.auction.server.dao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.uet.auction.common.model.*;
import com.uet.auction.server.service.AuctionManager;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;

public class AuctionDAO {
    private static final String FILE_PATH = "data/auctions.json";
    private static final AuctionDAO instance = new AuctionDAO();
    private final ObjectMapper mapper;

    private AuctionDAO() {
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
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

    public synchronized void saveAuctions() {
        try {
            File file = new File(FILE_PATH);
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            ArrayNode arrayNode = mapper.createArrayNode();
            for (Auction a : AuctionManager.getInstance().getAllAuctions()) {
                ObjectNode node = mapper.createObjectNode();
                node.put("auctionId", a.getId());
                node.put("itemName", a.getItem().getName());
                node.put("itemDesc", a.getItem().getDescription());
                node.put("itemType", a.getItem().getType().toUpperCase());
                node.put("startPrice", a.getItem().getStartPrice());
                node.put("currentHighestBid", a.getCurrentHighestBid());
                node.put("sellerUsername", a.getSeller().getUsername());
                node.put("leaderUsername", a.getCurrentLeader() != null ? a.getCurrentLeader().getUsername() : "");
                node.put("startTime", a.getStartTime().toString());
                node.put("endTime", a.getEndTime().toString());
                arrayNode.add(node);
            }
            mapper.writeValue(file, arrayNode);
        } catch (IOException e) {
            System.err.println("Lỗi lưu file auctions.json: " + e.getMessage());
        }
    }

    public final synchronized void loadAuctions() {
        File file = new File(FILE_PATH);
        if (!file.exists()) {
            return;
        }
        try {
            JsonNode root = mapper.readTree(file);
            if (root.isArray()) {
                for (JsonNode node : root) {
                    String type = node.get("itemType").asText("ELECTRONICS");
                    String name = node.get("itemName").asText();
                    String desc = node.get("itemDesc").asText();
                    double startPrice = node.get("startPrice").asDouble();
                    String sellerUser = node.get("sellerUsername").asText("seller_uet");

                    User u = UserDAO.getInstance().findByUsername(sellerUser);
                    Seller seller = (u instanceof Seller s) ? s : new Seller(sellerUser, "123", sellerUser + "@uet.edu.vn");

                    Item item = ItemFactory.createItem(type, name, desc, startPrice, 12);
                    LocalDateTime start = LocalDateTime.parse(node.get("startTime").asText());
                    LocalDateTime end = LocalDateTime.parse(node.get("endTime").asText());

                    Auction auction = new Auction(item, seller, start, end);
                    if (end.isAfter(LocalDateTime.now())) {
                        auction.startAuction();
                    }
                    AuctionManager.getInstance().addAuction(auction);
                }
            }
        } catch ( Exception e) {
            System.err.println("Lỗi đọc file auctions.json: " + e.getMessage());
        }
    }
}