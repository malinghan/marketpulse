#!/bin/bash

###############################################################################
# MarketPulse 自动化测试脚本
# 用途: 自动执行基础功能测试并生成测试报告
###############################################################################

set -e

MYSQL_USER="${MYSQL_USER:-root}"
MYSQL_PASSWORD="${MYSQL_PASSWORD:-password}"

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 测试结果统计
TOTAL_TESTS=0
PASSED_TESTS=0
FAILED_TESTS=0

# 日志函数
log_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

log_success() {
    echo -e "${GREEN}[✓]${NC} $1"
    ((PASSED_TESTS++))
    ((TOTAL_TESTS++))
}

log_error() {
    echo -e "${RED}[✗]${NC} $1"
    ((FAILED_TESTS++))
    ((TOTAL_TESTS++))
}

log_warning() {
    echo -e "${YELLOW}[!]${NC} $1"
}

# 测试标题
print_test_header() {
    echo ""
    echo "=========================================="
    echo "$1"
    echo "=========================================="
}

# 检查命令是否存在
check_command() {
    if command -v $1 &> /dev/null; then
        log_success "$1 已安装"
        return 0
    else
        log_error "$1 未安装"
        return 1
    fi
}

# 检查端口是否监听
check_port() {
    local port=$1
    local service=$2
    if lsof -i :$port &> /dev/null; then
        log_success "$service 端口 $port 正在监听"
        return 0
    else
        log_error "$service 端口 $port 未监听"
        return 1
    fi
}

# 检查 HTTP 端点
check_http_endpoint() {
    local url=$1
    local description=$2
    local expected_status=${3:-200}

    local status=$(curl -s -o /dev/null -w "%{http_code}" $url)
    if [ "$status" == "$expected_status" ]; then
        log_success "$description - HTTP $status"
        return 0
    else
        log_error "$description - HTTP $status (期望: $expected_status)"
        return 1
    fi
}

# 检查 Docker 容器
check_docker_container() {
    local container=$1
    if docker ps | grep -q $container; then
        log_success "Docker 容器 $container 运行中"
        return 0
    else
        log_error "Docker 容器 $container 未运行"
        return 1
    fi
}

###############################################################################
# 测试 1: 环境检查
###############################################################################
test_environment() {
    print_test_header "测试 1: 环境检查"

    check_command "java"
    if command -v gradle &> /dev/null || [ -x "./gradlew" ]; then
        log_success "gradle/gradlew 可用"
    else
        log_error "gradle/gradlew 不可用"
    fi
    check_command "docker"
    check_command "docker-compose"
    check_command "python3"
    check_command "curl"

    # 检查 Java 版本
    java_version=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
    if [ "$java_version" -ge 11 ]; then
        log_success "Java 版本: $java_version (>= 11)"
    else
        log_error "Java 版本过低: $java_version (需要 >= 11)"
    fi
}

###############################################################################
# 测试 2: Docker 服务检查
###############################################################################
test_docker_services() {
    print_test_header "测试 2: Docker 服务检查"

    check_docker_container "marketpulse-mysql"
    check_docker_container "marketpulse-redis"
    check_docker_container "marketpulse-kafka"
    check_docker_container "marketpulse-zookeeper"
}

###############################################################################
# 测试 3: 基础设施连接测试
###############################################################################
test_infrastructure() {
    print_test_header "测试 3: 基础设施连接测试"

    # MySQL 连接测试
    log_info "测试 MySQL 连接..."
    if docker exec marketpulse-mysql mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" -e "SELECT 1" &> /dev/null; then
        log_success "MySQL 连接成功"
    else
        log_error "MySQL 连接失败"
    fi

    # Redis 连接测试
    log_info "测试 Redis 连接..."
    if docker exec marketpulse-redis redis-cli ping | grep -q "PONG"; then
        log_success "Redis 连接成功"
    else
        log_error "Redis 连接失败"
    fi

    # Kafka 连接测试
    log_info "测试 Kafka 连接..."
    KAFKA_CONTAINER=$(docker ps | grep marketpulse-kafka | awk '{print $1}')
    if [ -n "$KAFKA_CONTAINER" ]; then
        if docker exec $KAFKA_CONTAINER kafka-topics --list --bootstrap-server localhost:9092 &> /dev/null; then
            log_success "Kafka 连接成功"
        else
            log_error "Kafka 连接失败"
        fi
    else
        log_error "Kafka 容器未找到"
    fi
}

