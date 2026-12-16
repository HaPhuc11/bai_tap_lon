package com.uet.auction.common.model;

import com.uet.auction.common.exception.InvalidBidException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;

class BidTransaction extends Entity {
    private final String auctionId;
    private final Bidder bidder;
    private final double amount;

    public BidTransaction(String auctionId, Bidder bidder, double amount) {
        super();
        this.auctionId = auctionId;
        this.bidder = bidder;
        this.amount = amount;
    }

    public String getAuctionId() {
        return auctionId;
    }

    public Bidder getBidder() {
        return bidder;
    }

    public double getAmount() {
        return amount;
    }

    @Override
    public void printInfo() {
        System.out.printf("Giao dịch [%s] | Người đặt: %s | Mức giá: %.2f | Lúc: %s%n",
            getId(), bidder.getUsername(), amount, getCreateTime());
    }
}

enum AuctionStatus {
    OPEN, RUNNING, FINISHED, PAID, CANCELED
}

public class Auction extends Entity {
    private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock(true);

    private final Item item;
    private final Seller seller;
    private double currentHighestBid;
    private Bidder currentLeader;
    private AuctionStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private final List<BidTransaction> bidHistory;

    public Auction(Item item, Seller seller, LocalDateTime startTime, LocalDateTime endTime) {
        super();
        this.item = item;
        this.seller = seller;
        this.currentHighestBid = item.getStartPrice();
        this.status = AuctionStatus.OPEN;
        this.startTime = startTime;
        this.endTime = endTime;
        this.bidHistory = new ArrayList<>();
    }

    /**
     * Constructor dùng để khôi phục phiên đấu giá từ Database SQLite
     * mà vẫn giữ nguyên auctionId, giá cao nhất, người dẫn đầu và trạng thái cũ.
     */
    public Auction(String id, Item item, Seller seller, LocalDateTime startTime, LocalDateTime endTime,
                   double currentHighestBid, Bidder currentLeader, String statusName) {
        super(id);
        this.item = item;
        this.seller = seller;
        this.startTime = startTime;
        this.endTime = endTime;
        this.currentHighestBid = Math.max(item.getStartPrice(), currentHighestBid);
        this.currentLeader = currentLeader;
        this.bidHistory = new ArrayList<>();
        try {
            this.status = AuctionStatus.valueOf(statusName.toUpperCase());
        } catch (Exception e) {
            this.status = AuctionStatus.OPEN;
        }
    }

    public BidTransaction placeBid(Bidder bidder, double amount) throws InvalidBidException {
        rwLock.writeLock().lock();
        try {
            if (status != AuctionStatus.RUNNING) {
                throw new InvalidBidException("Phiên đấu giá không ở trạng thái đang diễn ra (Trạng thái hiện tại: " + status + ").");
            }
            LocalDateTime now = LocalDateTime.now();
            if (now.isAfter(endTime)) {
                this.status = AuctionStatus.FINISHED;
                throw new InvalidBidException("Phiên đấu giá đã hết thời gian.");
            }
            if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= currentHighestBid) {
                throw new InvalidBidException(
                    String.format("Giá đặt (%.2f) phải lớn hơn giá hiện tại (%.2f).", amount, currentHighestBid)
                );
            }
            if (now.isAfter(this.endTime.minusSeconds(30))) {
                this.endTime = this.endTime.plusSeconds(30);
            }
            this.currentHighestBid = amount;
            this.currentLeader = bidder;
            BidTransaction tx = new BidTransaction(getId(), bidder, amount);
            this.bidHistory.add(tx);
            return tx;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void syncFromServer(double highestBid, Bidder leader, LocalDateTime newEndTime) {
        rwLock.writeLock().lock();
        try {
            if (!Double.isNaN(highestBid) && !Double.isInfinite(highestBid) && highestBid >= this.currentHighestBid) {
                this.currentHighestBid = highestBid;
                if (leader != null) {
                    this.currentLeader = leader;
                }
            }
            if (newEndTime != null && newEndTime.isAfter(this.endTime)) {
                this.endTime = newEndTime;
            }
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void startAuction() {
        rwLock.writeLock().lock();
        try {
            if (this.status == AuctionStatus.OPEN) {
                this.status = AuctionStatus.RUNNING;
            }
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public void closeAuction() {
        rwLock.writeLock().lock();
        try {
            if (this.status == AuctionStatus.RUNNING) {
                this.status = AuctionStatus.FINISHED;
            }
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public boolean markAsPaid() {
        rwLock.writeLock().lock();
        try {
            if (this.status == AuctionStatus.FINISHED && this.currentLeader != null) {
                this.status = AuctionStatus.PAID;
                return true;
            }
            return false;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public boolean cancelAuction() {
        rwLock.writeLock().lock();
        try {
            if (this.status == AuctionStatus.OPEN || this.status == AuctionStatus.RUNNING) {
                this.status = AuctionStatus.CANCELED;
                return true;
            }
            return false;
        } finally {
            rwLock.writeLock().unlock();
        }
    }

    public boolean isRunning() {
        rwLock.readLock().lock();
        try {
            return this.status == AuctionStatus.RUNNING;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public LocalDateTime getEndTime() {
        rwLock.readLock().lock();
        try {
            return endTime;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public Item getItem() {
        return item;
    }

    public Seller getSeller() {
        return seller;
    }

    public List<BidTransaction> getBidHistory() {
        rwLock.readLock().lock();
        try {
            return new ArrayList<>(bidHistory);
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public double getCurrentHighestBid() {
        rwLock.readLock().lock();
        try {
            return currentHighestBid;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public Bidder getCurrentLeader() {
        rwLock.readLock().lock();
        try {
            return currentLeader;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public AuctionStatus getStatus() {
        rwLock.readLock().lock();
        try {
            return status;
        } finally {
            rwLock.readLock().unlock();
        }
    }

    public String getStatusName() {
        rwLock.readLock().lock();
        try {
            return status.name();
        } finally {
            rwLock.readLock().unlock();
        }
    }

    @Override
    public void printInfo() {
        rwLock.readLock().lock();
        try {
            System.out.printf("Phiên đấu giá [%s] | Sản phẩm: %s | Trạng thái: %s | Giá cao nhất: %.2f | Người dẫn đầu: %s%n",
                getId(), item.getName(), status, currentHighestBid,
                (currentLeader != null ? currentLeader.getUsername() : "Chưa có"));
        } finally {
            rwLock.readLock().unlock();
        }
    }
}
