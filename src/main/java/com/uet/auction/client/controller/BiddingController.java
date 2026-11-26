package com.uet.auction.client.controller;

import com.uet.auction.client.ClientApp;
import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.*;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.service.AutoBidEngine;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public class BiddingController {
    @FXML private Label itemTitleLabel;
    @FXML private Label descLabel;
    @FXML private Label countdownLabel;
    @FXML private Label currentBidLabel;
    @FXML private Label leaderLabel;
    @FXML private TextField bidAmountField;
    @FXML private TextField maxBidField;
    @FXML private TextField incrementField;
    @FXML private Label feedbackLabel;
    @FXML private LineChart<String, Number> priceChart;

    private Auction auction;
    private XYChart.Series<String, Number> priceSeries;
    private Timeline timer;
    private static final AutoBidEngine autoBidEngine = new AutoBidEngine();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML
    public void initialize() {
        auction = ClientApp.getSelectedAuction();
        if (auction == null) return;

        itemTitleLabel.setText(auction.getItem().getName() + " (" + auction.getItem().getType() + ")");
        descLabel.setText("Mô tả: " + auction.getItem().getDescription());

        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá cao nhất ($)");
        priceSeries.getData().add(new XYChart.Data<>("Khởi điểm", auction.getItem().getStartPrice()));
        priceChart.getData().add(priceSeries);

        updateUI();
        startCountdownTimer();
        com.uet.auction.client.network.AuctionSocketClient socketClient =
        com.uet.auction.client.network.AuctionSocketClient.getInstance();
        socketClient.connect();
        socketClient.setOnMessageCallback(msg -> {
            if ("BID_UPDATE".equals(msg.getType()) && auction.getId().equals(msg.getAuctionId())) {
                String timePoint = LocalDateTime.now().format(TIME_FMT);
                priceSeries.getData().add(new XYChart.Data<>(timePoint, msg.getAmount()));
                feedbackLabel.setStyle("-fx-text-fill: #2563eb;");
                feedbackLabel.setText(msg.getMessage());
                updateUI();
            }
        });
    }

    private void startCountdownTimer() {
        timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            long secondsLeft = ChronoUnit.SECONDS.between(LocalDateTime.now(), auction.getEndTime());
            if (secondsLeft <= 0) {
                auction.closeAuction();
                countdownLabel.setText("ĐÃ KẾT THÚC PHIÊN");
                timer.stop();
            } else {
                long mins = secondsLeft / 60;
                long secs = secondsLeft % 60;
                countdownLabel.setText(String.format("Thời gian còn lại: %02d:%02d", mins, secs));
            }
            updateUI();
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void updateUI() {
        currentBidLabel.setText(String.format("Giá hiện tại: $%.2f", auction.getCurrentHighestBid()));
        Bidder leader = auction.getCurrentLeader();
        leaderLabel.setText("Người dẫn đầu: " + (leader != null ? leader.getUsername() : "Chưa có"));
    }

    @FXML
    private void handlePlaceBid() {
        try {
            double amount = Double.parseDouble(bidAmountField.getText().trim());
            User user = ClientApp.getCurrentUser();
            Bidder bidder = (user instanceof Bidder b)
                    ? b : new Bidder(user.getUsername(), "123", user.getEmail());

            auction.placeBid(bidder, amount);
            autoBidEngine.triggerAutoBidding(auction);
            AuctionDAO.getInstance().saveAuctions();

            String timePoint = LocalDateTime.now().format(TIME_FMT);
            priceSeries.getData().add(new XYChart.Data<>(timePoint, auction.getCurrentHighestBid()));

            feedbackLabel.setStyle("-fx-text-fill: #16a34a;");
            feedbackLabel.setText("Đặt giá thành công!");
            bidAmountField.clear();
            updateUI();
        } catch (InvalidBidException | NumberFormatException ex) {
            feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
            feedbackLabel.setText("Lỗi: " + ex.getMessage());
        }
    }

    @FXML
    private void handleRegisterAutoBid() {
        try {
            double maxBid = Double.parseDouble(maxBidField.getText().trim());
            double increment = Double.parseDouble(incrementField.getText().trim());
            User user = ClientApp.getCurrentUser();
            Bidder bidder = (user instanceof Bidder b)
                    ? b : new Bidder(user.getUsername(), "123", user.getEmail());

            AutoBidConfig config = new AutoBidConfig(bidder, maxBid, increment);
            autoBidEngine.registerAutoBid(auction, config);
            AuctionDAO.getInstance().saveAuctions();

            String timePoint = LocalDateTime.now().format(TIME_FMT);
            priceSeries.getData().add(new XYChart.Data<>(timePoint, auction.getCurrentHighestBid()));

            feedbackLabel.setStyle("-fx-text-fill: #16a34a;");
            feedbackLabel.setText("Đã kích hoạt Auto-Bid tới mức $" + maxBid);
            updateUI();
        } catch (Exception ex) {
            feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
            feedbackLabel.setText("Lỗi Auto-Bid: " + ex.getMessage());
        }
    }

    @FXML
    private void handleBack() {
        if (timer != null) timer.stop();
        ClientApp.switchScene("/fxml/market.fxml", "Sàn Đấu Giá UET");
    }
}

