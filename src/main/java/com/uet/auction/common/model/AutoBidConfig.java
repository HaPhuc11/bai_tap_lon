

package com.uet.auction.common.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class AutoBidConfig implements Comparable<AutoBidConfig>, Serializable {
    private static final long serialVersionUID = 1L;

    private final Bidder bidder;
    private final double maxBid;
    private final double increment;
    private final LocalDateTime registeredAt;

    public AutoBidConfig(Bidder bidder, double maxBid, double increment) {
        this.bidder = bidder;
        this.maxBid = maxBid;
        this.increment = increment;
        this.registeredAt = LocalDateTime.now();
    }

    public Bidder getBidder() {
        return bidder;
    }

    public double getMaxBid() {
        return maxBid;
    }

    public double getIncrement() {
        return increment;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    @Override
    public int compareTo(AutoBidConfig other) {
        int maxBidCompare = Double.compare(other.maxBid, this.maxBid);
        if (maxBidCompare != 0) {
            return maxBidCompare;
        }
        return this.registeredAt.compareTo(other.registeredAt);
    }
}