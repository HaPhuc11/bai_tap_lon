# Online Auction System — Hệ Thống Đấu Giá Trực Tuyến (UET)

> Bài tập lớn môn **Lập trình nâng cao** — Đại học Công nghệ, ĐHQGHN (UET)

---

## 1. Mô tả bài toán và phạm vi hệ thống

**Hệ thống đấu giá trực tuyến (Online Auction System)** cho phép nhiều người dùng cùng cạnh tranh đặt giá cho các sản phẩm trong một khoảng thời gian xác định. Thay vì bán với giá cố định, người bán (**Seller**) đăng sản phẩm kèm giá khởi điểm và thời lượng phiên; người mua (**Bidder**) tham gia trả giá trực tiếp hoặc cài đặt đấu giá tự động; quản trị viên (**Admin**) giám sát phiên đấu giá, người dùng và trạng thái thanh toán.

Hệ thống được xây dựng theo kiến trúc **Client–Server** kết hợp mô hình **MVC**, giao tiếp qua **TCP Socket** sử dụng gói tin **JSON DTO (`SocketMessage`)**, lưu trữ dữ liệu bền vững bằng **SQLite (JDBC)** và hỗ trợ cập nhật giá **realtime** đa Client thông qua **Observer Pattern**.

### Phân công thành viên (4 người)

| Thành viên | Mã sinh viên | GitHub | Mảng phụ trách chính |
| :--- | :--- | :--- | :--- |
| Trần Minh Thái | 25024233 | `pykkachu` | `Entity`, `Item` hierarchy, Maven `pom.xml`, SQLite DAO (`DatabaseConnection`, `UserDAO`, `AuctionDAO`), `PasswordHasher` (BCrypt), `BloomFilter`, `SocketMessage` DTO, `AuctionSocketClient`, `README.md` |
| Xuân Quang | 25020753 | `xuanquang-hub` | `User`/`Bidder`/`Seller`/`Admin`, `InvalidBidException`, `AutoBidEngine`, `AutoBidConfig`, Login/Seller/Admin UI, `AuctionObserver`/`AuctionSubject` |
| Hà Phúc | 25020746 | `HaPhuc11` | `Auction` (`ReentrantReadWriteLock`, Anti-sniping, vòng đời 5 trạng thái), `ClientApp`, `Launcher`, Market UI, `AuctionServer`, `ClientHandler`, `AuctionScheduler` |
| Nguyễn Bá Tân | 25020788 | `batan-bit` | `ItemFactory`, `AuctionManager`, Bidding Room UI (`LineChart` + Live Chat + Hình ảnh), CSS, Unit Tests (JUnit 5 + Mockito), GitHub Actions CI/CD, `Dockerfile`, `Quay DEMO` |

---

## 2. Công nghệ sử dụng, môi trường chạy và yêu cầu cài đặt

### Công nghệ sử dụng

| Thành phần | Công nghệ / Thư viện |
| :--- | :--- |
| Ngôn ngữ & Build tool | Java 21 (`--release 21`), Apache Maven |
| Giao diện Client (GUI) | JavaFX 21.0.2 + FXML + CSS (`LineChart` realtime) |
| Mạng & Giao thức | TCP Socket (cổng `8888`), JSON DTO với Jackson Databind `2.23.0` |
| Cơ sở dữ liệu | SQLite (`sqlite-jdbc 3.46.1.3`) + `PreparedStatement` + Foreign Keys |
| Bảo mật & Cấu trúc dữ liệu | `jBCrypt 0.4` (băm mật khẩu), `BloomFilter` (lọc nhanh username), `PriorityQueue` |
| Đa luồng & Concurrency | `ReentrantReadWriteLock`, `ScheduledExecutorService`, `ExecutorService`, `ConcurrentHashMap`, `CopyOnWriteArrayList`, `CompletableFuture`, `volatile` |
| Logging | SLF4J + Logback `1.6.8` (xuất console & `data/auction.log`) |
| Kiểm thử & CI/CD | JUnit 5 (`5.10.2`), Mockito (`5.25.0`), GitHub Actions, Docker |
| Triển khai Cloud | Railway.app (`reseau.proxy.rlwy.net:33133`, gắn Volume `/app/data`) |

### Môi trường chạy & Yêu cầu cài đặt
- **Hệ điều hành:** Windows 10/11, macOS hoặc Linux.
- **Yêu cầu khi chạy từ mã nguồn:**
  - **JDK 21** trở lên (`java -version`).
  - **Apache Maven 3.9+** (`mvn -version`) hoặc dùng Maven tích hợp sẵn trong IntelliJ IDEA.
  - Kết nối Internet (nếu kết nối tới Server Cloud trên Railway) hoặc chạy hoàn toàn offline ở chế độ Local.
