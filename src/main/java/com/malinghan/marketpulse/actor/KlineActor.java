package com.malinghan.marketpulse.actor;

import com.malinghan.marketpulse.actor.message.CloseChannel;
import com.malinghan.marketpulse.actor.message.Dump;
import com.malinghan.marketpulse.actor.message.Subscribe;
import com.malinghan.marketpulse.actor.message.UnSubscribe;
import com.malinghan.marketpulse.cache.SymbolCache;
import com.malinghan.marketpulse.message.PushMessage;
import com.malinghan.marketpulse.message.event.KlineEvent;
import com.malinghan.marketpulse.message.push.KlinePush;
import com.malinghan.marketpulse.model.Kline;
import com.malinghan.marketpulse.model.Symbol;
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
public class KlineActor extends AbstractComplexTopicActor {

    public KlineActor(SymbolCache symbolCache) {
        super(symbolCache);
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(Dump.class, this::dump)
                .match(Subscribe.class, this::subscribe)
                .match(UnSubscribe.class, this::unSubscribe)
                .match(CloseChannel.class, this::removeChannel)
                .match(Kline.class, this::pushKline)
                .build();
    }

    public void pushKline(Kline kline) {
        try {
            if (MapUtils.isEmpty(this.subscribers)) return;

            Symbol symbol = symbolCache.getById(kline.getSymbolId());
            if (symbol == null) return;

            Map<String, Map<ChannelId, Channel>> map = this.subscribers.get(kline.getSymbolId());
            if (MapUtils.isEmpty(map)) return;

            Map<ChannelId, Channel> channels = map.get(kline.getInterval());
            if (MapUtils.isEmpty(channels)) return;

            KlinePush data = KlinePush.builder()
                    .s(symbol.getSymbol())
                    .i(kline.getInterval())
                    .t(kline.getTime())
                    .o(formatPrice(kline.getOpen(), symbol.getPricePrecision()))
                    .c(formatPrice(kline.getClose(), symbol.getPricePrecision()))
                    .h(formatPrice(kline.getHigh(), symbol.getPricePrecision()))
                    .l(formatPrice(kline.getLow(), symbol.getPricePrecision()))
                    .q(formatPrice(kline.getQuantity(), symbol.getPricePrecision()))
                    .v(formatPrice(kline.getQuoteQty(), symbol.getPricePrecision()))
                    .build();

            PushMessage<KlinePush> push = PushMessage.<KlinePush>builder()
                    .topic(KlineEvent.TOPIC.name())
                    .event(KlineEvent.getEvent(symbol.getSymbol(), kline.getInterval()))
                    .data(data)
                    .build();

            String message = GSON.toJson(push);
            channels.values().parallelStream().forEach(channel -> {
                MessageSender.send(channel, message, "Kline");
                Metrics.counter("push.msg.count", "type", "Kline").increment();
            });
        } catch (Exception e) {
            log.error("pushKline error: {}", kline, e);
        }
    }

    private String formatPrice(BigDecimal value, int precision) {
        if (value == null) return "0";
        return value.setScale(precision, RoundingMode.DOWN).toPlainString();
    }
}
