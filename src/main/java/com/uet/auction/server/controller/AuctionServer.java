package com.uet.auction.server.controller;

import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.dao.UserDAO;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AuctionServer {
  public static final int PORT = 8888;
  private final ExecutorService clientPool = Executors.newCachedThreadPool();

  public void start() {
    UserDAO.getInstance();
    AuctionDAO.getInstance();
    System.out.println("=== AUCTION SOCKET SERVER ĐANG CHẠY TẠI CỔNG " + PORT + " ===");

    try (ServerSocket serverSocket = new ServerSocket(PORT)) {
      while (!serverSocket.isClosed()) {
        Socket clientSocket = serverSocket.accept();
        System.out.println("Kết nối mới từ: " + clientSocket.getRemoteSocketAddress());
        clientPool.submit(new ClientHandler(clientSocket));
      }
    } catch (IOException e) {
      System.err.println("Lỗi Server: " + e.getMessage());
    } finally {
      clientPool.shutdown();
    }
  }

  public static void main(String[] args) {
    new AuctionServer().start();
  }
}
