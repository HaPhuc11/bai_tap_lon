package com.uet.auction;

import com.uet.auction.common.model.Bidder;
import com.uet.auction.common.model.User;
import com.uet.auction.common.util.BloomFilter;
import com.uet.auction.common.util.PasswordHasher;
import com.uet.auction.server.dao.IAuctionRepository;
import com.uet.auction.server.dao.IUserRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class SecurityAndMockRepositoryTest {

    @Test
    void testBCryptPasswordHashAndVerify() {
        String raw = "uet_secret_2026";
        String hash = PasswordHasher.hash(raw);

        assertNotEquals(raw, hash);
        assertTrue(hash.startsWith("$2a$"));
        assertTrue(PasswordHasher.verify(raw, hash));
        assertFalse(PasswordHasher.verify("wrong_password", hash));
    }

    @Test
    void testBloomFilterDetectsInsertedUsernames() {
        BloomFilter filter = new BloomFilter(2048, 3);
        filter.add("pykkachu");
        filter.add("seller_uet");

        assertTrue(filter.mightContain("pykkachu"));
        assertTrue(filter.mightContain("seller_uet"));
        assertFalse(filter.mightContain("non_existent_user_xyz_999"));
    }

    @Test
    void testMockUserRepositoryAuthentication() {
        IUserRepository mockRepo = mock(IUserRepository.class);
        Bidder expected = new Bidder("bidder1", "123", "bidder1@uet.edu.vn");

        when(mockRepo.authenticate("bidder1", "123")).thenReturn(expected);
        when(mockRepo.authenticate("bidder1", "wrong")).thenReturn(null);

        User ok = mockRepo.authenticate("bidder1", "123");
        User fail = mockRepo.authenticate("bidder1", "wrong");

        assertNotNull(ok);
        assertEquals("bidder1", ok.getUsername());
        assertNull(fail);
        verify(mockRepo, times(1)).authenticate("bidder1", "123");
    }

    @Test
    void testMockAuctionRepositorySaveBidTransaction() {
        IAuctionRepository mockAuctionRepo = mock(IAuctionRepository.class);

        mockAuctionRepo.saveBidTransaction("auc-123", "bidder1", 1500.0);
        mockAuctionRepo.saveAuctions();

        verify(mockAuctionRepo, times(1)).saveBidTransaction("auc-123", "bidder1", 1500.0);
        verify(mockAuctionRepo, times(1)).saveAuctions();
    }
}