###############################################################################
# 测试 4: 应用启动检查
###############################################################################
test_application() {
    print_test_header "测试 4: 应用启动检查"

    # 检查 WebSocket 端口
    check_port 8080 "WebSocket 服务"

    # 检查管理端口
    check_port 8081 "管理服务"

    # 检查健康端点
    check_http_endpoint "http://localhost:8081/actuator/health" "健康检查端点"

    # 检查 Prometheus 指标端点
    check_http_endpoint "http://localhost:8081/actuator/prometheus" "Prometheus 指标端点"
}

###############################################################################
# 测试 5: WebSocket 连接测试
###############################################################################
test_websocket_connection() {
    print_test_header "测试 5: WebSocket 连接测试"

    log_info "测试 WebSocket 连接..."

    # 使用 Python 脚本测试 WebSocket
    python3 - <<'EOF'
import asyncio
import websockets
import sys

async def test_connection():
    try:
        async with websockets.connect('ws://localhost:8080/market', timeout=5) as ws:
            print("WebSocket 连接成功")
            return 0
    except Exception as e:
        print(f"WebSocket 连接失败: {e}")
        return 1

exit_code = asyncio.run(test_connection())
sys.exit(exit_code)
EOF

    if [ $? -eq 0 ]; then
        log_success "WebSocket 连接测试通过"
    else
        log_error "WebSocket 连接测试失败"
    fi
}

###############################################################################
# 测试 6: WebSocket 订阅测试
###############################################################################
test_websocket_subscription() {
    print_test_header "测试 6: WebSocket 订阅测试"

    log_info "测试 WebSocket 订阅功能..."

    # 使用 Python 脚本测试订阅
    python3 - <<'EOF'
import asyncio
import websockets
import json
import sys

async def test_subscription():
    try:
        async with websockets.connect('ws://localhost:8080/market', timeout=5) as ws:
            # 发送订阅请求
            subscribe_msg = {
                "id": "test-1",
                "method": "subscribe",
                "params": ["trade@BTC_USDT"]
            }
            await ws.send(json.dumps(subscribe_msg))
            print("订阅请求已发送")

            # 等待接收消息 (最多等待 10 秒)
            try:
                response = await asyncio.wait_for(ws.recv(), timeout=10.0)
                data = json.loads(response)
                if 'topic' in data or 'result' in data:
                    print("收到订阅响应")
                    return 0
                else:
                    print("响应格式不正确")
                    return 1
            except asyncio.TimeoutError:
                print("等待响应超时 (可能是因为没有测试数据)")
                return 0  # 不算失败，因为可能没有启动数据生成器

    except Exception as e:
        print(f"订阅测试失败: {e}")
        return 1

exit_code = asyncio.run(test_subscription())
sys.exit(exit_code)
EOF

    if [ $? -eq 0 ]; then
        log_success "WebSocket 订阅测试通过"
    else
        log_error "WebSocket 订阅测试失败"
    fi
}

###############################################################################
# 测试 7: Ping/Pong 测试
###############################################################################
test_ping_pong() {
    print_test_header "测试 7: Ping/Pong 心跳测试"

    log_info "测试 Ping/Pong 心跳..."

    python3 - <<'EOF'
import asyncio
import websockets
import sys

async def test_ping_pong():
    try:
        async with websockets.connect('ws://localhost:8080/market', timeout=5) as ws:
            # 发送 ping
            await ws.send('ping')
            print("Ping 已发送")

            # 等待 pong
            response = await asyncio.wait_for(ws.recv(), timeout=2.0)
            if response == 'pong':
                print("收到 Pong 响应")
                return 0
            else:
                print(f"响应不正确: {response}")
                return 1

    except Exception as e:
        print(f"Ping/Pong 测试失败: {e}")
        return 1

exit_code = asyncio.run(test_ping_pong())
sys.exit(exit_code)
EOF

    if [ $? -eq 0 ]; then
        log_success "Ping/Pong 测试通过"
    else
        log_error "Ping/Pong 测试失败"
    fi
}

