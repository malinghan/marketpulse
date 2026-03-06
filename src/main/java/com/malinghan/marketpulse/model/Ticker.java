package com.malinghan.marketpulse.model;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class Ticker implements Serializable {
    private Long symbolId;
    private Long time;
    private BigDecimal open;
    private BigDecimal close;
    private BigDecimal high;
    private BigDecimal low;
    private BigDecimal quantity;
    private BigDecimal quoteQty;
    private BigDecimal changeValue;
    private BigDecimal changeRate;
}
