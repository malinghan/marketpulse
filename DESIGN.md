# MarketPulse 交易行情推送系统架构设计

## 1. 文档目标与范围

MarketPulse 是一个实时行情推送服务，核心链路为：
`Kafka 行情输入 -> 服务端路由分发 -> WebSocket 客户端订阅推送`。

本文档重点回答三个问题：
1. 系统由哪些模块组成，边界在哪里。
2. 一条订阅请求和一条行情数据如何在系统中流转。
3. Actor 模型如何保证高并发下的可维护性与可扩展性。

## 2. 快速心智模型（先理解再看细节）

把系统类比成“快递分拣中心”：

| 系统概念 | 在系统里的角色 | 类比 |
|---|---|---|
| Kafka 消息 | 上游输入的原始行情 | 一车车运来的包裹 |
| MessageListener | 接收消息并按类型转交 | 卸货口工作人员 |
| SubscribeActor | 顶层路由与调度 | 分拣中心总调度台 |
| TopicActor | 某类行情的专属分拣员 | 按线路分组的分拣工位 |
| Channel（WebSocket连接） | 终端订阅连接 | 具体收件地址 |
| `symbol` / `level` | 推送过滤条件 | 区县 / 楼层标签 |

这套模型的关键点是：每个 Actor 只处理自己的“信箱”，避免共享锁竞争，提升并发下的稳定性。

## 3. 整体架构

```mermaid
flowchart LR
    subgraph Upstream[上游数据]
        K[Kafka Topic]
    end

    subgraph Core[MarketPulse 核心服务]
        L[MessageListener]
        S[SubscribeServiceImpl<br/>PushService + SubscribeService]
        A[SubscribeActor<br/>topic -> symbol -> ActorRef]
        T1[TradeActor]
        T2[TickerActor]
        T3[KlineActor]
        T4[DepthActor]
        T5[DepthUpdateActor]
    end

    subgraph Access[接入层]
        N[Netty WebSocket Server<br/>:8080/market]
        C[Clients]
    end

    K --> L --> S --> A
    A --> T1
    A --> T2
    A --> T3
    A --> T4
    A --> T5
    C <-- subscribe / unsubscribe / ping --> N
    N --> S
    T1 --> N
    T2 --> N
    T3 --> N
    T4 --> N
    T5 --> N
    N --> C
```

## 4. 代码模块与职责

```text
marketpulse/
├── src/main/java/com/malinghan/marketpulse/
│   ├── config/        # Actor、订阅限制、指标配置
│   ├── listener/      # Kafka 消费入口（MessageListener）
│   ├── message/       # 请求、事件、推送消息模型
│   ├── model/         # 行情领域模型（Ticker/Trade/Kline/Depth）
│   ├── cache/         # SymbolCache（Redis）
│   ├── service/       # PushService / SubscribeService 与实现
│   ├── actor/         # SubscribeActor + TopicActor 体系
│   └── netty/         # WebSocket 接入、会话管理、消息处理
```

职责划分原则：
1. `listener` 只负责“接入行情”，不做订阅状态管理。
2. `netty.handler` 只负责“接入客户端请求”，不做分发策略。
3. `service + actor` 承担订阅管理与推送路由核心逻辑。

## 5. 关键流程

### 5.1 客户端订阅流程

```mermaid
sequenceDiagram
    participant Client as Client
    participant Netty as Netty MessageHandler
    participant Service as SubscribeServiceImpl
    participant Router as SubscribeActor
    participant Topic as TopicActor

    Client->>Netty: WebSocket connect
    Client->>Netty: {"op":"subscribe","topic":["ticker@BTC_USDT"]}
    Netty->>Service: subscribe(channel, topicExpr)
    Service->>Router: tell(Subscribe)
    Router->>Topic: 按 topic/symbol 路由(按需创建 Actor)
    Topic->>Topic: 保存 channel 到订阅表
```

### 5.2 行情推送流程

```mermaid
sequenceDiagram
    participant Kafka as Kafka
    participant Listener as MessageListener
    participant Service as PushService
    participant Router as SubscribeActor
    participant Topic as TopicActor
    participant Netty as Netty Sender
    participant Client as Client

    Kafka->>Listener: 行情消息(TICKER/TRADE/KLINE/...)
    Listener->>Service: pushXxx(event)
    Service->>Router: tell(PushMessage)
    Router->>Topic: 分发到对应 topic Actor
    Topic->>Topic: 按 symbol/level 命中订阅 channel
    Topic->>Netty: 批量发送 WebSocket 消息
    Netty->>Client: JSON push
```

### 5.3 连接关闭清理流程

```mermaid
flowchart TD
    A[Channel inactive / close] --> B[MessageHandler 感知断开]
    B --> C[SubscribeService.closeChannel]
    C --> D[SubscribeActor tell CloseChannel]
    D --> E[遍历各 TopicActor]
    E --> F[移除该 channel 的订阅记录]
```

## 6. 协议与数据结构

### 6.1 客户端请求格式

```json
{"op":"subscribe","topic":["ticker@BTC_USDT","kline@BTC_USDT,1m","depth@BTC_USDT,20"]}
{"op":"unsubscribe","topic":["ticker@BTC_USDT"]}
{"op":"ping"}
```

### 6.2 Topic 表达式规则

