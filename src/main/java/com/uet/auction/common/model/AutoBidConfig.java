

package com.uet.auction.common.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

public class AutoBidConfig implements Comparable<AutoBidConfig>, Serializable {
    private static final long serialVersionUID = 1L;
    private static final AtomicLong SEQUENCE_GENERATOR = new AtomicLong(0);

    private final Bidder bidder;
    private final double maxBid;
    private final double increment;
    private final LocalDateTime registeredAt;
    private final long sequence;

    public AutoBidConfig(Bidder bidder, double maxBid, double increment) {
        this.bidder = bidder;
        this.maxBid = maxBid;
        this.increment = increment;
        this.registeredAt = LocalDateTime.now();
        this.sequence = SEQUENCE_GENERATOR.incrementAndGet();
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
        int timeCompare = this.registeredAt.compareTo(other.registeredAt);
        if (timeCompare != 0) {
            return timeCompare;
        }
        return Long.compare(this.sequence, other.sequence);
    }
}