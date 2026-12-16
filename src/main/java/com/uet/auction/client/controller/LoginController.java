package com.uet.auction.client.controller;
import com.uet.auction.client.network.AuctionSocketClient;
import com.uet.auction.client.ClientApp;
import com.uet.auction.common.model.Bidder;
import com.uet.auction.common.model.Seller;
import com.uet.auction.common.model.User;
import com.uet.auction.server.dao.AuctionDAO;
import com.uet.auction.server.dao.UserDAO;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField emailField;
    @FXML
    private ComboBox<String> roleComboBox;
    @FXML
    private Label messageLabel;

    @FXML
    public void initialize() {
        if (!AuctionSocketClient.getInstance().connect()) {
            AuctionDAO.getInstance(); // Chỉ khởi tạo DB cục bộ khi chạy offline
        }
        roleComboBox.getItems().addAll("BIDDER", "SELLER");
        roleComboBox.setValue("BIDDER");
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        AuctionSocketClient client = AuctionSocketClient.getInstance();
        User user = client.connect()
                ? client.login(username, password)
                : UserDAO.getInstance().authenticate(username, password);
        if (user == null) {
            messageLabel.setText("Sai tên đăng nhập hoặc mật khẩu!");
            return;
        }
        ClientApp.setCurrentUser(user);
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            ClientApp.switchScene("/fxml/admin.fxml", "Quản Trị Hệ Thống UET - " + user.getUsername());
        } else {
            ClientApp.switchScene("/fxml/market.fxml", "Sàn Đấu Giá UET - Xin chào " + user.getUsername());
        }
    }

    @FXML
    private void handleRegister() {
        try {
            String username = usernameField.getText().trim();
            String password = passwordField.getText().trim();
            String email = emailField.getText().trim().isEmpty()
                    ? username + "@uet.edu.vn" : emailField.getText().trim();
            String role = roleComboBox.getValue();

            User newUser = "SELLER".equals(role)
                    ? new Seller(username, password, email)
                    : new Bidder(username, password, email);

            AuctionSocketClient client = AuctionSocketClient.getInstance();
            boolean ok = client.connect()
                    ? client.register(username, password, email, role)
                    : UserDAO.getInstance().registerUser(newUser, password);

            if (ok) {
                messageLabel.setStyle("-fx-text-fill: #16a34a;");
                messageLabel.setText("Đăng ký thành công! Hãy bấm Đăng nhập.");
            } else {
                messageLabel.setStyle("-fx-text-fill: #dc2626;");
                messageLabel.setText("Tên đăng nhập đã tồn tại!");
            }
        } catch (IllegalArgumentException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }
}