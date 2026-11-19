package com.uet.auction.client.controller;
import com.uet.auction.client.ClientApp;
import com.uet.auction.common.model.*;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.service.AuctionManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDateTime;

public class SellerController {
    @FXML private ComboBox<String> typeComboBox;
    @FXML private TextField nameField;
    @FXML private TextField descField;
    @FXML private TextField priceField;
    @FXML private TextField extraField;
    @FXML private TextField durationField;
    @FXML private Label statusLabel;

    @FXML
    public void initialize() {
        typeComboBox.getItems().addAll("ELECTRONICS", "ART", "VEHICLE");
        typeComboBox.setValue("ELECTRONICS");
    }

    @FXML
    private void handleCreateAuction() {
        try {
            String type = typeComboBox.getValue();
            String name = nameField.getText().trim();
            String desc = descField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            int durationMinutes = Integer.parseInt(durationField.getText().trim());

            Object extra = "ELECTRONICS".equals(type)
                    ? Integer.parseInt(extraField.getText().trim().isEmpty() ? "12" : extraField.getText().trim())
                    : extraField.getText().trim();

            Item item = ItemFactory.createItem(type, name, desc, price, extra);
            User currentUser = ClientApp.getCurrentUser();
            Seller seller = (currentUser instanceof Seller s)
                    ? s : new Seller(currentUser.getUsername(), "123",
                    currentUser.getEmail());
            seller.addItem(item);

            Auction auction = new Auction(item, seller, LocalDateTime.now(), LocalDateTime.now().plusMinutes(durationMinutes));
            auction.startAuction();

            AuctionManager.getInstance().addAuction(auction);
            AuctionDAO.getInstance().saveAuctions();

            ClientApp.switchScene("/fxml/market.fxml", "Sàn Đấu Giá UET");
        } catch (Exception ex) {
            statusLabel.setText("Dữ liệu không hợp lệ: " + ex.getMessage());
        }
    }

    @FXML
    private void handleBack() {
        ClientApp.switchScene("/fxml/market.fxml", "Sàn Đấu Giá UET");
    }
}