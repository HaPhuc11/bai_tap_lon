package com.uet.auction.common.model;

public class ItemFactory {
    public static Item createItem(String type, String name, String desc, double price, Object extraParam) {
        if (type == null) {
            throw new IllegalArgumentException("Loại sản phẩm không được để trống!");
        }

        return switch (type.toUpperCase().trim()) {
            case "ELECTRONICS" -> {
                float powerConsume = 0.0f;
                float warrantyMonths = 12.0f;
                if (extraParam instanceof Number num) {
                    warrantyMonths = num.floatValue();
                } else if (extraParam instanceof Object[] arr && arr.length >= 2) {
                    powerConsume = ((Number) arr[0]).floatValue();
                    warrantyMonths = ((Number) arr[1]).floatValue();
                }
                yield new Electronics(name, desc, price, powerConsume, warrantyMonths);
            }
            case "ART" -> {
                String artist = "Khuyết danh";
                int year = 2024;
                if (extraParam instanceof String str) {
                    artist = str;
                } else if (extraParam instanceof Object[] arr && arr.length >= 2) {
                    artist = (String) arr[0];
                    year = ((Number) arr[1]).intValue();
                }
                yield new Art(name, desc, price, artist, year);
            }
            case "VEHICLE" -> {
                Vehicle.VehicleType vType = Vehicle.VehicleType.CAR;
                boolean isNew = true;
                if (extraParam instanceof Vehicle.VehicleType vt) {
                    vType = vt;
                } else if (extraParam instanceof Object[] arr && arr.length >= 2) {
                    vType = (Vehicle.VehicleType) arr[0];
                    isNew = (Boolean) arr[1];
                }
                yield new Vehicle(name, desc, price, vType, isNew);
            }
            default -> throw new IllegalArgumentException("Loại sản phẩm không hợp lệ: " + type);
        };
    }
}

