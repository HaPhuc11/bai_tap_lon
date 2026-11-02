import java.util.ArrayList;
import java.util.List;

public class Seller extends User {
    private final List<Item> items = new ArrayList<>();

    public Seller(String username, String password) {
        super(username, password);
    }

    public void addItem(Item item) {
        items.add(item);
    }

    public boolean removeItem(Item item) {
        return items.remove(item);
    }

    public List<Item> getItems() {
        return new ArrayList<>(items); // trả bản sao để giữ đóng gói
    }

    @Override
    public String getRole() {
        return "SELLER";
    }
}