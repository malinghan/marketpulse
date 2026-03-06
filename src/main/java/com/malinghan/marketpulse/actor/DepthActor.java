package com.malinghan.marketpulse.actor;

import com.malinghan.marketpulse.actor.message.CloseChannel;
import com.malinghan.marketpulse.actor.message.Dump;
import com.malinghan.marketpulse.actor.message.Subscribe;
import com.malinghan.marketpulse.actor.message.UnSubscribe;
import com.malinghan.marketpulse.cache.SymbolCache;
import com.malinghan.marketpulse.message.PushMessage;
import com.malinghan.marketpulse.message.event.DepthEvent;
import com.malinghan.marketpulse.message.push.DepthPush;
import com.malinghan.marketpulse.model.Depth;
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

import java.util.*;

@Slf4j
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class DepthActor extends AbstractComplexTopicActor {

    public DepthActor(SymbolCache symbolCache) {
        super(symbolCache);
    }

    @Override
    public Receive createReceive() {
        return receiveBuilder()
                .match(Dump.class, this::dump)
                .match(Subscribe.class, this::subscribe)
                .match(UnSubscribe.class, this::unSubscribe)
                .match(CloseChannel.class, this::removeChannel)
                .match(Depth.class, this::pushDepth)
                .build();
    }

    public void pushDepth(Depth depth) {
        try {
            if (MapUtils.isEmpty(this.subscribers)) return;

            Symbol symbol = symbolCache.getById(depth.getSymbolId());
            if (symbol == null) return;

            Map<String, Map<ChannelId, Channel>> map = this.subscribers.get(depth.getSymbolId());
            if (MapUtils.isEmpty(map)) return;

            map.keySet().forEach(level -> {
                Map<ChannelId, Channel> channels = map.get(level);
                if (MapUtils.isEmpty(channels)) return;

                List<List<String>> asks = subDepth(depth.getAsks(), Integer.valueOf(level));
                List<List<String>> bids = subDepth(depth.getBids(), Integer.valueOf(level));

                DepthPush data = DepthPush.builder()
                        .s(symbol.getSymbol())
                        .t(depth.getUpdateId())
                        .a(asks)
                        .b(bids)
                        .build();

                PushMessage<DepthPush> push = PushMessage.<DepthPush>builder()
                        .topic(DepthEvent.TOPIC.name())
                        .event(DepthEvent.getEvent(symbol.getSymbol(), Integer.valueOf(level)))
                        .data(data)
                        .build();

                String message = GSON.toJson(push);
                channels.values().parallelStream().forEach(channel -> {
                    MessageSender.send(channel, message, "Depth");
                    Metrics.counter("push.msg.count", "type", "Depth").increment();
                });
            });
        } catch (Exception e) {
            log.error("pushDepth error: {}", depth, e);
        }
    }

    private List<List<String>> subDepth(List<List<String>> depth, int level) {
        if (Objects.isNull(depth)) return Collections.emptyList();
        List<List<String>> result = new ArrayList<>();
        for (int i = 0; i < depth.size() && i < level; i++) {
            result.add(depth.get(i));
        }
        return result;
    }
}
