package com.malinghan.marketpulse.actor;

import com.malinghan.marketpulse.actor.message.CloseChannel;
import com.malinghan.marketpulse.actor.message.Dump;
import com.malinghan.marketpulse.actor.message.Subscribe;
import com.malinghan.marketpulse.actor.message.UnSubscribe;
import com.malinghan.marketpulse.cache.SymbolCache;
import com.malinghan.marketpulse.message.PushMessage;
import com.malinghan.marketpulse.message.event.TradeEvent;
import com.malinghan.marketpulse.message.push.TradePush;
import com.malinghan.marketpulse.model.Symbol;
import com.malinghan.marketpulse.model.Trade;
import com.malinghan.marketpulse.netty.MessageSender;
import io.micrometer.core.instrument.Metrics;
import io.netty.channel.Channel;
import io.netty.channel.ChannelId;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Slf4j
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class TradeActor extends AbstractSimpleTopicActor {

    public TradeActor(SymbolCache symbolCache) {
        super(symbolCache);
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(Dump.class, this::dump)
                .match(Subscribe.class, this::subscribe)
                .match(UnSubscribe.class, this::unSubscribe)
                .match(CloseChannel.class, this::removeChannel)
                .match(Trade.class, this::pushTrade)
                .build();
    }

    public void pushTrade(Trade trade) {
        try {
            if (MapUtils.isEmpty(this.subscribers)) return;
            Map<ChannelId, Channel> map = this.subscribers.get(trade.getSymbolId());
            if (MapUtils.isEmpty(map)) return;

            Symbol symbol = symbolCache.getById(trade.getSymbolId());
            if (symbol == null) return;

            TradePush data = TradePush.builder()
                    .i(trade.getId().toString())
                    .s(symbol.getSymbol())
                    .t(trade.getTime())
                    .p(formatPrice(trade.getPrice(), symbol.getPricePrecision()))
                    .q(formatPrice(trade.getAmount(), symbol.getQuantityPrecision()))
                    .b(trade.getSide() == 1)
                    .build();

            PushMessage<TradePush> push = PushMessage.<TradePush>builder()
                    .topic(TradeEvent.TOPIC.name())
                    .event(TradeEvent.getEvent(symbol.getSymbol()))
                    .data(data)
                    .build();

            String message = GSON.toJson(push);
            map.values().parallelStream().forEach(channel -> {
                MessageSender.send(channel, message, "Trade");
                Metrics.counter("push.msg.count", "type", "Trade").increment();
            });
        } catch (Exception e) {
            log.error("pushTrade error: {}", trade, e);
        }
    }

    private String formatPrice(BigDecimal value, int precision) {
        if (value == null) return "0";
        return value.setScale(precision, RoundingMode.DOWN).toPlainString();
    }
}
