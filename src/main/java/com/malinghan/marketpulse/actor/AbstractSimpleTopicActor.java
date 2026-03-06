package com.malinghan.marketpulse.actor;

import akka.actor.AbstractActorWithTimers;
import com.google.gson.Gson;
import com.malinghan.marketpulse.actor.message.CloseChannel;
import com.malinghan.marketpulse.actor.message.Dump;
import com.malinghan.marketpulse.actor.message.Subscribe;
import com.malinghan.marketpulse.actor.message.UnSubscribe;
import com.malinghan.marketpulse.cache.SymbolCache;
import io.netty.channel.Channel;
import io.netty.channel.ChannelId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Base actor for simple topics (trade, ticker, depth_update).
 * Maintains: symbolId -> [channelId -> channel]
 */
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractSimpleTopicActor extends AbstractActorWithTimers {

    /** symbolId -> [channelId -> channel]. symbolId=-1 means "all" (tickers) */
    protected Map<Long, Map<ChannelId, Channel>> subscribers;
    protected final Gson GSON = new Gson();
    protected final SymbolCache symbolCache;

    @Override
    public void preStart() {
        this.subscribers = new HashMap<>();
    }

    public void subscribe(Subscribe msg) {
        try {
            Long symbolId = msg.getSymbolId();
            if (symbolId != null) {
                this.subscribers
                        .computeIfAbsent(symbolId, k -> new HashMap<>())
                        .put(msg.getChannel().id(), msg.getChannel());
            }
        } catch (Exception e) {
            log.error("subscribe error: {}", msg, e);
        }
    }

    public void unSubscribe(UnSubscribe msg) {
        try {
            Long symbolId = msg.getSymbolId();
            if (symbolId == null) return;
            Map<ChannelId, Channel> map = this.subscribers.get(symbolId);
            if (map != null) {
                map.remove(msg.getChannel().id());
                if (map.isEmpty()) {
                    this.subscribers.remove(symbolId);
                }
            }
        } catch (Exception e) {
            log.error("unSubscribe error: {}", msg, e);
        }
    }

    public void removeChannel(CloseChannel msg) {
        try {
            ChannelId channelId = msg.getChannelId();
            this.subscribers.entrySet().stream()
                    .peek(entry -> entry.getValue().remove(channelId))
                    .filter(entry -> entry.getValue().isEmpty())
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList())
                    .forEach(key -> this.subscribers.remove(key));
        } catch (Exception e) {
            log.error("removeChannel error: {}", msg, e);
        }
    }

    protected void dump(Dump msg) {
        log.info("Dump {}, subscribers={}", self().path().name(), this.subscribers);
    }
}
