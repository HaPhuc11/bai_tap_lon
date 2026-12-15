package com.uet.auction.client.network;

import com.uet.auction.common.dto.SocketMessage;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.function.Consumer;

public class AuctionSocketClient {
    private static final Logger logger = LoggerFactory.getLogger(AuctionSocketClient.class);
    private static final String HOST = "kodama.proxy.rlwy.net";
    private static final int PORT = 52926;
    private static final AuctionSocketClient instance = new AuctionSocketClient();

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Consumer<SocketMessage> onMessageCallback;
    private volatile boolean connected = false;

    private AuctionSocketClient() {
    }

    public static AuctionSocketClient getInstance() {
        return instance;
    }

    public synchronized boolean connect() {
        if (connected) return true;
        try {
            socket = new Socket(HOST, PORT);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            connected = true;

            Thread listenerThread = new Thread(this::listenLoop, "Socket-Client-Listener");
            listenerThread.setDaemon(true);
            listenerThread.start();
            logger.info("Đã kết nối tới AuctionServer {}:{}", HOST, PORT);
            return true;
        } catch (IOException e) {
            connected = false;
            logger.debug("Không thể kết nối tới Server (đang chạy chế độ Local): {}", e.getMessage());
            return false;
        }
    }

    private void listenLoop() {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                SocketMessage msg = SocketMessage.fromJson(line);
                if (msg != null && onMessageCallback != null) {
                    Platform.runLater(() -> onMessageCallback.accept(msg));
                }
            }
        } catch (IOException e) {
            connected = false;
            logger.info("Ngắt kết nối khỏi AuctionServer");
        }
    }

    public void sendBidRequest(String auctionId, String username, double amount) {
        if (!connected && !connect()) {
            return;
        }
        SocketMessage req = new SocketMessage(SocketMessage.TYPE_BID_REQUEST, auctionId, username, amount, "", "");
        out.println(req.toJson());
    }

    public void sendChatMessage(String auctionId, String username, String text) {
        if (!connected && !connect()) {
            return;
        }
        SocketMessage chat = new SocketMessage(SocketMessage.TYPE_CHAT_MESSAGE, auctionId, username, 0, "", text);
        out.println(chat.toJson());
    }

    public synchronized void disconnect() {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }

    public void setOnMessageCallback(Consumer<SocketMessage> callback) {
        this.onMessageCallback = callback;
    }

    public boolean isConnected() {
        return connected;
    }
}