package com.uet.auction.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.uet.auction.common.dto.SocketMessage;
import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.*;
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
          case SocketMessage.TYPE_BID_REQUEST -> handleBidRequest(request);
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

      Item item = ItemFactory.createItem(type, name, desc, price, extraStr);

      if (!imagePath.isBlank()) {
        item.setImagePath(imagePath);
      }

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

  private void handleBidRequest(SocketMessage req) {
    Auction auction = AuctionManager.getInstance().getAuction(req.getAuctionId());
    if (auction == null) {
      sendError(req.getAuctionId(), "Không tìm thấy phiên đấu giá!");
      return;
    }

    User user = UserDAO.getInstance().findByUsername(req.getUsername());
    Bidder bidder = (user instanceof Bidder b)
        ? b
        : new Bidder(req.getUsername(), "123", req.getUsername() + "@uet.edu.vn");

    try {
      String previousLeader = auction.getCurrentLeader() != null ? auction.getCurrentLeader().getUsername() : null;
      auction.placeBid(bidder, req.getAmount());
      SERVER_AUTO_BID.triggerAutoBidding(auction);
      AuctionDAO.getInstance().saveAuctions();
      AuctionDAO.getInstance().saveBidTransaction(auction.getId(), bidder.getUsername(), req.getAmount());

      if (previousLeader != null && !previousLeader.equals(auction.getCurrentLeader().getUsername())) {
        AuctionSubject.getInstance().notifyOutbidAlert(auction, previousLeader);
      }
      AuctionSubject.getInstance().notifyBidUpdated(
          auction,
          auction.getCurrentLeader().getUsername() + " đang dẫn đầu với mức giá: $" + auction.getCurrentHighestBid()
      );
    } catch (InvalidBidException e) {
      sendError(auction.getId(), e.getMessage());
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