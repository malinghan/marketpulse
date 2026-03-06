# MarketPulse 交易行情推送系统 - 架构设计文档

## 1. 项目概述

MarketPulse 是一个高性能的实时交易行情推送服务，基于 Netty WebSocket + Akka Actor 模型构建，通过 Kafka 消费上游行情数据，向客户端实时推送 Ticker、K线、深度、成交等行情数据。

### 核心特性
- 基于 Netty 的高性能 WebSocket 服务
- Akka Actor 模型实现无锁并发订阅管理
- Kafka 消费行情数据，支持多 partition 并行消费
- 支持多 Topic 订阅：trade、kline、depth、depth_update、ticker、tickers
- Micrometer + Prometheus 指标监控
- Spring Boot 集成，优雅启停

---

## 2. 整体架构

```
┌─────────────────────────────────────────────────────────────────┐
│                        MarketPulse                              │
│                                                                 │
│  ┌──────────────┐    ┌──────────────────────────────────────┐  │
│  │   Kafka      │    │           Netty WebSocket Server     │  │
│  │  Consumer    │    │              (port: 8080)            │  │
│  │              │    │                                      │  │
│  │ MessageListe-│    │  Client1  Client2  Client3  ...      │  │
│  │ ner          │    │    │        │        │               │  │
│  └──────┬───────┘    └────┼────────┼────────┼───────────────┘  │
│         │                 │        │        │                   │
│         │ push data       │subscribe/unsubscribe               │
│         ▼                 ▼        ▼        ▼                   │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │                   SubscribeService                       │  │
│  │              (PushService + SubscribeService)            │  │
│  └──────────────────────────┬───────────────────────────────┘  │
│                             │ tell(msg)                         │
│                             ▼                                   │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │                   SubscribeActor                         │  │
│  │         [topic → [symbol → ActorRef]]                    │  │
│  │                                                          │  │
│  │  TradeActor  TickerActor  KlineActor  DepthActor  ...    │  │
│  └──────────────────────────────────────────────────────────┘  │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## 3. 模块结构

```
marketpulse/
├── pom.xml
└── src/main/java/com/malinghan/marketpulse/
    ├── MarketPulseApplication.java          # 启动类
    ├── NettyServer.java                     # Netty 服务启动
    ├── config/
    │   ├── ActorConfig.java                 # Akka ActorSystem 配置
    │   ├── SubscribeLimitConfig.java        # 订阅限制配置
    │   └── MicrometerConfig.java            # 监控指标配置
    ├── listener/
    │   └── MessageListener.java             # Kafka 消息监听，分发到 PushService
    ├── message/
    │   ├── Topic.java                       # 订阅 Topic 枚举
    │   ├── Event.java                       # 订阅事件基类
    │   ├── PushMessage.java                 # 推送消息包装
    │   ├── RequestMessage.java              # 客户端请求消息
    │   ├── event/
    │   │   ├── TradeEvent.java
    │   │   ├── TickerEvent.java
    │   │   ├── TickersEvent.java
    │   │   ├── KlineEvent.java
    │   │   ├── DepthEvent.java
    │   │   └── DepthUpdateEvent.java
    │   └── push/
    │       ├── TradePush.java
    │       ├── TickerPush.java
    │       ├── KlinePush.java
    │       ├── DepthPush.java
    │       └── DepthUpdatePush.java
    ├── model/
    │   ├── Symbol.java                      # 交易对
    │   ├── Ticker.java                      # Ticker 行情数据
    │   ├── Trade.java                       # 成交数据
    │   ├── Kline.java                       # K线数据
    │   ├── Depth.java                       # 全量深度数据
    │   └── DepthUpdate.java                 # 增量深度数据
    ├── cache/
    │   └── SymbolCache.java                 # 交易对本地缓存（Redis）
    ├── service/
    │   ├── PushService.java                 # 推送服务接口
    │   ├── SubscribeService.java            # 订阅服务接口
    │   └── impl/
    │       └── SubscribeServiceImpl.java    # 实现 PushService + SubscribeService
    ├── actor/
    │   ├── SubscribeActor.java              # 顶层 Actor，路由到各 Topic Actor
    │   ├── AbstractSimpleTopicActor.java    # 简单 Topic Actor 基类（trade/ticker）
    │   ├── AbstractComplexTopicActor.java   # 复杂 Topic Actor 基类（kline/depth，带 level）
    │   ├── TradeActor.java
    │   ├── TickerActor.java
    │   ├── KlineActor.java
    │   ├── DepthActor.java
    │   └── DepthUpdateActor.java
    │   └── message/
    │       ├── Subscribe.java
    │       ├── UnSubscribe.java
    │       ├── CloseChannel.java
    │       └── Dump.java
    └── netty/
        ├── Starter.java                     # Netty 启动器
        ├── SessionManager.java              # Channel 会话管理
        ├── MessageSender.java               # WebSocket 消息发送工具
        └── handler/
            ├── MessageHandler.java          # WebSocket 消息处理（subscribe/unsubscribe/ping）
            └── HealthCheckHandler.java      # 健康检查 Handler
