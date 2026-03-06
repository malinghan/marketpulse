package com.malinghan.marketpulse.actor;

import akka.actor.AbstractActorWithTimers;
import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import com.malinghan.marketpulse.actor.message.CloseChannel;
import com.malinghan.marketpulse.actor.message.Dump;
import com.malinghan.marketpulse.actor.message.Subscribe;
import com.malinghan.marketpulse.actor.message.UnSubscribe;
import com.malinghan.marketpulse.config.ActorConfig;
import com.malinghan.marketpulse.message.Topic;
import com.malinghan.marketpulse.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class SubscribeActor extends AbstractActorWithTimers {

    @Autowired
    private ActorSystem actorSystem;

    private static final AtomicInteger ACTOR_SEQ = new AtomicInteger(0);

    private Map<Topic, ActorRef> actors;

    @Override
    public void preStart() {
        actors = new HashMap<>();
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(Subscribe.class, this::subscribe)
                .match(UnSubscribe.class, this::unSubscribe)
                .match(CloseChannel.class, this::closeChannel)
                .match(Dump.class, this::dump)
                .match(Trade.class, this::pushTrade)
                .match(Ticker.class, this::pushTicker)
                .match(Kline.class, this::pushKline)
                .match(Depth.class, this::pushDepth)
                .match(DepthUpdate.class, this::pushDepthUpdate)
                .build();
    }

    private ActorRef getOrCreate(Topic topic, String beanName) {
        return actors.computeIfAbsent(topic, t -> {
            int seq = ACTOR_SEQ.incrementAndGet();
            return actorSystem.actorOf(
                    ActorConfig.SpringExtensionId.PROVIDER.get(actorSystem).props(beanName),
                    beanName + "-" + seq);
        });
    }

    public void subscribe(Subscribe msg) {
        try {
            Topic topic = msg.getTopic();
            if (topic == Topic.tickers) topic = Topic.ticker;
            switch (topic) {
                case trade:        getOrCreate(Topic.trade, "tradeActor").tell(msg, self()); break;
                case kline:        getOrCreate(Topic.kline, "klineActor").tell(msg, self()); break;
                case ticker:       getOrCreate(Topic.ticker, "tickerActor").tell(msg, self()); break;
                case depth:        getOrCreate(Topic.depth, "depthActor").tell(msg, self()); break;
                case depth_update: getOrCreate(Topic.depth_update, "depthUpdateActor").tell(msg, self()); break;
                default: break;
            }
        } catch (Exception e) {
            log.error("subscribe error", e);
        }
    }

    public void unSubscribe(UnSubscribe msg) {
        Topic topic = msg.getTopic();
        if (topic == Topic.tickers) topic = Topic.ticker;
        ActorRef ref = actors.get(topic);
        if (ref != null) ref.tell(msg, self());
    }

    public void closeChannel(CloseChannel msg) {
        actors.values().forEach(ref -> ref.tell(msg, self()));
    }

    public void dump(Dump msg) {
        log.info("dump actors={}", actors);
        actors.values().forEach(ref -> ref.tell(msg, self()));
    }

    public void pushTrade(Trade trade) {
        ActorRef ref = actors.get(Topic.trade);
        if (ref != null) ref.tell(trade, self());
    }

    public void pushTicker(Ticker ticker) {
        ActorRef ref = actors.get(Topic.ticker);
        if (ref != null) ref.tell(ticker, self());
    }

    public void pushKline(Kline kline) {
        ActorRef ref = actors.get(Topic.kline);
        if (ref != null) ref.tell(kline, self());
    }

    public void pushDepth(Depth depth) {
        ActorRef ref = actors.get(Topic.depth);
        if (ref != null) ref.tell(depth, self());
    }

    public void pushDepthUpdate(DepthUpdate depthUpdate) {
        ActorRef ref = actors.get(Topic.depth_update);
        if (ref != null) ref.tell(depthUpdate, self());
    }
}
