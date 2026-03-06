# MarketPulse 交易行情推送系统 - 开发计划

## 项目信息

- **项目名称**: MarketPulse
- **项目路径**: `/Users/malinghan/project/marketpulse`
- **基础包名**: `com.malinghan.marketpulse`
- **技术栈**: Spring Boot 2.7.x + Netty 4.x + Akka 2.6.x + Kafka + Redis + MyBatis

---

## 开发阶段

### 阶段一：基础框架搭建（1-2天）

#### 1.1 项目初始化
- [ ] 创建 Maven 项目结构
- [ ] 配置 `pom.xml`，引入核心依赖
  - Spring Boot Starter
  - Netty
  - Akka Actor
  - Kafka Client
  - Redis (Lettuce)
  - MyBatis + MySQL Driver
  - Gson
  - Micrometer + Prometheus
  - Lombok
- [ ] 创建基础包结构
  ```
  com.malinghan.marketpulse/
  ├── config/
  ├── model/
  ├── message/
  ├── cache/
  ├── service/
  ├── actor/
  ├── netty/
  └── listener/
  ```

#### 1.2 配置文件
- [ ] 创建 `application.yaml`
  - 数据源配置（MySQL）
  - Redis 配置
  - Kafka 配置
  - Netty 配置
  - 订阅限制配置
  - 监控配置
- [ ] 创建 `logback-spring.xml` 日志配置

#### 1.3 启动类
- [ ] 创建 `MarketPulseApplication.java`
- [ ] 配置 Spring Boot 启动参数

---

### 阶段二：数据模型与缓存（1天）

#### 2.1 数据库模型
- [ ] 创建 `Symbol.java` - 交易对实体
  ```java
  - id: Long
  - symbol: String (BTC_USDT)
  - baseCurrency: String (BTC)
  - quoteCurrency: String (USDT)
  - pricePrecision: Integer
  - quantityPrecision: Integer
  - status: Integer
  ```

#### 2.2 行情数据模型
- [ ] `Ticker.java` - Ticker 行情
- [ ] `Trade.java` - 成交数据
- [ ] `Kline.java` - K线数据
- [ ] `Depth.java` - 全量深度
- [ ] `DepthUpdate.java` - 增量深度

#### 2.3 消息模型
- [ ] `Topic.java` - 订阅主题枚举
- [ ] `Event.java` - 事件基类
- [ ] `PushMessage.java` - 推送消息包装
- [ ] `RequestMessage.java` - 客户端请求消息
- [ ] 创建 `message/event/` 包下的事件类
  - `TradeEvent.java`
  - `TickerEvent.java`
  - `TickersEvent.java`
  - `KlineEvent.java`
  - `DepthEvent.java`
  - `DepthUpdateEvent.java`
- [ ] 创建 `message/push/` 包下的推送类
  - `TradePush.java`
  - `TickerPush.java`
  - `KlinePush.java`
  - `DepthPush.java`
  - `DepthUpdatePush.java`

#### 2.4 缓存层
- [ ] `SymbolCache.java` - 交易对缓存（Redis + 本地缓存）
- [ ] 配置 MyBatis Mapper 查询交易对数据

---

### 阶段三：Netty WebSocket 服务（2天）

#### 3.1 Netty 核心组件
- [ ] `Starter.java` - Netty 启动器
  - 配置 EventLoopGroup
  - 配置 ServerBootstrap
  - 添加 ChannelHandler pipeline
  - 绑定端口启动
  - 优雅关闭方法

#### 3.2 WebSocket Handler
- [ ] `MessageHandler.java` - WebSocket 消息处理
  - 处理 WebSocket 握手
  - 解析客户端消息（subscribe/unsubscribe/ping）
  - 调用 SubscribeService
  - 异常处理
- [ ] `HealthCheckHandler.java` - 健康检查
  - 维护健康状态标志
  - 提供健康检查接口

#### 3.3 会话管理
- [ ] `SessionManager.java` - Channel 会话管理
  - 存储 ChannelId → Channel 映射
  - 提供 get/add/remove 方法
  - 连接断开时清理

