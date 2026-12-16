package com.uet.auction.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.uet.auction.common.dto.SocketMessage;
import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.*;
import com.uet.auction.common.util.ImageStorageUtil;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.dao.UserDAO;
import com.uet.auction.server.observer.AuctionObserver;
import com.uet.auction.server.observer.AuctionSubject;
import com.uet.auction.server.service.AuctionManager;
import com.uet.auction.server.service.AutoBidEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.time.LocalDateTime;

public class ClientHandler implements Runnable, AuctionObserver {
  private static final Logger logger = LoggerFactory.getLogger(ClientHandler.class);
  private static final AutoBidEngine SERVER_AUTO_BID = new AutoBidEngine();
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final Socket clientSocket;
  private PrintWriter out;

  public ClientHandler(Socket socket) {
    this.clientSocket = socket;
  }

  @Override
  public void run() {
    AuctionSubject.getInstance().addObserver(this);
    try (
        BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
        PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true)
    ) {
      this.out = writer;
      String line;
      while ((line = in.readLine()) != null) {
        SocketMessage request = SocketMessage.fromJson(line);
        if (request == null || request.getType() == null) {
          continue;
        }
        switch (request.getType()) {
          case SocketMessage.TYPE_LOGIN_REQUEST -> handleLogin(request);
          case SocketMessage.TYPE_REGISTER_REQUEST -> handleRegister(request);
          case SocketMessage.TYPE_LIST_AUCTIONS_REQUEST -> handleListAuctions();
          case SocketMessage.TYPE_LIST_USERS_REQUEST -> handleListUsers();
          case SocketMessage.TYPE_CREATE_AUCTION_REQUEST -> handleCreateAuction(request);
          case SocketMessage.TYPE_UPDATE_AUCTION_REQUEST -> handleUpdateAuction(request);
          case SocketMessage.TYPE_GET_IMAGE_REQUEST -> handleGetImage(request);
          case SocketMessage.TYPE_BID_REQUEST -> handleBidRequest(request);
          case SocketMessage.TYPE_AUTO_BID_REQUEST -> handleAutoBidRequest(request);
          case SocketMessage.TYPE_CHAT_MESSAGE -> handleChatMessage(request);
          default -> logger.debug("Bỏ qua gói tin không hỗ trợ: {}", request.getType());
        }
      }
    } catch (IOException e) {
      logger.info("Client ngắt kết nối: {}", clientSocket.getRemoteSocketAddress());
    } finally {
      AuctionSubject.getInstance().removeObserver(this);
    }
  }

  private void handleLogin(SocketMessage req) {
    try {
      JsonNode data = MAPPER.readTree(req.getPayload());
      String username = data.path("username").asText("");
      String password = data.path("password").asText("");

      User user = UserDAO.getInstance().authenticate(username, password);
      SocketMessage resp = new SocketMessage(
          SocketMessage.TYPE_LOGIN_RESPONSE,
          "",
          username,
          0,
          "",
          user != null ? "OK" : "FAIL"
      );
      if (user != null) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("username", user.getUsername());
        node.put("email", user.getEmail());
        node.put("role", user.getRole().toUpperCase());
        resp.setPayload(MAPPER.writeValueAsString(node));
      }
      sendMessage(resp);
    } catch (Exception e) {
      sendMessage(new SocketMessage(SocketMessage.TYPE_LOGIN_RESPONSE, "", "", 0, "", "FAIL"));
    }
  }

  private void handleRegister(SocketMessage req) {
    try {
      JsonNode data = MAPPER.readTree(req.getPayload());
      String username = data.path("username").asText("");
      String password = data.path("password").asText("");
      String email = data.path("email").asText("");
      String role = data.path("role").asText("BIDDER").toUpperCase();

      User newUser = "SELLER".equals(role)
          ? new Seller(username, password, email)
          : new Bidder(username, password, email);

      boolean ok = UserDAO.getInstance().registerUser(newUser, password);
      sendMessage(new SocketMessage(
          SocketMessage.TYPE_REGISTER_RESPONSE,
          "",
          username,
          0,
          "",
          ok ? "OK" : "EXISTS"
      ));
    } catch (Exception e) {
      sendMessage(new SocketMessage(
          SocketMessage.TYPE_REGISTER_RESPONSE,
          "",
          "",
          0,
          "",
          "ERROR:" + e.getMessage()
      ));
    }
  }

  private void handleListAuctions() {
    try {
      ArrayNode arr = MAPPER.createArrayNode();
      for (Auction a : AuctionManager.getInstance().getAllAuctions()) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("id", a.getId());
        node.put("itemName", a.getItem().getName());
        node.put("itemDesc", a.getItem().getDescription());
        node.put("itemType", a.getItem().getType().toUpperCase());
        node.put("startPrice", a.getItem().getStartPrice());
        node.put("currentHighestBid", a.getCurrentHighestBid());
        node.put("sellerUsername", a.getSeller().getUsername());
        node.put("leaderUsername", a.getCurrentLeader() != null ? a.getCurrentLeader().getUsername() : "");
        node.put("status", String.valueOf(a.getStatus()));
        node.put("startTime", a.getStartTime().toString());
        node.put("endTime", a.getEndTime().toString());
        node.put("imagePath", a.getItem().getImagePath() != null ? a.getItem().getImagePath() : "");
        arr.add(node);
      }
      SocketMessage resp = new SocketMessage(SocketMessage.TYPE_LIST_AUCTIONS_RESPONSE, "", "", 0, "", "OK");
      resp.setPayload(MAPPER.writeValueAsString(arr));
      sendMessage(resp);
    } catch (Exception e) {
      logger.error("Lỗi gửi danh sách phiên: {}", e.getMessage(), e);
    }
  }

  private void handleListUsers() {
    try {
      ArrayNode arr = MAPPER.createArrayNode();
      for (User u : UserDAO.getInstance().getAllUsers()) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("id", u.getId());
        node.put("username", u.getUsername());
        node.put("email", u.getEmail());
        node.put("role", u.getRole().toUpperCase());
        arr.add(node);
      }
      SocketMessage resp = new SocketMessage(SocketMessage.TYPE_LIST_USERS_RESPONSE, "", "", 0, "", "OK");
      resp.setPayload(MAPPER.writeValueAsString(arr));
      sendMessage(resp);
    } catch (Exception e) {
      logger.error("Lỗi gửi danh sách người dùng: {}", e.getMessage(), e);
    }
  }

  private void handleCreateAuction(SocketMessage req) {
    try {
      JsonNode data = MAPPER.readTree(req.getPayload());
      String type = data.path("type").asText("");
      String name = data.path("name").asText("");
      String desc = data.path("desc").asText("");
      double price = data.path("price").asDouble(0);
      String extraStr = data.has("extra") ? data.get("extra").asText("") : "";
      int durationMinutes = data.path("durationMinutes").asInt(15);
      String sellerUsername = data.path("sellerUsername").asText("seller_uet");
      String imagePath = data.has("imagePath") ? data.get("imagePath").asText("") : "";
      String imageData = data.has("imageData") ? data.get("imageData").asText("") : "";

      Item item = ItemFactory.createItem(type, name, desc, price, extraStr);
      applyIncomingImage(item, imagePath, imageData);

      User u = UserDAO.getInstance().findByUsername(sellerUsername);
      Seller seller = (u instanceof Seller s) ? s : new Seller(sellerUsername, "123", sellerUsername + "@uet.edu.vn");
      seller.addItem(item);

      Auction auction = new Auction(item, seller, LocalDateTime.now(), LocalDateTime.now().plusMinutes(durationMinutes));
      auction.startAuction();

      AuctionManager.getInstance().addAuction(auction);
      AuctionDAO.getInstance().saveAuctions();

      sendMessage(new SocketMessage(
          SocketMessage.TYPE_CREATE_AUCTION_RESPONSE,
          auction.getId(),
          sellerUsername,
          price,
          auction.getEndTime().toString(),
          "OK"
      ));
    } catch (Exception e) {
      sendMessage(new SocketMessage(
          SocketMessage.TYPE_CREATE_AUCTION_RESPONSE,
          "",
          "",
          0,
          "",
          "ERROR:" + e.getMessage()
      ));
    }
  }

