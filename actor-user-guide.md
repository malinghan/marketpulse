# Actor 用户指南（0 到 1）

本文是一个纯入门指南，配合 `ActorDemo.java` 使用，不依赖具体业务背景。

示例文件：`src/test/java/actor/demo/ActorDemo.java`

## 1. 先回答：Actor 是什么

Actor 可以理解为一个“只收信、不共享内存的小工位”：

- 每个 Actor 有自己的邮箱（mailbox）。
- 你只能给它发消息，不能直接改它内部状态。
- 它按顺序处理消息（同一 Actor 视角），因此状态管理更清晰。

类比：

- 线程 + 锁模型：多人同时改同一本表，需要锁。
- Actor 模型：每人维护自己的表，别人只能发工单让他改。

## 2. 为什么要用 Actor

当系统有大量并发事件时，Actor 的优势是：

- 降低锁竞争：不直接共享可变状态。
- 隔离故障：问题通常局部在某个 Actor。
- 结构清晰：消息流就是系统行为。

## 3. 你必须先记住 5 个词

- `ActorSystem`：Actor 运行容器。
- `ActorRef`：Actor 的“地址/句柄”。
- `Props`：创建 Actor 的配置。
- `tell(msg, sender)`：异步发消息。
- `createReceive()`：定义“收到什么消息就做什么”。

## 4. 最小结构图

```text
+------------------+
|   ActorSystem    |
+--------+---------+
         |
         v
   +-----------+        tell(msg)
   |  Actor A  | <------------------ Actor B / main
   +-----------+
       mailbox
```

## 5. 从 0 到 1 的使用步骤

### 第 1 步：定义消息（Message）

消息就是普通类。建议不可变（字段 `final`）。

在 `ActorDemo.java` 中有这些消息：

- `Subscribe`
- `UnSubscribe`
- `Trade`
- `Kline`

### 第 2 步：定义 Actor 行为

每个 Actor 覆盖 `createReceive()`：

```java
@Override
public Receive createReceive() {
    return receiveBuilder()
            .match(Subscribe.class, this::onSubscribe)
            .match(UnSubscribe.class, this::onUnSubscribe)
            .match(Trade.class, this::onTrade)
            .build();
}
```

意思是：按消息类型分发到不同处理函数。

### 第 3 步：创建 ActorSystem 和 Actor

```java
ActorSystem system = ActorSystem.create("actor-demo-system");
ActorRef subscribeActor = system.actorOf(SubscribeActor.props(), "subscribeActor");
```

### 第 4 步：发送消息

```java
subscribeActor.tell(new Subscribe("client-A", "trade", "BTC_USDT", null), ActorRef.noSender());
subscribeActor.tell(new Trade("BTC_USDT", 101234.56), ActorRef.noSender());
```

### 第 5 步：关闭系统

```java
system.terminate();
```

## 6. `ActorDemo.java` 在演示什么

它演示了一个很经典的模式：路由 Actor + 业务 Actor。

```text
main
  -> SubscribeActor (路由)
      -> SimpleTopicActor  (处理 trade)
      -> ComplexTopicActor (处理 kline)
```

- `SubscribeActor` 只做“按 topic 转发”。
- `SimpleTopicActor` 管理 `symbol -> clients`。
- `ComplexTopicActor` 管理 `symbol -> interval -> clients`。

## 7. 时序图（看懂一次就够）

```text
main -> SubscribeActor : Subscribe(client-A, trade, BTC_USDT)
SubscribeActor -> SimpleTopicActor : Subscribe(...)

main -> SubscribeActor : Trade(BTC_USDT, 101234.56)
SubscribeActor -> SimpleTopicActor : Trade(...)
SimpleTopicActor -> client-A(打印模拟) : PUSH trade

main -> SubscribeActor : UnSubscribe(client-A, trade, BTC_USDT)
SubscribeActor -> SimpleTopicActor : UnSubscribe(...)
```

## 8. 如何运行 Demo

1. 编译：`./gradlew testClasses`
2. 运行：

```bash
cat > /tmp/print-test-cp.init.gradle <<'EOF2'
allprojects {
    tasks.register('printTestRuntimeClasspath') {
        doLast {
            println sourceSets.test.runtimeClasspath.asPath
        }
    }
}
EOF2

CP=$(./gradlew -q -I /tmp/print-test-cp.init.gradle printTestRuntimeClasspath)
java -cp "$CP" actor.demo.ActorDemo
```

你会看到：订阅日志、推送日志、退订日志。

## 9. 新手最常见 4 个坑

- 在 Actor 外部直接改 Actor 内部状态。
- 消息对象可变，导致并发下状态漂移。
- 一个 Actor 干太多事（路由和业务混在一起）。
- 忘记 Actor 之间是异步通信，按同步调用思维写逻辑。

## 10. 底层实现原理（入门可理解版）

下面讲的是 Akka 这类 Actor 框架背后最关键的机制，不需要先懂源码也能理解。

### 10.1 邮箱 + 事件循环

每个 Actor 都有一个 mailbox（消息队列）。`tell()` 只是“把消息投递进队列”，不是立刻执行方法。

```text
sender --tell--> mailbox[ msg1, msg2, msg3 ] --(调度)--> actor 逐条处理
```