#### 3.4 消息发送
- [ ] `MessageSender.java` - WebSocket 消息发送工具
  - 封装 channel.writeAndFlush
  - 异常处理
  - 指标统计

#### 3.5 Netty 服务启动
- [ ] `NettyServer.java` - Spring 集成
  - 实现 `ApplicationRunner`
  - 实现 `ApplicationListener<ContextClosedEvent>`
  - 异步启动 Netty
  - 监听 Spring 关闭事件，优雅停机

---

### 阶段四：Akka Actor 订阅管理（2-3天）

#### 4.1 Actor 配置
- [ ] `ActorConfig.java` - Akka ActorSystem 配置
  - 创建 ActorSystem Bean
  - 配置 SpringExtension（支持 Spring 依赖注入）
  - 配置 Actor 线程池

#### 4.2 Actor 消息类
- [ ] `actor/message/Subscribe.java` - 订阅消息
  ```java
  - symbolId: String
  - topic: Topic
  - level: String (可选，kline/depth 使用)
  - channel: Channel
  ```
- [ ] `actor/message/UnSubscribe.java` - 取消订阅消息
- [ ] `actor/message/CloseChannel.java` - 关闭连接消息
- [ ] `actor/message/Dump.java` - 调试消息

#### 4.3 顶层 Actor
- [ ] `SubscribeActor.java` - 订阅路由 Actor
  - 维护 `Map<Topic, Map<String, ActorRef>>`
  - 处理 Subscribe 消息，按 topic 路由到对应 Actor
  - 处理 UnSubscribe 消息
  - 处理 CloseChannel 消息，广播到所有 Actor
  - 处理行情数据，广播到对应 topic 的所有 Actor
  - 处理 Dump 消息，打印订阅状态

#### 4.4 Topic Actor 基类
- [ ] `AbstractSimpleTopicActor.java` - 简单 Topic Actor 基类
  - 维护 `Map<String, Map<ChannelId, Channel>>`（symbolId → channels）
  - 实现 subscribe/unsubscribe/removeChannel 方法
  - 适用于 trade、ticker、tickers

- [ ] `AbstractComplexTopicActor.java` - 复杂 Topic Actor 基类
  - 维护 `Map<String, Map<String, Map<ChannelId, Channel>>>`（symbolId → level → channels）
  - 实现 subscribe/unsubscribe/removeChannel 方法
  - 适用于 kline、depth

#### 4.5 具体 Topic Actor
- [ ] `TradeActor.java` - 成交推送 Actor
  - 继承 AbstractSimpleTopicActor
  - 处理 Trade 消息，转换为 TradePush，推送到订阅的 channels

- [ ] `TickerActor.java` - Ticker 推送 Actor
  - 继承 AbstractSimpleTopicActor
  - 处理 Ticker 消息，转换为 TickerPush
  - 维护 changedTickers 缓存
  - 定时器（3秒）推送 tickers 全量数据

- [ ] `KlineActor.java` - K线推送 Actor
  - 继承 AbstractComplexTopicActor
  - 处理 Kline 消息，按 interval 分组推送

- [ ] `DepthActor.java` - 全量深度推送 Actor
  - 继承 AbstractComplexTopicActor
  - 处理 Depth 消息，按 levels 截取深度档位推送

- [ ] `DepthUpdateActor.java` - 增量深度推送 Actor
  - 继承 AbstractSimpleTopicActor
  - 处理 DepthUpdate 消息推送

---

### 阶段五：订阅服务（1天）

#### 5.1 服务接口
- [ ] `PushService.java` - 推送服务接口
  ```java
  void pushTrade(Trade trade);
  void pushTicker(Ticker ticker);
  void pushKline(Kline kline);
  void pushDepth(Depth depth);
  void pushDepthUpdate(DepthUpdate depthUpdate);
  ```

- [ ] `SubscribeService.java` - 订阅服务接口
  ```java
  void subscribe(ChannelId channelId, List<String> events);
  void unsubscribe(ChannelId channelId, List<String> events);
  void unsubscribe(ChannelId channelId); // 关闭连接时取消所有订阅
  void dump(); // 调试用
  ```

