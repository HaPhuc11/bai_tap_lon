package com.uet.auction.server.dao;

public interface IAuctionRepository {
    void saveAuctions();
    void loadAuctions();
    void saveBidTransaction(String auctionId, String bidderUsername, double amount);
}