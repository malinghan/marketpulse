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
import org.apache.commons.collections4.MapUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Base actor for complex topics (kline, depth).
 * Maintains: symbolId -> level -> [channelId -> channel]
 */
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractComplexTopicActor extends AbstractActorWithTimers {

    /** symbolId -> level -> [channelId -> channel] */
    protected Map<Long, Map<String, Map<ChannelId, Channel>>> subscribers;
    /** channelId -> symbolId -> [levels] (reverse index for fast removal) */
    private Map<ChannelId, Map<Long, Set<String>>> channelSubs;
    protected final Gson GSON = new Gson();
    protected final SymbolCache symbolCache;

    @Override
    public void preStart() {
        this.subscribers = new HashMap<>();
        this.channelSubs = new HashMap<>();
    }

    public void subscribe(Subscribe msg) {
        try {
            Long symbolId = msg.getSymbolId();
            if (symbolId == null) return;
            this.subscribers
                    .computeIfAbsent(symbolId, k -> new HashMap<>())
                    .computeIfAbsent(msg.getLevel(), k -> new HashMap<>())
                    .put(msg.getChannel().id(), msg.getChannel());
            this.channelSubs
                    .computeIfAbsent(msg.getChannel().id(), k -> new HashMap<>())
                    .computeIfAbsent(symbolId, k -> new HashSet<>())
                    .add(msg.getLevel());
        } catch (Exception e) {
            log.error("subscribe error: {}", msg, e);
        }
    }

    public void unSubscribe(UnSubscribe msg) {
        try {
            Long symbolId = msg.getSymbolId();
            if (symbolId == null) return;
            Map<String, Map<ChannelId, Channel>> map1 = this.subscribers.get(symbolId);
            if (map1 != null) {
                Map<ChannelId, Channel> map2 = map1.get(msg.getLevel());
                if (map2 != null) {
                    map2.remove(msg.getChannel().id());
                    if (map2.isEmpty()) map1.remove(msg.getLevel());
                }
                if (map1.isEmpty()) this.subscribers.remove(symbolId);
            }
            Map<Long, Set<String>> map3 = this.channelSubs.get(msg.getChannel().id());
            if (map3 != null) {
                Set<String> set = map3.get(symbolId);
                if (set != null) set.remove(msg.getLevel());
            }
        } catch (Exception e) {
            log.error("unSubscribe error: {}", msg, e);
        }
    }

    public void removeChannel(CloseChannel msg) {
        try {
            ChannelId channelId = msg.getChannelId();
            Map<Long, Set<String>> map = this.channelSubs.remove(channelId);
            if (MapUtils.isEmpty(map)) return;
            map.forEach((symbolId, levels) -> levels.forEach(level -> {
                Map<String, Map<ChannelId, Channel>> map1 = this.subscribers.get(symbolId);
                if (map1 != null) {
                    Map<ChannelId, Channel> map2 = map1.get(level);
                    if (map2 != null) {
                        map2.remove(channelId);
                        if (map2.isEmpty()) map1.remove(level);
                    }
                    if (map1.isEmpty()) this.subscribers.remove(symbolId);
                }
            }));
        } catch (Exception e) {
            log.error("removeChannel error: {}", msg, e);
        }
    }

    protected void dump(Dump msg) {
        log.info("Dump {}, subscribers={}", self().path().name(), this.subscribers);
    }
}
