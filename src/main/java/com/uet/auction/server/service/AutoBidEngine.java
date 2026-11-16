package com.uet.auction.server.service;

import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.Auction;
import com.uet.auction.common.model.AutoBidConfig;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

public class AutoBidEngine {
    private final Map<String, PriorityQueue<AutoBidConfig>> queuesByAuction = new ConcurrentHashMap<>();

    public synchronized void registerAutoBid(Auction auction, AutoBidConfig config) throws InvalidBidException {
        queuesByAuction.computeIfAbsent(auction.getId(), k -> new PriorityQueue<>()).add(config);
        triggerAutoBidding(auction);
    }

    public synchronized void triggerAutoBidding(Auction auction) throws InvalidBidException {
        PriorityQueue<AutoBidConfig> queue = queuesByAuction.get(auction.getId());
        if (queue == null || queue.isEmpty()) {
            return;
        }

        AutoBidConfig topAuto = queue.peek();

        if (queue.size() == 1) {
            if (!topAuto.getBidder().equals(auction.getCurrentLeader())) {
                double nextBid = Math.min(topAuto.getMaxBid(), auction.getCurrentHighestBid() + topAuto.getIncrement());
                if (nextBid > auction.getCurrentHighestBid()) {
                    auction.placeBid(topAuto.getBidder(), nextBid);
                }
            }
            return;
        }

        AutoBidConfig first = queue.poll();
        AutoBidConfig second = queue.peek();
        queue.add(first);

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