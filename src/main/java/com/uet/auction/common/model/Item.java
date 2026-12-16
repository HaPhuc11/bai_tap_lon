package com.uet.auction.common.model;

public abstract class Item extends Entity {
    private String name;
    private String description;
    private double startPrice;
    private String imagePath;
    private String imageData;

    public Item(String name, String description, double startPrice) {
        super();
        if (startPrice < 0) {
            throw new IllegalArgumentException("Giá khởi điểm không được âm");
        }
        this.name = name;
        this.description = description;
        this.startPrice = startPrice;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getStartPrice() {
        return startPrice;
    }

    public void setStartPrice(double startPrice) {
        if (startPrice < 0) {
            throw new IllegalArgumentException("Giá khởi điểm không được âm");
        }
        this.startPrice = startPrice;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImagePath() {
        return imagePath;
    }
    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getImageData() {
        return imageData;
    }

    public void setImageData(String imageData) {
        this.imageData = imageData;
    }

    public abstract String getType();

    @Override
    public void printInfo() {
        System.out.println(
                "ID: " + this.getId() + "\n" +
                "Tên sản phẩm: " + this.getName() + "\n" +
                "Loại sản phẩm: " + this.getType() + "\n" +
                "Giá khởi điểm: " + this.getStartPrice() + "\n" +
                "Mô tả: " + this.getDescription()
        );
    }
}

class Electronics extends Item {
    private float powerConsume; // kW
    private float warrantyMonths;

    public Electronics(String name, String description, double startPrice, float powerConsume, float warrantyMonths) {
        super(name, description, startPrice);
        this.powerConsume = powerConsume;
        this.warrantyMonths = warrantyMonths;
    }

    public float getPowerConsume() {
        return powerConsume;
    }

    public void setPowerConsume(float powerConsume) {
        this.powerConsume = powerConsume;
    }

    public float getWarrantyMonths() {
        return warrantyMonths;
    }

    public void setWarrantyMonths(float warrantyMonths) {
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public void printInfo() {
        super.printInfo();
        System.out.println(
                "Công suất (kW): " + this.getPowerConsume() + "\n" +
                "Bảo hành: " + this.warrantyMonths + " tháng"
        );
    }

    @Override
    public String getType() {
        return "Electronics";
    }
}

class Art extends Item {
    private String artistName;
    private int creationYear;

    public Art(String name, String description, double startPrice, String artistName, int creationYear) {
        super(name, description, startPrice);
        this.artistName = artistName;
        this.creationYear = creationYear;
    }

    public String getArtistName() {
        return artistName;
    }

    public void setArtistName(String artistName) {
        this.artistName = artistName;
    }

    public int getCreationYear() {
        return creationYear;
    }

    public void setCreationYear(int creationYear) {
        this.creationYear = creationYear;
    }

    @Override
    public void printInfo() {
        super.printInfo();
        System.out.println(
               "Tác giả: " + this.artistName + "\n" +
               "Năm sáng tác: " + this.creationYear
        );
    }

    @Override
    public String getType() {
        return "Art";
    }
}

class Vehicle extends Item {
    enum VehicleType{
        BIKE,
        E_BIKE,
        MOTORBIKE,
        E_MOTORBIKE,
        CAR,
        E_CAR,
        TRUCK,
        COACH,
        CONTAINER,
        SHIP,
        FERRY,
        AIRPLANE,
        HELICOPTER
    }

    private VehicleType type;
    private boolean isNew;

    public Vehicle(String name, String description, double startPrice, VehicleType type, boolean isNew) {
        super(name, description, startPrice);
        this.type = type;
        this.isNew = isNew;
    }

    public String getVehicleType(VehicleType type) {
        if (type == null) {
            return "Không xác định";
        }
        return switch (type) {
            case BIKE -> "Xe đạp";
            case E_BIKE -> "Xe đạp điện";
            case MOTORBIKE -> "Xe máy";
            case E_MOTORBIKE -> "Xe máy điện";
            case CAR -> "Ô tô";
            case E_CAR -> "Ô tô điện";
            case TRUCK -> "Xe tải";
            case COACH -> "Xe khách";
            case CONTAINER -> "Xe container";
            case SHIP -> "Du thuyền";
            case FERRY -> "Phà";
            case AIRPLANE -> "Máy bay";
            case HELICOPTER -> "Trực thăng";
        };
    }

    public void setType(VehicleType type) {
        this.type = type;
    }

    public boolean isNew() {
        return isNew;
    }

    public void setNew(boolean aNew) {
        isNew = aNew;
    }

    @Override
    public void printInfo() {
        super.printInfo();
        System.out.println(
                "Loại xe: " + this.getVehicleType(type) + "\n" +
                "Trạng thái: " + (isNew ? "hàng mới" : "hàng cũ")
        );
    }

    @Override
    public String getType() {
        return "Vehicle";
    }
}
