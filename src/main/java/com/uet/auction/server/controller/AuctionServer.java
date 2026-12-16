package com.uet.auction.server.controller;

import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.dao.UserDAO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AuctionServer {
  private static final Logger logger = LoggerFactory.getLogger(AuctionServer.class);
  public static final int PORT = 8888;
  private final ExecutorService clientPool = Executors.newCachedThreadPool();
  private final AuctionScheduler scheduler = new AuctionScheduler();

  public void start() {
    UserDAO.getInstance();
    AuctionDAO.getInstance();
    scheduler.start();
    logger.info(" Auction Socket Server Đang Chạy Tại Cổng {} ", PORT);

    try (ServerSocket serverSocket = new ServerSocket(PORT)) {
      while (!serverSocket.isClosed()) {
        Socket clientSocket = serverSocket.accept();
        logger.info("Kết nối mới từ: {}", clientSocket.getRemoteSocketAddress());
        clientPool.submit(new ClientHandler(clientSocket));
      }
    } catch (IOException e) {
      logger.error("Lỗi Server: {}", e.getMessage(), e);
    } finally {
      scheduler.stop();
      clientPool.shutdown();
    }
  }

  public static void main(String[] args) {
    TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    new AuctionServer().start();
  }
}