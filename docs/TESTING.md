# MarketPulse Testing Guide

This guide provides step-by-step instructions for testing the MarketPulse system.

## Prerequisites

Before testing, ensure you have:
- JDK 11+ installed
- Maven 3.6+ installed
- Docker and Docker Compose (for infrastructure)
- Python 3.7+ (for test data producer)

## Setup Infrastructure

### Option 1: Using Docker Compose (Recommended)

Start all required services (MySQL, Redis, Kafka, Prometheus, Grafana):

```bash
cd /Users/malinghan/project/marketpulse
docker-compose up -d
```

Wait for all services to be ready (about 30 seconds):

```bash
# Check service status
docker-compose ps

# View logs
docker-compose logs -f
```

### Option 2: Manual Setup

If you prefer to run services manually:

**MySQL:**
```bash
# Start MySQL
mysql.server start

# Create database
mysql -u root -p < docs/schema.sql
```

**Redis:**
```bash
redis-server
```

**Kafka:**
```bash
# Start Zookeeper
bin/zookeeper-server-start.sh config/zookeeper.properties

# Start Kafka
bin/kafka-server-start.sh config/server.properties

# Create topics
bin/kafka-topics.sh --create --topic market.trade --bootstrap-server localhost:9092
bin/kafka-topics.sh --create --topic market.ticker --bootstrap-server localhost:9092
bin/kafka-topics.sh --create --topic market.kline --bootstrap-server localhost:9092
bin/kafka-topics.sh --create --topic market.depth --bootstrap-server localhost:9092
bin/kafka-topics.sh --create --topic market.depth.update --bootstrap-server localhost:9092
```

## Build and Run MarketPulse

### Build the Application

```bash
cd /Users/malinghan/project/marketpulse
mvn clean package -DskipTests
```

### Run the Application

```bash
java -jar target/marketpulse-1.0.0-SNAPSHOT.jar
```

Or with custom JVM options:

```bash
java -Xms512m -Xmx2g \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -jar target/marketpulse-1.0.0-SNAPSHOT.jar
```

