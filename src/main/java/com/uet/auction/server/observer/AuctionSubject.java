package com.uet.auction.server.observer;

import com.uet.auction.common.dto.SocketMessage;
import com.uet.auction.common.model.Auction;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class AuctionSubject {
    private static final AuctionSubject instance = new AuctionSubject();
    private final List<AuctionObserver> observers = new CopyOnWriteArrayList<>();

    private AuctionSubject() {
    }

    public static AuctionSubject getInstance() {
        return instance;
    }

    public void addObserver(AuctionObserver observer) {

        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(AuctionObserver observer) {
        observers.remove(observer);
    }

    public void notifyBidUpdated(Auction auction, String message) {
        String leader = auction.getCurrentLeader() != null
                ? auction.getCurrentLeader().getUsername() : "Chưa có";
        SocketMessage update = new SocketMessage(
                "BID_UPDATE",
                auction.getId(),
                leader,
                auction.getCurrentHighestBid(),
                auction.getEndTime().toString(),
                message
        );
        for (AuctionObserver observer : observers) {
            observer.onAuctionUpdated(update);
        }
    }

    public int getObserverCount() {
        return observers.size();
    }
}