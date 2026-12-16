CREATE TABLE IF NOT EXISTS users (
     id TEXT PRIMARY KEY,
     username TEXT NOT NULL UNIQUE,
     password_hash TEXT NOT NULL,
     email TEXT NOT NULL,
     role TEXT NOT NULL,
     created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS auctions (
    id TEXT PRIMARY KEY,
    item_name TEXT NOT NULL,
    item_desc TEXT,
    item_type TEXT NOT NULL,
    start_price REAL NOT NULL,
    current_highest_bid REAL NOT NULL,
    seller_username TEXT NOT NULL,
    leader_username TEXT,
    status TEXT NOT NULL,
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    image_path TEXT,
    image_data TEXT,
    FOREIGN KEY (seller_username) REFERENCES users(username)
);

CREATE TABLE IF NOT EXISTS bid_transactions (
    id TEXT PRIMARY KEY,
    auction_id TEXT NOT NULL,
    bidder_username TEXT NOT NULL,
    amount REAL NOT NULL,
    created_at TEXT NOT NULL,
    FOREIGN KEY (auction_id) REFERENCES auctions(id),
    FOREIGN KEY (bidder_username) REFERENCES users(username)
);