The application will start:
- WebSocket server on port 8080 (ws://localhost:8080/ws)
- HTTP management on port 8081 (http://localhost:8081/actuator)

### Verify Application Started

Check the logs for:
```
Netty WebSocket server started on port 8080
Started MarketPulseApplication in X.XXX seconds
```

Check health:
```bash
curl http://localhost:8081/actuator/health
```

Expected response:
```json
{
  "status": "UP"
}
```

## Test Data Producer

### Install Python Dependencies

```bash
pip install kafka-python
```

### Run Test Producer

```bash
cd /Users/malinghan/project/marketpulse
python3 scripts/test-producer.py
```

The producer will:
- Generate random market data for 5 symbols (BTC_USDT, ETH_USDT, BNB_USDT, SOL_USDT, XRP_USDT)
- Send trade data every 100ms
- Send ticker data every 1 second
- Send kline data every 2 seconds
- Send depth data every 3 seconds
- Send depth updates every 500ms

You should see output like:
```
Starting MarketPulse test data producer...
Sent 100 batches of test data...
Sent 200 batches of test data...
```

## WebSocket Client Testing

### Option 1: HTML Test Client (Recommended)

1. Open the test client in your browser:
```bash
open scripts/test-client.html
```

2. Click "Connect" button
3. Click subscription buttons to subscribe to different data types
4. Watch real-time data flowing in the Messages panel
5. Monitor statistics at the bottom

### Option 2: Command Line with wscat

Install wscat:
```bash
npm install -g wscat
```

Connect and test:
```bash
# Connect
wscat -c ws://localhost:8080/ws

# Subscribe to trade data
> {"id":"1","method":"subscribe","params":["trade@BTC_USDT"]}

# Subscribe to ticker
> {"id":"2","method":"subscribe","params":["ticker@BTC_USDT"]}

# Subscribe to all tickers
> {"id":"3","method":"subscribe","params":["tickers"]}

# Subscribe to kline
> {"id":"4","method":"subscribe","params":["kline@BTC_USDT,1m"]}

# Subscribe to depth
> {"id":"5","method":"subscribe","params":["depth@BTC_USDT,20"]}

# Subscribe to depth updates
> {"id":"6","method":"subscribe","params":["depth_update@BTC_USDT"]}

# Ping
> ping
< pong

# Get info
> info
< {"session":"abc123","sessions":"1"}

# Unsubscribe
> {"id":"7","method":"unsubscribe","params":["trade@BTC_USDT"]}
```

### Option 3: JavaScript Client

```javascript
const WebSocket = require('ws');

const ws = new WebSocket('ws://localhost:8080/ws');

ws.on('open', function open() {
  console.log('Connected');
  
  // Subscribe to multiple topics
  ws.send(JSON.stringify({
    id: "1",
    method: "subscribe",
    params: [
      "trade@BTC_USDT",
      "ticker@BTC_USDT",
      "kline@BTC_USDT,1m"
    ]
  }));
});

ws.on('message', function incoming(data) {
  const msg = JSON.parse(data);
  console.log('Received:', msg.topic, msg.event);
});

ws.on('error', function error(err) {
  console.error('Error:', err);
});

ws.on('close', function close() {
  console.log('Disconnected');
});
```

## Monitoring and Metrics

### Prometheus Metrics

View metrics:
```bash
curl http://localhost:8081/actuator/prometheus
```

Key metrics to monitor:
- `kafka_consumer_total`: Kafka consumption rate
- `ws_subscribe_total`: WebSocket subscription count
- `push_msg_count_total`: Message push count by type
- `jvm_memory_used_bytes`: Memory usage
- `system_cpu_usage`: CPU usage

### Grafana Dashboard

If using Docker Compose:

1. Open Grafana: http://localhost:3000
2. Login: admin/admin
3. Add Prometheus data source: http://prometheus:9090
4. Create dashboard with panels for:
   - WebSocket connections over time
   - Message push rate by topic
   - Kafka consumer lag
   - JVM memory usage
   - CPU usage

### Application Logs

View logs:
```bash
tail -f logs/marketpulse.log
```

Or if running in Docker:
```bash
docker logs -f marketpulse
```

## Load Testing

### Using k6

Install k6:
```bash
brew install k6  # macOS
# or
sudo apt-get install k6  # Ubuntu
```

Create load test script `load-test.js`:
```javascript
import ws from 'k6/ws';
import { check, sleep } from 'k6';

export let options = {
  stages: [
    { duration: '30s', target: 100 },  // Ramp up to 100 users
    { duration: '1m', target: 100 },   // Stay at 100 users
    { duration: '30s', target: 500 },  // Ramp up to 500 users
    { duration: '2m', target: 500 },   // Stay at 500 users
    { duration: '30s', target: 0 },    // Ramp down
  ],
};

export default function () {
  const url = 'ws://localhost:8080/ws';
  
  const res = ws.connect(url, function (socket) {
    socket.on('open', () => {
      // Subscribe to multiple topics
      socket.send(JSON.stringify({
        id: Date.now().toString(),
        method: 'subscribe',
        params: [
          'trade@BTC_USDT',
          'ticker@BTC_USDT',
          'kline@BTC_USDT,1m'
        ]
      }));
      
      // Send ping every 10 seconds
      socket.setInterval(() => {
        socket.send('ping');
      }, 10000);
    });

    socket.on('message', (data) => {
      // Process messages
    });

    socket.setTimeout(() => {
      socket.close();
    }, 120000); // Close after 2 minutes
  });

  check(res, { 'status is 101': (r) => r && r.status === 101 });
}
```

Run load test:
```bash
k6 run load-test.js
```

### Expected Performance

Under normal conditions:
- **Throughput**: 10,000+ messages/second
- **Latency**: P99 < 100ms
- **Connections**: 1,000+ concurrent WebSocket connections
- **CPU**: < 70% on 4-core machine
- **Memory**: < 2GB heap usage

## Troubleshooting

### Issue: Application won't start

**Check 1: Port conflicts**
```bash
lsof -i :8080
lsof -i :8081
```

**Check 2: Database connection**
```bash
mysql -u root -p -e "SELECT 1"
```

**Check 3: Kafka connection**
```bash
telnet localhost 9092
```

### Issue: No data received

**Check 1: Test producer running**
```bash
ps aux | grep test-producer
```

**Check 2: Kafka topics exist**
```bash
docker exec marketpulse-kafka kafka-topics --list --bootstrap-server localhost:9092
```

**Check 3: Application logs**
```bash
tail -f logs/marketpulse.log | grep -i error
```

### Issue: High memory usage

**Check 1: Heap dump**
```bash
jmap -dump:live,format=b,file=heap.bin <pid>
```

**Check 2: GC logs**
Add JVM options:
```bash
-Xlog:gc*:file=gc.log:time,uptime:filecount=5,filesize=100m
```

**Check 3: Connection count**
```bash
curl http://localhost:8081/actuator/metrics/ws.connections
```

### Issue: WebSocket disconnects

**Check 1: Idle timeout**
Ensure client sends ping every 20 seconds (server timeout is 30s)

**Check 2: Network issues**
```bash
ping localhost
```

**Check 3: Server logs**
```bash
grep "disconnected" logs/marketpulse.log
```

## Test Scenarios

### Scenario 1: Basic Functionality

1. Start application
2. Connect WebSocket client
3. Subscribe to `trade@BTC_USDT`
4. Start test producer
5. Verify trade messages received
6. Unsubscribe
7. Verify no more messages received

### Scenario 2: Multiple Subscriptions

1. Connect WebSocket client
2. Subscribe to multiple topics:
   - `trade@BTC_USDT`
   - `ticker@BTC_USDT`
   - `kline@BTC_USDT,1m`
   - `depth@BTC_USDT,20`
3. Verify all message types received
4. Check message format matches specification

### Scenario 3: Concurrent Connections

1. Open 10 WebSocket clients
2. Each subscribes to different symbols
3. Verify all clients receive data
4. Check server metrics for connection count

### Scenario 4: Reconnection

1. Connect client
2. Subscribe to topics
3. Disconnect client
4. Reconnect
5. Re-subscribe
6. Verify data flows again

### Scenario 5: Error Handling

1. Subscribe to invalid symbol: `trade@INVALID`
2. Verify error response or no data
3. Subscribe with invalid format: `invalid_format`
4. Verify connection remains stable

## Cleanup

### Stop Application

Press `Ctrl+C` in the terminal running MarketPulse

### Stop Test Producer

Press `Ctrl+C` in the terminal running test-producer.py

### Stop Docker Services

```bash
docker-compose down
```

To also remove volumes:
```bash
docker-compose down -v
```

## Next Steps

After successful testing:

1. Review application logs for any warnings or errors
2. Check Prometheus metrics for performance insights
3. Tune JVM parameters if needed
4. Adjust Akka actor configuration for your workload
5. Configure production database and Kafka cluster
6. Set up monitoring alerts
7. Deploy to staging/production environment

## Support

For issues or questions:
- Check logs: `logs/marketpulse.log`
- Review metrics: http://localhost:8081/actuator/metrics
- Check health: http://localhost:8081/actuator/health
- Open GitHub issue with logs and error details
