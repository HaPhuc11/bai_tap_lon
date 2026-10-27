public class Item extends Entity {
    private String name;
    private String description;
    private double startPrice;

    public Item(String name, String description, double startPrice) {
        super();
        if (startPrice < 0) {
            throw new IllegalArgumentException("Giá khởi điểm không được nhỏ hơn 0");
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
        this.startPrice = startPrice;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public void printInfo() {
    }
}
