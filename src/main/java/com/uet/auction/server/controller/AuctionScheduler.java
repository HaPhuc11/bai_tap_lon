package com.uet.auction.server.controller;

import com.uet.auction.common.model.Auction;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.observer.AuctionSubject;
import com.uet.auction.server.service.AuctionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AuctionScheduler {
  private static final Logger logger = LoggerFactory.getLogger(AuctionScheduler.class);
  private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
    Thread t = new Thread(r, "Auction-Expiry-Scheduler");
    t.setDaemon(true);
    return t;
  });

  public void start() {
    scheduler.scheduleAtFixedRate(this::checkExpiredAuctions, 1, 1, TimeUnit.SECONDS);
    logger.info("AuctionScheduler đã khởi chạy (kiểm tra hết hạn phiên mỗi 1 giây)");
  }

  private void checkExpiredAuctions() {
    LocalDateTime now = LocalDateTime.now();
    boolean changed = false;

    for (Auction auction : AuctionManager.getInstance().getAllAuctions()) {
      if (auction.isRunning() && now.isAfter(auction.getEndTime())) {
        auction.closeAuction();
        changed = true;
        String winner = auction.getCurrentLeader() != null
            ? auction.getCurrentLeader().getUsername()
            : "Không có người đặt giá";
        String msg = "Phiên [" + auction.getItem().getName() + "] đã kết thúc. Người thắng: "
            + winner + " ($" + String.format("%.2f", auction.getCurrentHighestBid()) + ")";
        logger.info(msg);
        AuctionSubject.getInstance().notifyBidUpdated(auction, msg);
      }
    }

    if (changed) {
      AuctionDAO.getInstance().saveAuctions();
    }
  }

  public void stop() {
    scheduler.shutdownNow();
    logger.info("AuctionScheduler đã dừng");
  }
}