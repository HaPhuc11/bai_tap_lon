package com.uet.auction.server.controller;

import com.uet.auction.common.dto.SocketMessage;
import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.Auction;
import com.uet.auction.common.model.Bidder;
import com.uet.auction.common.model.User;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.dao.UserDAO;
import com.uet.auction.server.observer.AuctionObserver;
import com.uet.auction.server.observer.AuctionSubject;
import com.uet.auction.server.service.AuctionManager;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler implements Runnable, AuctionObserver {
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
        if (request != null && "BID_REQUEST".equals(request.getType())) {
          handleBidRequest(request);
        }
      }
    } catch (IOException e) {
      System.out.println("Client ngắt kết nối: " + clientSocket.getRemoteSocketAddress());
    } finally {
      AuctionSubject.getInstance().removeObserver(this);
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
        ? b : new Bidder(req.getUsername(), "123", req.getUsername() + "@uet.edu.vn");

    try {
      auction.placeBid(bidder, req.getAmount());
      AuctionDAO.getInstance().saveAuctions();
      AuctionSubject.getInstance().notifyBidUpdated(
          auction,
          bidder.getUsername() + " vừa đặt mức giá mới: $" + req.getAmount()
      );
    } catch (InvalidBidException e) {
      sendError(auction.getId(), e.getMessage());
    }
  }

  private void sendError(String auctionId, String errorMsg) {
    if (out != null) {
      SocketMessage err = new SocketMessage("ERROR", auctionId, "", 0, "", errorMsg);
      out.println(err.toJson());
    }
  }

  @Override
  public void onAuctionUpdated(SocketMessage updateMessage) {
    if (out != null) {
      out.println(updateMessage.toJson());
    }
  }
}
