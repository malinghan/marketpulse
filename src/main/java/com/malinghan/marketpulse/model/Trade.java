package com.malinghan.marketpulse.model;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class Trade implements Serializable {
    private Long id;
    private Long symbolId;
    private Long time;
    private BigDecimal price;
    private BigDecimal amount;
    private Integer side; // 1=BUY, 2=SELL
}
