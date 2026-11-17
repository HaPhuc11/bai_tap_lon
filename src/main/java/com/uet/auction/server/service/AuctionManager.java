package com.uet.auction.server.service;

import com.uet.auction.common.model.Auction;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
public class AuctionManager {
    private static volatile AuctionManager instance;
    private final Map<String, Auction> activeAuctions;

    private AuctionManager() {
        this.activeAuctions = new ConcurrentHashMap<>();
    }

    public static AuctionManager getInstance() {
        if (instance == null) {
            synchronized (AuctionManager.class) {
                if (instance == null) {
                    instance = new AuctionManager();
                }
            }
        }
        return instance;
    }

    public void addAuction(Auction auction) {
        activeAuctions.put(auction.getId(), auction);
    }

    public Auction getAuction(String id) {
        return activeAuctions.get(id);
    }
    public Collection<Auction> getAllAuctions() {
        return activeAuctions.values();
    }
}
