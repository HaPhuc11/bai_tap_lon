package com.uet.auction.common.model;
class ItemFactory {
    public static Item createItem(String type, String name, String desc, double price, Object extraParam) {
        return switch (type.toUpperCase()) {
            case "ELECTRONICS" -> new Electronics(name, desc, price, (Integer) extraParam);
            case "ART" -> new Art(name, desc, price, (String) extraParam);
            case "VEHICLE" -> new Vehicle(name, desc, price, (Integer) extraParam);
            default -> throw new IllegalArgumentException("Loại sản phẩm không hợp lệ: " + type);
        };
    }
}
