#!/bin/bash

# Kafka 配置
KAFKA_BROKER="localhost:9092"

# Kafka Topics (根据 application.yaml 配置)
TOPIC_TRADE="market.trade"
TOPIC_TICKER="market.ticker"
TOPIC_KLINE="market.kline"
TOPIC_DEPTH="market.depth"
TOPIC_DEPTH_UPDATE="market.depth.update"

echo "=========================================="
echo "MarketPulse Kafka 测试数据生产者"
echo "=========================================="
echo ""

# 检查 kafka-console-producer 是否可用
if ! command -v kafka-console-producer &> /dev/null; then
    echo "错误: kafka-console-producer 命令未找到"
    echo "请确保 Kafka 已安装并在 PATH 中"
    exit 1
fi

echo "开始发送测试行情数据到 Kafka..."
echo ""

# 获取当前时间戳（毫秒）
TIMESTAMP=$(date +%s)000

# 发送 Trade 数据
echo "[1/5] 发送 Trade 数据..."
echo "{\"id\":123456,\"symbolId\":1,\"time\":${TIMESTAMP},\"price\":66000.00,\"amount\":0.5,\"side\":1}" | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC_TRADE
echo "✓ Trade 数据已发送到 topic: $TOPIC_TRADE"
echo ""

# 发送 Ticker 数据
echo "[2/5] 发送 Ticker 数据..."
echo "{\"symbolId\":1,\"time\":${TIMESTAMP},\"open\":65000.00,\"close\":66000.00,\"high\":67000.00,\"low\":64000.00,\"quantity\":1000.00,\"quoteQty\":6550000.00,\"changeValue\":1000.00,\"changeRate\":0.0152}" | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC_TICKER
echo "✓ Ticker 数据已发送到 topic: $TOPIC_TICKER"
echo ""

# 发送 Kline 数据
echo "[3/5] 发送 Kline 数据..."
echo "{\"symbolId\":1,\"interval\":\"1m\",\"time\":${TIMESTAMP},\"open\":65000.00,\"close\":66000.00,\"high\":67000.00,\"low\":64000.00,\"quantity\":100.00,\"quoteQty\":660000.00}" | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC_KLINE
echo "✓ Kline 数据已发送到 topic: $TOPIC_KLINE"
echo ""

# 发送 Depth 数据
echo "[4/5] 发送 Depth 数据..."
echo "{\"symbolId\":1,\"updateId\":1001,\"asks\":[[\"66010.00\",\"1.0\"],[\"66020.00\",\"2.0\"],[\"66030.00\",\"1.5\"]],\"bids\":[[\"65990.00\",\"1.5\"],[\"65980.00\",\"3.0\"],[\"65970.00\",\"2.5\"]]}" | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC_DEPTH
echo "✓ Depth 数据已发送到 topic: $TOPIC_DEPTH"
echo ""

# 发送 Depth Update 数据
echo "[5/5] 发送 Depth Update 数据..."
echo "{\"symbolId\":1,\"firstUpdateId\":1001,\"lastUpdateId\":1002,\"asks\":[[\"66015.00\",\"0.5\"]],\"bids\":[[\"65985.00\",\"1.0\"]]}" | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC_DEPTH_UPDATE
echo "✓ Depth Update 数据已发送到 topic: $TOPIC_DEPTH_UPDATE"
echo ""

echo "=========================================="
echo "✓ 所有测试数据发送完成！"
echo "=========================================="
echo ""
echo "提示: 如果 WebSocket 客户端已订阅相应主题，应该能收到推送消息"