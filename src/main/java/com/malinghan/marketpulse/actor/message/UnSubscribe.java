package com.malinghan.marketpulse.actor.message;

import com.malinghan.marketpulse.message.Topic;
import io.netty.channel.Channel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class UnSubscribe {
    private Long symbolId;
    private String level;
    private Channel channel;
    private Topic topic;
}