#### 5.2 服务实现
- [ ] `SubscribeServiceImpl.java` - 实现 PushService + SubscribeService
  - 注入 ActorSystem，创建 SubscribeActor
  - subscribe 方法：解析 event 字符串，转换为 Event 对象，发送 Subscribe 消息到 SubscribeActor
  - unsubscribe 方法：解析 event 字符串，发送 UnSubscribe 消息
  - pushXxx 方法：直接 tell 行情数据到 SubscribeActor
  - convert 方法：解析 event 字符串（如 `ticker@BTC_USDT`）为 Event 对象

#### 5.3 订阅限制配置
- [ ] `SubscribeLimitConfig.java` - 订阅限制配置类
  ```java
  - tradeSubMaxCount: Integer
  - klineSubMaxCount: Integer
  - tickerSubMaxCount: Integer
  - depthSubMaxCount: Integer
  - depthSubAvailableLevels: List<Integer>
  ```

---

### 阶段六：Kafka 消费（1天）

#### 6.1 Kafka 配置
- [ ] 配置 Kafka Consumer 参数
  - bootstrap.servers
  - group.id
  - auto.offset.reset
  - enable.auto.commit

#### 6.2 消息监听
- [ ] `MessageListener.java` - Kafka 消息监听器
  - 实现 `CommandLineRunner`，启动时订阅 Kafka topic
  - 实现 `KafkaListener` 接口
  - onMessage 方法：
    - 根据 messageType 反序列化为对应的行情数据对象
    - 调用 PushService 的对应方法推送
    - 异常处理：普通 Exception 捕获继续消费，Throwable 触发健康检查失败
  - 指标统计：记录 Kafka 消费计数

---

### 阶段七：监控与指标（1天）

#### 7.1 Micrometer 配置
- [ ] `MicrometerConfig.java` - 监控配置
  - 配置 MeterRegistry
  - 配置自定义 Tags Provider
  - 配置数据源连接池监控

#### 7.2 指标埋点
- [ ] Kafka 消费指标：`kafka.consumer`（Counter）
- [ ] WebSocket 订阅指标：`ws.subscribe`（Counter）
- [ ] WebSocket 连接数指标：`ws.connections`（Gauge）
- [ ] 推送消息大小指标：`push.msg.total`（Summary）

#### 7.3 健康检查
- [ ] 实现 `/actuator/health` 端点
- [ ] HealthCheckHandler 集成健康状态

---

### 阶段八：测试与优化（2-3天）

#### 8.1 单元测试
- [ ] SymbolCache 测试
- [ ] Event 解析测试
- [ ] Actor 订阅/取消订阅测试
- [ ] 消息序列化/反序列化测试

#### 8.2 集成测试
- [ ] WebSocket 连接测试
- [ ] 订阅/取消订阅流程测试
- [ ] Kafka 消费推送流程测试
- [ ] 并发订阅测试

#### 8.3 性能测试
- [ ] 压测工具：JMeter / wrk / k6
- [ ] 测试场景：
  - 1000 并发连接
  - 每个连接订阅 10 个 topic
  - Kafka 推送 1000 msg/s
- [ ] 性能指标：
  - 推送延迟 P99 < 100ms
  - CPU 使用率 < 70%
  - 内存使用稳定

#### 8.4 优化
- [ ] Actor 线程池调优
- [ ] Netty EventLoopGroup 线程数调优
- [ ] Kafka 消费并行度调优
- [ ] Redis 缓存预热
- [ ] JVM 参数调优

---

### 阶段九：部署与运维（1天）

#### 9.1 Docker 化
- [ ] 编写 `Dockerfile`
- [ ] 编写 `docker-compose.yaml`（包含 MySQL、Redis、Kafka）
- [ ] 构建镜像

#### 9.2 Kubernetes 部署
- [ ] 编写 `deployment.yaml`
- [ ] 编写 `service.yaml`
- [ ] 编写 `configmap.yaml`
- [ ] 配置健康检查（liveness/readiness probe）
- [ ] 配置资源限制（CPU/Memory）

#### 9.3 监控告警
- [ ] Prometheus 采集配置
- [ ] Grafana Dashboard 配置
- [ ] 告警规则配置：
  - WebSocket 连接数异常
  - Kafka 消费延迟
  - 推送延迟 P99 超阈值
  - JVM 内存/GC 异常

