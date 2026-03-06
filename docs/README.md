# MarketPulse 测试文档索引

本目录包含 MarketPulse 项目的完整测试文档体系。

## 📚 文档列表

### 1. [快速测试指南](./快速测试指南.md)
**适用场景:** 快速验证系统基本功能

**内容概要:**
- 5 分钟快速测试流程
- 核心功能验证清单
- 预期消息格式示例
- 常见问题快速排查

**适合人群:** 开发人员、测试人员

---

### 2. [测试流程文档](./测试流程文档.md)
**适用场景:** 完整的系统测试

**内容概要:**
- 详细的环境准备步骤
- 15 个完整测试场景
- 每个场景的预期输出结果
- 性能测试指标
- 故障排查指南
- 测试完成清单

**适合人群:** 测试人员、QA 工程师

---

### 3. [测试报告模板](./测试报告模板.md)
**适用场景:** 记录和归档测试结果

**内容概要:**
- 功能测试结果记录表
- 性能测试数据记录
- 稳定性测试结果
- 问题跟踪表
- 测试总结模板

**适合人群:** 测试人员、项目经理

---

### 4. [自动化测试脚本](../scripts/auto-test.sh)
**适用场景:** 自动化基础功能测试

**功能说明:**
- 环境检查
- Docker 服务检查
- 基础设施连接测试
- 应用启动检查
- WebSocket 连接测试
- 订阅功能测试
- Ping/Pong 心跳测试
- 监控指标检查
- Kafka Topics 检查
- 日志检查

**使用方法:**
```bash
cd /Users/malinghan/project/marketpulse
./scripts/auto-test.sh
```

**适合人群:** 开发人员、CI/CD 集成

---

## 🚀 快速开始

### 第一次测试

1. **阅读快速测试指南**
   ```bash
   open docs/快速测试指南.md
   ```

2. **启动基础设施**
   ```bash
   docker-compose up -d
   ```

3. **运行自动化测试**
   ```bash
   ./scripts/auto-test.sh
   ```

4. **手动测试 WebSocket**
   ```bash
   open scripts/test-client.html
   ```

---

### 完整测试流程

1. **准备环境**
   - 参考 [测试流程文档](./测试流程文档.md) 的"环境准备"章节

2. **执行测试**
   - 按照 [测试流程文档](./测试流程文档.md) 逐步执行所有测试场景

3. **记录结果**
   - 使用 [测试报告模板](./测试报告模板.md) 记录测试结果

4. **问题跟踪**
   - 在测试报告中记录发现的问题
   - 提交 Issue 到项目仓库

---

## 📊 测试覆盖范围

### 功能测试
- ✅ WebSocket 连接
- ✅ Trade 数据订阅
- ✅ Ticker 数据订阅
- ✅ Kline 数据订阅
- ✅ Depth 数据订阅
- ✅ Depth Update 数据订阅
- ✅ Tickers (全部) 数据订阅
- ✅ Ping/Pong 心跳
- ✅ 取消订阅
- ✅ 断开重连

### 性能测试
- ✅ 并发连接测试 (目标: 1000+)
- ✅ 消息吞吐量测试 (目标: 10000+ msg/s)
- ✅ 推送延迟测试 (目标: P99 < 100ms)
- ✅ 资源使用测试 (CPU < 70%, 内存 < 2GB)

### 稳定性测试
- ✅ 长时间运行测试 (8 小时)
- ✅ 异常场景测试
- ✅ 内存泄漏检测

### 监控测试
- ✅ Prometheus 指标采集
- ✅ Grafana 面板展示

---

## 🛠️ 测试工具

### 1. HTML WebSocket 客户端
**位置:** `scripts/test-client.html`

**功能:**
- 可视化 WebSocket 连接管理
- 快速订阅/取消订阅
- 实时消息展示
- 统计数据展示

**使用:**
```bash
open scripts/test-client.html
```

---

### 2. Python 测试数据生成器
**位置:** `scripts/test-producer.py`

**功能:**
- 生成模拟行情数据
- 发送到 Kafka Topics
- 支持多种数据类型 (Trade, Ticker, Kline, Depth)

**使用:**
```bash
python3 scripts/test-producer.py
```

