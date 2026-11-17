package com.uet.auction.common.model;
import com.uet.auction.common.exception.InvalidBidException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;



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

    public synchronized BidTransaction placeBid(Bidder bidder, double amount) throws InvalidBidException {
        if (status != AuctionStatus.RUNNING) {
            throw new InvalidBidException("Phiên đấu giá không ở trạng thái đang diễn ra (Trạng thái hiện tại: " + status + ").");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(endTime)) {
            this.status = AuctionStatus.FINISHED;
            throw new InvalidBidException("Phiên đấu giá đã hết thời gian.");
        }
        if (amount <= currentHighestBid) {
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
    }

    public LocalDateTime getEndTime() {
        return endTime;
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
        return new ArrayList<>(bidHistory);
    }

    public synchronized void startAuction() {
        if (this.status == AuctionStatus.OPEN) {
            this.status = AuctionStatus.RUNNING;
        }
    }

    public synchronized void closeAuction() {
        if (this.status == AuctionStatus.RUNNING) {
            this.status = AuctionStatus.FINISHED;
        }
    }

    public double getCurrentHighestBid() {
        return currentHighestBid;
    }

    public Bidder getCurrentLeader() {
        return currentLeader;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    @Override
    public void printInfo() {
        System.out.printf("Phiên đấu giá [%s] | Sản phẩm: %s | Trạng thái: %s | Giá cao nhất: %.2f | Người dẫn đầu: %s%n",
                getId(), item.getName(), status, currentHighestBid,
                (currentLeader != null ? currentLeader.getUsername() : "Chưa có"));
    }
}