| Topic | 格式 | 示例 |
|---|---|---|
| trade | `trade@{symbol}` | `trade@BTC_USDT` |
| ticker | `ticker@{symbol}` | `ticker@BTC_USDT` |
| tickers | `tickers` | `tickers` |
| kline | `kline@{symbol},{interval}` | `kline@BTC_USDT,1m` |
| depth | `depth@{symbol},{levels}` | `depth@BTC_USDT,20` |
| depth_update | `depth_update@{symbol}` | `depth_update@BTC_USDT` |

### 6.3 服务端推送外层结构

```json
{
  "topic": "ticker",
  "event": "ticker@BTC_USDT",
  "data": {}
}
```

### 6.4 典型 data 载荷

`Ticker`
```json
{"s":"BTC_USDT","t":1700000000000,"cv":"100.00","cr":"0.0150","o":"6500.00","c":"6600.00","h":"6700.00","l":"6400.00","q":"1000.00","v":"6550000.00"}
```

`Trade`
```json
{"s":"BTC_USDT","i":"123456","t":1700000000000,"p":"6600.00","q":"0.5000","b":true}
```

`Kline`
```json
{"s":"BTC_USDT","i":"1m","t":1700000000000,"o":"6500.00","c":"6600.00","h":"6700.00","l":"6400.00","q":"100.00","v":"660000.00"}
```

`Depth`
```json
{"s":"BTC_USDT","t":1001,"a":[["6601.00","1.0"],["6602.00","2.0"]],"b":[["6599.00","1.5"],["6598.00","3.0"]]}
```

## 7. Actor 模型设计（含类比）

### 7.1 Actor 层级

```text
ActorSystem
└── SubscribeActor (singleton)
    ├── TradeActor-{symbolId}
    ├── TickerActor-{symbolId}
    ├── KlineActor-{symbolId}
    ├── DepthActor-{symbolId}
    └── DepthUpdateActor-{symbolId}
```

### 7.2 SubscribeActor 做什么

- 维护 `Map<Topic, Map<String, ActorRef>>`（topic -> symbolId -> actor）。
- 接收 `Subscribe/UnSubscribe`，按需创建并路由到 TopicActor。
- 接收行情推送事件，分发到对应 TopicActor。
- 接收 `CloseChannel`，通知所有 TopicActor 清理连接。

类比：`SubscribeActor` 像“总调度台”，不直接送件，但决定包裹去哪条分拣线。

### 7.3 TopicActor 做什么

`AbstractSimpleTopicActor`（trade/ticker/tickers）：
- 结构：`Map<String, Map<ChannelId, Channel>>`（symbol -> channels）。
- 推送时按 symbol 命中订阅连接并发送。

`AbstractComplexTopicActor`（kline/depth）：
- 结构：`Map<String, Map<String, Map<ChannelId, Channel>>>`（symbol -> level -> channels）。
- 支持同 symbol 的不同周期/档位隔离推送。

类比：`TopicActor` 像“具体分拣工位”，它只关心自己线路，不关心全局系统状态。

## 8. 技术选型与理由

| 组件 | 技术 | 选择原因 |
|---|---|---|
| 网络框架 | Netty 4.x | 高性能长连接，适合大量 WebSocket 会话 |
| 并发模型 | Akka Actor | 通过消息传递隔离状态，降低并发复杂度 |
| 消息队列 | Apache Kafka | 高吞吐、可水平扩展、天然适配行情流 |
| 缓存 | Redis | 交易对基础信息低延迟读取 |
| 序列化 | Gson | JSON 结构轻量，易与客户端互通 |
| 监控 | Micrometer + Prometheus | 标准化指标采集与告警对接 |
| 框架 | Spring Boot 2.x | 统一配置、生命周期与依赖管理 |
| ORM | MyBatis | 对交易对查询场景可控、直观 |
| 工具 | Lombok | 降低样板代码成本 |

## 9. 关键配置

```yaml
netty:
  port: 8080
  path: /market

kafka:
  bootstrapServers: localhost:9092
  clientId: marketpulse
  topics:
    market_push:
      partitions: 16

subscribe-limit:
  trade-sub-max-count: 20
  kline-sub-max-count: 20
  ticker-sub-max-count: 20
  depth-sub-max-count: 20
  depth-sub-available-levels: 5,10,20,50
```

## 10. 可观测性与稳定性

### 10.1 核心指标

| 指标名 | 类型 | 说明 |
|---|---|---|
| `kafka.consumer` | Counter | Kafka 消费计数（topic/messageType 维度） |
| `ws.subscribe` | Counter | 订阅请求计数（topic/symbol 维度） |
| `ws.connections` | Gauge | 当前连接数 |
| `push.msg.total` | Summary | 推送消息大小分布（pushType 维度） |

### 10.2 健康检查与优雅停机

- `HealthCheckHandler`：不可恢复错误时标记不健康，供 K8s 探针触发重启。
- `ContextClosedEvent`：应用退出时触发 `Starter.shutdownGracefully()`，优雅关闭 Netty。
- Kafka 消费线程：普通 `Exception` 继续消费，严重 `Throwable` 触发健康检查失败。

## 11. 一句话总结

MarketPulse 的核心是“事件驱动 + Actor 分治”：上游行情与下游订阅解耦，路由逻辑集中、推送逻辑分散，从而在高并发下保持可扩展与可维护。
