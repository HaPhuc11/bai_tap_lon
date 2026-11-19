package com.uet.auction.client;

import com.uet.auction.common.model.Auction;
import com.uet.auction.common.model.User;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ClientApp extends Application {
  private static Stage primaryStage;
  private static User currentUser;
  private static Auction selectedAuction;

  @Override
  public void start(Stage stage) {
    primaryStage = stage;
    switchScene("/fxml/login.fxml", "Đăng nhập - Hệ thống Đấu giá UET");
    primaryStage.show();
  }

  public static void switchScene(String fxmlPath, String title) {
    try {
      FXMLLoader loader = new FXMLLoader(ClientApp.class.getResource(fxmlPath));
      Parent root = loader.load();
      primaryStage.setTitle(title);
      primaryStage.setScene(new Scene(root));
    } catch (Exception e) {
      e.printStackTrace();
    }
  }


