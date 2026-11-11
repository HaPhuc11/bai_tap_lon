package com.uet.auction.server.service;

import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.Auction;
import com.uet.auction.common.model.AutoBidConfig;
import java.util.PriorityQueue;

public class AutoBidEngine {
    private final PriorityQueue<AutoBidConfig> autoBidQueue = new PriorityQueue<>();

    public synchronized void registerAutoBid(Auction auction, AutoBidConfig config) throws InvalidBidException {
        autoBidQueue.add(config);
        triggerAutoBidding(auction);
    }

    public synchronized void triggerAutoBidding(Auction auction) throws InvalidBidException {
        if (autoBidQueue.isEmpty()) {
            return;
        }

        AutoBidConfig topAuto = autoBidQueue.peek();

        if (autoBidQueue.size() == 1) {
            if (!topAuto.getBidder().equals(auction.getCurrentLeader())) {
                double nextBid = Math.min(topAuto.getMaxBid(), auction.getCurrentHighestBid() + topAuto.getIncrement());
                if (nextBid > auction.getCurrentHighestBid()) {
                    auction.placeBid(topAuto.getBidder(), nextBid);
                }
            }
            return;
        }

        AutoBidConfig first = autoBidQueue.poll();
        AutoBidConfig second = autoBidQueue.peek();
        autoBidQueue.add(first);

        if (Double.compare(first.getMaxBid(), second.getMaxBid()) == 0) {
            if (!first.getBidder().equals(auction.getCurrentLeader()) && first.getMaxBid() > auction.getCurrentHighestBid()) {
                auction.placeBid(first.getBidder(), first.getMaxBid());
            }
        } else {
            double winningAmount = Math.min(first.getMaxBid(), second.getMaxBid() + first.getIncrement());
            if (winningAmount > auction.getCurrentHighestBid()) {
                auction.placeBid(first.getBidder(), winningAmount);
            }
        }
    }
}