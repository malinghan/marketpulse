package com.malinghan.marketpulse.netty.handler;

import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;

@Slf4j
public class HealthCheckHandler extends ChannelInboundHandlerAdapter {

    private static final String READINESS_PATH = "/actuator/health/readiness";
    private static final String LIVENESS_PATH = "/actuator/health/liveness";

    public static volatile boolean alive = true;
    private static String errorMsg;

    public static void toDie(String errorMsg) {
        alive = false;
        HealthCheckHandler.errorMsg = errorMsg;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (msg instanceof FullHttpRequest) {
            FullHttpRequest httpRequest = (FullHttpRequest) msg;

            if (LIVENESS_PATH.equals(httpRequest.uri())) {
                try {
                    if (!alive) {
                        log.error("liveness probe failed: {}", errorMsg);
                        ctx.writeAndFlush(new DefaultFullHttpResponse(
                                HttpVersion.HTTP_1_1,
                                HttpResponseStatus.INTERNAL_SERVER_ERROR,
                                Unpooled.wrappedBuffer(errorMsg.getBytes(StandardCharsets.UTF_8))))
                                .addListener(future -> ctx.close());
                    } else {
                        ctx.writeAndFlush(new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.OK))
                                .addListener(future -> ctx.close());
                    }
                    return;
                } finally {
                    ReferenceCountUtil.release(msg);
                }
            }

            if (READINESS_PATH.equals(httpRequest.uri())) {
                try {
                    if (!alive) {
                        log.error("readiness probe failed: {}", errorMsg);
                        ctx.writeAndFlush(new DefaultFullHttpResponse(
                                HttpVersion.HTTP_1_1,
                                HttpResponseStatus.INTERNAL_SERVER_ERROR,
                                Unpooled.wrappedBuffer(errorMsg.getBytes(StandardCharsets.UTF_8))))
                                .addListener(future -> ctx.close());
                    } else {
                        ctx.writeAndFlush(new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.OK))
                                .addListener(future -> ctx.close());
                    }
                    return;
                } finally {
                    ReferenceCountUtil.release(msg);
                }
            }
        }
        ctx.fireChannelRead(msg);
    }
}
