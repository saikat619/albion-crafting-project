-- Albion Item Store schema
-- Matches the Item / ItemPrice JPA entities (Hibernate's default
-- camelCase -> snake_case column naming).

CREATE DATABASE IF NOT EXISTS albion_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE albion_db;

-- ---------------------------------------------------------------
-- items: the item catalog (names, tiers, categories)
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS items (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    unique_name     VARCHAR(150) NOT NULL,
    display_name    VARCHAR(255),
    tier            INT,
    enchantment     INT,
    category        VARCHAR(100),
    sub_category    VARCHAR(100),
    icon_url        VARCHAR(500),
    last_updated    DATETIME,

    CONSTRAINT uk_items_unique_name UNIQUE (unique_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_items_category ON items (category);
CREATE INDEX idx_items_tier ON items (tier);

-- ---------------------------------------------------------------
-- item_prices: market price snapshots per item/city/quality
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS item_prices (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_unique_name        VARCHAR(150) NOT NULL,
    city                    VARCHAR(50),
    quality                 INT,

    sell_price_min          BIGINT,
    sell_price_min_date     DATETIME,
    sell_price_max          BIGINT,
    sell_price_max_date     DATETIME,

    buy_price_min           BIGINT,
    buy_price_min_date      DATETIME,
    buy_price_max           BIGINT,
    buy_price_max_date      DATETIME,

    fetched_at              DATETIME,

    CONSTRAINT fk_item_prices_item
        FOREIGN KEY (item_unique_name) REFERENCES items (unique_name)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_prices_item_city_quality
    ON item_prices (item_unique_name, city, quality);

CREATE INDEX idx_prices_fetched_at
    ON item_prices (fetched_at);
