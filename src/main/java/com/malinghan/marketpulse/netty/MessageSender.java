package com.malinghan.marketpulse.netty;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelId;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MessageSender {

    public static void send(ChannelId channelId, String message, String summary) {
        Channel channel = SessionManager.get(channelId);
        if (channel == null) return;
        send(channel, message, summary);
    }

    public static void send(Channel channel, String message, String summary) {
        if (!channel.isWritable()) {
            log.warn("channel not writable, drop message: channelId={}, summary={}", channel.id(), summary);
            return;
        }
        channel.writeAndFlush(new TextWebSocketFrame(message))
                .addListener((ChannelFutureListener) future -> {
                    if (!future.isSuccess()) {
                        log.warn("write failed, removing channel: channelId={}", channel.id(), future.cause());
                        SessionManager.remove(channel);
                    }
                });
    }
}
