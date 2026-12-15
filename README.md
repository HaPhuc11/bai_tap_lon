# Online Auction System — Hệ Thống Đấu Giá Trực Tuyến (UET)

Ứng dụng đấu giá trực tuyến mô hình **Client–Server** viết bằng **Java 21**, **JavaFX 21**, **SQLite (JDBC)**, **Socket TCP (JSON DTO)**, hỗ trợ cập nhật giá thời gian thực (**Observer Pattern**), **Auto-Bidding**, **Anti-Sniping**, và **Realtime Price Curve**.

## Công nghệ sử dụng
- **Ngôn ngữ & Build:** Java 21, Maven
- **Giao diện (Client MVC):** JavaFX 21 + FXML + CSS (`LineChart` realtime)
- **Mạng:** TCP Socket cổng `8888`, truyền tải bản tin JSON (`SocketMessage` DTO + Jackson)
- **Cơ sở dữ liệu & Bảo mật:** SQLite (`sqlite-jdbc`), `PreparedStatement`, BCrypt (`jBCrypt`), `BloomFilter`, SLF4J + Logback
- **Concurrency:** `ReentrantReadWriteLock`, `ScheduledExecutorService`, `ConcurrentHashMap`, `CopyOnWriteArrayList`, `PriorityQueue`, `ExecutorService`
- **Kiểm thử & CI/CD:** JUnit 5 + Mockito, GitHub Actions, Docker

## Phân công thành viên (4 người)
| Thành viên | GitHub | Mảng phụ trách chính |
| :--- | :--- | :--- |
| Trần Minh Thái | `pykkachu` | `Entity`, `Item` hierarchy, Maven `pom.xml`, SQLite DAO, BCrypt, `BloomFilter`, `SocketMessage`, `AuctionSocketClient` |
| Xuân Quang | `xuanquang-hub` | `User`/`Bidder`/`Seller`/`Admin`, `InvalidBidException`, `AutoBidEngine`, Login/Seller/Admin UI, `AuctionObserver`/`AuctionSubject` |
| Hà Phúc | `HaPhuc11` | `Auction` (`ReentrantReadWriteLock`, Anti-sniping, 5 trạng thái), `ClientApp`, `Launcher`, Market UI, `AuctionServer`, `ClientHandler`, `AuctionScheduler` |
| Nguyễn Bá Tân | `batan-bit` | `ItemFactory`, `AuctionManager`, Bidding Room UI (`LineChart` + Chat), Unit Tests (JUnit 5 + Mockito), CI/CD, `Dockerfile`, `README.md` |

## Hướng dẫn chạy
1. **Chạy toàn bộ Unit Test:**
   ```bash
   mvn clean test
   ```
2. **Khởi động Server (cổng 8888):**
   Chạy `main()` trong `com.uet.auction.server.controller.AuctionServer`.
3. **Khởi động Client JavaFX:**
   Chạy `main()` trong `com.uet.auction.client.Launcher` (hoặc `mvn javafx:run`).
4. **Tài khoản mẫu:**
   - **Admin:** `admin` / `admin`
   - **Seller:** `seller_uet` / `123`
   - **Bidder:** `bidder1` / `123` hoặc `bidder2` / `123`
