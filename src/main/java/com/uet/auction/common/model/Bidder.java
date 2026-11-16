package com.uet.auction.common.model;

import java.util.ArrayList;
import java.util.List;

public class Bidder extends User {

    private final List<String> participatedAuctions;

    public Bidder(String username, String password, String email) {
        super(username, password, email);
        this.participatedAuctions = new ArrayList<>();
    }
    public Bidder(String username, String password) {
        this(username, password, username + "@auction.uet.vn");
    }
    @Override
    public String getRole() {
        return "BIDDER";
    }

    public void joinAuction(String auctionId) {
        if (auctionId == null || auctionId.isBlank()) {
            throw new IllegalArgumentException("Mã phiên đấu giá không được để trống!");
        }

        if (!participatedAuctions.contains(auctionId)) {
            participatedAuctions.add(auctionId);
        }
    }

    public List<String> getParticipatedAuctions() {
        return new ArrayList<>(participatedAuctions);
    }

    public void placeBid(String auctionId, double amount) {
        if (auctionId == null || auctionId.isBlank()) {
            throw new IllegalArgumentException("Mã phiên đấu giá không được để trống!");
        }

        if (amount <= 0) {
            throw new IllegalArgumentException("Giá đấu phải lớn hơn 0!");
        }

        if (!participatedAuctions.contains(auctionId)) {
            throw new IllegalStateException("Người đấu giá chưa tham gia phiên đấu giá này!");
        }
    }
}
