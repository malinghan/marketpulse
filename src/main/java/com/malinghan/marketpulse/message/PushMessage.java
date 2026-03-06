package com.malinghan.marketpulse.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class PushMessage<T> implements Serializable {
    private String topic;
    private String event;
    private T data;
}
