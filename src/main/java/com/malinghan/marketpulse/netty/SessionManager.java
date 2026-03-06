package com.malinghan.marketpulse.netty;

import com.malinghan.marketpulse.service.SubscribeService;
import com.malinghan.marketpulse.util.SpringUtils;
import io.netty.channel.Channel;
import io.netty.channel.ChannelId;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.HashedWheelTimer;
import io.netty.util.concurrent.GlobalEventExecutor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class SessionManager {

    private static final ChannelGroup GROUP = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
    private static final AtomicInteger READ_IDLE_NUM = new AtomicInteger(0);
    private static final HashedWheelTimer TIMER;

    static {
        TIMER = new HashedWheelTimer();
        TIMER.start();
    }

    public static int getOnline() {
        return GROUP.size();
    }

    public static int addReadIdleNum() {
        return READ_IDLE_NUM.incrementAndGet();
    }

    public static void add(Channel channel) {
        GROUP.add(channel);
        ChannelId channelId = channel.id();
        // Max session lifetime: 1 day
        TIMER.newTimeout(timeout -> remove(channelId), 1, TimeUnit.DAYS);
    }

    public static Channel get(ChannelId channelId) {
        return GROUP.find(channelId);
    }

    public static void remove(Channel channel) {
        try {
            SpringUtils.getBean(SubscribeService.class).unsubscribe(channel.id());
        } catch (Exception e) {
            log.warn("unsubscribe on remove failed: {}", e.getMessage());
        }
        GROUP.remove(channel);
        channel.close();
    }

    public static void remove(ChannelId channelId) {
        Channel channel = get(channelId);
        if (channel != null) {
            remove(channel);
        }
    }
}
