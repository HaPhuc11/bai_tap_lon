package com.uet.auction;

import com.uet.auction.client.network.AuctionSocketClient;
import com.uet.auction.common.model.Auction;
import com.uet.auction.common.util.ImageStorageUtil;
import com.uet.auction.server.controller.ClientHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ImageSyncTest {

    @Test
    void testExtractSafeFileNameSanitizesTraversal() {
        assertEquals("secret.png", ImageStorageUtil.extractSafeFileName("..\\..\\secret.png"));
        assertEquals("_secret.png", ImageStorageUtil.extractSafeFileName("..secret.png"));
        assertEquals("iphone.jpg", ImageStorageUtil.extractSafeFileName("data\\images\\iphone.jpg"));
        assertEquals("data/images/test.png", ImageStorageUtil.normalizePath("data\\images\\test.png"));
    }

    @Test
    void testImageUploadAndFetchOverSocket(@TempDir Path tempDir) throws Exception {
        Path sourceImg = tempDir.resolve("sample_phone.png");
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, 32, 32);
        g.dispose();
        assertTrue(ImageIO.write(img, "png", sourceImg.toFile()));

        String encoded = ImageStorageUtil.encodeFileToBase64(sourceImg.toString());
        assertNotNull(encoded);
        assertFalse(encoded.isBlank());

        try (ServerSocket serverSocket = new ServerSocket(0)) {
            int port = serverSocket.getLocalPort();
            Thread acceptThread = new Thread(() -> {
                while (!serverSocket.isClosed()) {
                    try {
                        Socket s = serverSocket.accept();
                        new Thread(new ClientHandler(s)).start();
                    } catch (IOException ignored) {
                        break;
                    }
                }
            });
            acceptThread.setDaemon(true);
            acceptThread.start();

            AuctionSocketClient client = AuctionSocketClient.getInstance();
            client.disconnect();
            assertTrue(client.connect("127.0.0.1", port));

            String uniqueName = "SyncTestPhone_" + System.currentTimeMillis();
            boolean created = client.createAuction(
                    "ELECTRONICS", uniqueName, "98% pin", 1000.0, "12", 15,
                    "seller_uet", sourceImg.toString()
            );
            assertTrue(created, "Tạo phiên kèm ảnh phải thành công");

            List<Auction> list = client.fetchAuctions();
            assertNotNull(list);
            Auction createdAuction = list.stream()
                    .filter(a -> uniqueName.equals(a.getItem().getName()))
                    .findFirst()
                    .orElse(null);
            assertNotNull(createdAuction);
            String serverImagePath = createdAuction.getItem().getImagePath();
            assertNotNull(serverImagePath);
            assertFalse(serverImagePath.isBlank());

            // Giả lập máy khác chưa có file ảnh trong data/images/
            Path localCached = ImageStorageUtil.resolveLocalFile(serverImagePath);
            if (localCached != null) {
                Files.deleteIfExists(localCached);
            }
            assertNull(ImageStorageUtil.resolveLocalFile(serverImagePath));

            // Máy khác gọi fetchImage để tải ảnh từ Server về máy mình
            String downloadedPath = client.fetchImage(createdAuction.getId(), serverImagePath);
            assertNotNull(downloadedPath, "Phải tải được ảnh từ Server về máy khác");
            Path downloadedFile = ImageStorageUtil.resolveLocalFile(downloadedPath);
            assertNotNull(downloadedFile);
            assertTrue(Files.size(downloadedFile) > 0);

            // Dọn dẹp file test
            Files.deleteIfExists(downloadedFile);
            client.disconnect();
        }
    }
}
