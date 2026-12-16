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
                } else if (extraParam instanceof String str && !str.isBlank()) {
                    String digits = str.replaceAll("[^0-9.]", "");
                    if (!digits.isEmpty()) {
                        try {
                            warrantyMonths = Float.parseFloat(digits);
                        } catch (NumberFormatException ignored) {
                        }
                    }
                } else if (extraParam instanceof Object[] arr && arr.length >= 2) {
                    powerConsume = ((Number) arr[0]).floatValue();
                    warrantyMonths = ((Number) arr[1]).floatValue();
                }
                yield new Electronics(name, desc, price, powerConsume, warrantyMonths);
            }
            case "ART" -> {
                String artist = "Khuyết danh";
                int year = 2024;
                if (extraParam instanceof String str && !str.isBlank()) {
                    artist = str.trim();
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
                } else if (extraParam instanceof String str && !str.isBlank()) {
                    vType = parseVehicleType(str);
                } else if (extraParam instanceof Object[] arr && arr.length >= 2) {
                    vType = (Vehicle.VehicleType) arr[0];
                    isNew = (Boolean) arr[1];
                }
                yield new Vehicle(name, desc, price, vType, isNew);
            }
            default -> throw new IllegalArgumentException("Loại sản phẩm không hợp lệ: " + type);
        };
    }

    private static Vehicle.VehicleType parseVehicleType(String input) {
        String normalized = input.trim().toUpperCase();
        try {
            return Vehicle.VehicleType.valueOf(normalized.replace(" ", "_"));
        } catch (IllegalArgumentException ignored) {
        }
        String lower = input.trim().toLowerCase();
        if (lower.contains("xe đạp điện")) return Vehicle.VehicleType.E_BIKE;
        if (lower.contains("xe đạp")) return Vehicle.VehicleType.BIKE;
        if (lower.contains("xe máy điện")) return Vehicle.VehicleType.E_MOTORBIKE;
        if (lower.contains("xe máy")) return Vehicle.VehicleType.MOTORBIKE;
        if (lower.contains("ô tô điện") || lower.contains("oto điện")) return Vehicle.VehicleType.E_CAR;
        if (lower.contains("ô tô") || lower.contains("oto") || lower.contains("xe hơi")) return Vehicle.VehicleType.CAR;
        if (lower.contains("xe tải")) return Vehicle.VehicleType.TRUCK;
        if (lower.contains("xe khách")) return Vehicle.VehicleType.COACH;
        if (lower.contains("container")) return Vehicle.VehicleType.CONTAINER;
        if (lower.contains("du thuyền") || lower.contains("tàu")) return Vehicle.VehicleType.SHIP;
        if (lower.contains("phà")) return Vehicle.VehicleType.FERRY;
        if (lower.contains("máy bay")) return Vehicle.VehicleType.AIRPLANE;
        if (lower.contains("trực thăng")) return Vehicle.VehicleType.HELICOPTER;
        return Vehicle.VehicleType.CAR;
    }
}

