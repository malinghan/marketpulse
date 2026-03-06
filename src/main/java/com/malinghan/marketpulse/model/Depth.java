package com.malinghan.marketpulse.model;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

@Data
public class Depth implements Serializable {
    private Long symbolId;
    private Long updateId;
    private List<List<String>> asks; // [[price, quantity], ...]
    private List<List<String>> bids;
}
