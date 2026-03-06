# MarketPulse Project Structure

## Complete File Tree

```
marketpulse/
│
├── pom.xml                                  # Maven build configuration
├── Dockerfile                               # Docker image definition
├── docker-compose.yml                       # Local development stack
├── .gitignore                               # Git ignore rules
│
├── README.md                                # Main documentation
├── QUICKSTART.md                            # 5-minute quick start
├── PROJECT_SUMMARY.md                       # Project overview
├── STRUCTURE.md                             # This file
│
├── docs/                                    # Documentation
│   ├── schema.sql                          # Database schema + sample data
│   ├── prometheus.yml                      # Prometheus configuration
│   └── TESTING.md                          # Comprehensive testing guide
│
├── scripts/                                 # Testing utilities
│   ├── test-producer.py                    # Python Kafka producer
│   └── test-client.html                    # HTML WebSocket client
│
└── src/
    ├── main/
    │   ├── java/com/malinghan/marketpulse/
    │   │   │
    │   │   ├── MarketPulseApplication.java          # ⭐ Main entry point
    │   │   ├── NettyServer.java                     # ⭐ Netty lifecycle manager
    │   │   │
    │   │   ├── actor/                               # 🎭 Akka Actor System
    │   │   │   ├── SubscribeActor.java             # Top-level router
    │   │   │   ├── AbstractSimpleTopicActor.java   # Base for trade/ticker/depth_update
    │   │   │   ├── AbstractComplexTopicActor.java  # Base for kline/depth
    │   │   │   ├── TradeActor.java                 # Handles trade subscriptions
    │   │   │   ├── TickerActor.java                # Handles ticker + tickers
    │   │   │   ├── KlineActor.java                 # Handles kline by interval
    │   │   │   ├── DepthActor.java                 # Handles depth by levels
    │   │   │   ├── DepthUpdateActor.java           # Handles depth updates
    │   │   │   └── message/                        # Actor messages
    │   │   │       ├── Subscribe.java              # Subscribe command
    │   │   │       ├── UnSubscribe.java            # Unsubscribe command
    │   │   │       ├── CloseChannel.java           # Close connection command
    │   │   │       └── Dump.java                   # Debug dump command
    │   │   │
    │   │   ├── cache/                               # 💾 Caching Layer
    │   │   │   ├── SymbolCache.java                # Symbol metadata cache
    │   │   │   └── mapper/
    │   │   │       └── SymbolMapper.java           # MyBatis mapper interface
    │   │   │
    │   │   ├── config/                              # ⚙️ Configuration
    │   │   │   ├── ActorConfig.java                # Akka ActorSystem + Spring integration
    │   │   │   ├── MicrometerConfig.java           # Prometheus metrics
    │   │   │   ├── MybatisConfig.java              # MyBatis setup
    │   │   │   └── SubscribeLimitConfig.java       # Subscription limits
    │   │   │
    │   │   ├── listener/                            # 📨 Kafka Consumers
    │   │   │   └── MessageListener.java            # Consumes market data from Kafka
    │   │   │
    │   │   ├── message/                             # 📬 Message Definitions
    │   │   │   ├── Topic.java                      # Topic enum (trade, ticker, etc.)
    │   │   │   ├── Event.java                      # Event interface
    │   │   │   ├── PushMessage.java                # Server → Client message wrapper
    │   │   │   ├── RequestMessage.java             # Client → Server message
    │   │   │   │
    │   │   │   ├── event/                          # Event types (for subscriptions)
    │   │   │   │   ├── TradeEvent.java
    │   │   │   │   ├── TickerEvent.java
    │   │   │   │   ├── TickersEvent.java
    │   │   │   │   ├── KlineEvent.java
    │   │   │   │   ├── DepthEvent.java
    │   │   │   │   └── DepthUpdateEvent.java
    │   │   │   │
    │   │   │   └── push/                           # Push message payloads
    │   │   │       ├── TradePush.java
    │   │   │       ├── TickerPush.java
    │   │   │       ├── KlinePush.java
    │   │   │       ├── DepthPush.java
    │   │   │       └── DepthUpdatePush.java
    │   │   │
    │   │   ├── model/                               # 📊 Data Models
    │   │   │   ├── Symbol.java                     # Trading pair metadata
    │   │   │   ├── Trade.java                      # Trade execution
    │   │   │   ├── Ticker.java                     # 24h ticker stats
    │   │   │   ├── Kline.java                      # OHLCV candlestick
    │   │   │   ├── Depth.java                      # Full order book
    │   │   │   └── DepthUpdate.java                # Order book delta
    │   │   │
    │   │   ├── netty/                               # 🌐 Netty WebSocket
    │   │   │   ├── Starter.java                    # Netty bootstrap & pipeline
    │   │   │   ├── SessionManager.java             # WebSocket session tracking
    │   │   │   ├── MessageSender.java              # Send messages to clients
    │   │   │   └── handler/
    │   │   │       ├── MessageHandler.java         # WebSocket frame handler
    │   │   │       └── HealthCheckHandler.java     # K8s health probes
    │   │   │
    │   │   ├── service/                             # 🔧 Business Services
    │   │   │   ├── PushService.java                # Push service interface
    │   │   │   ├── SubscribeService.java           # Subscribe service interface
    │   │   │   └── impl/
    │   │   │       ├── SubscribeServiceImpl.java   # Core subscription logic
    │   │   │       └── OperateHandlerImpl.java     # Operation handler (stub)
    │   │   │
    │   │   └── util/                                # 🛠️ Utilities
    │   │       └── SpringUtils.java                # Spring context accessor
    │   │
    │   └── resources/
    │       ├── application.yaml                     # Application configuration
    │       └── logback-spring.xml                   # Logging configuration
    │
    └── test/
        └── java/com/malinghan/marketpulse/
            └── MarketpulseApplicationTests.java     # Basic test class
```