```

---

## 4. 核心流程

### 4.1 客户端订阅流程

```
Client                  Netty                SubscribeService         SubscribeActor        TopicActor
  │                       │                        │                       │                    │
  │── WS connect ────────►│                        │                       │                    │
  │                       │                        │                       │                    │
  │── subscribe msg ──────►│                        │                       │                    │
  │  {"op":"subscribe",   │                        │                       │                    │
  │   "topic":"ticker@BTC_USDT"}                   │                       │                    │
  │                       │── subscribe() ─────────►│                       │                    │
  │                       │                        │── tell(Subscribe) ────►│                    │
  │                       │                        │                       │── tell(Subscribe) ─►│
  │                       │                        │                       │                    │ store channel
```

### 4.2 行情推送流程

```
Kafka                MessageListener         PushService          SubscribeActor        TopicActor         Client
  │                       │                      │                      │                   │                │
  │── market data ────────►│                      │                      │                   │                │
  │  (TICKER/TRADE/KLINE) │                      │                      │                   │                │
  │                       │── pushTicker() ──────►│                      │                   │                │
  │                       │                      │── tell(Ticker) ──────►│                   │                │
  │                       │                      │                      │── tell(Ticker) ───►│                │
  │                       │                      │                      │                   │── WS push ────►│
```

### 4.3 订阅事件格式

客户端通过 WebSocket 发送 JSON 请求：

```json
// 订阅
{"op": "subscribe", "topic": ["ticker@BTC_USDT", "kline@BTC_USDT,1m", "depth@BTC_USDT,20"]}

// 取消订阅
{"op": "unsubscribe", "topic": ["ticker@BTC_USDT"]}

// 心跳
{"op": "ping"}
```

Topic 格式规则：
| Topic | 格式 | 示例 |
|-------|------|------|
| trade | `trade@{symbol}` | `trade@BTC_USDT` |
| ticker | `ticker@{symbol}` | `ticker@BTC_USDT` |
| tickers | `tickers` | `tickers` |
| kline | `kline@{symbol},{interval}` | `kline@BTC_USDT,1m` |
| depth | `depth@{symbol},{levels}` | `depth@BTC_USDT,20` |
| depth_update | `depth_update@{symbol}` | `depth_update@BTC_USDT` |

---

## 5. Actor 模型设计

### 5.1 Actor 层级

```
ActorSystem
    └── SubscribeActor (singleton)
            ├── TradeActor-{symbolId}
            ├── TickerActor-{symbolId}
            ├── KlineActor-{symbolId}
            ├── DepthActor-{symbolId}
            └── DepthUpdateActor-{symbolId}