同一时刻，一个 Actor 只会有一个线程在执行它的消息处理逻辑，所以它内部状态通常不需要显式加锁。

### 10.2 Actor 和线程不是 1:1

Actor 很轻量，但线程很贵。Akka 通过 Dispatcher（线程池调度器）把大量 Actor 复用到少量线程上运行。

```text
N 个 Actor  ---共享--->  M 个线程 (通常 N >> M)
```

这就是为什么可以建很多 Actor，但不应该在 Actor 里做长时间阻塞（比如长时间 IO/`sleep`），否则会占住池中线程，拖慢同池其他 Actor。

### 10.3 顺序保证与并发边界

- 对同一个 Actor：消息按到达顺序处理（单 Actor 视角）。
- 对不同 Actor：天然并发执行，顺序不保证。

所以你要把“必须串行的一组状态”放进同一个 Actor，把“可以并发的工作”拆到多个 Actor。

### 10.4 容错核心：监督（Supervision）

Actor 失败时，通常由父 Actor 按策略处理，常见策略有：

- `resume`：忽略当前异常，继续处理后续消息。
- `restart`：重启子 Actor（内部状态会重置）。
- `stop`：停止子 Actor。

这让故障隔离在局部，不至于整个进程一起崩。

### 10.5 代价与边界

Actor 不是“零成本”：

- 每条消息都有投递和调度开销。
- 消息过多会堆积 mailbox，产生延迟。
- 设计不好会出现 Actor 粒度过细、链路过长，反而复杂。

一句话：Actor 是“并发结构化工具”，不是“性能魔法”。

## 11. 使用场景（何时该用，何时别用）

### 11.1 适合使用 Actor 的场景

- 高并发事件流：聊天、行情、通知、IoT 设备上报。
- 状态机/会话管理：每个用户、订单、设备都可映射一个 Actor。
- 路由与聚合：按 key 分片，把消息分发到不同处理单元。
- 需要容错隔离：希望单点失败可恢复，而不是放大到全局。

### 11.2 不太适合 Actor 的场景

- 简单 CRUD Web 应用：请求-响应直连数据库，业务并发模型简单。
- 强一致事务跨多实体且同步阻塞很重的流程。
- 团队对异步/消息驱动经验不足且短期内无法补齐。

这类场景先用常规分层 + 线程池通常更直接。

### 11.3 快速决策清单

满足越多，越适合 Actor：

- 你在处理“持续流入”的消息，而不是偶发请求。
- 每条消息处理逻辑短小、可异步化。
- 状态可以按 key 拆分（用户ID、订单ID、symbol 等）。
- 允许最终一致，不要求每一步都强同步阻塞完成。

## 12. 传统线程池写法对比示例（同一需求，两种实现）

需求：维护“每个 `symbol` 的最新价格”，并发接收价格更新消息。

### 12.1 线程池 + 共享 Map（传统写法）

```java
import java.util.Map;
import java.util.concurrent.*;

public class PriceWithThreadPool {
    private final ExecutorService pool = Executors.newFixedThreadPool(8);
    private final Map<String, Double> latestPrice = new ConcurrentHashMap<>();

    public void onPrice(String symbol, double price) {
        pool.submit(() -> latestPrice.put(symbol, price));
    }

    public Double getPrice(String symbol) {
        return latestPrice.get(symbol);
    }
}
```

特点：

- 写起来直观，上手快。
- 共享状态需要你自己考虑线程安全、并发冲突和复合操作一致性。

如果逻辑变成“先读后写”的复合操作（例如累计、去重、状态机迁移），复杂度会快速上升。

### 12.2 Actor 写法（消息驱动）

```java
import akka.actor.*;
import java.util.HashMap;
import java.util.Map;

public class PriceWithActor {
    static class UpdatePrice {
        final String symbol;
        final double price;
        UpdatePrice(String symbol, double price) { this.symbol = symbol; this.price = price; }
    }

    static class PriceActor extends AbstractActor {
        private final Map<String, Double> latestPrice = new HashMap<>();

        @Override
        public Receive createReceive() {
            return receiveBuilder()
                    .match(UpdatePrice.class, m -> latestPrice.put(m.symbol, m.price))
                    .build();
        }
    }

    public static void main(String[] args) {
        ActorSystem system = ActorSystem.create("price-system");
        ActorRef priceActor = system.actorOf(Props.create(PriceActor.class), "priceActor");
        priceActor.tell(new UpdatePrice("BTC_USDT", 101234.56), ActorRef.noSender());
    }
}
```

特点：

- 状态只在 Actor 内部变更，并发边界清晰。
- 通过“按消息类型建模”组织业务，更适合事件流和状态机。

### 12.3 一眼对比

```text
线程池写法: 任务并发执行 + 共享状态协同
Actor写法 : 消息串行处理 + 状态封装在单Actor
```

你可以用这个简单原则选型：

- 共享状态很少、逻辑短平快：线程池通常足够。
- 状态迁移复杂、事件持续流入、并发边界难控：Actor 更稳。

## 13. 一张记忆卡片

```text
Actor = 状态 + 邮箱 + 行为
只发消息，不共享状态
小 Actor、单职责、可组合
```

如果你是第一次接触 Actor，先把 `ActorDemo.java` 跑通，再按“消息定义 -> 行为定义 -> 路由拆分”的顺序自己加一个新消息类型，理解会最快。
