package com.malinghan.marketpulse.message;

import lombok.Getter;

@Getter
public enum Topic {
    trade,
    kline,
    depth,
    depth_update,
    ticker,
    tickers;
}
