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
        broadcast(new SocketMessage(
                SocketMessage.TYPE_BID_UPDATE,
                auction.getId(),
                leader,
                auction.getCurrentHighestBid(),
                auction.getEndTime().toString(),
                message
        ));
    }

    public void notifyAuctionClosed(Auction auction, String message) {
        String winner = auction.getCurrentLeader() != null
                ? auction.getCurrentLeader().getUsername() : "Không có";
        broadcast(new SocketMessage(
                SocketMessage.TYPE_AUCTION_CLOSED,
                auction.getId(),
                winner,
                auction.getCurrentHighestBid(),
                auction.getEndTime().toString(),
                message
        ));
    }

    public void notifyChatMessage(String auctionId, String username, String text) {
        broadcast(new SocketMessage(
                SocketMessage.TYPE_CHAT_MESSAGE,
                auctionId,
                username,
                0,
                "",
                text
        ));
    }

    public void notifyOutbidAlert(Auction auction, String previousLeaderUsername) {
        if (previousLeaderUsername == null || previousLeaderUsername.isBlank()) return;
        broadcast(new SocketMessage(
                SocketMessage.TYPE_OUTBID_ALERT,
                auction.getId(),
                previousLeaderUsername,
                auction.getCurrentHighestBid(),
                auction.getEndTime().toString(),
                "Cảnh báo: Bạn vừa bị vượt giá tại phiên " + auction.getItem().getName()
        ));
    }

    private void broadcast(SocketMessage msg) {
        for (AuctionObserver observer : observers) {
            observer.onAuctionUpdated(msg);
        }
    }

    public int getObserverCount() {
        return observers.size();
    }
}
