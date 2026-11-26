package com.uet.auction;

import com.uet.auction.common.dto.SocketMessage;
import com.uet.auction.common.model.*;
import com.uet.auction.server.observer.AuctionObserver;
import com.uet.auction.server.observer.AuctionSubject;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

public class ObserverAndDtoTest {

    @Test
    void testSocketMessageJsonSerialization() {
        SocketMessage original = new SocketMessage(
                "BID_UPDATE", "auc-01", "bidder_uet", 1550.0, "2026-12-01T12:00:00", "Đặt giá thành công"
        );
        String json = original.toJson();
        SocketMessage restored = SocketMessage.fromJson(json);

        assertNotNull(restored);
        assertEquals("BID_UPDATE", restored.getType());
        assertEquals("bidder_uet", restored.getUsername());
        assertEquals(1550.0, restored.getAmount());
    }

    @Test
    void testObserverRealtimeNotification() throws Exception {
        Seller seller = new Seller("seller_test", "123", "seller@uet.edu.vn");
        Bidder bidder = new Bidder("bidder_test", "123", "bidder@uet.edu.vn");
        Item item = ItemFactory.createItem("ELECTRONICS", "Laptop Gaming", "Core i9", 1000.0, 24);
        Auction auction = new Auction(item, seller, LocalDateTime.now().minusMinutes(1), LocalDateTime.now().plusMinutes(10));
        auction.startAuction();

        AtomicReference<SocketMessage> receivedUpdate = new AtomicReference<>();
        AuctionObserver clientObserver = receivedUpdate::set;

        AuctionSubject.getInstance().addObserver(clientObserver);
        try {
            auction.placeBid(bidder, 1250.0);
            AuctionSubject.getInstance().notifyBidUpdated(auction, "Có giá đấu mới");

            assertNotNull(receivedUpdate.get(), "Observer phải nhận được thông báo realtime!");
            assertEquals(1250.0, receivedUpdate.get().getAmount());
            assertEquals("bidder_test", receivedUpdate.get().getUsername());
        } finally {
            AuctionSubject.getInstance().removeObserver(clientObserver);
        }
    }
}