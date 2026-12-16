package com.uet.auction.client.controller;
import com.uet.auction.client.network.AuctionSocketClient;
import com.uet.auction.client.ClientApp;
import com.uet.auction.common.model.Auction;
import com.uet.auction.common.model.User;
import com.uet.auction.server.service.AuctionManager;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class MarketController {
  @FXML private Label welcomeLabel;
  @FXML private TextField searchField;
  @FXML private Button adminPanelBtn;
  @FXML private Button addProductBtn;
  @FXML private TableView<Auction> auctionTable;
  @FXML private TableColumn<Auction, String> colName;
  @FXML private TableColumn<Auction, String> colType;
  @FXML private TableColumn<Auction, Number> colCurrentBid;
  @FXML private TableColumn<Auction, String> colLeader;
  @FXML private TableColumn<Auction, String> colEndTime;

  private final ObservableList<Auction> auctionList = FXCollections.observableArrayList();
  private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM");

  @FXML
  public void initialize() {
    User user = ClientApp.getCurrentUser();
    if (user != null) {
      welcomeLabel.setText("Xin chào: " + user.getUsername() + " [" + user.getRole() + "]");
      boolean isAdmin = "ADMIN".equalsIgnoreCase(user.getRole());
      addProductBtn.setDisable(!"SELLER".equalsIgnoreCase(user.getRole()) && !isAdmin);
      if (adminPanelBtn != null) {
        adminPanelBtn.setVisible(isAdmin);
        adminPanelBtn.setManaged(isAdmin);
      }
    } else if (adminPanelBtn != null) {
      adminPanelBtn.setVisible(false);
      adminPanelBtn.setManaged(false);
    }

    colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItem().getName()));
    colType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItem().getType()));
    colCurrentBid.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getCurrentHighestBid()));
    colLeader.setCellValueFactory(d -> new SimpleStringProperty(
        d.getValue().getCurrentLeader() != null ? d.getValue().getCurrentLeader().getUsername() : "Chưa có"));
    colEndTime.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEndTime().format(TIME_FMT)));

    auctionTable.setItems(auctionList);
    refreshTable();
  }

  @FXML
  public void refreshTable() {
    String keyword = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
    AuctionSocketClient client = AuctionSocketClient.getInstance();
    java.util.Collection<Auction> source = client.connect()
            ? client.fetchAuctions()
            : AuctionManager.getInstance().getAllAuctions();
    if (source == null) {
      source = AuctionManager.getInstance().getAllAuctions();
    }
    List<Auction> filtered = source.stream()
            .filter(a -> a.getItem().getName().toLowerCase().contains(keyword))
            .toList();
    auctionList.setAll(filtered);
    auctionTable.refresh();
  }

  @FXML
  private void handleSearch() {
    refreshTable();
  }

  @FXML
  private void handleJoinAuction() {
    Auction selected = auctionTable.getSelectionModel().getSelectedItem();
    if (selected == null) {
      Alert alert = new Alert(Alert.AlertType.WARNING, "Vui lòng chọn một phiên đấu giá trong bảng!");
      alert.showAndWait();
      return;
    }
    ClientApp.setSelectedAuction(selected);
    ClientApp.switchScene("/fxml/bidding_room.fxml", "Phòng Đấu Giá: " + selected.getItem().getName());
  }

  @FXML
  private void handleOpenAdminView() {
    User user = ClientApp.getCurrentUser();
    String name = user != null ? user.getUsername() : "admin";
    ClientApp.switchScene("/fxml/admin.fxml", "Quản Trị Hệ Thống UET - " + name);
  }

  @FXML
  private void handleOpenSellerView() {
    ClientApp.switchScene("/fxml/seller.fxml", "Quản lý sản phẩm - Seller");
  }

  @FXML
  private void handleLogout() {
    ClientApp.setCurrentUser(null);
    ClientApp.switchScene("/fxml/login.fxml", "Đăng nhập");
  }
}
