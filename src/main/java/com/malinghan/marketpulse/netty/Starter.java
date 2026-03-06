package com.malinghan.marketpulse.netty;

import com.malinghan.marketpulse.netty.handler.HealthCheckHandler;
import com.malinghan.marketpulse.netty.handler.MessageHandler;
import io.micrometer.core.instrument.MeterRegistry;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.codec.http.websocketx.extensions.compression.WebSocketServerCompressionHandler;
import io.netty.handler.timeout.IdleStateHandler;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.TimeUnit;

@Slf4j
public class Starter {

    private final int port;
    private final String path;
    private final EventLoopGroup bossGroup;
    private final EventLoopGroup workGroup;
    private final MeterRegistry meterRegistry;

    public Starter(int port, String path, MeterRegistry meterRegistry) {
        this.port = port;
        this.path = path;
        this.bossGroup = new NioEventLoopGroup(1);
        this.workGroup = new NioEventLoopGroup();
        this.meterRegistry = meterRegistry;
    }

    public void start(MessageHandler messageHandler) {
        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workGroup)
                .channel(NioServerSocketChannel.class)
                .childOption(ChannelOption.TCP_NODELAY, true)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ch.config().setWriteBufferWaterMark(new WriteBufferWaterMark(128 * 1024, 512 * 1024));
                        ch.pipeline().addLast(new HttpServerCodec());
                        ch.pipeline().addLast(new HttpObjectAggregator(8192));
                        ch.pipeline().addLast(new HealthCheckHandler());
                        ch.pipeline().addLast(new WebSocketServerCompressionHandler());
                        ch.pipeline().addLast(new WebSocketServerProtocolHandler(path, null, true, 65535 * 5));
                        ch.pipeline().addLast(new IdleStateHandler(30, Long.MAX_VALUE, Long.MAX_VALUE, TimeUnit.SECONDS));
                        ch.pipeline().addLast(messageHandler);
                    }
                });
        try {
            ChannelFuture channelFuture = bootstrap.bind(port).sync();
            log.info("Netty WebSocket server started on port {}", port);
            channelFuture.channel().closeFuture().sync();
        } catch (InterruptedException e) {
            log.error("Netty server interrupted", e);
        } finally {
            bossGroup.shutdownGracefully();
            workGroup.shutdownGracefully();
        }
    }

    public void shutdownGracefully() {
        bossGroup.shutdownGracefully().syncUninterruptibly();
        workGroup.shutdownGracefully().syncUninterruptibly();
    }
}
