package com.malinghan.marketpulse.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "subscribe-limit")
public class SubscribeLimitConfig {
    private Integer tradeSubMaxCount = 10;
    private Integer klineSubMaxCount = 10;
    private Integer tickerSubMaxCount = 10;
    private Integer depthUpdateSubMaxCount = 10;
    private Integer depthSubMaxCount = 10;
    private List<Integer> depthSubAvailableLevels = Arrays.asList(5, 10, 20, 50);
}
