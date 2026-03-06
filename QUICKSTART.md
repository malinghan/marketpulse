# MarketPulse Quick Start Guide

Get MarketPulse up and running in 5 minutes!

## Prerequisites

- JDK 11+
- Maven 3.6+
- Docker & Docker Compose

## Step 1: Start Infrastructure (1 minute)

```bash
cd /Users/malinghan/project/marketpulse
docker-compose up -d
```

Wait 30 seconds for services to initialize.

## Step 2: Build & Run Application (2 minutes)

```bash
# Build
mvn clean package -DskipTests

# Run
java -jar target/marketpulse-1.0.0-SNAPSHOT.jar
```

Wait for: `Netty WebSocket server started on port 8080`

## Step 3: Start Test Data Producer (30 seconds)

In a new terminal:

```bash
# Install dependency
pip install kafka-python

# Run producer
python3 scripts/test-producer.py
```

## Step 4: Test WebSocket Connection (1 minute)

Open `scripts/test-client.html` in your browser, then:

1. Click **Connect**
2. Click **Trade BTC** to subscribe
3. Watch real-time trade data flowing!

## What's Next?

- Try other subscriptions (Ticker, Kline, Depth)
- View metrics: http://localhost:8081/actuator/prometheus
- Check health: http://localhost:8081/actuator/health
- Open Grafana: http://localhost:3000 (admin/admin)
- Read full documentation: [README.md](README.md)

## Troubleshooting

**Port already in use?**
```bash
# Check what's using port 8080
lsof -i :8080
```

**Can't connect to database?**
```bash
# Check Docker services
docker-compose ps
```

**No data received?**
```bash
# Check producer is running
ps aux | grep test-producer
```

## Stop Everything

```bash
# Stop application: Ctrl+C
# Stop producer: Ctrl+C
# Stop Docker services:
docker-compose down
```

Enjoy MarketPulse! 🚀