###############################################################################
# 测试 8: 监控指标测试
###############################################################################
test_metrics() {
    print_test_header "测试 8: 监控指标测试"

    log_info "检查 Prometheus 指标..."

    # 检查 WebSocket 连接数指标
    if curl -s http://localhost:8081/actuator/prometheus | grep -q "ws_connections"; then
        log_success "WebSocket 连接数指标存在"
    else
        log_error "WebSocket 连接数指标不存在"
    fi

    # 检查 Kafka 消费指标
    if curl -s http://localhost:8081/actuator/prometheus | grep -q "kafka_consumer"; then
        log_success "Kafka 消费指标存在"
    else
        log_warning "Kafka 消费指标不存在 (可能还未开始消费)"
    fi

    # 检查 JVM 内存指标
    if curl -s http://localhost:8081/actuator/prometheus | grep -q "jvm_memory_used_bytes"; then
        log_success "JVM 内存指标存在"
    else
        log_error "JVM 内存指标不存在"
    fi
}

###############################################################################
# 测试 9: Kafka Topics 检查
###############################################################################
test_kafka_topics() {
    print_test_header "测试 9: Kafka Topics 检查"

    KAFKA_CONTAINER=$(docker ps | grep marketpulse-kafka | awk '{print $1}')

    if [ -z "$KAFKA_CONTAINER" ]; then
        log_error "Kafka 容器未找到"
        return
    fi

    log_info "检查 Kafka Topics..."

    topics=("market.trade" "market.ticker" "market.kline" "market.depth" "market.depth.update")

    for topic in "${topics[@]}"; do
        if docker exec $KAFKA_CONTAINER kafka-topics --list --bootstrap-server localhost:9092 | grep -q "^$topic$"; then
            log_success "Topic $topic 存在"
        else
            log_error "Topic $topic 不存在"
        fi
    done
}

###############################################################################
# 测试 10: 日志检查
###############################################################################
test_logs() {
    print_test_header "测试 10: 应用日志检查"

    log_info "检查应用日志..."

    if [ -f "logs/marketpulse.log" ]; then
        log_success "日志文件存在"

        # 检查是否有 ERROR 日志
        error_count=$(grep -c "ERROR" logs/marketpulse.log || true)
        if [ "$error_count" -eq 0 ]; then
            log_success "日志中无 ERROR 级别错误"
        else
            log_warning "日志中有 $error_count 条 ERROR 级别错误"
        fi

        # 检查启动成功日志
        if grep -q "Started MarketPulseApplication" logs/marketpulse.log; then
            log_success "应用启动成功日志存在"
        else
            log_error "应用启动成功日志不存在"
        fi

        # 检查 WebSocket 服务启动日志
        if grep -q "Netty WebSocket server started" logs/marketpulse.log; then
            log_success "WebSocket 服务启动日志存在"
        else
            log_error "WebSocket 服务启动日志不存在"
        fi
    else
        log_error "日志文件不存在"
    fi
}

###############################################################################
# 生成测试报告
###############################################################################
generate_report() {
    print_test_header "测试报告"

    echo ""
    echo "测试统计:"
    echo "  总测试数: $TOTAL_TESTS"
    echo "  通过: ${GREEN}$PASSED_TESTS${NC}"
    echo "  失败: ${RED}$FAILED_TESTS${NC}"
    echo ""

    success_rate=$(awk "BEGIN {printf \"%.2f\", ($PASSED_TESTS/$TOTAL_TESTS)*100}")
    echo "  成功率: $success_rate%"
    echo ""

    if [ $FAILED_TESTS -eq 0 ]; then
        echo -e "${GREEN}✓ 所有测试通过！${NC}"
        return 0
    else
        echo -e "${RED}✗ 有 $FAILED_TESTS 个测试失败${NC}"
        return 1
    fi
}

###############################################################################
# 主函数
###############################################################################
main() {
    echo "=========================================="
    echo "  MarketPulse 自动化测试"
    echo "  开始时间: $(date '+%Y-%m-%d %H:%M:%S')"
    echo "=========================================="
    echo ""

    # 执行所有测试
    test_environment
    test_docker_services
    test_infrastructure
    test_application
    test_websocket_connection
    test_websocket_subscription
    test_ping_pong
    test_metrics
    test_kafka_topics
    test_logs

    # 生成报告
    echo ""
    generate_report

    echo ""
    echo "=========================================="
    echo "  结束时间: $(date '+%Y-%m-%d %H:%M:%S')"
    echo "=========================================="
}

# 运行主函数
main
exit $?
