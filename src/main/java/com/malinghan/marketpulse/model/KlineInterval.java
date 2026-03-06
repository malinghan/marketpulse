package com.malinghan.marketpulse.model;

import lombok.Getter;

@Getter
public enum KlineInterval {
    MIN_1("1m"),
    MIN_5("5m"),
    MIN_15("15m"),
    MIN_30("30m"),
    HOUR_1("1h"),
    HOUR_4("4h"),
    DAY_1("1d"),
    WEEK_1("1w"),
    MONTH_1("1M");

    private final String open;

    KlineInterval(String open) {
        this.open = open;
    }

    public static KlineInterval getByOpen(String open) {
        for (KlineInterval interval : values()) {
            if (interval.open.equals(open)) {
                return interval;
            }
        }
        return null;
    }
}
