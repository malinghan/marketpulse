# MarketPulse - 实时交易行情推送系统

## 项目简介

MarketPulse 是一个基于 Netty + Akka Actor 的高性能实时行情推送服务，支持 WebSocket 协议推送 Ticker、K线、深度、成交等行情数据。

### 核心特性

- **高性能**: Netty 异步 I/O + Akka Actor 无锁并发
- **实时推送**: WebSocket 长连接，毫秒级延迟
- **多主题订阅**: 支持 trade、ticker、kline、depth、depth_update 等多种行情数据
- **可扩展**: 基于 Kafka 消费，支持水平扩展
- **可观测**: Micrometer + Prometheus 指标监控

---

## 技术栈

| 组件 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 2.7.18 | 应用框架 |
| Netty | 4.1.100 | WebSocket 服务端 |
| Akka Actor | 2.6.20 | 并发模型 |
| Kafka | 3.3.2 | 消息队列 |
| Redis | - | 缓存 |
| MyBatis | 2.3.1 | ORM |
| MySQL | 8.0.33 | 数据库 |

---

## 快速开始

### 1. 环境准备

**必需组件**:
- JDK 11+
- Maven 3.6+
- MySQL 8.0+
- Redis 6.0+
- Kafka 3.0+

### 2. 数据库初始化

