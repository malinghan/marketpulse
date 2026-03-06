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
public class KlinePush implements Serializable {
    private String s;  // symbol
    private Long t;    // time
    private String i;  // interval
    private String o;  // open
    private String c;  // close
    private String h;  // high
    private String l;  // low
    private String q;  // quantity
    private String v;  // volume
}
