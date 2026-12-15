package com.uet.auction.client.controller;

import com.uet.auction.client.ClientApp;
import com.uet.auction.common.model.*;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.service.AuctionManager;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDateTime;
import java.util.List;

public class SellerController {
    @FXML private ComboBox<String> typeComboBox;
    @FXML private TextField nameField;
    @FXML private TextField descField;
    @FXML private TextField priceField;
    @FXML private TextField extraField;
    @FXML private TextField durationField;
    @FXML private Label statusLabel;
    @FXML private TableView<Auction> myAuctionTable;
    @FXML private TableColumn<Auction, String> colName;
    @FXML private TableColumn<Auction, String> colType;
    @FXML private TableColumn<Auction, Number> colPrice;
    @FXML private TableColumn<Auction, String> colStatus;

    private final ObservableList<Auction> myAuctions = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        typeComboBox.getItems().addAll("ELECTRONICS", "ART", "VEHICLE");
        typeComboBox.setValue("ELECTRONICS");

        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItem().getName()));
        colType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItem().getType()));
        colPrice.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getCurrentHighestBid()));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getStatus())));

        myAuctionTable.setItems(myAuctions);

        myAuctionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                Item item = selected.getItem();
                typeComboBox.setValue(item.getType().toUpperCase());
                nameField.setText(item.getName());
                descField.setText(item.getDescription());
                priceField.setText(String.valueOf(item.getStartPrice()));
            }
        });

        refreshMyAuctions();
    }

    private void refreshMyAuctions() {
        User current = ClientApp.getCurrentUser();
        String username = current != null ? current.getUsername() : "";
        boolean isAdmin = current != null && "ADMIN".equalsIgnoreCase(current.getRole());

        List<Auction> list = AuctionManager.getInstance().getAllAuctions().stream()
                .filter(a -> isAdmin || a.getSeller().getUsername().equals(username))
                .toList();

        myAuctions.setAll(list);
        myAuctionTable.refresh();
    }

    @FXML
    private void handleCreateAuction() {
        try {
            String type = typeComboBox.getValue();
            String name = nameField.getText().trim();
            String desc = descField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            int durationMinutes = Integer.parseInt(durationField.getText().trim());

            if (name.isEmpty()) {
                throw new IllegalArgumentException("Tên sản phẩm không được để trống");
            }

            Object extra = "ELECTRONICS".equals(type)
                    ? Integer.parseInt(extraField.getText().trim().isEmpty() ? "12" : extraField.getText().trim())
                    : extraField.getText().trim();

            Item item = ItemFactory.createItem(type, name, desc, price, extra);
            User currentUser = ClientApp.getCurrentUser();
            Seller seller = (currentUser instanceof Seller s)
                    ? s : new Seller(currentUser.getUsername(), "123", currentUser.getEmail());

            seller.addItem(item);
            Auction auction = new Auction(item, seller, LocalDateTime.now(), LocalDateTime.now().plusMinutes(durationMinutes));
            auction.startAuction();

            AuctionManager.getInstance().addAuction(auction);
            AuctionDAO.getInstance().saveAuctions();

            setFeedback("Tạo phiên đấu giá thành công!", true);
            clearForm();
            refreshMyAuctions();
        } catch (Exception ex) {
            setFeedback("Dữ liệu không hợp lệ: " + ex.getMessage(), false);
        }
    }

    @FXML
    private void handleUpdateProduct() {
        Auction selected = myAuctionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setFeedback("Vui lòng chọn 1 sản phẩm trong bảng để cập nhật!", false);
            return;
        }
        if (selected.getCurrentLeader() != null) {
            setFeedback("Không thể sửa sản phẩm đã có người đặt giá!", false);
            return;
        }

        try {
            String newName = nameField.getText().trim();
            String newDesc = descField.getText().trim();
            double newPrice = Double.parseDouble(priceField.getText().trim());

            if (newName.isEmpty()) {
                throw new IllegalArgumentException("Tên sản phẩm không được để trống");
            }

            selected.getItem().setName(newName);
            selected.getItem().setDescription(newDesc);
            selected.getItem().setStartPrice(newPrice);

            AuctionDAO.getInstance().saveAuctions();
            setFeedback("Đã cập nhật thông tin sản phẩm!", true);
            refreshMyAuctions();
        } catch (Exception ex) {
            setFeedback("Lỗi cập nhật: " + ex.getMessage(), false);
        }
    }

    @FXML
    private void handleDeleteProduct() {
        Auction selected = myAuctionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setFeedback("Vui lòng chọn 1 sản phẩm để xóa/hủy!", false);
            return;
        }
        if (selected.cancelAuction()) {
            selected.getSeller().removeItem(selected.getItem());
            AuctionDAO.getInstance().saveAuctions();
            setFeedback("Đã hủy phiên đấu giá của sản phẩm: " + selected.getItem().getName(), true);
            refreshMyAuctions();
        } else {
            setFeedback("Không thể hủy phiên ở trạng thái: " + selected.getStatus(), false);
        }
    }

    private void clearForm() {
        nameField.clear();
        descField.clear();
        priceField.clear();
        extraField.clear();
    }

    private void setFeedback(String msg, boolean success) {
        statusLabel.setStyle(success ? "-fx-text-fill: #16a34a;" : "-fx-text-fill: #dc2626;");
        statusLabel.setText(msg);
    }

    @FXML
    private void handleBack() {
        ClientApp.switchScene("/fxml/market.fxml", "Sàn Đấu Giá UET");
    }
}
