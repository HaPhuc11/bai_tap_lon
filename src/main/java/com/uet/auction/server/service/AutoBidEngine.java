package com.uet.auction.server.service;

import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.Auction;
import com.uet.auction.common.model.AutoBidConfig;
import com.uet.auction.common.model.Bidder;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

public class AutoBidEngine {
    private final Map<String, PriorityQueue<AutoBidConfig>> queuesByAuction = new ConcurrentHashMap<>();

    /**
     * Kiểm tra điều kiện hợp lệ trước khi đăng ký Auto-Bid.
     */
    public static void validateAutoBid(Auction auction, double maxBid, double increment) throws InvalidBidException {
        if (auction == null) {
            throw new InvalidBidException("Không tìm thấy phiên đấu giá.");
        }
        if (!auction.isRunning()) {
            throw new InvalidBidException(
                "Phiên đấu giá không ở trạng thái đang diễn ra (Trạng thái hiện tại: " + auction.getStatusName() + ")."
            );
        }
        if (LocalDateTime.now().isAfter(auction.getEndTime())) {
            auction.closeAuction();
            throw new InvalidBidException("Phiên đấu giá đã hết thời gian.");
        }
        if (Double.isNaN(increment) || Double.isInfinite(increment) || increment <= 0) {
            throw new InvalidBidException("Bước giá (increment) phải lớn hơn 0.");
        }
        if (Double.isNaN(maxBid) || Double.isInfinite(maxBid)) {
            throw new InvalidBidException("Giá tối đa (maxBid) không hợp lệ.");
        }
        double currentHighest = auction.getCurrentHighestBid();
        if (maxBid <= currentHighest) {
            throw new InvalidBidException(
                String.format("Giá tối đa (%.2f) phải lớn hơn giá hiện tại (%.2f).", maxBid, currentHighest)
            );
        }
    }

    public synchronized void registerAutoBid(Auction auction, AutoBidConfig config) throws InvalidBidException {
        if (config == null || config.getBidder() == null) {
            throw new InvalidBidException("Thông tin người đấu giá tự động không hợp lệ.");
        }
        validateAutoBid(auction, config.getMaxBid(), config.getIncrement());

        PriorityQueue<AutoBidConfig> queue = queuesByAuction.computeIfAbsent(auction.getId(), k -> new PriorityQueue<>());
        queue.removeIf(existing -> isSameBidder(existing.getBidder(), config.getBidder()));
        queue.add(config);

        triggerAutoBidding(auction);
    }

    public synchronized void triggerAutoBidding(Auction auction) throws InvalidBidException {
        if (auction == null) {
            return;
        }
        PriorityQueue<AutoBidConfig> queue = queuesByAuction.get(auction.getId());
        if (queue == null || queue.isEmpty()) {
            return;
        }
        if (!auction.isRunning() || LocalDateTime.now().isAfter(auction.getEndTime())) {
            return;
        }

        double currentBid = auction.getCurrentHighestBid();
        Bidder currentLeader = auction.getCurrentLeader();

        queue.removeIf(cfg ->
            cfg.getMaxBid() < currentBid ||
            (Double.compare(cfg.getMaxBid(), currentBid) == 0 && !isSameBidder(cfg.getBidder(), currentLeader))
        );
        if (queue.isEmpty()) {
            return;
        }

        if (queue.size() == 1) {
            placeStepBidIfNotLeader(auction, queue.peek(), currentBid, currentLeader);
            return;
        }

        AutoBidConfig first = queue.poll();
        AutoBidConfig second = queue.peek();
        queue.add(first);

        if (second.getMaxBid() <= currentBid) {
            placeStepBidIfNotLeader(auction, first, currentBid, currentLeader);
            return;
        }

        if (Double.compare(first.getMaxBid(), second.getMaxBid()) == 0) {
            if (first.getMaxBid() > currentBid) {
                auction.placeBid(first.getBidder(), first.getMaxBid());
            }
        } else {
            double winningAmount = Math.min(first.getMaxBid(), second.getMaxBid() + first.getIncrement());
            if (winningAmount > currentBid) {
                auction.placeBid(first.getBidder(), winningAmount);
            }
        }
    }

    private void placeStepBidIfNotLeader(Auction auction, AutoBidConfig auto, double currentBid, Bidder currentLeader)
            throws InvalidBidException {
        if (!isSameBidder(auto.getBidder(), currentLeader)) {
            double nextBid = Math.min(auto.getMaxBid(), currentBid + auto.getIncrement());
            if (nextBid > currentBid) {
                auction.placeBid(auto.getBidder(), nextBid);
            }
        }
    }

    private boolean isSameBidder(Bidder a, Bidder b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return Objects.equals(a.getUsername(), b.getUsername());
    }
}