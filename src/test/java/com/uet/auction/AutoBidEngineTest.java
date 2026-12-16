package com.uet.auction;

import com.uet.auction.common.exception.InvalidBidException;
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

    @Test
    void testRejectsMaxBidLessThanOrEqualToCurrentPrice() throws Exception {
        Bidder manual = new Bidder("manual1", "123", "m1@uet.edu.vn");
        Bidder autoBidder = new Bidder("bidder1", "123", "b1@uet.edu.vn");
        auction.placeBid(manual, 6000.0);

        assertThrows(InvalidBidException.class, () ->
                engine.registerAutoBid(auction, new AutoBidConfig(autoBidder, 5000.0, 100.0)));
        assertThrows(InvalidBidException.class, () ->
                engine.registerAutoBid(auction, new AutoBidConfig(autoBidder, 6000.0, 100.0)));

        assertEquals(6000.0, auction.getCurrentHighestBid());
        assertEquals(manual, auction.getCurrentLeader());
    }

    @Test
    void testRejectsNonPositiveIncrement() {
        Bidder b1 = new Bidder("bidder1", "123", "b1@uet.edu.vn");

        assertThrows(InvalidBidException.class, () ->
                engine.registerAutoBid(auction, new AutoBidConfig(b1, 1500.0, 0.0)));
        assertThrows(InvalidBidException.class, () ->
                engine.registerAutoBid(auction, new AutoBidConfig(b1, 1500.0, -50.0)));
    }

    @Test
    void testReactivatingAutoBidBySameBidderDoesNotSelfCompete() throws Exception {
        Bidder manual = new Bidder("manual1", "123", "m1@uet.edu.vn");
        auction.placeBid(manual, 5000.0);

        Bidder b2First = new Bidder("bidder2", "123", "b2@uet.edu.vn");
        engine.registerAutoBid(auction, new AutoBidConfig(b2First, 6000.0, 100.0));
        assertEquals(5100.0, auction.getCurrentHighestBid());
        assertEquals("bidder2", auction.getCurrentLeader().getUsername());

        // Kích hoạt lại lần 2 (kể cả qua instance Bidder mới cùng username) không được tự đấu với chính mình
        Bidder b2Second = new Bidder("bidder2", "123", "b2@uet.edu.vn");
        engine.registerAutoBid(auction, new AutoBidConfig(b2Second, 6000.0, 100.0));
        assertEquals(5100.0, auction.getCurrentHighestBid());

        // Nâng maxBid khi đang dẫn đầu cũng không tự nhảy giá
        engine.registerAutoBid(auction, new AutoBidConfig(b2Second, 7000.0, 100.0));
        assertEquals(5100.0, auction.getCurrentHighestBid());
        assertEquals("bidder2", auction.getCurrentLeader().getUsername());
    }

    @Test
    void testLowerExhaustedAutoBidDoesNotBlockHigherAutoBid() throws Exception {
        Bidder b1 = new Bidder("bidder1", "123", "b1@uet.edu.vn");
        Bidder b2 = new Bidder("bidder2", "123", "b2@uet.edu.vn");
        Bidder b3 = new Bidder("bidder3", "123", "b3@uet.edu.vn");

        engine.registerAutoBid(auction, new AutoBidConfig(b1, 3000.0, 100.0));
        assertEquals(1100.0, auction.getCurrentHighestBid());

        auction.placeBid(b2, 5000.0);
        assertEquals(5000.0, auction.getCurrentHighestBid());

        engine.registerAutoBid(auction, new AutoBidConfig(b3, 7000.0, 100.0));
        assertEquals(5100.0, auction.getCurrentHighestBid());
        assertEquals(b3, auction.getCurrentLeader());
    }

    @Test
    void testAutoBidDefendsAgainstManualBidAndStopsAtMax() throws Exception {
        Bidder b1 = new Bidder("bidder1", "123", "b1@uet.edu.vn");
        Bidder b2 = new Bidder("bidder2", "123", "b2@uet.edu.vn");

        engine.registerAutoBid(auction, new AutoBidConfig(b1, 5000.0, 100.0));
        assertEquals(1100.0, auction.getCurrentHighestBid());

        auction.placeBid(b2, 3000.0);
        engine.triggerAutoBidding(auction);
        assertEquals(3100.0, auction.getCurrentHighestBid());
        assertEquals(b1, auction.getCurrentLeader());

        auction.placeBid(b2, 5000.0);
        engine.triggerAutoBidding(auction);
        assertEquals(5000.0, auction.getCurrentHighestBid());
        assertEquals(b2, auction.getCurrentLeader());
    }

    @Test
    void testSyncFromServerNeverRegressesHighestBid() {
        Bidder leader1 = new Bidder("bidder1", "123", "b1@uet.edu.vn");
        Bidder leader2 = new Bidder("bidder2", "123", "b2@uet.edu.vn");

        auction.syncFromServer(5000.0, leader1, LocalDateTime.now().plusMinutes(15));
        assertEquals(5000.0, auction.getCurrentHighestBid());
        assertEquals("bidder1", auction.getCurrentLeader().getUsername());

        auction.syncFromServer(3000.0, leader2, null);
        assertEquals(5000.0, auction.getCurrentHighestBid());
        assertEquals("bidder1", auction.getCurrentLeader().getUsername());
    }
}