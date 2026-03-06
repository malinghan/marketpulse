package com.malinghan.marketpulse.actor;

import com.malinghan.marketpulse.actor.message.CloseChannel;
import com.malinghan.marketpulse.actor.message.Dump;
import com.malinghan.marketpulse.actor.message.Subscribe;
import com.malinghan.marketpulse.actor.message.UnSubscribe;
import com.malinghan.marketpulse.cache.SymbolCache;
import com.malinghan.marketpulse.message.PushMessage;
import com.malinghan.marketpulse.message.event.TickerEvent;
import com.malinghan.marketpulse.message.event.TickersEvent;
import com.malinghan.marketpulse.message.push.TickerPush;
import com.malinghan.marketpulse.model.Symbol;
import com.malinghan.marketpulse.model.Ticker;
import com.malinghan.marketpulse.netty.MessageSender;
import io.micrometer.core.instrument.Metrics;
import io.netty.channel.Channel;
import io.netty.channel.ChannelId;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import scala.concurrent.duration.Duration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class TickerActor extends AbstractSimpleTopicActor {

    private Map<Long, TickerPush> changedTickers;

    public TickerActor(SymbolCache symbolCache) {
        super(symbolCache);
        changedTickers = new HashMap<>();
    }

    @Override
    public void preStart() {
        super.preStart();
        getTimers().startTimerAtFixedRate("tickers", "tickers",
                Duration.create(3, TimeUnit.SECONDS),
                Duration.create(3, TimeUnit.SECONDS));
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(Dump.class, this::dump)
                .match(Subscribe.class, this::subscribe)
                .match(UnSubscribe.class, this::unSubscribe)
                .match(CloseChannel.class, this::removeChannel)
                .match(Ticker.class, this::pushTicker)
                .matchEquals("tickers", this::pushTickers)
                .build();
    }

    public void pushTicker(Ticker ticker) {
        try {
            if (MapUtils.isEmpty(this.subscribers)) return;

            Symbol symbol = symbolCache.getById(ticker.getSymbolId());
            if (symbol == null) return;

            TickerPush data = convert(ticker, symbol);
            changedTickers.put(symbol.getId(), data);

            Map<ChannelId, Channel> map = this.subscribers.get(ticker.getSymbolId());
            if (MapUtils.isEmpty(map)) return;

            PushMessage<TickerPush> push = PushMessage.<TickerPush>builder()
                    .topic(TickerEvent.TOPIC.name())
                    .event(TickerEvent.getEvent(symbol.getSymbol()))
                    .data(data)
                    .build();

            String message = GSON.toJson(push);
            map.values().parallelStream().forEach(channel -> {
                MessageSender.send(channel, message, "Ticker");
                Metrics.counter("push.msg.count", "type", "Ticker").increment();
            });
        } catch (Exception e) {
            log.error("pushTicker error: {}", ticker, e);
        }
    }

    public void pushTickers(String s) {
        if (MapUtils.isEmpty(this.subscribers)) return;
        Map<ChannelId, Channel> map = this.subscribers.get(-1L);
        if (MapUtils.isEmpty(map)) return;
        if (MapUtils.isEmpty(changedTickers)) return;

        PushMessage<Collection<TickerPush>> push = PushMessage.<Collection<TickerPush>>builder()
                .topic(TickersEvent.TOPIC.name())
                .event(TickersEvent.TOPIC.name())
                .data(changedTickers.values())
                .build();

        String message = GSON.toJson(push);
        map.values().parallelStream().forEach(channel -> {
            MessageSender.send(channel, message, "Tickers");
            Metrics.counter("push.msg.count", "type", "Tickers").increment();
        });
        this.changedTickers.clear();
    }

    private TickerPush convert(Ticker ticker, Symbol symbol) {
        return TickerPush.builder()
                .s(symbol.getSymbol())
                .t(ticker.getTime())
                .cv(formatPrice(ticker.getChangeValue(), symbol.getPricePrecision()))
                .cr(formatPrice(ticker.getChangeRate(), 4))
                .o(formatPrice(ticker.getOpen(), symbol.getPricePrecision()))
                .c(formatPrice(ticker.getClose(), symbol.getPricePrecision()))
                .h(formatPrice(ticker.getHigh(), symbol.getPricePrecision()))
                .l(formatPrice(ticker.getLow(), symbol.getPricePrecision()))
                .q(formatPrice(ticker.getQuantity(), symbol.getPricePrecision()))
                .v(formatPrice(ticker.getQuoteQty(), symbol.getPricePrecision()))
                .build();
    }

    private String formatPrice(BigDecimal value, int precision) {
        if (value == null) return "0";
        return value.setScale(precision, RoundingMode.DOWN).toPlainString();
    }
}
