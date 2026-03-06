# MarketPulse 测试流程

## 1. 测试前准备

### 1.1 环境要求
- JDK 11+
- Gradle（推荐使用项目内 `./gradlew`）
- Docker + Docker Compose
- Python 3.8+

### 1.2 安装测试依赖
```bash
pip3 install kafka-python websockets
```

## 2. 启动基础设施

```bash
docker-compose up -d
```

检查容器状态：
```bash
docker-compose ps
```

预期关键容器为 `Up`：
- `marketpulse-mysql`
- `marketpulse-redis`
- `marketpulse-kafka`
- `marketpulse-zookeeper`

说明：默认 `docker-compose up -d` 只启动基础设施服务；如需容器化启动应用，执行：
```bash
docker-compose --profile app up -d app
```
Compose 挂载文件统一位于 `deploy/`：
- `deploy/schema.sql`
- `deploy/prometheus.yml`

## 3. 初始化 Kafka Topics

```bash
KAFKA_CONTAINER=$(docker ps | grep marketpulse-kafka | awk '{print $1}')

for topic in market.trade market.ticker market.kline market.depth market.depth.update; do
  docker exec -it "$KAFKA_CONTAINER" kafka-topics \
    --create --if-not-exists --topic "$topic" \
    --bootstrap-server localhost:9092 \
    --partitions 4 --replication-factor 1
done
```

## 4. 启动应用并做健康检查

### 4.0 Profile 约定
- 本地运行（默认）：`local`，读取 `application-local.yaml`
- 容器运行：`docker`，读取 `application-docker.yaml`（`docker-compose` 中已设置 `SPRING_PROFILES_ACTIVE=docker`）

### 4.1 启动应用
```bash
./gradlew clean bootJar -x test
java -jar build/libs/marketpulse-1.0.0-SNAPSHOT.jar
```

### 4.2 验证端口与健康状态
- WebSocket: `ws://localhost:8080/market`
- 管理端口: `http://localhost:8081`
- MySQL 映射端口: `localhost:3307`（`root/password`）
- Redis 映射端口: `localhost:6380`

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8081/actuator/prometheus
```

## 5. 运行测试流程

### 5.1 自动化测试（推荐）
```bash
bash scripts/auto-test.sh
```

说明：自动化与手工测试默认 WebSocket 地址统一为 `ws://localhost:8080/market`。

### 5.2 发送测试行情数据
新开一个终端执行：
```bash
python3 scripts/test-producer.py
```

### 5.3 WebSocket 手工验证
1. 打开 [scripts/test-client.html](/Users/malinghan/project/marketpulse/scripts/test-client.html)
2. 将页面中的 WebSocket URL 改为 `ws://localhost:8080/market`
3. 点击 `Connect`
4. 分别点击 `Trade BTC`、`Ticker BTC`、`Kline BTC 1m` 等订阅按钮
5. 观察消息区持续收到推送数据

## 6. 单元测试与回归

执行单元测试：
```bash
./gradlew test
```

建议在每次改动后至少执行：
1. `./gradlew test`
2. `bash scripts/auto-test.sh`
3. 手工 WebSocket 订阅验证

## 7. 常见问题排查

### 7.1 健康检查失败
- 检查 `mysql/redis/kafka` 是否启动：`docker-compose ps`
- 检查应用日志中是否有连接错误

### 7.2 WebSocket 连不上
- 确认使用地址：`ws://localhost:8080/market`
- 检查 8080 端口是否监听：`lsof -i :8080`

### 7.3 已连接但无推送
- 确认测试数据生成器在运行：`python3 scripts/test-producer.py`
- 确认 Kafka 中存在对应 topic