## Component Responsibilities

### 🎯 Core Components

#### MarketPulseApplication
- Spring Boot application entry point
- Configures component scanning
- Initializes MyBatis mapper scanning

#### NettyServer
- Manages Netty WebSocket server lifecycle
- Implements ApplicationRunner for async startup
- Handles graceful shutdown on Spring context close

### 🎭 Actor System

#### SubscribeActor (Router)
- Routes subscribe/unsubscribe messages to topic actors
- Broadcasts market data to appropriate topic actors
- Manages actor lifecycle (create on demand)

#### Topic Actors
- **TradeActor**: Manages trade subscriptions (simple: symbolId → channels)
- **TickerActor**: Manages ticker subscriptions + aggregates tickers every 3s
- **KlineActor**: Manages kline subscriptions (complex: symbolId → interval → channels)
- **DepthActor**: Manages depth subscriptions (complex: symbolId → levels → channels)
- **DepthUpdateActor**: Manages depth update subscriptions (simple)

#### Abstract Base Classes
- **AbstractSimpleTopicActor**: For topics without sub-levels (trade, ticker, depth_update)
- **AbstractComplexTopicActor**: For topics with sub-levels (kline intervals, depth levels)

### 🌐 Netty Layer

#### Starter
- Configures Netty ServerBootstrap
- Sets up channel pipeline (HTTP → WebSocket → handlers)
- Manages EventLoopGroup lifecycle

#### SessionManager
- Tracks active WebSocket connections
- Provides session lookup by ChannelId
- Handles session timeout (1 day max)
- Cleans up subscriptions on disconnect

#### MessageSender
- Utility for sending messages to WebSocket clients
- Handles write buffer checks (backpressure)
- Logs slow writes (>1.5s)

#### MessageHandler
- Handles WebSocket frames (Text, Ping, Pong, Close)
- Parses client requests (subscribe/unsubscribe)
- Delegates to SubscribeService
- Handles idle timeout events

#### HealthCheckHandler
- Responds to K8s liveness/readiness probes
- Allows graceful degradation (toDie method)

### 📨 Kafka Integration

#### MessageListener
- Consumes from 5 Kafka topics
- Deserializes JSON to model objects
- Calls PushService to distribute data
- Handles errors (Exception vs Throwable)

### 💾 Caching

#### SymbolCache
- Loads symbol metadata from MySQL on startup
- Caches in local memory (ConcurrentHashMap)
- Provides fast lookup by symbol name or ID

#### SymbolMapper
- MyBatis mapper interface
- Queries symbol table

### 🔧 Services

#### SubscribeService
- Parses event strings (e.g., "trade@BTC_USDT")
- Validates subscriptions against limits
- Sends Subscribe/UnSubscribe messages to actors
- Handles connection cleanup

#### PushService
- Receives market data from Kafka
- Forwards to SubscribeActor for distribution

### ⚙️ Configuration

#### ActorConfig
- Creates Akka ActorSystem
- Integrates Spring dependency injection with Akka
- Provides SpringExtension for actor creation

#### SubscribeLimitConfig
- Configurable subscription limits per topic
- Available depth levels (5, 10, 20, 50)

#### MicrometerConfig
- Configures Prometheus metrics export
- Adds common tags (application name)

#### MybatisConfig
- Configures MyBatis mapper scanning
- Sets up camelCase mapping

## Data Flow Diagrams

### Subscribe Flow
```
Client                MessageHandler         SubscribeService       SubscribeActor        TopicActor
  |                         |                       |                     |                    |
  |--subscribe request----->|                       |                     |                    |
  |                         |--parse & validate---->|                     |                    |
  |                         |                       |--Subscribe msg----->|                    |
  |                         |                       |                     |--Subscribe msg---->|
  |                         |                       |                     |                    |--add to subscribers
  |                         |                       |                     |                    |
```

### Push Flow
```
Kafka                MessageListener         PushService           SubscribeActor        TopicActor          Client
  |                         |                       |                     |                    |               |
  |--market data----------->|                       |                     |                    |               |
  |                         |--deserialize--------->|                     |                    |               |
  |                         |                       |--push data--------->|                    |               |
  |                         |                       |                     |--forward---------->|               |
  |                         |                       |                     |                    |--serialize--->|
  |                         |                       |                     |                    |               |<--JSON
```