- **Môi trường Cloud sẵn có:** Server `AuctionServer` đã được deploy 24/7 trên **Railway** tại `reseau.proxy.rlwy.net:33133` (dữ liệu SQLite lưu bền vững trong Volume `/app/data`).

---

## 3. Cấu trúc thư mục và các module chính

```text
bai_tap_lon_2/
├── .github/workflows/blank.yml           # Pipeline CI/CD (GitHub Actions: mvn clean test)
├── Dockerfile                            # Đóng gói AuctionServer (Fat JAR) để deploy Cloud
├── pom.xml                               # Quản lý dependency, JavaFX & Shade plugin
├── README.md                             # Tài liệu hướng dẫn dự án
└── src/
    ├── main/
    │   ├── java/com/uet/auction/
    │   │   ├── client/                   # Tầng Client (MVC + Socket Client)
    │   │   │   ├── ClientApp.java        # Ứng dụng JavaFX chính, quản lý chuyển Scene & icon
    │   │   │   ├── Launcher.java         # Entry point chạy trực tiếp không lỗi module JavaFX
    │   │   │   ├── controller/           # LoginController, MarketController, SellerController,
    │   │   │   │                         # BiddingController, AdminController
    │   │   │   └── network/
    │   │   │       └── AuctionSocketClient.java   # TCP Client (Request–Response + Push Listener)
    │   │   ├── common/                   # Tầng dùng chung giữa Client và Server
    │   │   │   ├── dto/
    │   │   │   │   └── SocketMessage.java         # Gói tin JSON DTO (Login, Bid, Chat, Alert...)
    │   │   │   ├── exception/
    │   │   │   │   └── InvalidBidException.java   # Ngoại lệ đặt giá không hợp lệ
    │   │   │   ├── model/                # Entity, User (Bidder, Seller, Admin),
    │   │   │   │                         # Item (Electronics, Art, Vehicle), ItemFactory,
    │   │   │   │                         # Auction, BidTransaction, AutoBidConfig
    │   │   │   └── util/                 # PasswordHasher (BCrypt), BloomFilter
    │   │   └── server/                   # Tầng Server (Socket + Service + Observer + DAO)
    │   │       ├── controller/           # AuctionServer, ClientHandler, AuctionScheduler
    │   │       ├── dao/                  # DatabaseConnection (SQLite), IUserRepository,
    │   │       │                         # IAuctionRepository, UserDAO, AuctionDAO
    │   │       ├── observer/             # AuctionObserver, AuctionSubject (Realtime Broadcast)
    │   │       └── service/              # AuctionManager (Singleton), AutoBidEngine
    │   └── resources/
    │       ├── css/style.css             # Giao diện CSS chung
    │       ├── db_scripts/init.sql       # Schema SQLite (users, auctions, bid_transactions)
    │       ├── fxml/                     # login.fxml, market.fxml, seller.fxml,
    │       │                             # bidding_room.fxml, admin.fxml
    │       ├── images/                   # app-icon.png, app-icon.ico
    │       └── logback.xml               # Cấu hình ghi log SLF4J/Logback
    └── test/java/com/uet/auction/        # Bộ kiểm thử tự động (5 file, 16 test cases)
        ├── AuctionConcurrencyTest.java   # Test 50 luồng đặt giá đồng thời & Anti-sniping
        ├── AutoBidEngineTest.java        # Test đấu giá tự động (PriorityQueue, cạnh tranh, maxBid)
        ├── ItemFactoryAndModelTest.java  # Test Factory Method, validation & vòng đời 5 trạng thái
        ├── ObserverAndDtoTest.java       # Test Observer realtime & JSON DTO serialization
        └── SecurityAndMockRepositoryTest.java  # Test BCrypt, BloomFilter & Mockito Repository
```

---

## 4. Câu lệnh dòng lệnh để chạy chương trình

```bash
# 1. Biên dịch và chạy toàn bộ 16 Unit Tests (JUnit 5 + Mockito)
mvn clean test

# 2. Đóng gói Fat JAR cho AuctionServer (tạo target/auction-system-1.0-SNAPSHOT.jar)
mvn clean package -DskipTests

# 3. Chạy Socket Server từ file JAR đã đóng gói (lắng nghe cổng 8888)
java -jar target/auction-system-1.0-SNAPSHOT.jar

# 4. Chạy giao diện Client JavaFX bằng Maven
mvn javafx:run

# 5. (Tùy chọn) Chạy Server bằng Docker
docker build -t auction-server .
docker run -d --name auction-server -p 8888:8888 -v "$(pwd)/data:/app/data" auction-server
```

---

## 5. Hướng dẫn chạy Server / Client theo thứ tự cụ thể

