package com.uet.auction.client.controller;

import com.uet.auction.client.ClientApp;
import com.uet.auction.client.network.AuctionSocketClient;
import com.uet.auction.common.dto.SocketMessage;
import com.uet.auction.common.exception.InvalidBidException;
import com.uet.auction.common.model.*;
import com.uet.auction.common.util.ImageStorageUtil;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.service.AutoBidEngine;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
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

        loadItemImage(auction);

        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá cao nhất ($)");
        priceSeries.getData().add(new XYChart.Data<>("Khởi điểm", auction.getItem().getStartPrice()));
        if (auction.getCurrentHighestBid() > auction.getItem().getStartPrice()) {
            priceSeries.getData().add(new XYChart.Data<>("Hiện tại", auction.getCurrentHighestBid()));
        }
        priceChart.getData().add(priceSeries);

        updateUI();
        startCountdownTimer();

        AuctionSocketClient socketClient = AuctionSocketClient.getInstance();
        socketClient.connect();
        socketClient.setOnMessageCallback(this::handleServerMessage);
    }

    private void loadItemImage(Auction targetAuction) {
        if (itemImageView == null || targetAuction == null) return;
        String imgPath = targetAuction.getItem().getImagePath();
        String uri = ImageStorageUtil.resolveImageUri(imgPath);
        if (uri != null) {
            itemImageView.setImage(new Image(uri, true));
            itemImageView.setVisible(true);
            itemImageView.setManaged(true);
            return;
        }

        itemImageView.setVisible(false);
        itemImageView.setManaged(false);

        if (imgPath == null || imgPath.isBlank()) {
            return;
        }

        Thread fetcher = new Thread(() -> {
            String cachedPath = AuctionSocketClient.getInstance().fetchImage(targetAuction.getId(), imgPath);
            if (cachedPath != null) {
                targetAuction.getItem().setImagePath(cachedPath);
                String cachedUri = ImageStorageUtil.resolveImageUri(cachedPath);
                if (cachedUri != null) {
                    Platform.runLater(() -> {
                        itemImageView.setImage(new Image(cachedUri, true));
                        itemImageView.setVisible(true);
                        itemImageView.setManaged(true);
                    });
                }
            }
        }, "Auction-Image-Fetcher");
        fetcher.setDaemon(true);
        fetcher.start();
    }

    private void handleServerMessage(SocketMessage msg) {
        if (!auction.getId().equals(msg.getAuctionId())) return;
        String nowStr = LocalDateTime.now().format(TIME_FMT);

        switch (msg.getType()) {
            case SocketMessage.TYPE_BID_UPDATE -> {
                if (msg.getAmount() > 0) {
                    boolean priceIncreased = msg.getAmount() > auction.getCurrentHighestBid();
                    Bidder leader = (msg.getUsername() != null && !msg.getUsername().isBlank() && !"Chưa có".equals(msg.getUsername()))
                            ? new Bidder(msg.getUsername(), "123", msg.getUsername() + "@uet.edu.vn")
                            : null;
                    LocalDateTime newEndTime = null;
                    if (msg.getEndTime() != null && !msg.getEndTime().isBlank()) {
                        try {
                            newEndTime = LocalDateTime.parse(msg.getEndTime());
                        } catch (Exception ignored) {
                        }
                    }
                    auction.syncFromServer(msg.getAmount(), leader, newEndTime);
                    updateUI();
                    if (priceIncreased) {
                        priceSeries.getData().add(new XYChart.Data<>(nowStr, msg.getAmount()));
                    }
                }
                feedbackLabel.setStyle("-fx-text-fill: #2563eb;");
                feedbackLabel.setText(msg.getMessage());
                appendLog("[" + nowStr + "] " + msg.getMessage());
            }
            case SocketMessage.TYPE_AUTO_BID_RESPONSE -> {
                if ("OK".equals(msg.getMessage())) {
                    feedbackLabel.setStyle("-fx-text-fill: #16a34a;");
                    feedbackLabel.setText("Đã kích hoạt Auto-Bid tới mức $" + msg.getAmount());
                    appendLog("[" + nowStr + "] " + msg.getUsername() + " kích hoạt Auto-Bid tới $" + msg.getAmount());
                }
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
                auction.closeAuction();
                countdownLabel.setText("ĐÃ KẾT THÚC PHIÊN");
                if (timer != null) timer.stop();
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

    private Bidder resolveCurrentBidder() {
        User user = ClientApp.getCurrentUser();
        if (user instanceof Bidder b) {
            return b;
        }
        String username = user != null ? user.getUsername() : "guest";
        String email = user != null ? user.getEmail() : "guest@uet.edu.vn";
        return new Bidder(username, "123", email);
    }

    @FXML
    private void handlePlaceBid() {
        try {
            double amount = Double.parseDouble(bidAmountField.getText().trim());
            Bidder bidder = resolveCurrentBidder();

            AuctionSocketClient socketClient = AuctionSocketClient.getInstance();
            if (socketClient.isConnected()) {
                // Chế độ Client-Server: gửi yêu cầu đặt giá qua Socket TCP
                socketClient.sendBidRequest(auction.getId(), bidder.getUsername(), amount);
                bidAmountField.clear();
                return;
            }

            // Chế độ Local (khi không bật AuctionServer)
            auction.placeBid(bidder, amount);
            AuctionDAO.getInstance().saveBidTransaction(auction.getId(), bidder.getUsername(), amount);
            autoBidEngine.triggerAutoBidding(auction);
            AuctionDAO.getInstance().saveAuctions();
            if (auction.getCurrentHighestBid() > amount && auction.getCurrentLeader() != null) {
                AuctionDAO.getInstance().saveBidTransaction(
                        auction.getId(),
                        auction.getCurrentLeader().getUsername(),
                        auction.getCurrentHighestBid()
                );
            }

            String timePoint = LocalDateTime.now().format(TIME_FMT);
            priceSeries.getData().add(new XYChart.Data<>(timePoint, auction.getCurrentHighestBid()));
            appendLog("[" + timePoint + "] " + bidder.getUsername() + " đặt giá $" + amount);
            if (auction.getCurrentHighestBid() > amount && auction.getCurrentLeader() != null) {
                appendLog("[" + timePoint + "] Auto-Bid: " + auction.getCurrentLeader().getUsername()
                        + " dẫn đầu với $" + auction.getCurrentHighestBid());
            }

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
            AutoBidEngine.validateAutoBid(auction, maxBid, increment);
            Bidder bidder = resolveCurrentBidder();

            AuctionSocketClient socketClient = AuctionSocketClient.getInstance();
            if (socketClient.isConnected()) {
                socketClient.sendAutoBidRequest(auction.getId(), bidder.getUsername(), maxBid, increment);
                return;
            }

            // Chế độ Local (khi không bật AuctionServer)
            double beforeBid = auction.getCurrentHighestBid();
            AutoBidConfig config = new AutoBidConfig(bidder, maxBid, increment);
            autoBidEngine.registerAutoBid(auction, config);
            AuctionDAO.getInstance().saveAuctions();

            double afterBid = auction.getCurrentHighestBid();
            String timePoint = LocalDateTime.now().format(TIME_FMT);
            if (afterBid > beforeBid) {
                priceSeries.getData().add(new XYChart.Data<>(timePoint, afterBid));
                if (auction.getCurrentLeader() != null) {
                    AuctionDAO.getInstance().saveBidTransaction(
                            auction.getId(),
                            auction.getCurrentLeader().getUsername(),
                            afterBid
                    );
                }
            }
            appendLog("[" + timePoint + "] " + bidder.getUsername() + " kích hoạt Auto-Bid tới $" + maxBid);

            feedbackLabel.setStyle("-fx-text-fill: #16a34a;");
            feedbackLabel.setText("Đã kích hoạt Auto-Bid tới mức $" + maxBid);
            updateUI();
        } catch (InvalidBidException | NumberFormatException ex) {
            feedbackLabel.setStyle("-fx-text-fill: #dc2626;");
            feedbackLabel.setText("Lỗi Auto-Bid: " + ex.getMessage());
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
        AuctionSocketClient.getInstance().setOnMessageCallback(null);
        ClientApp.switchScene("/fxml/market.fxml", "Sàn Đấu Giá UET");
    }
}