### Unsubscribe Flow
```
Client                MessageHandler         SubscribeService       SubscribeActor        TopicActor
  |                         |                       |                     |                    |
  |--unsubscribe request--->|                       |                     |                    |
  |                         |--parse--------------->|                     |                    |
  |                         |                       |--UnSubscribe msg--->|                    |
  |                         |                       |                     |--UnSubscribe msg-->|
  |                         |                       |                     |                    |--remove from subscribers
  |                         |                       |                     |                    |
```

## Key Design Patterns

### 1. Actor Model (Akka)
- **Purpose**: Thread-safe subscription management
- **Benefit**: No locks, no race conditions
- **Location**: actor/ package

### 2. Factory Pattern (Spring + Akka)
- **Purpose**: Create actors with Spring dependency injection
- **Implementation**: SpringExtension + SpringActorProducer
- **Location**: ActorConfig.java

### 3. Strategy Pattern
- **Purpose**: Different subscription strategies (simple vs complex)
- **Implementation**: AbstractSimpleTopicActor vs AbstractComplexTopicActor
- **Location**: actor/ package

### 4. Builder Pattern
- **Purpose**: Construct complex message objects
- **Implementation**: Lombok @Builder on all message classes
- **Location**: message/ package

### 5. Template Method Pattern
- **Purpose**: Common subscription logic with customizable push
- **Implementation**: Abstract base actors with template methods
- **Location**: AbstractSimpleTopicActor, AbstractComplexTopicActor

### 6. Observer Pattern
- **Purpose**: Clients subscribe to market data updates
- **Implementation**: WebSocket subscriptions + actor notifications
- **Location**: Entire system

## Configuration Files

### application.yaml
- Spring Boot configuration
- Database connection
- Redis connection
- Kafka connection
- Subscription limits
- Actuator endpoints

### logback-spring.xml
- Logging configuration
- Console and file appenders
- Log rotation (daily, 30 days retention)

### docker-compose.yml
- MySQL 8.0
- Redis 7
- Kafka + Zookeeper
- Prometheus
- Grafana

### prometheus.yml
- Scrape configuration for MarketPulse
- 15-second scrape interval

## Testing Files

### test-producer.py
- Generates realistic market data
- Sends to Kafka topics
- Configurable symbols and frequencies

### test-client.html
- Interactive WebSocket client
- Subscribe/unsubscribe buttons
- Real-time message display
- Statistics dashboard

## Documentation Files

### README.md
- Complete project documentation
- API reference
- Deployment guide
- Performance tuning

### QUICKSTART.md
- 5-minute setup guide
- Minimal steps to get running

### PROJECT_SUMMARY.md
- High-level overview
- Architecture diagrams
- Technology stack
- Key features

### TESTING.md
- Comprehensive testing guide
- Test scenarios
- Troubleshooting
- Load testing

### STRUCTURE.md
- This file
- Project structure
- Component responsibilities
- Design patterns

## Build Artifacts

### target/
- Compiled classes
- JAR file: marketpulse-1.0.0-SNAPSHOT.jar
- Maven dependencies

### logs/
- Application logs
- marketpulse.log (daily rotation)

## Dependencies Summary

### Core
- spring-boot-starter (2.7.18)
- spring-boot-starter-actuator

### WebSocket
- netty-all (4.1.100.Final)

### Concurrency
- akka-actor_2.13 (2.6.20)

### Messaging
- spring-kafka

### Cache
- spring-boot-starter-data-redis

### Database
- mybatis-spring-boot-starter (2.3.1)
- mysql-connector-java (8.0.33)

### Serialization
- gson (2.10.1)

### Monitoring
- micrometer-registry-prometheus

### Utilities
- lombok
- commons-lang3
- commons-collections4

## Port Usage

| Port | Service | Purpose |
|------|---------|---------|
| 8080 | Netty | WebSocket server |
| 8081 | Spring Boot | HTTP management (actuator) |
| 3306 | MySQL | Database |
| 6379 | Redis | Cache |
| 9092 | Kafka | Message broker |
| 2181 | Zookeeper | Kafka coordination |
| 9090 | Prometheus | Metrics collection |
| 3000 | Grafana | Metrics visualization |

## Environment Variables

### Application
- `JAVA_OPTS`: JVM options
- `SPRING_PROFILES_ACTIVE`: Active Spring profile

### Database
- `SPRING_DATASOURCE_URL`: JDBC URL
- `SPRING_DATASOURCE_USERNAME`: DB username
- `SPRING_DATASOURCE_PASSWORD`: DB password

### Redis
- `SPRING_REDIS_HOST`: Redis host
- `SPRING_REDIS_PORT`: Redis port

### Kafka
- `SPRING_KAFKA_BOOTSTRAP_SERVERS`: Kafka brokers

## Next Steps

1. **Read**: Start with QUICKSTART.md
2. **Build**: Run `mvn clean package`
3. **Test**: Follow TESTING.md
4. **Deploy**: Use docker-compose.yml or Dockerfile
5. **Monitor**: Check Prometheus metrics
6. **Customize**: Modify application.yaml for your needs

---

**Last Updated**: 2026-03-04
**Version**: 1.0.0-SNAPSHOT
