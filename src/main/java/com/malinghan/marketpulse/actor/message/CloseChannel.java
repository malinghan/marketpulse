package com.malinghan.marketpulse.actor.message;

import io.netty.channel.ChannelId;
import lombok.Data;

@Data
public class CloseChannel {
    private ChannelId channelId;
}
