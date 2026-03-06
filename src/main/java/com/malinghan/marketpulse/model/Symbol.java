package com.malinghan.marketpulse.model;

import lombok.Data;
import java.io.Serializable;

@Data
public class Symbol implements Serializable {
    private Long id;
    private String symbol;
    private String baseCurrency;
    private String quoteCurrency;
    private Integer pricePrecision;
    private Integer quantityPrecision;
    private Integer status;
}
