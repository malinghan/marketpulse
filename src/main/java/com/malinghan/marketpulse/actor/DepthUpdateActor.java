package com.malinghan.marketpulse.actor;

import com.malinghan.marketpulse.actor.message.CloseChannel;
import com.malinghan.marketpulse.actor.message.Dump;
import com.malinghan.marketpulse.actor.message.Subscribe;
import com.malinghan.marketpulse.actor.message.UnSubscribe;
import com.malinghan.marketpulse.cache.SymbolCache;
import com.malinghan.marketpulse.message.PushMessage;
import com.malinghan.marketpulse.message.event.DepthUpdateEvent;
import com.malinghan.marketpulse.message.push.DepthUpdatePush;
import com.malinghan.marketpulse.model.DepthUpdate;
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

import java.util.Map;

@Slf4j
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class DepthUpdateActor extends AbstractSimpleTopicActor {

    public DepthUpdateActor(SymbolCache symbolCache) {
        super(symbolCache);
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(Dump.class, this::dump)
                .match(Subscribe.class, this::subscribe)
                .match(UnSubscribe.class, this::unSubscribe)
                .match(CloseChannel.class, this::removeChannel)
                .match(DepthUpdate.class, this::pushDepthUpdate)
                .build();
    }

    public void pushDepthUpdate(DepthUpdate depthUpdate) {
        try {
            if (MapUtils.isEmpty(this.subscribers)) return;

            Map<ChannelId, Channel> map = this.subscribers.get(depthUpdate.getSymbolId());
            if (MapUtils.isEmpty(map)) return;

            Symbol symbol = symbolCache.getById(depthUpdate.getSymbolId());
            if (symbol == null) return;

            DepthUpdatePush data = DepthUpdatePush.builder()
                    .s(symbol.getSymbol())
                    .fi(depthUpdate.getFirstUpdateId())
                    .i(depthUpdate.getLastUpdateId())
                    .a(depthUpdate.getAsks())
                    .b(depthUpdate.getBids())
                    .build();

            PushMessage<DepthUpdatePush> push = PushMessage.<DepthUpdatePush>builder()
                    .topic(DepthUpdateEvent.TOPIC.name())
                    .event(DepthUpdateEvent.getEvent(symbol.getSymbol()))
                    .data(data)
                    .build();

            String message = GSON.toJson(push);
            map.values().parallelStream().forEach(channel -> {
                MessageSender.send(channel, message, "DepthUpdate");
                Metrics.counter("push.msg.count", "type", "DepthUpdate").increment();
            });
        } catch (Exception e) {
            log.error("pushDepthUpdate error: {}", depthUpdate, e);
        }
    }
}
