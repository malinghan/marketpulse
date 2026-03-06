package com.malinghan.marketpulse.service.impl;

import akka.actor.ActorRef;
import akka.actor.ActorSystem;
import com.malinghan.marketpulse.actor.message.CloseChannel;
import com.malinghan.marketpulse.actor.message.Subscribe;
import com.malinghan.marketpulse.actor.message.UnSubscribe;
import com.malinghan.marketpulse.cache.SymbolCache;
import com.malinghan.marketpulse.config.ActorConfig;
import com.malinghan.marketpulse.config.SubscribeLimitConfig;
import com.malinghan.marketpulse.message.Event;
import com.malinghan.marketpulse.message.Topic;
import com.malinghan.marketpulse.message.event.*;
import com.malinghan.marketpulse.model.*;
import com.malinghan.marketpulse.netty.SessionManager;
import com.malinghan.marketpulse.service.PushService;
import com.malinghan.marketpulse.service.SubscribeService;
import io.micrometer.core.instrument.Metrics;
import io.netty.channel.Channel;
import io.netty.channel.ChannelId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import javax.annotation.PostConstruct;
import java.util.*;

@Slf4j
@Service
public class SubscribeServiceImpl implements SubscribeService, PushService {

    private final SymbolCache symbolCache;
    private final SubscribeLimitConfig subscribeLimitConfig;

    @Autowired
    private ActorSystem actorSystem;

    private ActorRef subscribeActor;

    public SubscribeServiceImpl(SymbolCache symbolCache, SubscribeLimitConfig subscribeLimitConfig) {
        this.symbolCache = symbolCache;
        this.subscribeLimitConfig = subscribeLimitConfig;
    }

    @PostConstruct
    public void init() {
        subscribeActor = actorSystem.actorOf(
                ActorConfig.SpringExtensionId.PROVIDER.get(actorSystem).props("subscribeActor"),
                "subscribeActor");
    }

    @Override
    public void subscribe(ChannelId channelId, List<String> events) {
        Assert.isTrue(events != null && !events.isEmpty(), "events empty");
        for (String param : events) {
            doSubscribe(channelId, param);
        }
    }

    @Override
    public void unsubscribe(ChannelId channelId, List<String> events) {
        for (String event : events) {
            doUnsubscribe(channelId, event);
        }
    }

    @Override
    public void unsubscribe(ChannelId channelId) {
        CloseChannel closeChannel = new CloseChannel();
        closeChannel.setChannelId(channelId);
        this.subscribeActor.tell(closeChannel, null);
    }

    @Override
    public void dump() {
        this.subscribeActor.tell(new com.malinghan.marketpulse.actor.message.Dump(), null);
    }

    private void doSubscribe(ChannelId channelId, String eventStr) {
        Event event = convert(eventStr);
        if (Objects.isNull(event)) {
            log.debug("event parse fail: channelId={}, eventStr={}", channelId, eventStr);
            return;
        }

        Topic topic = Topic.valueOf(event.getTopic());
        Channel channel = SessionManager.get(channelId);
        if (channel == null) {
            log.warn("channel not found: channelId={}", channelId);
            return;
        }

        switch (topic) {
            case trade:
                subscribeActor.tell(Subscribe.builder()
                        .symbolId(((TradeEvent) event).getSymbolId())
                        .topic(Topic.trade)
                        .channel(channel)
                        .build(), null);
                break;
            case kline:
                subscribeActor.tell(Subscribe.builder()
                        .symbolId(((KlineEvent) event).getSymbolId())
                        .topic(Topic.kline)
                        .level(((KlineEvent) event).getInterval().getOpen())
                        .channel(channel)
                        .build(), null);
                break;
            case ticker:
                subscribeActor.tell(Subscribe.builder()
                        .symbolId(((TickerEvent) event).getSymbolId())
                        .topic(Topic.ticker)
                        .channel(channel)
                        .build(), null);
                break;
            case tickers:
                subscribeActor.tell(Subscribe.builder()
                        .symbolId(-1L)
                        .topic(Topic.tickers)
                        .channel(channel)
                        .build(), null);
                break;
            case depth:
                subscribeActor.tell(Subscribe.builder()
                        .symbolId(((DepthEvent) event).getSymbolId())
                        .topic(Topic.depth)
                        .level(((DepthEvent) event).getLevels().toString())
                        .channel(channel)
                        .build(), null);
                break;
            case depth_update:
                subscribeActor.tell(Subscribe.builder()
                        .symbolId(((DepthUpdateEvent) event).getSymbolId())
                        .topic(Topic.depth_update)
                        .channel(channel)
                        .build(), null);
                break;
            default:
                break;
        }

        Metrics.counter("ws.subscribe", "topic", topic.name(), "symbol", eventStr).increment();
    }

