package com.malinghan.marketpulse.message.event;

import com.malinghan.marketpulse.message.Event;
import com.malinghan.marketpulse.message.Topic;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@EqualsAndHashCode(callSuper = false)
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class DepthUpdateEvent extends Event implements Serializable {
    public static final Topic TOPIC = Topic.depth_update;
    private String symbol;
    private Long symbolId;

    @Override
    public String getTopic() {
        return TOPIC.name();
    }

    public static String getEvent(String symbol) {
        return Event.oneAtOneTopic(TOPIC.name(), symbol);
    }

    @Override
    public String getEvent() {
        return getEvent(symbol);
    }

    public static String getKey(Long symbolId) {
        return Event.oneAtOneTopic(TOPIC.name(), symbolId);
    }

    @Override
    public String getKey() {
        return getKey(symbolId);
    }
}
