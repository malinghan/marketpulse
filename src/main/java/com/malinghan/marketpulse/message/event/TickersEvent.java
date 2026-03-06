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
@NoArgsConstructor
@Builder(toBuilder = true)
public class TickersEvent extends Event implements Serializable {
    public static final Topic TOPIC = Topic.tickers;

    @Override
    public String getTopic() {
        return TOPIC.name();
    }

    @Override
    public String getEvent() {
        return getTopic();
    }

    @Override
    public String getKey() {
        return getTopic();
    }
}
