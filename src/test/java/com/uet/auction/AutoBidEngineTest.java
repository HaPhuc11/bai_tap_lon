package com.uet.auction;

import com.uet.auction.common.model.*;
import com.uet.auction.server.service.AutoBidEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class AutoBidEngineTest {
    private Auction auction;
    private AutoBidEngine engine;

    @BeforeEach
    void setUp() {
        Seller seller = new Seller("seller1", "123", "s@uet.edu.vn");
        Item item = ItemFactory.createItem("ELECTRONICS", "iPhone 16 Pro", "Chính hãng", 1000.0, 12);
        auction = new Auction(item, seller, LocalDateTime.now().minusMinutes(1), LocalDateTime.now().plusMinutes(10));
        auction.startAuction();
        engine = new AutoBidEngine();
    }

    @Test
    void testSingleAutoBidIncrementsAboveStartPrice() throws Exception {
        Bidder b1 = new Bidder("bidder1", "123", "b1@uet.edu.vn");
        engine.registerAutoBid(auction, new AutoBidConfig(b1, 1500.0, 50.0));

        assertEquals(1050.0, auction.getCurrentHighestBid());
        assertEquals(b1, auction.getCurrentLeader());
    }

    @Test
    void testTwoAutoBidsCompeteAndHigherMaxWins() throws Exception {
        Bidder b1 = new Bidder("bidder1", "123", "b1@uet.edu.vn");
        Bidder b2 = new Bidder("bidder2", "123", "b2@uet.edu.vn");

        engine.registerAutoBid(auction, new AutoBidConfig(b1, 1500.0, 50.0));
        engine.registerAutoBid(auction, new AutoBidConfig(b2, 2000.0, 100.0));

        assertEquals(b2, auction.getCurrentLeader());
        assertEquals(1600.0, auction.getCurrentHighestBid());
    }

    @Test
    void testEqualMaxBidPrefersEarlierRegistration() throws Exception {
        Bidder b1 = new Bidder("bidder1", "123", "b1@uet.edu.vn");
        Bidder b2 = new Bidder("bidder2", "123", "b2@uet.edu.vn");

        engine.registerAutoBid(auction, new AutoBidConfig(b1, 1500.0, 50.0));
        Thread.sleep(15);
        engine.registerAutoBid(auction, new AutoBidConfig(b2, 1500.0, 50.0));

        assertEquals(b1, auction.getCurrentLeader());
        assertEquals(1500.0, auction.getCurrentHighestBid());
    }

    @Test
    void testAutoBidNeverExceedsMaxBid() throws Exception {
        Bidder b1 = new Bidder("bidder1", "123", "b1@uet.edu.vn");
        engine.registerAutoBid(auction, new AutoBidConfig(b1, 1020.0, 50.0));

        assertEquals(1020.0, auction.getCurrentHighestBid());
        assertTrue(auction.getCurrentHighestBid() <= 1020.0);
    }
}