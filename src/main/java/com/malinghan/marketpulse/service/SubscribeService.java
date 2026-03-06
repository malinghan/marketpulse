package com.malinghan.marketpulse.service;

import io.netty.channel.ChannelId;
import java.util.List;

public interface SubscribeService {
    void subscribe(ChannelId channelId, List<String> events);
    void unsubscribe(ChannelId channelId, List<String> events);
    void unsubscribe(ChannelId channelId);
    void dump();
}
