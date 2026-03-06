package com.malinghan.marketpulse.message.push;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class TradePush implements Serializable {
    private String s;  // symbol
    private String i;  // id
    private Long t;    // time
    private String p;  // price
    private String q;  // quantity
    private Boolean b; // buyer
}