<<<<<<< Updated upstream
  private Bidder resolveBidder(String username) {
    User user = UserDAO.getInstance().findByUsername(username);
    return (user instanceof Bidder b)
        ? b
        : new Bidder(username, "123", username + "@uet.edu.vn");
=======
  private void handleUpdateAuction(SocketMessage req) {
    try {
      JsonNode data = MAPPER.readTree(req.getPayload());
      String auctionId = req.getAuctionId() != null && !req.getAuctionId().isBlank()
          ? req.getAuctionId()
          : data.path("auctionId").asText("");
      Auction auction = AuctionManager.getInstance().getAuction(auctionId);
      if (auction == null) {
        sendMessage(new SocketMessage(SocketMessage.TYPE_UPDATE_AUCTION_RESPONSE, auctionId, "", 0, "", "ERROR:Không tìm thấy phiên đấu giá"));
        return;
      }
      if (auction.getCurrentLeader() != null) {
        sendMessage(new SocketMessage(SocketMessage.TYPE_UPDATE_AUCTION_RESPONSE, auctionId, "", 0, "", "ERROR:Không thể sửa sản phẩm đã có người đặt giá"));
        return;
      }

      String name = data.path("name").asText("");
      String desc = data.path("desc").asText("");
      double price = data.path("price").asDouble(auction.getItem().getStartPrice());
      String imagePath = data.has("imagePath") ? data.get("imagePath").asText("") : "";
      String imageData = data.has("imageData") ? data.get("imageData").asText("") : "";

      if (!name.isBlank()) {
        auction.getItem().setName(name);
      }
      auction.getItem().setDescription(desc);
      auction.getItem().setStartPrice(price);
      applyIncomingImage(auction.getItem(), imagePath, imageData);

      AuctionDAO.getInstance().saveAuctions();
      sendMessage(new SocketMessage(SocketMessage.TYPE_UPDATE_AUCTION_RESPONSE, auctionId, req.getUsername(), price, "", "OK"));
    } catch (Exception e) {
      sendMessage(new SocketMessage(SocketMessage.TYPE_UPDATE_AUCTION_RESPONSE, req.getAuctionId(), "", 0, "", "ERROR:" + e.getMessage()));
    }
  }

  private void handleGetImage(SocketMessage req) {
    String auctionId = req.getAuctionId() != null ? req.getAuctionId() : "";
    try {
      String requestedPath = "";
      if (req.getPayload() != null && !req.getPayload().isBlank()) {
        JsonNode data = MAPPER.readTree(req.getPayload());
        requestedPath = data.path("imagePath").asText("");
      }

      Auction auction = !auctionId.isBlank() ? AuctionManager.getInstance().getAuction(auctionId) : null;
      String imagePath = auction != null && auction.getItem().getImagePath() != null
          ? auction.getItem().getImagePath()
          : requestedPath;
      String imageData = auction != null ? auction.getItem().getImageData() : null;

      if ((imageData == null || imageData.isBlank()) && imagePath != null && !imagePath.isBlank()) {
        imageData = ImageStorageUtil.encodeFileToBase64(imagePath);
        if (auction != null && imageData != null && !imageData.isBlank()) {
          auction.getItem().setImageData(imageData);
        }
      }

      ObjectNode node = MAPPER.createObjectNode();
      node.put("imagePath", imagePath != null ? imagePath : "");
      node.put("imageData", imageData != null ? imageData : "");

      SocketMessage resp = new SocketMessage(
          SocketMessage.TYPE_GET_IMAGE_RESPONSE,
          auctionId,
          "",
          0,
          "",
          (imageData != null && !imageData.isBlank()) ? "OK" : "NOT_FOUND"
      );
      resp.setPayload(MAPPER.writeValueAsString(node));
      sendMessage(resp);
    } catch (Exception e) {
      sendMessage(new SocketMessage(SocketMessage.TYPE_GET_IMAGE_RESPONSE, auctionId, "", 0, "", "ERROR"));
    }
  }

  private void applyIncomingImage(Item item, String imagePath, String imageData) {
    if (imageData != null && !imageData.isBlank()) {
      String serverFileName = ImageStorageUtil.ensureUniqueServerFileName(imagePath);
      String savedPath = ImageStorageUtil.saveBase64Image(imageData, serverFileName);
      item.setImageData(imageData);
      item.setImagePath(savedPath != null ? savedPath : ImageStorageUtil.normalizePath(imagePath));
    } else if (imagePath != null && !imagePath.isBlank()) {
      item.setImagePath(ImageStorageUtil.normalizePath(imagePath));
    }
>>>>>>> Stashed changes
  }

  private void handleBidRequest(SocketMessage req) {
    Auction auction = AuctionManager.getInstance().getAuction(req.getAuctionId());
    if (auction == null) {
      sendError(req.getAuctionId(), "Không tìm thấy phiên đấu giá!");
      return;
    }

    Bidder bidder = resolveBidder(req.getUsername());

    try {
      String previousLeader;
      String finalLeader;
      double finalAmount;
      synchronized (auction) {
        previousLeader = auction.getCurrentLeader() != null ? auction.getCurrentLeader().getUsername() : null;
        auction.placeBid(bidder, req.getAmount());
        AuctionDAO.getInstance().saveBidTransaction(auction.getId(), bidder.getUsername(), req.getAmount());

        SERVER_AUTO_BID.triggerAutoBidding(auction);
        AuctionDAO.getInstance().saveAuctions();

        finalLeader = auction.getCurrentLeader() != null ? auction.getCurrentLeader().getUsername() : null;
        finalAmount = auction.getCurrentHighestBid();
        if (finalAmount > req.getAmount() && finalLeader != null) {
          AuctionDAO.getInstance().saveBidTransaction(auction.getId(), finalLeader, finalAmount);
        }
      }

      if (previousLeader != null && !previousLeader.equals(finalLeader)) {
        AuctionSubject.getInstance().notifyOutbidAlert(auction, previousLeader);
      }
      if (finalLeader != null && !bidder.getUsername().equals(finalLeader)) {
        AuctionSubject.getInstance().notifyOutbidAlert(auction, bidder.getUsername());
      }
      String suffix = finalAmount > req.getAmount() ? " (Auto-Bid)" : "";
      AuctionSubject.getInstance().notifyBidUpdated(
          auction,
          (finalLeader != null ? finalLeader : bidder.getUsername()) + " đang dẫn đầu với mức giá: $" + finalAmount + suffix
      );
    } catch (InvalidBidException e) {
      sendError(auction.getId(), e.getMessage());
    }
  }

  private void handleAutoBidRequest(SocketMessage req) {
    Auction auction = AuctionManager.getInstance().getAuction(req.getAuctionId());
    if (auction == null) {
      sendError(req.getAuctionId(), "Không tìm thấy phiên đấu giá!");
      return;
    }

    Bidder bidder = resolveBidder(req.getUsername());

    try {
      double maxBid = req.getAmount();
      double increment = 0;
      if (req.getPayload() != null && !req.getPayload().isBlank()) {
        JsonNode data = MAPPER.readTree(req.getPayload());
        if (data.has("maxBid")) {
          maxBid = data.get("maxBid").asDouble(maxBid);
        }
        increment = data.path("increment").asDouble(0);
      }

      double beforeBid;
      double afterBid;
      String previousLeader;
      String newLeader;
      synchronized (auction) {
        beforeBid = auction.getCurrentHighestBid();
        previousLeader = auction.getCurrentLeader() != null ? auction.getCurrentLeader().getUsername() : null;

        AutoBidConfig config = new AutoBidConfig(bidder, maxBid, increment);
        SERVER_AUTO_BID.registerAutoBid(auction, config);

        afterBid = auction.getCurrentHighestBid();
        newLeader = auction.getCurrentLeader() != null ? auction.getCurrentLeader().getUsername() : null;
        if (afterBid > beforeBid) {
          AuctionDAO.getInstance().saveAuctions();
          if (newLeader != null) {
            AuctionDAO.getInstance().saveBidTransaction(auction.getId(), newLeader, afterBid);
          }
        }
      }

      if (afterBid > beforeBid) {
        if (previousLeader != null && !previousLeader.equals(newLeader)) {
          AuctionSubject.getInstance().notifyOutbidAlert(auction, previousLeader);
        }
        AuctionSubject.getInstance().notifyBidUpdated(
            auction,
            (newLeader != null ? newLeader : bidder.getUsername()) + " đang dẫn đầu với mức giá: $" + afterBid + " (Auto-Bid)"
        );
      }

      sendMessage(new SocketMessage(
          SocketMessage.TYPE_AUTO_BID_RESPONSE,
          auction.getId(),
          bidder.getUsername(),
          maxBid,
          auction.getEndTime().toString(),
          "OK"
      ));
    } catch (InvalidBidException e) {
      sendError(auction.getId(), e.getMessage());
    } catch (Exception e) {
      sendError(auction.getId(), "Dữ liệu Auto-Bid không hợp lệ: " + e.getMessage());
    }
  }

  private void handleChatMessage(SocketMessage req) {
    Auction auction = AuctionManager.getInstance().getAuction(req.getAuctionId());
    if (auction == null) return;
    logger.info("[Chat][{}] {}: {}", req.getAuctionId(), req.getUsername(), req.getMessage());
    AuctionSubject.getInstance().notifyChatMessage(req.getAuctionId(), req.getUsername(), req.getMessage());
  }

  private void sendError(String auctionId, String errorMsg) {
    sendMessage(new SocketMessage(SocketMessage.TYPE_ERROR, auctionId, "", 0, "", errorMsg));
  }

  private synchronized void sendMessage(SocketMessage msg) {
    if (out != null) {
      out.println(msg.toJson());
    }
  }

  @Override
  public void onAuctionUpdated(SocketMessage updateMessage) {
    sendMessage(updateMessage);
  }
}