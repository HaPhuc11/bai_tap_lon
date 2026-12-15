package com.uet.auction.common.util;

import java.nio.charset.StandardCharsets;
import java.util.BitSet;

public class BloomFilter {
    private final BitSet bitSet;
    private final int bitSize;
    private final int hashCount;

    public BloomFilter(int bitSize, int hashCount) {
        this.bitSize = bitSize;
        this.hashCount = hashCount;
        this.bitSet = new BitSet(bitSize);
    }

    public synchronized void add(String value) {
        if (value == null) return;
        for (int seed = 0; seed < hashCount; seed++) {
            bitSet.set(hash(value, seed));
        }
    }

    public synchronized boolean mightContain(String value) {
        if (value == null) return false;
        for (int seed = 0; seed < hashCount; seed++) {
            if (!bitSet.get(hash(value, seed))) {
                return false;
            }
        }
        return true;
    }

    private int hash(String value, int seed) {
        byte[] bytes = value.toLowerCase().getBytes(StandardCharsets.UTF_8);
        int h = 0x811c9dc5 ^ (seed * 31);
        for (byte b : bytes) {
            h ^= (b & 0xff);
            h *= 0x01000193;
        }
        return Math.floorMod(h, bitSize);
    }
}