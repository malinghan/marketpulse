-- MarketPulse Database Schema

CREATE DATABASE IF NOT EXISTS marketpulse DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE marketpulse;

-- Symbol table
CREATE TABLE IF NOT EXISTS symbol (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    symbol VARCHAR(50) NOT NULL COMMENT 'Trading pair symbol, e.g., BTC_USDT',
    base_currency VARCHAR(20) NOT NULL COMMENT 'Base currency, e.g., BTC',
    quote_currency VARCHAR(20) NOT NULL COMMENT 'Quote currency, e.g., USDT',
    price_precision INT NOT NULL DEFAULT 8 COMMENT 'Price decimal precision',
    quantity_precision INT NOT NULL DEFAULT 8 COMMENT 'Quantity decimal precision',
    status INT NOT NULL DEFAULT 1 COMMENT 'Status: 1=active, 0=inactive',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_symbol (symbol),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Trading pair symbols';

-- Insert sample data
INSERT INTO symbol (symbol, base_currency, quote_currency, price_precision, quantity_precision, status) VALUES
('BTC_USDT', 'BTC', 'USDT', 2, 6, 1),
('ETH_USDT', 'ETH', 'USDT', 2, 6, 1),
('BNB_USDT', 'BNB', 'USDT', 2, 6, 1),
('SOL_USDT', 'SOL', 'USDT', 2, 6, 1),
('XRP_USDT', 'XRP', 'USDT', 4, 2, 1);
