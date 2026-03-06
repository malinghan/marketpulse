package com.malinghan.marketpulse.model;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class Kline implements Serializable {
    private Long symbolId;
    private String interval; // 1m, 5m, 15m, 1h, 4h, 1d
    private Long time;
    private BigDecimal open;
    private BigDecimal close;
    private BigDecimal high;
    private BigDecimal low;
    private BigDecimal quantity;
    private BigDecimal quoteQty;
}