    private void doUnsubscribe(ChannelId channelId, String eventStr) {
        Event event = convert(eventStr);
        if (Objects.isNull(event)) return;

        Topic topic = Topic.valueOf(event.getTopic());
        Channel channel = SessionManager.get(channelId);
        if (channel == null) return;

        switch (topic) {
            case trade:
                subscribeActor.tell(UnSubscribe.builder()
                        .symbolId(((TradeEvent) event).getSymbolId())
                        .topic(Topic.trade)
                        .channel(channel)
                        .build(), null);
                break;
            case kline:
                subscribeActor.tell(UnSubscribe.builder()
                        .symbolId(((KlineEvent) event).getSymbolId())
                        .topic(Topic.kline)
                        .level(((KlineEvent) event).getInterval().getOpen())
                        .channel(channel)
                        .build(), null);
                break;
            case ticker:
                subscribeActor.tell(UnSubscribe.builder()
                        .symbolId(((TickerEvent) event).getSymbolId())
                        .topic(Topic.ticker)
                        .channel(channel)
                        .build(), null);
                break;
            case tickers:
                subscribeActor.tell(UnSubscribe.builder()
                        .symbolId(-1L)
                        .topic(Topic.tickers)
                        .channel(channel)
                        .build(), null);
                break;
            case depth:
                subscribeActor.tell(UnSubscribe.builder()
                        .symbolId(((DepthEvent) event).getSymbolId())
                        .topic(Topic.depth)
                        .level(((DepthEvent) event).getLevels().toString())
                        .channel(channel)
                        .build(), null);
                break;
            case depth_update:
                subscribeActor.tell(UnSubscribe.builder()
                        .symbolId(((DepthUpdateEvent) event).getSymbolId())
                        .topic(Topic.depth_update)
                        .channel(channel)
                        .build(), null);
                break;
            default:
                break;
        }
    }

    /**
     * Parse event string like "ticker@BTC_USDT" or "kline@BTC_USDT,1m" into an Event object.
     */
    private Event convert(String eventStr) {
        if (eventStr == null || eventStr.isEmpty()) return null;
        String[] topicArgs = eventStr.split("@");

        Topic topic;
        try {
            topic = Topic.valueOf(topicArgs[0]);
        } catch (IllegalArgumentException e) {
            log.warn("unknown topic: {}", topicArgs[0]);
            return null;
        }

        List<String> args = topicArgs.length > 1
                ? Arrays.asList(topicArgs[1].split(","))
                : Collections.emptyList();

        // trade@BTC_USDT
        if (Topic.trade == topic) {
            if (args.size() != 1) return null;
            Symbol symbol = symbolCache.getBySymbol(args.get(0));
            if (symbol == null) return null;
            return TradeEvent.builder().symbol(symbol.getSymbol()).symbolId(symbol.getId()).build();
        }

        // kline@BTC_USDT,1m
        if (Topic.kline == topic) {
            if (args.size() != 2) return null;
            Symbol symbol = symbolCache.getBySymbol(args.get(0));
            if (symbol == null) return null;
            KlineInterval interval = KlineInterval.getByOpen(args.get(1));
            if (interval == null) return null;
            return KlineEvent.builder().symbol(symbol.getSymbol()).symbolId(symbol.getId()).interval(interval).build();
        }

        // depth@BTC_USDT,20
        if (Topic.depth == topic) {
            if (args.size() != 2) return null;
            Symbol symbol = symbolCache.getBySymbol(args.get(0));
            if (symbol == null) return null;
            Integer levels;
            try {
                levels = Integer.parseInt(args.get(1));
            } catch (NumberFormatException e) {
                return null;
            }
            if (!subscribeLimitConfig.getDepthSubAvailableLevels().contains(levels)) return null;
            return DepthEvent.builder().symbol(symbol.getSymbol()).symbolId(symbol.getId()).levels(levels).build();
        }

        // depth_update@BTC_USDT
        if (Topic.depth_update == topic) {
            if (args.size() != 1) return null;
            Symbol symbol = symbolCache.getBySymbol(args.get(0));
            if (symbol == null) return null;
            return DepthUpdateEvent.builder().symbol(symbol.getSymbol()).symbolId(symbol.getId()).build();
        }

        // ticker@BTC_USDT
        if (Topic.ticker == topic) {
            if (args.size() != 1) return null;
            Symbol symbol = symbolCache.getBySymbol(args.get(0));
            if (symbol == null) return null;
            return TickerEvent.builder().symbol(symbol.getSymbol()).symbolId(symbol.getId()).build();
        }

        // tickers
        if (Topic.tickers == topic) {
            return TickersEvent.builder().build();
        }

        return null;
    }

    // --- PushService ---

    @Override
    public void pushTrade(Trade trade) {
        this.subscribeActor.tell(trade, null);
    }

    @Override
    public void pushTicker(Ticker ticker) {
        this.subscribeActor.tell(ticker, null);
    }

    @Override
    public void pushKline(Kline kline) {
        this.subscribeActor.tell(kline, null);
    }

    @Override
    public void pushDepth(Depth depth) {
        this.subscribeActor.tell(depth, null);
    }

    @Override
    public void pushDepthUpdate(DepthUpdate depthUpdate) {
        this.subscribeActor.tell(depthUpdate, null);
    }
}
