package com.malinghan.marketpulse.message.event;

import com.malinghan.marketpulse.message.Event;
import com.malinghan.marketpulse.message.Topic;
import com.malinghan.marketpulse.model.KlineInterval;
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
public class KlineEvent extends Event implements Serializable {
    public static final Topic TOPIC = Topic.kline;
    private String symbol;
    private Long symbolId;
    private KlineInterval interval;

    @Override
    public String getTopic() {
        return TOPIC.name();
    }

    public static String getEvent(String symbol, String interval) {
        return Event.oneAtTwoTopic(TOPIC.name(), symbol, interval);
    }

    @Override
    public String getEvent() {
        return getEvent(symbol, interval.getOpen());
    }

    public static String getKey(Long symbolId, String interval) {
        return Event.oneAtTwoTopic(TOPIC.name(), symbolId, interval);
    }

    @Override
    public String getKey() {
        return getKey(symbolId, interval.getOpen());
    }
}
