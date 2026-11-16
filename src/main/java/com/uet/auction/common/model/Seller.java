package com.uet.auction.common.model;
import java.util.ArrayList;
import java.util.List;

public class Seller extends User {

    private final List<Item> items = new ArrayList<>();

    public Seller(String username, String password, String email) {
        super(username, password, email);
    }
    public Seller(String username, String password) {
        this(username, password, username + "@auction.uet.vn");
    }
    public void addItem(Item item) {
        items.add(item);
    }

    public boolean removeItem(Item item) {
        return items.remove(item);
    }
    public List<Item> getItems() {
        return new ArrayList<>(items);
    }

    @Override
    public String getRole() {
        return "SELLER";
    }
}
