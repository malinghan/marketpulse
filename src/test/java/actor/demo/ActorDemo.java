package actor.demo;

import akka.actor.AbstractActor;
import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import akka.actor.Props;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Minimal runnable demo for the actor subscription model.
 *
 * Run:
 *   ./gradlew testClasses
 *   java -cp "build/classes/java/test:build/classes/java/main:$(./gradlew -q dependencies --configuration testRuntimeClasspath | tail -n +1 >/dev/null 2>&1)" com.malinghan.marketpulse.demo.ActorDemo
 */
public class ActorDemo {

    public static void main(String[] args) throws Exception {
        ActorSystem system = ActorSystem.create("actor-demo-system");

        ActorRef subscribeActor = system.actorOf(SubscribeActor.props(), "subscribeActor");

        subscribeActor.tell(new Subscribe("client-A", "trade", "BTC_USDT", null), ActorRef.noSender());
        subscribeActor.tell(new Subscribe("client-B", "kline", "BTC_USDT", "1m"), ActorRef.noSender());
        subscribeActor.tell(new Subscribe("client-C", "kline", "BTC_USDT", "5m"), ActorRef.noSender());

        subscribeActor.tell(new Trade("BTC_USDT", 101234.56), ActorRef.noSender());
        subscribeActor.tell(new Kline("BTC_USDT", "1m", 101200.0, 101260.0), ActorRef.noSender());
        subscribeActor.tell(new Kline("BTC_USDT", "5m", 101000.0, 101260.0), ActorRef.noSender());

        subscribeActor.tell(new UnSubscribe("client-C", "kline", "BTC_USDT", "5m"), ActorRef.noSender());
        subscribeActor.tell(new Kline("BTC_USDT", "5m", 101010.0, 101300.0), ActorRef.noSender());

        Thread.sleep(600);
        system.terminate();
    }

    static final class Subscribe {
        final String clientId;
        final String topic;
        final String symbol;
        final String level;

        Subscribe(String clientId, String topic, String symbol, String level) {
            this.clientId = clientId;
            this.topic = topic;
            this.symbol = symbol;
            this.level = level;
        }
    }

    static final class UnSubscribe {
        final String clientId;
        final String topic;
        final String symbol;
        final String level;

        UnSubscribe(String clientId, String topic, String symbol, String level) {
            this.clientId = clientId;
            this.topic = topic;
            this.symbol = symbol;
            this.level = level;
        }
    }

    static final class Trade {
        final String symbol;
        final double price;

        Trade(String symbol, double price) {
            this.symbol = symbol;
            this.price = price;
        }
    }

    static final class Kline {
        final String symbol;
        final String interval;
        final double open;
        final double close;

        Kline(String symbol, String interval, double open, double close) {
            this.symbol = symbol;
            this.interval = interval;
            this.open = open;
            this.close = close;
        }
    }

    static final class SubscribeActor extends AbstractActor {
        private ActorRef tradeActor;
        private ActorRef klineActor;

        static Props props() {
            return Props.create(SubscribeActor.class);
        }

        @Override
        public void preStart() {
            tradeActor = getContext().actorOf(SimpleTopicActor.props("trade"), "tradeActor");
            klineActor = getContext().actorOf(ComplexTopicActor.props("kline"), "klineActor");
        }

        @Override
        public Receive createReceive() {
            return receiveBuilder()
                    .match(Subscribe.class, this::onSubscribe)
                    .match(UnSubscribe.class, this::onUnSubscribe)
                    .match(Trade.class, t -> tradeActor.forward(t, getContext()))
                    .match(Kline.class, k -> klineActor.forward(k, getContext()))
                    .build();
        }

        private void onSubscribe(Subscribe msg) {
            if ("trade".equals(msg.topic)) {
                tradeActor.tell(msg, self());
                return;
            }
            if ("kline".equals(msg.topic)) {
                klineActor.tell(msg, self());
            }
        }