```sql
-- 创建数据库
CREATE DATABASE marketpulse DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE marketpulse;

-- 创建交易对表
CREATE TABLE `symbol` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `symbol` varchar(32) NOT NULL COMMENT '交易对符号',
  `base_currency` varchar(16) NOT NULL COMMENT '基础货币',
  `quote_currency` varchar(16) NOT NULL COMMENT '计价货币',
  `price_precision` int NOT NULL DEFAULT '8' COMMENT '价格精度',
  `quantity_precision` int NOT NULL DEFAULT '8' COMMENT '数量精度',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态 1-启用 0-禁用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_symbol` (`symbol`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易对表';

-- 插入测试数据
INSERT INTO `symbol` (`symbol`, `base_currency`, `quote_currency`, `price_precision`, `quantity_precision`, `status`) VALUES
('BTC_USDT', 'BTC', 'USDT', 2, 6, 1),
('ETH_USDT', 'ETH', 'USDT', 2, 6, 1),
('BNB_USDT', 'BNB', 'USDT', 2, 6, 1);
```

### 3. 配置文件

修改 `src/main/resources/application.yaml`:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/marketpulse?useUnicode=true&characterEncoding=utf-8&serverTimezone=UTC
    username: root
    password: your_password
  redis:
    host: localhost
    port: 6379
    password: # 如果有密码
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: marketpulse-group
```

### 4. 启动服务

```bash
# 编译
mvn clean package -DskipTests

# 启动
java -jar target/marketpulse-1.0.0-SNAPSHOT.jar
```

服务启动后，WebSocket 端点: `ws://localhost:8080/market`

---

## WebSocket 协议

### 连接

```javascript
const ws = new WebSocket('ws://localhost:8080/market');
```

### 订阅消息格式

```json
{
  "op": "subscribe",
  "topic": ["ticker@BTC_USDT", "kline@BTC_USDT,1m", "depth@BTC_USDT,20"]
}
```

### 取消订阅

```json
{
  "op": "unsubscribe",
  "topic": ["ticker@BTC_USDT"]
}
```

### 心跳

```json
{
  "op": "ping"
}
```

响应:
```json
{
  "op": "pong"
}
```

---

## 订阅主题格式

| 主题 | 格式 | 示例 | 说明 |
|------|------|------|------|
| trade | `trade@{symbol}` | `trade@BTC_USDT` | 实时成交 |
| ticker | `ticker@{symbol}` | `ticker@BTC_USDT` | 24h 行情统计 |
| tickers | `tickers` | `tickers` | 所有交易对 ticker |
| kline | `kline@{symbol},{interval}` | `kline@BTC_USDT,1m` | K线数据 |
| depth | `depth@{symbol},{levels}` | `depth@BTC_USDT,20` | 全量深度 |
| depth_update | `depth_update@{symbol}` | `depth_update@BTC_USDT` | 增量深度 |

**K线周期**: `1m`, `5m`, `15m`, `30m`, `1h`, `4h`, `1d`, `1w`, `1M`

**深度档位**: `5`, `10`, `20`, `50`

---

## 推送消息格式

### Ticker

```json
{
  "topic": "ticker",
  "event": "ticker@BTC_USDT",
  "data": {
    "s": "BTC_USDT",
    "t": 1700000000000,
    "cv": "100.00",
    "cr": "0.0150",
    "o": "6500.00",
    "c": "6600.00",
    "h": "6700.00",
    "l": "6400.00",
    "q": "1000.00",
    "v": "6550000.00"
  }
}
```

字段说明:
- `s`: symbol
- `t`: timestamp
- `cv`: change value (涨跌额)
- `cr`: change rate (涨跌幅)
- `o`: open (开盘价)
- `c`: close (收盘价)
- `h`: high (最高价)
- `l`: low (最低价)
- `q`: quantity (成交量)
- `v`: volume (成交额)

### Trade

```json
{
  "topic": "trade",
  "event": "trade@BTC_USDT",
  "data": {
    "s": "BTC_USDT",
    "i": "123456",
    "t": 1700000000000,
    "p": "6600.00",
    "q": "0.5000",
    "b": true
  }
}
```

字段说明:
- `i`: trade id
- `p`: price
- `q`: quantity
- `b`: is buyer (true=买入, false=卖出)

### Kline

```json
{
  "topic": "kline",
  "event": "kline@BTC_USDT,1m",
  "data": {
    "s": "BTC_USDT",
    "i": "1m",
    "t": 1700000000000,
    "o": "6500.00",
    "c": "6600.00",
    "h": "6700.00",
    "l": "6400.00",
    "q": "100.00",
    "v": "660000.00"
  }
}
```

字段说明:
- `i`: interval (周期)

### Depth

```json
{
  "topic": "depth",
  "event": "depth@BTC_USDT,20",
  "data": {
    "s": "BTC_USDT",
    "t": 1001,
    "a": [["6601.00", "1.0"], ["6602.00", "2.0"]],
    "b": [["6599.00", "1.5"], ["6598.00", "3.0"]]
  }
}
```

字段说明:
- `t`: update id
- `a`: asks (卖盘) [[price, quantity], ...]
- `b`: bids (买盘) [[price, quantity], ...]

---

## 完整测试流程

### 测试工具 1: WebSocket 客户端 (HTML)

创建 `test-client.html`:

```html
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>MarketPulse WebSocket Test Client</title>
    <style>
        body { font-family: Arial, sans-serif; margin: 20px; }
        .container { max-width: 1200px; margin: 0 auto; }
        .section { margin-bottom: 20px; padding: 15px; border: 1px solid #ddd; border-radius: 5px; }
        button { padding: 8px 15px; margin: 5px; cursor: pointer; }
        .connected { background-color: #4CAF50; color: white; }
        .disconnected { background-color: #f44336; color: white; }
        #messages { height: 400px; overflow-y: scroll; border: 1px solid #ccc; padding: 10px; background: #f9f9f9; }
        .message { margin: 5px 0; padding: 5px; border-left: 3px solid #2196F3; background: white; }
        input[type="text"] { padding: 8px; width: 300px; }
    </style>
</head>
<body>
    <div class="container">
        <h1>MarketPulse WebSocket Test Client</h1>
        
        <div class="section">
            <h3>连接状态: <span id="status" class="disconnected">未连接</span></h3>
            <button onclick="connect()">连接</button>
            <button onclick="disconnect()">断开</button>
        </div>

        <div class="section">
            <h3>快速订阅</h3>
            <button onclick="subscribeTicker()">订阅 Ticker (BTC_USDT)</button>
            <button onclick="subscribeTrade()">订阅 Trade (BTC_USDT)</button>
            <button onclick="subscribeKline()">订阅 Kline (BTC_USDT, 1m)</button>
            <button onclick="subscribeDepth()">订阅 Depth (BTC_USDT, 20)</button>
            <button onclick="subscribeTickers()">订阅 Tickers (全部)</button>
            <br>
            <button onclick="unsubscribeAll()">取消所有订阅</button>
            <button onclick="sendPing()">发送 Ping</button>
        </div>

        <div class="section">
            <h3>自定义订阅</h3>
            <input type="text" id="customTopic" placeholder="例如: ticker@ETH_USDT" />
            <button onclick="subscribeCustom()">订阅</button>
            <button onclick="unsubscribeCustom()">取消订阅</button>
        </div>

        <div class="section">
            <h3>消息日志</h3>
            <button onclick="clearMessages()">清空日志</button>
            <div id="messages"></div>
        </div>
    </div>

    <script>
        let ws = null;
        const messagesDiv = document.getElementById('messages');
        const statusSpan = document.getElementById('status');

        function connect() {
            if (ws && ws.readyState === WebSocket.OPEN) {
                addMessage('已经连接', 'warning');
                return;
            }

            ws = new WebSocket('ws://localhost:8080/market');

            ws.onopen = () => {
                addMessage('WebSocket 连接成功', 'success');
                statusSpan.textContent = '已连接';
                statusSpan.className = 'connected';
            };

            ws.onmessage = (event) => {
                const data = JSON.parse(event.data);
                addMessage('收到消息: ' + JSON.stringify(data, null, 2), 'info');
            };

            ws.onerror = (error) => {
                addMessage('WebSocket 错误: ' + error, 'error');
            };

            ws.onclose = () => {
                addMessage('WebSocket 连接关闭', 'warning');
                statusSpan.textContent = '未连接';
                statusSpan.className = 'disconnected';
            };
        }

        function disconnect() {
            if (ws) {
                ws.close();
                ws = null;
            }
        }

        function send(message) {
            if (!ws || ws.readyState !== WebSocket.OPEN) {
                addMessage('未连接，请先连接 WebSocket', 'error');
                return;
            }
            const msg = JSON.stringify(message);
            ws.send(msg);
            addMessage('发送消息: ' + msg, 'send');
        }

        function subscribeTicker() {
            send({ op: 'subscribe', topic: ['ticker@BTC_USDT'] });
        }

        function subscribeTrade() {
            send({ op: 'subscribe', topic: ['trade@BTC_USDT'] });
        }

        function subscribeKline() {
            send({ op: 'subscribe', topic: ['kline@BTC_USDT,1m'] });
        }

        function subscribeDepth() {
            send({ op: 'subscribe', topic: ['depth@BTC_USDT,20'] });
        }

        function subscribeTickers() {
            send({ op: 'subscribe', topic: ['tickers'] });
        }

        function unsubscribeAll() {
            send({ op: 'unsubscribe', topic: ['ticker@BTC_USDT', 'trade@BTC_USDT', 'kline@BTC_USDT,1m', 'depth@BTC_USDT,20', 'tickers'] });
        }

        function sendPing() {
            send({ op: 'ping' });
        }

        function subscribeCustom() {
            const topic = document.getElementById('customTopic').value;
            if (topic) {
                send({ op: 'subscribe', topic: [topic] });
            }
        }

        function unsubscribeCustom() {
            const topic = document.getElementById('customTopic').value;
            if (topic) {
                send({ op: 'unsubscribe', topic: [topic] });
            }
        }

        function addMessage(text, type) {
            const div = document.createElement('div');
            div.className = 'message';
            div.style.borderLeftColor = type === 'error' ? '#f44336' : 
                                       type === 'success' ? '#4CAF50' : 
                                       type === 'warning' ? '#ff9800' : 
                                       type === 'send' ? '#9C27B0' : '#2196F3';
            div.textContent = `[${new Date().toLocaleTimeString()}] ${text}`;
            messagesDiv.appendChild(div);
            messagesDiv.scrollTop = messagesDiv.scrollHeight;
        }

        function clearMessages() {
            messagesDiv.innerHTML = '';
        }
    </script>
</body>
</html>
```

### 测试工具 2: Kafka 生产者 (模拟行情数据)

创建 `test-producer.sh`:

```bash
#!/bin/bash

# Kafka 配置
KAFKA_BROKER="localhost:9092"
TOPIC="market_push"

echo "开始发送测试行情数据到 Kafka..."

# 发送 Ticker 数据
echo "发送 Ticker..."
echo '{"messageType":2,"symbolId":1,"time":1700000000000,"open":65000.00,"close":66000.00,"high":67000.00,"low":64000.00,"quantity":1000.00,"quoteQty":6550000.00,"changeValue":1000.00,"changeRate":0.0152}' | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC

# 发送 Trade 数据
echo "发送 Trade..."
echo '{"messageType":1,"id":123456,"symbolId":1,"time":1700000000000,"price":66000.00,"amount":0.5,"side":1}' | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC

# 发送 Kline 数据
echo "发送 Kline..."
echo '{"messageType":3,"symbolId":1,"interval":"1m","time":1700000000000,"open":65000.00,"close":66000.00,"high":67000.00,"low":64000.00,"quantity":100.00,"quoteQty":660000.00}' | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC

# 发送 Depth 数据
echo "发送 Depth..."
echo '{"messageType":4,"symbolId":1,"updateId":1001,"asks":[["66010.00","1.0"],["66020.00","2.0"]],"bids":[["65990.00","1.5"],["65980.00","3.0"]]}' | \
kafka-console-producer --broker-list $KAFKA_BROKER --topic $TOPIC

echo "测试数据发送完成！"
```

### 测试工具 3: Python 测试脚本

创建 `test_client.py`:

```python
#!/usr/bin/env python3
import asyncio
import websockets
import json
import time

async def test_websocket():
    uri = "ws://localhost:8080/market"
    
    async with websockets.connect(uri) as websocket:
        print(f"✓ 连接成功: {uri}")
        
        # 测试 1: 订阅 Ticker
        print("\n[测试 1] 订阅 Ticker...")
        subscribe_msg = {
            "op": "subscribe",
            "topic": ["ticker@BTC_USDT"]
        }
        await websocket.send(json.dumps(subscribe_msg))
        print(f"发送: {subscribe_msg}")
        
        # 等待接收消息
        print("等待接收 Ticker 推送...")
        for i in range(3):
            try:
                response = await asyncio.wait_for(websocket.recv(), timeout=5.0)
                data = json.loads(response)
                print(f"收到: {json.dumps(data, indent=2)}")
            except asyncio.TimeoutError:
                print("超时，未收到消息")
                break
        
        # 测试 2: 订阅 Trade
        print("\n[测试 2] 订阅 Trade...")
        subscribe_msg = {
            "op": "subscribe",
            "topic": ["trade@BTC_USDT"]
        }
        await websocket.send(json.dumps(subscribe_msg))
        print(f"发送: {subscribe_msg}")
        
        # 测试 3: Ping/Pong
        print("\n[测试 3] 测试 Ping/Pong...")
        ping_msg = {"op": "ping"}
        await websocket.send(json.dumps(ping_msg))
        print(f"发送: {ping_msg}")
        
        response = await asyncio.wait_for(websocket.recv(), timeout=2.0)
        data = json.loads(response)
        print(f"收到: {data}")
        assert data.get("op") == "pong", "Pong 响应错误"
        print("✓ Ping/Pong 测试通过")
        
        # 测试 4: 取消订阅
        print("\n[测试 4] 取消订阅...")
        unsubscribe_msg = {
            "op": "unsubscribe",
            "topic": ["ticker@BTC_USDT", "trade@BTC_USDT"]
        }
        await websocket.send(json.dumps(unsubscribe_msg))
        print(f"发送: {unsubscribe_msg}")
        print("✓ 取消订阅成功")
        
        print("\n所有测试完成！")

if __name__ == "__main__":
    asyncio.run(test_websocket())
```

---

## 完整测试步骤

### Step 1: 启动依赖服务

```bash
# 启动 MySQL
docker run -d --name mysql \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root123 \
  -e MYSQL_DATABASE=marketpulse \
  mysql:8.0

# 启动 Redis
docker run -d --name redis \
  -p 6379:6379 \
  redis:7-alpine

# 启动 Kafka (使用 docker-compose)
cat > docker-compose-kafka.yml << 'YAML'
version: '3'
services:
  zookeeper:
    image: confluentinc/cp-zookeeper:7.4.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
    ports:
      - "2181:2181"

  kafka:
    image: confluentinc/cp-kafka:7.4.0
    depends_on:
      - zookeeper
    ports:
      - "9092:9092"
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
YAML

docker-compose -f docker-compose-kafka.yml up -d
```

### Step 2: 初始化数据库

```bash
mysql -h localhost -u root -proot123 < init.sql
```

### Step 3: 创建 Kafka Topic

```bash
docker exec -it <kafka-container-id> kafka-topics \
  --create \
  --topic market_push \
  --bootstrap-server localhost:9092 \
  --partitions 4 \
  --replication-factor 1
```

### Step 4: 启动 MarketPulse 服务

```bash
mvn clean package -DskipTests
java -jar target/marketpulse-1.0.0-SNAPSHOT.jar
```

查看日志确认启动成功:
```
Netty WebSocket Server started on port 8080
```

### Step 5: 测试 WebSocket 连接

**方式 1: 使用 HTML 客户端**

```bash
# 在浏览器中打开
open test-client.html
```

1. 点击"连接"按钮
2. 点击"订阅 Ticker (BTC_USDT)"
3. 观察消息日志

**方式 2: 使用 Python 脚本**

```bash
pip install websockets
python test_client.py
```

**方式 3: 使用 wscat**

```bash
npm install -g wscat
wscat -c ws://localhost:8080/market

# 发送订阅消息
> {"op":"subscribe","topic":["ticker@BTC_USDT"]}
```

### Step 6: 模拟行情数据推送

在另一个终端执行:

```bash
chmod +x test-producer.sh
./test-producer.sh
```

或手动发送 Kafka 消息:

```bash
# 发送 Ticker
kafka-console-producer --broker-list localhost:9092 --topic market_push
> {"messageType":2,"symbolId":1,"time":1700000000000,"open":65000.00,"close":66000.00,"high":67000.00,"low":64000.00,"quantity":1000.00,"quoteQty":6550000.00,"changeValue":1000.00,"changeRate":0.0152}
```

### Step 7: 验证推送

在 WebSocket 客户端应该能看到推送的消息:

```json
{
  "topic": "ticker",
  "event": "ticker@BTC_USDT",
  "data": {
    "s": "BTC_USDT",
    "t": 1700000000000,
    "cv": "1000.00",
    "cr": "0.0152",
    "o": "65000.00",
    "c": "66000.00",
    "h": "67000.00",
    "l": "64000.00",
    "q": "1000.00",
    "v": "6550000.00"
  }
}
```

### Step 8: 监控指标

访问 Prometheus 指标端点:

```bash
curl http://localhost:8080/actuator/prometheus
```

关键指标:
- `kafka_consumer_total` - Kafka 消费计数
- `ws_subscribe_total` - WebSocket 订阅计数
- `ws_connections` - 当前连接数
- `push_msg_total` - 推送消息统计

---

## 性能测试

### 使用 k6 进行压测

创建 `load-test.js`:

```javascript
import ws from 'k6/ws';
import { check } from 'k6';

export let options = {
  stages: [
    { duration: '30s', target: 100 },  // 30秒内增加到100个连接
    { duration: '1m', target: 100 },   // 保持100个连接1分钟
    { duration: '30s', target: 0 },    // 30秒内降到0
  ],
};

export default function () {
  const url = 'ws://localhost:8080/market';
  
  const res = ws.connect(url, function (socket) {
    socket.on('open', () => {
      console.log('connected');
      
      // 订阅多个主题
      socket.send(JSON.stringify({
        op: 'subscribe',
        topic: ['ticker@BTC_USDT', 'trade@BTC_USDT', 'kline@BTC_USDT,1m']
      }));
    });

    socket.on('message', (data) => {
      const msg = JSON.parse(data);
      check(msg, { 'has topic': (m) => m.topic !== undefined });
    });

    socket.on('close', () => console.log('disconnected'));
    
    socket.setTimeout(() => {
      socket.close();
    }, 60000); // 60秒后关闭
  });

  check(res, { 'status is 101': (r) => r && r.status === 101 });
}
```

运行压测:

```bash
k6 run load-test.js
```

---

## 故障排查

### 1. 无法连接 WebSocket

**检查服务是否启动**:
```bash
netstat -an | grep 8080
```

**检查日志**:
```bash
tail -f logs/marketpulse.log
```

### 2. 订阅后没有收到消息

**检查 Kafka 消费**:
```bash
# 查看 consumer group
kafka-consumer-groups --bootstrap-server localhost:9092 --list

# 查看消费 lag
kafka-consumer-groups --bootstrap-server localhost:9092 --group marketpulse-group --describe
```

**检查 Redis 缓存**:
```bash
redis-cli
> KEYS symbol:*
> GET symbol:1
```

### 3. 内存溢出

调整 JVM 参数:
```bash
java -Xms512m -Xmx2g -XX:+UseG1GC -jar target/marketpulse-1.0.0-SNAPSHOT.jar
```

---

## 监控与告警

### Prometheus 配置

```yaml
scrape_configs:
  - job_name: 'marketpulse'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['localhost:8080']
```

### Grafana Dashboard

导入 Dashboard JSON (见 `grafana-dashboard.json`)

关键面板:
- WebSocket 连接数趋势
- Kafka 消费速率
- 推送延迟 P99
- JVM 内存使用

---

## 常见问题

**Q: 如何增加并发连接数？**

A: 调整 Netty 线程池大小:
```yaml
netty:
  boss-threads: 2
  worker-threads: 8
```

**Q: 如何支持更多交易对？**

A: 在数据库中插入新的 symbol 记录，系统会自动加载到缓存。

**Q: 推送延迟过高怎么办？**

A: 
1. 增加 Kafka partition 数量
2. 优化 Actor 线程池
3. 使用 Redis 集群

---

## 许可证

MIT License
