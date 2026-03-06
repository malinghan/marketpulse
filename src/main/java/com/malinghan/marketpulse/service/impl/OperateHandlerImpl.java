package com.malinghan.marketpulse.service.impl;

import com.malinghan.marketpulse.message.RequestMessage;
import io.netty.channel.ChannelId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Handles operate-type WebSocket messages (e.g. order placement).
 * Stub implementation for demo purposes.
 */
@Slf4j
@Service
public class OperateHandlerImpl {
    public void handle(ChannelId sessionKey, RequestMessage request) {
        log.debug("operate: sessionKey={}, operate={}", sessionKey, request.getOperate());
    }
}