        private void onUnSubscribe(UnSubscribe msg) {
            if ("trade".equals(msg.topic)) {
                tradeActor.tell(msg, self());
                return;
            }
            if ("kline".equals(msg.topic)) {
                klineActor.tell(msg, self());
            }
        }
    }

    static final class SimpleTopicActor extends AbstractActor {
        private final String topic;
        private final Map<String, Set<String>> subscribers = new HashMap<>();

        SimpleTopicActor(String topic) {
            this.topic = topic;
        }

        static Props props(String topic) {
            return Props.create(SimpleTopicActor.class, topic);
        }

        @Override
        public Receive createReceive() {
            return receiveBuilder()
                    .match(Subscribe.class, this::onSubscribe)
                    .match(UnSubscribe.class, this::onUnSubscribe)
                    .match(Trade.class, this::onTrade)
                    .build();
        }

        private void onSubscribe(Subscribe msg) {
            subscribers.computeIfAbsent(msg.symbol, ignore -> new HashSet<>()).add(msg.clientId);
            System.out.printf("[%s] + %s -> %s%n", topic, msg.clientId, msg.symbol);
        }

        private void onUnSubscribe(UnSubscribe msg) {
            Set<String> clients = subscribers.get(msg.symbol);
            if (clients == null) {
                return;
            }
            clients.remove(msg.clientId);
            if (clients.isEmpty()) {
                subscribers.remove(msg.symbol);
            }
            System.out.printf("[%s] - %s -> %s%n", topic, msg.clientId, msg.symbol);
        }

        private void onTrade(Trade msg) {
            Set<String> clients = subscribers.get(msg.symbol);
            if (clients == null || clients.isEmpty()) {
                return;
            }
            for (String clientId : clients) {
                System.out.printf("PUSH trade -> client=%s symbol=%s price=%.2f%n", clientId, msg.symbol, msg.price);
            }
        }
    }

    static final class ComplexTopicActor extends AbstractActor {
        private final String topic;
        private final Map<String, Map<String, Set<String>>> subscribers = new HashMap<>();

        ComplexTopicActor(String topic) {
            this.topic = topic;
        }

        static Props props(String topic) {
            return Props.create(ComplexTopicActor.class, topic);
        }

        @Override
        public Receive createReceive() {
            return receiveBuilder()
                    .match(Subscribe.class, this::onSubscribe)
                    .match(UnSubscribe.class, this::onUnSubscribe)
                    .match(Kline.class, this::onKline)
                    .build();
        }

        private void onSubscribe(Subscribe msg) {
            subscribers
                    .computeIfAbsent(msg.symbol, ignore -> new HashMap<>())
                    .computeIfAbsent(msg.level, ignore -> new HashSet<>())
                    .add(msg.clientId);
            System.out.printf("[%s] + %s -> %s@%s%n", topic, msg.clientId, msg.symbol, msg.level);
        }

        private void onUnSubscribe(UnSubscribe msg) {
            Map<String, Set<String>> byLevel = subscribers.get(msg.symbol);
            if (byLevel == null) {
                return;
            }

            Set<String> clients = byLevel.get(msg.level);
            if (clients == null) {
                return;
            }

            clients.remove(msg.clientId);
            if (clients.isEmpty()) {
                byLevel.remove(msg.level);
            }
            if (byLevel.isEmpty()) {
                subscribers.remove(msg.symbol);
            }
            System.out.printf("[%s] - %s -> %s@%s%n", topic, msg.clientId, msg.symbol, msg.level);
        }

        private void onKline(Kline msg) {
            Map<String, Set<String>> byLevel = subscribers.get(msg.symbol);
            if (byLevel == null) {
                return;
            }

            Set<String> clients = byLevel.get(msg.interval);
            if (clients == null || clients.isEmpty()) {
                return;
            }

            for (String clientId : clients) {
                System.out.printf(
                        "PUSH kline -> client=%s symbol=%s interval=%s open=%.2f close=%.2f%n",
                        clientId,
                        msg.symbol,
                        msg.interval,
                        msg.open,
                        msg.close
                );
            }
        }
    }
}
