package com.uet.auction.client;

import com.uet.auction.common.model.Auction;
import com.uet.auction.common.model.User;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class ClientApp extends Application {
  private static Stage primaryStage;
  private static User currentUser;
  private static Auction selectedAuction;

  @Override
  public void start(Stage stage) {
    primaryStage = stage;
    var iconStream = ClientApp.class.getResourceAsStream("/images/app-icon.png");
    if (iconStream != null) {
      primaryStage.getIcons().add(new Image(iconStream));
    }
    switchScene("/fxml/login.fxml", "Đăng nhập - Hệ thống Đấu giá UET");
    primaryStage.show();
  }

  public static void switchScene(String fxmlPath, String title) {
    try {
      FXMLLoader loader = new FXMLLoader(ClientApp.class.getResource(fxmlPath));
      Parent root = loader.load();
      Scene currentScene = primaryStage.getScene();

      if (currentScene == null) {
        Scene scene = new Scene(root);
        var cssUrl = ClientApp.class.getResource("/css/style.css");
        if (cssUrl != null) {
          scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        primaryStage.setScene(scene);
      } else {
        currentScene.setRoot(root);

        if (!primaryStage.isMaximized() && !primaryStage.isFullScreen()) {
          double prefW = root.prefWidth(-1);
          double prefH = root.prefHeight(-1);
          if (prefW > currentScene.getWidth()) {
            primaryStage.setWidth(prefW + 16);
          }
          if (prefH > currentScene.getHeight()) {
            primaryStage.setHeight(prefH + 39);
          }
        }
      }

      primaryStage.setTitle(title);
    } catch (Exception e) {
      System.err.println("Lỗi chuyển màn hình " + fxmlPath + ": " + e.getMessage());
    }
  }



  public static User getCurrentUser() { return currentUser; }
  public static void setCurrentUser(User user) { currentUser = user; }

  public static Auction getSelectedAuction() { return selectedAuction; }
  public static void setSelectedAuction(Auction auction) { selectedAuction = auction; }

  public static void main(String[] args) {
    launch(args);
  }
}
