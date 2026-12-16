package com.uet.auction.common.dto;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class SocketMessage {
    public static final String TYPE_BID_REQUEST = "BID_REQUEST";
    public static final String TYPE_BID_UPDATE = "BID_UPDATE";
    public static final String TYPE_AUTO_BID_REQUEST = "AUTO_BID_REQUEST";
    public static final String TYPE_AUTO_BID_RESPONSE = "AUTO_BID_RESPONSE";
    public static final String TYPE_AUCTION_CLOSED = "AUCTION_CLOSED";
    public static final String TYPE_CHAT_MESSAGE = "CHAT_MESSAGE";
    public static final String TYPE_OUTBID_ALERT = "OUTBID_ALERT";
    public static final String TYPE_ERROR = "ERROR";
    public static final String TYPE_LOGIN_REQUEST = "LOGIN_REQUEST";
    public static final String TYPE_LOGIN_RESPONSE = "LOGIN_RESPONSE";
    public static final String TYPE_REGISTER_REQUEST = "REGISTER_REQUEST";
    public static final String TYPE_REGISTER_RESPONSE = "REGISTER_RESPONSE";
    public static final String TYPE_LIST_AUCTIONS_REQUEST = "LIST_AUCTIONS_REQUEST";
    public static final String TYPE_LIST_AUCTIONS_RESPONSE = "LIST_AUCTIONS_RESPONSE";
    public static final String TYPE_CREATE_AUCTION_REQUEST = "CREATE_AUCTION_REQUEST";
    public static final String TYPE_CREATE_AUCTION_RESPONSE = "CREATE_AUCTION_RESPONSE";
    public static final String TYPE_UPDATE_AUCTION_REQUEST = "UPDATE_AUCTION_REQUEST";
    public static final String TYPE_UPDATE_AUCTION_RESPONSE = "UPDATE_AUCTION_RESPONSE";
    public static final String TYPE_GET_IMAGE_REQUEST = "GET_IMAGE_REQUEST";
    public static final String TYPE_GET_IMAGE_RESPONSE = "GET_IMAGE_RESPONSE";
    public static final String TYPE_LIST_USERS_REQUEST = "LIST_USERS_REQUEST";
    public static final String TYPE_LIST_USERS_RESPONSE = "LIST_USERS_RESPONSE";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private String type;
    private String auctionId;
    private String username;
    private double amount;
    private String endTime;
    private String message;
    private String payload;

    public SocketMessage() {
    }

    public SocketMessage(String type, String auctionId, String username, double amount, String endTime, String message) {
        this.type = type;
        this.auctionId = auctionId;
        this.username = username;
        this.amount = amount;
        this.endTime = endTime;
        this.message = message;
    }

    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    public static SocketMessage fromJson(String json) {
        try {
            return MAPPER.readValue(json, SocketMessage.class);
        } catch (Exception e) {
            return null;
        }
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getAuctionId() { return auctionId; }
    public void setAuctionId(String auctionId) { this.auctionId = auctionId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
}