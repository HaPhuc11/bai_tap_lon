package com.uet.auction.common.model;


public class ItemFactory {
    public static Item createItem(String type, String name, String desc, double price, Object extraParam) {
        return switch (type.toUpperCase()) {
            case "ELECTRONICS" -> new Electronics( name,  description,  startPrice,  powerConsume,  warrantyMonths);
            case "ART" -> new Art( name,  description,  startPrice,  artistName,  creationYear);
            case "VEHICLE" -> new Vehicle( name,  description,  startPrice, VehicleType type,  isNew);
            default -> throw new IllegalArgumentException("Loại sản phẩm không hợp lệ: " + type);
        };
    }
}
