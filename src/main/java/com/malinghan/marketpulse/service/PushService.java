package com.malinghan.marketpulse.service;

import com.malinghan.marketpulse.model.*;

public interface PushService {
    void pushTrade(Trade trade);
    void pushTicker(Ticker ticker);
    void pushKline(Kline kline);
    void pushDepth(Depth depth);
    void pushDepthUpdate(DepthUpdate depthUpdate);
}
