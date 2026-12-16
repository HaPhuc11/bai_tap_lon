package com.uet.auction.client.controller;

import com.uet.auction.client.ClientApp;
import com.uet.auction.client.network.AuctionSocketClient;
import com.uet.auction.common.model.Auction;
import com.uet.auction.common.model.User;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.dao.UserDAO;
import com.uet.auction.server.service.AuctionManager;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.Collection;

public class AdminController {
    @FXML private Label statsLabel;
    @FXML private Label adminMessageLabel;
    @FXML private TableView<Auction> auctionTable;
    @FXML private TableColumn<Auction, String> colAuctionItem;
    @FXML private TableColumn<Auction, String> colSeller;
    @FXML private TableColumn<Auction, Number> colHighestBid;
    @FXML private TableColumn<Auction, String> colLeader;
    @FXML private TableColumn<Auction, String> colStatus;

    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colEmail;
    @FXML private TableColumn<User, String> colRole;
    @FXML private TableColumn<User, String> colUserId;

    @FXML
    public void initialize() {
        colAuctionItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItem().getName()));
        colSeller.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSeller().getUsername()));
        colHighestBid.setCellValueFactory(d -> new SimpleDoubleProperty(d.getValue().getCurrentHighestBid()));
        colLeader.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCurrentLeader() != null ? d.getValue().getCurrentLeader().getUsername() : "Chưa có"));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getStatus())));

        colUsername.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsername()));
        colEmail.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        colRole.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRole()));
        colUserId.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getId()));

        refreshAll();
    }

    private void refreshAll() {
        AuctionSocketClient client = AuctionSocketClient.getInstance();
        Collection<Auction> auctions = client.connect()
                ? client.fetchAuctions()
                : AuctionManager.getInstance().getAllAuctions();
        if (auctions == null) {
            auctions = AuctionManager.getInstance().getAllAuctions();
        }
        auctionTable.setItems(FXCollections.observableArrayList(auctions));
        auctionTable.refresh();

        java.util.List<User> users = client.connect()
                ? client.fetchUsers()
                : UserDAO.getInstance().getAllUsers();
        if (users == null) {
            users = UserDAO.getInstance().getAllUsers();
        }
        userTable.setItems(FXCollections.observableArrayList(users));
        userTable.refresh();

        long runningCount = auctions.stream().filter(Auction::isRunning).count();
        double paidRevenue = auctions.stream()
                .filter(a -> "PAID".equals(String.valueOf(a.getStatus())))
                .mapToDouble(Auction::getCurrentHighestBid)
                .sum();

        statsLabel.setText(String.format(
                "Tổng phiên: %d  |  Đang chạy: %d  |  Tổng người dùng: %d  |  Doanh thu đã thanh toán: $%.2f",
                auctions.size(), runningCount, users.size(), paidRevenue
        ));
    }

    @FXML
    private void handleCloseAuction() {
        Auction selected = auctionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMsg("Vui lòng chọn 1 phiên đấu giá!", false);
            return;
        }
        selected.closeAuction();
        AuctionDAO.getInstance().saveAuctions();
        showMsg("Đã đóng phiên: " + selected.getItem().getName(), true);
        refreshAll();
    }

    @FXML
    private void handleMarkPaid() {
        Auction selected = auctionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMsg("Vui lòng chọn 1 phiên đã kết thúc (FINISHED)!", false);
            return;
        }
        if (selected.markAsPaid()) {
            AuctionDAO.getInstance().saveAuctions();
            showMsg("Đã xác nhận thanh toán (PAID) cho: " + selected.getItem().getName(), true);
            refreshAll();
        } else {
            showMsg("Chỉ xác nhận PAID được khi phiên ở trạng thái FINISHED và có người thắng!", false);
        }
    }

    @FXML
    private void handleCancelAuction() {
        Auction selected = auctionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMsg("Vui lòng chọn 1 phiên để hủy!", false);
            return;
        }
        if (selected.cancelAuction()) {
            AuctionDAO.getInstance().saveAuctions();
            showMsg("Đã hủy phiên (CANCELED): " + selected.getItem().getName(), true);
            refreshAll();
        } else {
            showMsg("Không thể hủy phiên ở trạng thái: " + selected.getStatus(), false);
        }
    }

    private void showMsg(String msg, boolean ok) {
        adminMessageLabel.setStyle(ok ? "-fx-text-fill: #16a34a;" : "-fx-text-fill: #dc2626;");
        adminMessageLabel.setText(msg);
    }

    @FXML
    private void handleOpenMarket() {
        ClientApp.switchScene("/fxml/market.fxml", "Sàn Đấu Giá UET (Chế độ Admin)");
    }

    @FXML
    private void handleLogout() {
        ClientApp.setCurrentUser(null);
        ClientApp.switchScene("/fxml/login.fxml", "Đăng nhập - Hệ thống Đấu giá UET");
    }
}