#### 9.4 日志
- [ ] 配置日志输出格式（JSON）
- [ ] 配置日志级别
- [ ] 集成 ELK/Loki 日志收集

---

## 开发优先级

### P0（核心功能，必须完成）
1. Netty WebSocket 服务
2. Akka Actor 订阅管理
3. Kafka 消费推送
4. 基础数据模型与缓存

### P1（重要功能）
1. 监控指标
2. 健康检查
3. 订阅限制
4. 优雅停机

### P2（优化功能）
1. 性能优化
2. 单元测试
3. 集成测试

### P3（运维功能）
1. Docker 化
2. K8s 部署
3. 监控告警
4. 日志收集

---

## 技术难点与解决方案

### 1. 高并发订阅管理
**难点**: 多个客户端同时订阅/取消订阅同一个 symbol，需要保证线程安全。

**解决方案**: 使用 Akka Actor 模型，每个 symbol 的订阅由独立 Actor 管理，Actor 内部单线程处理消息，天然线程安全。

### 2. 推送性能
**难点**: 单个行情数据需要推送给成千上万个客户端，如何保证低延迟。

**解决方案**:
- Actor 内部使用 `parallelStream()` 并行推送
- Netty Channel 异步写入，避免阻塞
- 预先序列化消息，避免重复序列化

### 3. 内存管理
**难点**: 大量 WebSocket 连接和订阅关系占用内存。

**解决方案**:
- 使用 Netty 堆外内存（DirectBuffer）
- 限制单个客户端订阅数量
- 定期清理无效连接

### 4. Kafka 消费延迟
**难点**: Kafka 消费速度跟不上生产速度，导致推送延迟。

**解决方案**:
- 增加 Kafka partition 数量，提高并行度
- 优化消息处理逻辑，减少阻塞
- 监控消费 lag，及时扩容

### 5. 优雅停机
**难点**: 服务重启时，如何保证不丢失消息，不中断客户端连接。

**解决方案**:
- Spring 监听 `ContextClosedEvent`，先停止接收新连接
- Netty 调用 `shutdownGracefully()`，等待现有请求处理完成
- Kafka Consumer 提交 offset 后再关闭

---

## 里程碑

| 里程碑 | 完成时间 | 交付物 |
|--------|---------|--------|
| M1: 基础框架搭建 | Day 2 | 项目结构、配置文件、启动类 |
| M2: 数据模型与缓存 | Day 3 | 数据模型、缓存层、MyBatis Mapper |
| M3: Netty WebSocket 服务 | Day 5 | WebSocket 连接、消息处理、会话管理 |
| M4: Akka Actor 订阅管理 | Day 8 | Actor 体系、订阅/取消订阅逻辑 |
| M5: Kafka 消费推送 | Day 9 | Kafka 监听、行情推送 |
| M6: 监控与指标 | Day 10 | Micrometer 指标、健康检查 |
| M7: 测试与优化 | Day 13 | 单元测试、集成测试、性能测试 |
| M8: 部署上线 | Day 14 | Docker 镜像、K8s 部署、监控告警 |

---

## 风险与应对

| 风险 | 影响 | 概率 | 应对措施 |
|------|------|------|---------|
| Akka Actor 学习曲线陡峭 | 高 | 中 | 提前学习 Akka 文档，参考现有代码 |
| Netty 内存泄漏 | 高 | 低 | 使用 Netty 内存泄漏检测工具，code review |
| Kafka 消费延迟 | 中 | 中 | 监控 lag，及时扩容，优化消费逻辑 |
| 并发 bug | 高 | 中 | 充分的并发测试，使用 Actor 模型避免锁 |
| 性能不达标 | 中 | 低 | 提前压测，预留优化时间 |

---

## 参考资料

- [Netty 官方文档](https://netty.io/wiki/)
- [Akka Actor 官方文档](https://doc.akka.io/docs/akka/current/typed/index.html)
- [Spring Boot 官方文档](https://spring.io/projects/spring-boot)
- [Kafka 官方文档](https://kafka.apache.org/documentation/)
- [Micrometer 官方文档](https://micrometer.io/docs)
