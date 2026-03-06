#!/usr/bin/env python3
"""
Test data producer for MarketPulse.
Sends sample market data to Kafka topics.
"""

import json
import time
import random
from datetime import datetime
from kafka import KafkaProducer

# Kafka configuration
KAFKA_BOOTSTRAP_SERVERS = ['localhost:9092']
TOPICS = {
    'trade': 'market.trade',
    'ticker': 'market.ticker',
    'kline': 'market.kline',
    'depth': 'market.depth',
    'depth_update': 'market.depth.update'
}

# Sample symbols
SYMBOLS = [
    {'id': 1, 'symbol': 'BTC_USDT', 'price': 50000.0},
    {'id': 2, 'symbol': 'ETH_USDT', 'price': 3000.0},
    {'id': 3, 'symbol': 'BNB_USDT', 'price': 400.0},
    {'id': 4, 'symbol': 'SOL_USDT', 'price': 100.0},
    {'id': 5, 'symbol': 'XRP_USDT', 'price': 0.5}
]

def create_producer():
    return KafkaProducer(
        bootstrap_servers=KAFKA_BOOTSTRAP_SERVERS,
        value_serializer=lambda v: json.dumps(v).encode('utf-8')
    )

def generate_trade(symbol_info):
    """Generate random trade data"""
    base_price = symbol_info['price']
    price_change = random.uniform(-0.01, 0.01) * base_price
    
    return {
        'id': int(time.time() * 1000000),
        'symbolId': symbol_info['id'],
        'time': int(time.time() * 1000),
        'price': round(base_price + price_change, 2),
        'amount': round(random.uniform(0.001, 10.0), 6),
        'side': random.choice([1, 2])  # 1=BUY, 2=SELL
    }

def generate_ticker(symbol_info):
    """Generate random ticker data"""
    base_price = symbol_info['price']
    open_price = base_price * random.uniform(0.98, 1.02)
    close_price = base_price * random.uniform(0.98, 1.02)
    high_price = max(open_price, close_price) * random.uniform(1.0, 1.02)
    low_price = min(open_price, close_price) * random.uniform(0.98, 1.0)
    
    return {
        'symbolId': symbol_info['id'],
        'time': int(time.time() * 1000),
        'open': round(open_price, 2),
        'close': round(close_price, 2),
        'high': round(high_price, 2),
        'low': round(low_price, 2),
        'quantity': round(random.uniform(100, 10000), 6),
        'quoteQty': round(random.uniform(1000000, 100000000), 2),
        'changeValue': round(close_price - open_price, 2),
        'changeRate': round((close_price - open_price) / open_price, 4)
    }

def generate_kline(symbol_info):
    """Generate random kline data"""
    base_price = symbol_info['price']
    open_price = base_price * random.uniform(0.99, 1.01)
    close_price = base_price * random.uniform(0.99, 1.01)
    high_price = max(open_price, close_price) * random.uniform(1.0, 1.01)
    low_price = min(open_price, close_price) * random.uniform(0.99, 1.0)
    
    return {
        'symbolId': symbol_info['id'],
        'interval': random.choice(['1m', '5m', '15m', '1h']),
        'time': int(time.time() * 1000),
        'open': round(open_price, 2),
        'close': round(close_price, 2),
        'high': round(high_price, 2),
        'low': round(low_price, 2),
        'quantity': round(random.uniform(10, 1000), 6),
        'quoteQty': round(random.uniform(10000, 1000000), 2)
    }

def generate_depth(symbol_info):
    """Generate random depth data"""
    base_price = symbol_info['price']
    asks = []
    bids = []
    
    for i in range(50):
        ask_price = base_price + (i + 1) * 0.01
        asks.append([str(round(ask_price, 2)), str(round(random.uniform(0.1, 10.0), 6))])
        
        bid_price = base_price - (i + 1) * 0.01
        bids.append([str(round(bid_price, 2)), str(round(random.uniform(0.1, 10.0), 6))])
    
    return {
        'symbolId': symbol_info['id'],
        'updateId': int(time.time() * 1000),
        'asks': asks,
        'bids': bids
    }

def generate_depth_update(symbol_info):
    """Generate random depth update data"""
    base_price = symbol_info['price']
    asks = []
    bids = []
    
    # Random number of updates (1-5)
    num_updates = random.randint(1, 5)
    for i in range(num_updates):
        if random.random() > 0.5:
            ask_price = base_price + random.uniform(0.01, 1.0)
            asks.append([str(round(ask_price, 2)), str(round(random.uniform(0.0, 10.0), 6))])
        else:
            bid_price = base_price - random.uniform(0.01, 1.0)
            bids.append([str(round(bid_price, 2)), str(round(random.uniform(0.0, 10.0), 6))])
    
    current_time = int(time.time() * 1000)
    return {
        'symbolId': symbol_info['id'],
        'firstUpdateId': current_time - 100,
        'lastUpdateId': current_time,
        'asks': asks,
        'bids': bids
    }

def main():
    print("Starting MarketPulse test data producer...")
    producer = create_producer()
    
    try:
        iteration = 0
        while True:
            iteration += 1
            
            for symbol_info in SYMBOLS:
                # Send trade data (high frequency)
                trade = generate_trade(symbol_info)
                producer.send(TOPICS['trade'], trade)
                
                # Send ticker data (every 10 iterations)
                if iteration % 10 == 0:
                    ticker = generate_ticker(symbol_info)
                    producer.send(TOPICS['ticker'], ticker)
                
                # Send kline data (every 20 iterations)
                if iteration % 20 == 0:
                    kline = generate_kline(symbol_info)
                    producer.send(TOPICS['kline'], kline)
                
                # Send depth data (every 30 iterations)
                if iteration % 30 == 0:
                    depth = generate_depth(symbol_info)
                    producer.send(TOPICS['depth'], depth)
                
                # Send depth update (every 5 iterations)
                if iteration % 5 == 0:
                    depth_update = generate_depth_update(symbol_info)
                    producer.send(TOPICS['depth_update'], depth_update)
            
            producer.flush()
            
            if iteration % 100 == 0:
                print(f"Sent {iteration} batches of test data...")
            
            time.sleep(0.1)  # 100ms interval
            
    except KeyboardInterrupt:
        print("\nStopping producer...")
    finally:
        producer.close()
        print("Producer closed.")

if __name__ == '__main__':
    main()
