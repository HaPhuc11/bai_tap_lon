package com.uet.auction;

import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class ItemFactoryAndModelTest {

    @Test
    void testItemFactoryCreatesAllThreeTypes() {
        Item elec = ItemFactory.createItem("ELECTRONICS", "Laptop", "Mỏng nhẹ", 1000.0, 24);
        Item art = ItemFactory.createItem("ART", "Tranh Lụa", "Cổ điển", 500.0, "Nguyễn Phan Chánh");
        Item vehicle = ItemFactory.createItem("VEHICLE", "VinFast VF8", "Xe điện", 20000.0, null);

        assertEquals("Electronics", elec.getType());
        assertEquals("Art", art.getType());
        assertEquals("Vehicle", vehicle.getType());
    }

    @Test
    void testItemFactoryThrowsOnUnknownType() {
        assertThrows(IllegalArgumentException.class, () ->
                ItemFactory.createItem("FOOD", "Bánh mì", "Nóng giòn", 10.0, null));
    }

    @Test
    void testNegativeStartPriceThrowsException() {
        assertThrows(IllegalArgumentException.class, () ->
                ItemFactory.createItem("ART", "Tranh", "Mô tả", -50.0, "Tác giả"));

        Item valid = ItemFactory.createItem("ART", "Tranh", "Mô tả", 100.0, "Tác giả");
        assertThrows(IllegalArgumentException.class, () -> valid.setStartPrice(-1.0));
    }

    @Test
    void testAuctionFullLifecycleAndInvalidBidExceptions() throws Exception {
        Seller seller = new Seller("seller", "123", "s@uet.edu.vn");
        Bidder bidder = new Bidder("bidder", "123", "b@uet.edu.vn");
        Item item = ItemFactory.createItem("ELECTRONICS", "GPU", "New", 500.0, 36);
        Auction auction = new Auction(item, seller, LocalDateTime.now().minusMinutes(1), LocalDateTime.now().plusMinutes(5));

        // Chưa start -> ném InvalidBidException
        assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder, 600.0));

        auction.startAuction();
        // Đặt giá <= giá hiện tại -> ném InvalidBidException
        assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder, 500.0));

        // Đặt giá hợp lệ
        auction.placeBid(bidder, 650.0);
        assertEquals(650.0, auction.getCurrentHighestBid());

        // Đóng phiên -> xác nhận thanh toán PAID
        auction.closeAuction();
        assertTrue(auction.markAsPaid());
        assertEquals("PAID", auction.getStatusName());
    }

    @Test
    void testCancelAuctionLifecycle() {
        Seller seller = new Seller("seller", "123", "s@uet.edu.vn");
        Item item = ItemFactory.createItem("ART", "Tượng gỗ", "Thủ công", 300.0, "Nghệ nhân");
        Auction auction = new Auction(item, seller, LocalDateTime.now(), LocalDateTime.now().plusMinutes(10));
        auction.startAuction();

        assertTrue(auction.cancelAuction());
        assertEquals("CANCELED", auction.getStatusName());
        assertFalse(auction.markAsPaid());
    }
}