### Cách 1 — Chạy nhanh (dành cho người dùng / demo)
Server đã chạy sẵn 24/7 trên cloud (`reseau.proxy.rlwy.net:33133`), **chỉ cần chạy file `.exe`**:
1. Tải và mở file `AuctionUET-1.0.exe` (tại mục **Releases** của repo hoặc link Google Drive).
2. Đăng ký tài khoản mới hoặc đăng nhập bằng tài khoản mẫu (`bidder1`/`123`, `seller_uet`/`123`, `admin`/`admin`).
3. Bắt đầu sử dụng (xem danh sách phiên, đặt giá realtime, Auto-Bid, chat phòng đấu giá...).

### Cách 2 — Chạy từ mã nguồn (dành cho việc chấm điểm / phát triển)
**Yêu cầu:** đã cài **JDK 21+** và **Maven**.

- **Chạy Client (mặc định kết nối Server Cloud trên Railway):**
  ```powershell
  mvn javafx:run
  ```
- **Chạy Server + Client tại máy Local (nếu muốn tự host):**
  1. Mở `AuctionServer.java` trong IntelliJ IDEA và bấm **Run** (lắng nghe cổng `8888`).
  2. Chạy Client trỏ về Local:
     ```powershell
     $env:AUCTION_HOST="127.0.0.1"; $env:AUCTION_PORT="8888"; mvn javafx:run
     ```
- **Chạy Unit Test (16 test cases):**
  ```powershell
  mvn clean test
  ```

> Thứ tự khi tự host: **chạy Server trước → chạy Client sau**. Còn khi dùng Server Cloud trên Railway thì chỉ cần chạy Client.

---

## 6. Danh sách chức năng đã hoàn thành

### Chức năng bắt buộc
- [x] **Quản lý người dùng & phân quyền:** Đăng ký, đăng nhập, phân vai trò `Bidder`, `Seller`, `Admin`; mật khẩu băm bằng **BCrypt** kết hợp lọc nhanh username bằng **BloomFilter**.
- [x] **Quản lý sản phẩm đấu giá (Seller):** Thêm / sửa / xóa sản phẩm thuộc 3 loại `Electronics`, `Art`, `Vehicle`; hỗ trợ chọn và hiển thị **hình ảnh sản phẩm**.
- [x] **Sàn đấu giá & Tìm kiếm (Marketplace):** Xem danh sách phiên đấu giá, tìm kiếm theo tên sản phẩm, vào phòng đấu giá trực tiếp.
- [x] **Tham gia đấu giá & Xử lý ngoại lệ:** Kiểm tra hợp lệ giá đấu (`InvalidBidException`), cập nhật giá cao nhất và người dẫn đầu tức thì.
- [x] **Kết thúc phiên & Vòng đời 5 trạng thái:** Tự động đóng phiên hết giờ phía Server bằng `AuctionScheduler` (`ScheduledExecutorService`), xác định người thắng cuộc, chuyển đủ trạng thái `OPEN → RUNNING → FINISHED → PAID / CANCELED`.
- [x] **Quản trị hệ thống (Admin Dashboard):** Xem thống kê phiên/người dùng/doanh thu, đóng phiên, xác nhận thanh toán (`PAID`) và hủy phiên (`CANCELED`).

### Chức năng nâng cao & Kiến trúc
- [x] **Auto-Bidding (Đấu giá tự động):** Cài đặt `maxBid` và `increment`, tự động cạnh tranh bằng `PriorityQueue`, ưu tiên theo thời điểm đăng ký và không vượt quá `maxBid`.
- [x] **Concurrent Bidding (Đấu giá đồng thời an toàn):** Sử dụng `ReentrantReadWriteLock`, `ConcurrentHashMap`, `CopyOnWriteArrayList`; đã kiểm thử đồng thời với 50 luồng (`CountDownLatch`).
- [x] **Anti-Sniping Algorithm:** Tự động gia hạn thêm 30 giây nếu có lượt đặt giá hợp lệ trong 30 giây cuối.
- [x] **Realtime Update (Observer + TCP Socket):** Broadcast cập nhật giá, cảnh báo bị vượt giá (`OUTBID_ALERT`), thông báo đóng phiên và **Chat phòng đấu giá realtime** tới toàn bộ Client mà không cần polling.
- [x] **Bid History Visualization (Realtime Price Curve):** Biểu đồ đường `LineChart` cập nhật biến động giá theo thời gian thực + nhật ký giao dịch.
- [x] **Lưu trữ SQLite + CI/CD + Cloud:** 3 bảng quan hệ (`users`, `auctions`, `bid_transactions`), 16 Unit Tests (JUnit 5 + Mockito) chạy tự động trên GitHub Actions, đóng gói Docker deploy 24/7 trên Railway.

---

## 7. Video demo

- **Link Video Demo hệ thống:** [Video Demo trên YouTube](https://youtu.be/2IlZrxBR4no)
