package com.uet.auction.server.observer;

import com.uet.auction.common.dto.SocketMessage;

public interface AuctionObserver {
    void onAuctionUpdated(SocketMessage updateMessage);
}