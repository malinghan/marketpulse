package com.malinghan.marketpulse.netty.handler;

import com.google.gson.Gson;
import com.malinghan.marketpulse.message.RequestMessage;
import com.malinghan.marketpulse.netty.MessageSender;
import com.malinghan.marketpulse.netty.SessionManager;
import com.malinghan.marketpulse.service.SubscribeService;
import com.malinghan.marketpulse.service.impl.OperateHandlerImpl;
import io.netty.channel.*;
import io.netty.handler.codec.http.websocketx.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Component
@ChannelHandler.Sharable
public class MessageHandler extends SimpleChannelInboundHandler<WebSocketFrame> {

    private static final String PING = "ping";
    private static final String PONG = "pong";
    private static final String INFO = "info";
    private static final String DUMP = "dump1024";
    private static final Gson GSON = new Gson();

    private final SubscribeService subscribeService;
    private final OperateHandlerImpl operateHandler;

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        super.channelActive(ctx);
        SessionManager.add(ctx.channel());
        log.info("[+] channelId={}, online={}", ctx.channel().id().asShortText(), SessionManager.getOnline());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        super.channelInactive(ctx);
        SessionManager.remove(ctx.channel());
        log.info("[-] channelId={}, online={}", ctx.channel().id().asShortText(), SessionManager.getOnline());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("[error] channelId={}", ctx.channel().id().asShortText(), cause);
        SessionManager.remove(ctx.channel());
        if (cause instanceof OutOfMemoryError) {
            HealthCheckHandler.toDie(cause.getClass().getSimpleName() + ":" + cause.getMessage());
        }
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, WebSocketFrame frame) {
        if (frame instanceof PingWebSocketFrame) {
            ctx.write(new PongWebSocketFrame(frame.content().retain()));
            return;
        }
        if (frame instanceof PongWebSocketFrame) {
            return;
        }
        if (frame instanceof CloseWebSocketFrame) {
            SessionManager.remove(ctx.channel());
            return;
        }
        if (frame instanceof TextWebSocketFrame) {
            ChannelId channelId = ctx.channel().id();
            if (SessionManager.get(channelId) == null) return;

            String message = ((TextWebSocketFrame) frame).text().trim();
            handleMessage(ctx, channelId, message);
        }
    }

    private void handleMessage(ChannelHandlerContext ctx, ChannelId channelId, String message) {
        if (StringUtils.equalsIgnoreCase(message, PING)) {
            MessageSender.send(channelId, PONG, PONG);
            return;
        }
        if (StringUtils.equalsIgnoreCase(message, PONG)) {
            return;
        }
        if (StringUtils.equalsIgnoreCase(message, INFO)) {
            respInfo(channelId);
            return;
        }
        if (StringUtils.equalsIgnoreCase(message, DUMP)) {
            subscribeService.dump();
            return;
        }

        if (!message.startsWith("{")) {
            log.warn("invalid message format: {}", message);
            return;
        }

        try {
            RequestMessage request = GSON.fromJson(message, RequestMessage.class);

            if (StringUtils.isNotBlank(request.getMethod())) {
                handleMethod(channelId, request);
            }

            if (StringUtils.isNotBlank(request.getOperate())) {
                operateHandler.handle(channelId, request);
            }
        } catch (Exception e) {
            log.error("handleMessage error: channelId={}, message={}", channelId, message, e);
        }
    }

    private void handleMethod(ChannelId channelId, RequestMessage request) {
        String method = request.getMethod();
        if ("subscribe".equalsIgnoreCase(method)) {
            subscribeService.subscribe(channelId, request.getParams());
        } else if ("unsubscribe".equalsIgnoreCase(method)) {
            subscribeService.unsubscribe(channelId, request.getParams());
        }
    }

    private void respInfo(ChannelId channelId) {
        Map<String, String> info = new HashMap<>();
        info.put("session", channelId.asShortText());
        info.put("sessions", String.valueOf(SessionManager.getOnline()));
        MessageSender.send(channelId, GSON.toJson(info), "info");
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof io.netty.handler.timeout.IdleStateEvent) {
            io.netty.handler.timeout.IdleStateEvent event = (io.netty.handler.timeout.IdleStateEvent) evt;
            if (event.state() == io.netty.handler.timeout.IdleState.READER_IDLE) {
                log.info("read idle, close channel: {}", ctx.channel().id().asShortText());
                SessionManager.remove(ctx.channel());
            }
        }
        super.userEventTriggered(ctx, evt);
    }
}
