package com.malinghan.marketpulse.model;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

@Data
public class DepthUpdate implements Serializable {
    private Long symbolId;
    private Long updateId;
    private Long firstUpdateId;
    private Long lastUpdateId;
    private List<List<String>> asks;
    private List<List<String>> bids;
}