---

### 3. 自动化测试脚本
**位置:** `scripts/auto-test.sh`

**功能:**
- 自动化基础功能测试
- 生成测试报告
- 支持 CI/CD 集成

**使用:**
```bash
./scripts/auto-test.sh
```

---

### 4. 命令行工具

**wscat** - WebSocket 命令行客户端
```bash
npm install -g wscat
wscat -c ws://localhost:8080/ws
```

**curl** - HTTP 请求工具
```bash
curl http://localhost:8081/actuator/health
```

**docker** - 容器管理
```bash
docker-compose ps
docker-compose logs -f
```

---

## 📈 性能基准

| 指标 | 目标值 | 说明 |
|------|--------|------|
| 并发连接数 | 1000+ | 同时在线的 WebSocket 连接 |
| 消息吞吐量 | 10000+ msg/s | 每秒推送的消息数 |
| P50 延迟 | < 10ms | 50% 的消息延迟 |
| P99 延迟 | < 100ms | 99% 的消息延迟 |
| CPU 使用率 | < 70% | 4 核 CPU 的使用率 |
| 堆内存使用 | < 2GB | JVM 堆内存使用 |
| Kafka Lag | < 100 | 消费延迟 |

---

## 🐛 问题排查

### 常见问题

1. **无法连接 WebSocket**
   - 检查应用是否启动
   - 检查端口 8080 是否监听
   - 查看应用日志

2. **订阅后没有收到消息**
   - 检查测试数据生成器是否运行
   - 检查 Kafka 消费是否正常
   - 查看 Kafka consumer lag

3. **内存持续增长**
   - 检查连接数是否异常
   - 生成堆转储分析
   - 检查是否有内存泄漏

4. **推送延迟过高**
   - 检查 Kafka partition 数量
   - 优化 Actor 线程池配置
   - 检查网络延迟

详细排查步骤请参考 [测试流程文档](./测试流程文档.md) 的"故障排查"章节。

---

## 📝 测试检查清单

### 测试前准备
- [ ] JDK 11+ 已安装
- [ ] Maven 3.6+ 已安装
- [ ] Docker 已安装并运行
- [ ] Python 3.7+ 已安装
- [ ] 必要的 Python 包已安装 (kafka-python, websockets)

### 基础设施
- [ ] MySQL 容器运行正常
- [ ] Redis 容器运行正常
- [ ] Kafka 容器运行正常
- [ ] Zookeeper 容器运行正常
- [ ] Kafka Topics 已创建

### 应用启动
- [ ] 应用编译成功
- [ ] 应用启动成功
- [ ] 健康检查通过
- [ ] WebSocket 端口监听
- [ ] 管理端口监听

### 功能测试
- [ ] WebSocket 连接成功
- [ ] Trade 订阅正常
- [ ] Ticker 订阅正常
- [ ] Kline 订阅正常
- [ ] Depth 订阅正常
- [ ] Tickers 订阅正常
- [ ] Ping/Pong 正常
- [ ] 取消订阅正常
- [ ] 断开重连正常

### 监控指标
- [ ] Prometheus 指标正常采集
- [ ] WebSocket 连接数指标存在
- [ ] Kafka 消费指标存在
- [ ] JVM 内存指标存在
- [ ] 推送延迟指标存在

---

## 🔗 相关链接

- [项目 README](../README.md)
- [快速开始指南](../QUICKSTART.md)
- [项目架构文档](../STRUCTURE.md)
- [API 文档](../docs/API.md)

---

## 📞 支持

如果在测试过程中遇到问题:

1. 查看 [测试流程文档](./测试流程文档.md) 的故障排查章节
2. 查看应用日志: `logs/marketpulse.log`
3. 查看 Docker 日志: `docker-compose logs -f`
4. 提交 Issue 到项目仓库

---

## 📅 更新日志

### v1.0 (2026-03-05)
- ✅ 创建快速测试指南
- ✅ 创建详细测试流程文档
- ✅ 创建测试报告模板
- ✅ 创建自动化测试脚本
- ✅ 创建测试文档索引

---

**文档维护:** MarketPulse Team
**最后更新:** 2026-03-05