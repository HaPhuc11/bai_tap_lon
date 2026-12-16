package com.uet.auction.client.controller;
import com.uet.auction.client.network.AuctionSocketClient;
import com.uet.auction.client.ClientApp;
import com.uet.auction.common.model.*;
import com.uet.auction.common.util.ImageStorageUtil;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.service.AuctionManager;
import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

public class SellerController {
    @FXML private ComboBox<String> typeComboBox;
    @FXML private TextField nameField;
    @FXML private TextField descField;
    @FXML private TextField priceField;
    @FXML private Label extraLabel;
    @FXML private TextField extraField;
    @FXML private TextField durationField;
    @FXML private ComboBox<String> durationUnitComboBox;
    @FXML private Label statusLabel;
    @FXML private Label imagePathLabel;
    @FXML private ImageView previewImageView;
    @FXML private TableView<Auction> myAuctionTable;
    @FXML private TableColumn<Auction, String> colName;
    @FXML private TableColumn<Auction, String> colType;
    @FXML private TableColumn<Auction, Number> colPrice;
    @FXML private TableColumn<Auction, String> colStatus;

    private String selectedImagePath;
    private final ObservableList<Auction> myAuctions = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        typeComboBox.getItems().addAll("ELECTRONICS", "ART", "VEHICLE");
        typeComboBox.setValue("ELECTRONICS");
        typeComboBox.valueProperty().addListener((obs, oldVal, newType) -> updateExtraFieldHint(newType));
        updateExtraFieldHint("ELECTRONICS");

        if (durationUnitComboBox != null) {
            durationUnitComboBox.getItems().addAll("Phút", "Giờ", "Ngày");
            durationUnitComboBox.setValue("Phút");
        }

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
                selectedImagePath = item.getImagePath();
                imagePathLabel.setText(selectedImagePath != null && !selectedImagePath.isBlank()
                        ? new File(selectedImagePath).getName() : "Chưa chọn ảnh");
                showPreview(selected.getId(), selectedImagePath);
            }
        });

        refreshMyAuctions();
    }

    private void refreshMyAuctions() {
        User current = ClientApp.getCurrentUser();
        String username = current != null ? current.getUsername() : "";
        boolean isAdmin = current != null && "ADMIN".equalsIgnoreCase(current.getRole());

        AuctionSocketClient client = AuctionSocketClient.getInstance();
        java.util.Collection<Auction> all = client.connect()
                ? client.fetchAuctions()
                : AuctionManager.getInstance().getAllAuctions();
        if (all == null) {
            all = AuctionManager.getInstance().getAllAuctions();
        }

        List<Auction> list = all.stream()
                .filter(a -> isAdmin || a.getSeller().getUsername().equals(username))
                .toList();

        myAuctions.setAll(list);
        myAuctionTable.refresh();
    }

    @FXML
    private void handleChooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn ảnh sản phẩm");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Hình ảnh", "*.png", "*.jpg", "*.jpeg", "*.webp")
        );
        File chosen = chooser.showOpenDialog(nameField.getScene().getWindow());
        if (chosen == null) return;

        try {
            selectedImagePath = ImageStorageUtil.copyToLocalImageDir(chosen.toPath());
            imagePathLabel.setText(chosen.getName());
            showPreview(null, selectedImagePath);
        } catch (Exception ex) {
            setFeedback("Lỗi tải ảnh: " + ex.getMessage(), false);
        }
    }

    private void showPreview(String auctionId, String path) {
        if (path == null || path.isBlank()) {
            previewImageView.setImage(null);
            return;
        }
        String uri = ImageStorageUtil.resolveImageUri(path);
        if (uri != null) {
            previewImageView.setImage(new Image(uri, true));
            return;
        }
        previewImageView.setImage(null);
        if (auctionId != null && !auctionId.isBlank()) {
            Thread fetcher = new Thread(() -> {
                String cached = AuctionSocketClient.getInstance().fetchImage(auctionId, path);
                String cachedUri = ImageStorageUtil.resolveImageUri(cached);
                if (cachedUri != null) {
                    Platform.runLater(() -> {
                        if (path.equals(selectedImagePath)) {
                            previewImageView.setImage(new Image(cachedUri, true));
                        }
                    });
                }
            }, "Seller-Image-Preview");
            fetcher.setDaemon(true);
            fetcher.start();
        }
    }

    @FXML
    private void handleCreateAuction() {
        try {
            String type = typeComboBox.getValue();
            String name = nameField.getText().trim();
            String desc = descField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            int rawDuration = Integer.parseInt(durationField.getText().trim());
            if (rawDuration <= 0) {
                throw new IllegalArgumentException("Thời lượng phiên phải lớn hơn 0");
            }
            String unit = durationUnitComboBox != null && durationUnitComboBox.getValue() != null
                    ? durationUnitComboBox.getValue() : "Phút";
            int multiplier = switch (unit) {
                case "Ngày" -> 1440;
                case "Giờ" -> 60;
                default -> 1;
            };
            int durationMinutes = rawDuration * multiplier;

            if (name.isEmpty()) {
                throw new IllegalArgumentException("Tên sản phẩm không được để trống");
            }

            AuctionSocketClient client = AuctionSocketClient.getInstance();
            if (client.connect()) {
                boolean created = client.createAuction(
                        type, name, desc, price, extraField.getText().trim(),
                        durationMinutes, ClientApp.getCurrentUser().getUsername(), selectedImagePath
                );
                if (created) {
                    setFeedback("Đã tạo phiên đấu giá lên Server!", true);
                    clearForm();
                    refreshMyAuctions();
                    return;
                }
            }

            Item item = ItemFactory.createItem(type, name, desc, price, extraField.getText().trim());
            item.setImagePath(selectedImagePath);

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
            if (selectedImagePath != null) {
                selected.getItem().setImagePath(selectedImagePath);
            }

            AuctionSocketClient client = AuctionSocketClient.getInstance();
            if (client.connect()) {
                String username = ClientApp.getCurrentUser() != null ? ClientApp.getCurrentUser().getUsername() : "";
                boolean updated = client.updateAuction(selected.getId(), username, newName, newDesc, newPrice, selectedImagePath);
                if (updated) {
                    setFeedback("Đã cập nhật thông tin sản phẩm lên Server!", true);
                    refreshMyAuctions();
                    return;
                }
            }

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

    private void updateExtraFieldHint(String type) {
        if (extraLabel == null || extraField == null || type == null) return;
        switch (type.toUpperCase()) {
            case "ART" -> {
                extraLabel.setText("Tên tác giả:");
                extraField.setPromptText("VD: Bùi Xuân Phái");
            }
            case "VEHICLE" -> {
                extraLabel.setText("Loại xe (Ô tô, Xe máy, CAR...):");
                extraField.setPromptText("VD: Ô tô, Xe máy, Xe đạp điện, CAR...");
            }
            default -> {
                extraLabel.setText("Bảo hành (tháng):");
                extraField.setPromptText("VD: 12, 24, 36");
            }
        }
    }

    private void clearForm() {
        nameField.clear();
        descField.clear();
        priceField.clear();
        extraField.clear();
        selectedImagePath = null;
        imagePathLabel.setText("Chưa chọn ảnh");
        previewImageView.setImage(null);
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