package com.uet.auction;


import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class AuctionConcurrencyTest {
    private Auction auction;
    private Seller seller;

    @BeforeEach
    void setUp() {
        seller = new Seller("seller_uet", "pass123");
        Item item = ItemFactory.createItem("ELECTRONICS", "RTX 4090", "Card đồ họa", 1000.0, 36);
        auction = new Auction(item, seller, LocalDateTime.now().minusMinutes(5), LocalDateTime.now().plusSeconds(20));
        auction.startAuction();
    }

    @Test
    void testConcurrentBiddingAndAntiSniping() throws InterruptedException {
        int numberOfThreads = 50;
        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch readyLatch = new CountDownLatch(numberOfThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numberOfThreads);

        LocalDateTime initialEndTime = auction.getEndTime();
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 1; i <= numberOfThreads; i++) {
            final int bidIndex = i;
            executor.submit(() -> {
                Bidder bidder = new Bidder("bidder_" + bidIndex, "pass");
                double bidAmount = 1000.0 + (bidIndex * 10.0); // Giá từ 1010 đến 1500
                readyLatch.countDown();
                try {
                    startLatch.await();
                    auction.placeBid(bidder, bidAmount);
                    successCount.incrementAndGet();
                } catch (InvalidBidException | InterruptedException ignored) {
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await();     
        startLatch.countDown();  
        doneLatch.await();       
        executor.shutdown();

        assertEquals(1500.0, auction.getCurrentHighestBid(), "Giá cao nhất phải thuộc về luồng đặt 1500.0!");
        assertEquals("bidder_50", auction.getCurrentLeader().getUsername(), "Người dẫn đầu phải là bidder_50!");

        assertTrue(auction.getEndTime().isAfter(initialEndTime), "Thời gian đóng phiên phải được tự động gia hạn!");
    }
}
