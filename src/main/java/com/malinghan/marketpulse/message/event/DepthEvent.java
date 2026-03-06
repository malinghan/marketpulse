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
public class DepthEvent extends Event implements Serializable {
    public static final Topic TOPIC = Topic.depth;
    private String symbol;
    private Long symbolId;
    private Integer levels;

    @Override
    public String getTopic() {
        return TOPIC.name();
    }

    public static String getEvent(String symbol, Integer levels) {
        return Event.oneAtTwoTopic(TOPIC.name(), symbol, levels);
    }

    @Override
    public String getEvent() {
        return getEvent(symbol, levels);
    }

    public static String getKey(Long symbolId, Integer levels) {
        return Event.oneAtTwoTopic(TOPIC.name(), symbolId, levels);
    }

    @Override
    public String getKey() {
        return getKey(symbolId, levels);
    }
}
