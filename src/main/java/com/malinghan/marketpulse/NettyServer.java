package com.malinghan.marketpulse;

import com.malinghan.marketpulse.netty.Starter;
import com.malinghan.marketpulse.netty.handler.MessageHandler;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.BeansException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class NettyServer implements ApplicationRunner, ApplicationListener<ContextClosedEvent>, ApplicationContextAware {

    private ApplicationContext applicationContext;
    private Starter starter;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    @Async
    @Override
    public void run(ApplicationArguments args) throws Exception {
        starter = new Starter(8080, "/market", applicationContext.getBean(MeterRegistry.class));
        starter.start(applicationContext.getBean(MessageHandler.class));
    }

    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        if (starter != null) {
            starter.shutdownGracefully();
        }
    }
}
