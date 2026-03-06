package com.malinghan.marketpulse.message.push;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class DepthPush implements Serializable {
    private String s;          // symbol
    private Long t;            // updateId
    private List<List<String>> a; // asks
    private List<List<String>> b; // bids
}