```

### 5.2 SubscribeActor 职责

- 维护 `Map<Topic, Map<String, ActorRef>>` — topic → symbolId → 对应 Actor
- 收到 Subscribe/UnSubscribe 消息时，按 topic 路由到对应 Actor（按需创建）
- 收到行情数据时，广播给所有对应 topic 的 Actor
- 收到 CloseChannel 时，通知所有 Actor 清理该 channel

### 5.3 TopicActor 职责

**AbstractSimpleTopicActor**（trade、ticker、tickers）：
- 维护 `Map<String, Map<ChannelId, Channel>>` — symbolId → channels
- 收到行情数据时，找到对应 symbolId 的所有 channel，并行推送

**AbstractComplexTopicActor**（kline、depth）：
- 维护 `Map<String, Map<String, Map<ChannelId, Channel>>>` — symbolId → level → channels
- 支持按 level（K线周期/深度档位）分组推送

---

## 6. 数据模型

### 6.1 推送消息外层结构

```json
{
  "topic": "ticker",
  "event": "ticker@BTC_USDT",
  "data": { ... }
}
```

### 6.2 各 Topic 推送数据结构

**Ticker**
```json
{"s":"BTC_USDT","t":1700000000000,"cv":"100.00","cr":"0.0150","o":"6500.00","c":"6600.00","h":"6700.00","l":"6400.00","q":"1000.00","v":"6550000.00"}
```

**Trade**
```json
{"s":"BTC_USDT","i":"123456","t":1700000000000,"p":"6600.00","q":"0.5000","b":true}
```

**Kline**
```json
{"s":"BTC_USDT","i":"1m","t":1700000000000,"o":"6500.00","c":"6600.00","h":"6700.00","l":"6400.00","q":"100.00","v":"660000.00"}
```

**Depth**
```json
{"s":"BTC_USDT","t":1001,"a":[["6601.00","1.0"],["6602.00","2.0"]],"b":[["6599.00","1.5"],["6598.00","3.0"]]}
```

---

## 7. 技术选型

| 组件 | 技术 | 说明 |
|------|------|------|
| 网络框架 | Netty 4.x | WebSocket 服务端 |
| 并发模型 | Akka Actor | 无锁订阅管理 |
| 消息队列 | Apache Kafka | 行情数据消费 |
| 缓存 | Redis | 交易对信息缓存 |
| 序列化 | Gson | JSON 序列化 |
| 监控 | Micrometer + Prometheus | 指标采集 |
| 框架 | Spring Boot 2.x | 依赖注入、配置管理 |
| ORM | MyBatis | 交易对数据查询 |
| 工具 | Lombok | 减少样板代码 |

---

## 8. 关键配置

```yaml
# Netty WebSocket 端口
netty:
  port: 8080
  path: /market

# Kafka 消费配置
kafka:
  bootstrapServers: localhost:9092
  clientId: marketpulse
  topics:
    market_push:
      partitions: 16

# 订阅限制
subscribe-limit:
  trade-sub-max-count: 20
  kline-sub-max-count: 20
  ticker-sub-max-count: 20
  depth-sub-max-count: 20
  depth-sub-available-levels: 5,10,20,50
```

---

## 9. 监控指标

| 指标名 | 类型 | 说明 |
|--------|------|------|
| `kafka.consumer` | Counter | Kafka 消费计数，按 topic/messageType 分组 |
| `ws.subscribe` | Counter | WebSocket 订阅计数，按 topic/symbol 分组 |
| `ws.connections` | Gauge | 当前 WebSocket 连接数 |
| `push.msg.total` | Summary | 推送消息大小分布，按 pushType 分组 |

---

## 10. 健康检查与优雅停机

- `HealthCheckHandler`：Netty pipeline 中的健康检查 Handler，当发生不可恢复错误时标记服务不健康，触发 K8s 重启
- Spring `ContextClosedEvent`：监听 Spring 容器关闭事件，调用 `Starter.shutdownGracefully()` 优雅关闭 Netty
- Kafka 消费线程：普通 Exception 捕获后继续消费；Throwable 级别错误触发健康检查失败
