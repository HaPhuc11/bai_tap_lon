package com.uet.auction.client.controller;

import com.uet.auction.client.ClientApp;
import com.uet.auction.client.network.AuctionSocketClient;
import com.uet.auction.common.dto.SocketMessage;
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

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.File;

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
    @FXML private ListView<String> activityLogList;
    @FXML private TextField chatField;
    @FXML private ImageView itemImageView;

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

        String imgPath = auction.getItem().getImagePath();
        if (itemImageView != null) {
            if (imgPath != null && !imgPath.isBlank()) {
                String uri = imgPath.startsWith("http") ? imgPath : new File(imgPath).toURI().toString();
                itemImageView.setImage(new Image(uri, true));
                itemImageView.setVisible(true);
                itemImageView.setManaged(true);
            } else {
                itemImageView.setVisible(false);
                itemImageView.setManaged(false);
            }
        }

        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá cao nhất ($)");
        priceSeries.getData().add(new XYChart.Data<>("Khởi điểm", auction.getItem().getStartPrice()));
        priceChart.getData().add(priceSeries);

        updateUI();
        startCountdownTimer();

        AuctionSocketClient socketClient = AuctionSocketClient.getInstance();
        socketClient.connect();
        socketClient.setOnMessageCallback(this::handleServerMessage);
    }

    private void handleServerMessage(SocketMessage msg) {
        if (!auction.getId().equals(msg.getAuctionId())) return;
        String nowStr = LocalDateTime.now().format(TIME_FMT);

        switch (msg.getType()) {
            case SocketMessage.TYPE_BID_UPDATE -> {
                if (msg.getAmount() > 0) {
                    currentBidLabel.setText(String.format("Giá hiện tại: $%.2f", msg.getAmount()));
                    leaderLabel.setText("Người dẫn đầu: " + msg.getUsername());
                    priceSeries.getData().add(new XYChart.Data<>(nowStr, msg.getAmount()));
                }
                feedbackLabel.setStyle("-fx-text-fill: #2563eb;");
                feedbackLabel.setText(msg.getMessage());
                appendLog("[" + nowStr + "] " + msg.getMessage());
            }
            case SocketMessage.TYPE_CHAT_MESSAGE -> {
                appendLog("[" + nowStr + "] [Chat] " + msg.getUsername() + ": " + msg.getMessage());
            }
            case SocketMessage.TYPE_OUTBID_ALERT -> {
                User me = ClientApp.getCurrentUser();
                if (me != null && me.getUsername().equals(msg.getUsername())) {
                    feedbackLabel.setStyle("-fx-text-fill: #d97706;");
                    feedbackLabel.setText("⚠ " + msg.getMessage());
                    appendLog("[" + nowStr + "] ⚠ " + msg.getMessage());
                }
            }
            case SocketMessage.TYPE_AUCTION_CLOSED -> {
                countdownLabel.setText("ĐÃ KẾT THÚC PHIÊN");
                feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
                feedbackLabel.setText(msg.getMessage());
                appendLog("[" + nowStr + "] " + msg.getMessage());
            }
            case SocketMessage.TYPE_ERROR -> {
                feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
                feedbackLabel.setText("Lỗi từ Server: " + msg.getMessage());
            }
            default -> { }
        }
    }

    private void appendLog(String line) {
        if (activityLogList != null) {
            activityLogList.getItems().add(0, line);
        }
    }

    private void startCountdownTimer() {
        updateCountdownText();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateCountdownText()));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void updateCountdownText() {
        long secondsLeft = ChronoUnit.SECONDS.between(LocalDateTime.now(), auction.getEndTime());
        if (secondsLeft <= 0) {
            auction.closeAuction();
            countdownLabel.setText("ĐÃ KẾT THÚC PHIÊN");
            if (timer != null) timer.stop();
        } else {
            long days = secondsLeft / 86400;
            long hours = (secondsLeft % 86400) / 3600;
            long mins = (secondsLeft % 3600) / 60;
            long secs = secondsLeft % 60;

            StringBuilder sb = new StringBuilder("Còn lại: ");
            if (days > 0) sb.append(days).append(" ngày ");
            if (days > 0 || hours > 0) sb.append(hours).append(" giờ ");
            sb.append(String.format("%02d phút %02d giây", mins, secs));
            countdownLabel.setText(sb.toString());
        }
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

            AuctionSocketClient socketClient = AuctionSocketClient.getInstance();
            if (socketClient.isConnected()) {
                // Chế độ Client-Server: gửi yêu cầu đặt giá qua Socket TCP
                socketClient.sendBidRequest(auction.getId(), bidder.getUsername(), amount);
                bidAmountField.clear();
                return;
            }

            // Chế độ Local (khi không bật AuctionServer)
            auction.placeBid(bidder, amount);
            autoBidEngine.triggerAutoBidding(auction);
            AuctionDAO.getInstance().saveAuctions();
            AuctionDAO.getInstance().saveBidTransaction(auction.getId(), bidder.getUsername(), amount);

            String timePoint = LocalDateTime.now().format(TIME_FMT);
            priceSeries.getData().add(new XYChart.Data<>(timePoint, auction.getCurrentHighestBid()));
            appendLog("[" + timePoint + "] " + bidder.getUsername() + " đặt giá $" + amount);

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
            appendLog("[" + timePoint + "] " + bidder.getUsername() + " kích hoạt Auto-Bid tới $" + maxBid);

            feedbackLabel.setStyle("-fx-text-fill: #16a34a;");
            feedbackLabel.setText("Đã kích hoạt Auto-Bid tới mức $" + maxBid);
            updateUI();
        } catch (Exception ex) {
            feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
            feedbackLabel.setText("Lỗi Auto-Bid: " + ex.getMessage());
        }
    }

    @FXML
    private void handleSendChat() {
        String text = chatField.getText().trim();
        if (text.isEmpty()) return;
        User user = ClientApp.getCurrentUser();
        String username = user != null ? user.getUsername() : "guest";

        AuctionSocketClient socketClient = AuctionSocketClient.getInstance();
        if (socketClient.isConnected()) {
            socketClient.sendChatMessage(auction.getId(), username, text);
        } else {
            appendLog("[" + LocalDateTime.now().format(TIME_FMT) + "] [Chat] " + username + ": " + text);
        }
        chatField.clear();
    }

    @FXML
    private void handleBack() {
        if (timer != null) timer.stop();
        ClientApp.switchScene("/fxml/market.fxml", "Sàn Đấu Giá UET");
    }
}