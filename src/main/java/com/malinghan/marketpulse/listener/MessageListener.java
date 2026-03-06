package com.malinghan.marketpulse.listener;

import com.google.gson.Gson;
import com.malinghan.marketpulse.model.*;
import com.malinghan.marketpulse.netty.handler.HealthCheckHandler;
import com.malinghan.marketpulse.service.PushService;
import io.micrometer.core.instrument.Metrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageListener {

    private final PushService pushService;
    private static final Gson GSON = new Gson();

    /**
     * Message type constants matching Kafka producer conventions.
     * Each topic carries a "type" header or the topic name itself encodes the type.
     */
    @KafkaListener(topics = "${marketpulse.kafka.topic.trade:market.trade}", groupId = "${spring.kafka.consumer.group-id:marketpulse}")
    public void onTrade(ConsumerRecord<String, String> record) {
        try {
            Trade trade = GSON.fromJson(record.value(), Trade.class);
            pushService.pushTrade(trade);
            Metrics.counter("kafka.consumer", "topic", "trade").increment();
        } catch (Exception e) {
            log.error("onTrade error: topic={}, offset={}", record.topic(), record.offset(), e);
        } catch (Throwable t) {
            log.error("onTrade fatal: topic={}, offset={}", record.topic(), record.offset(), t);
            HealthCheckHandler.toDie(t.getClass().getSimpleName() + ":" + t.getMessage());
            throw t;
        }
    }

    @KafkaListener(topics = "${marketpulse.kafka.topic.ticker:market.ticker}", groupId = "${spring.kafka.consumer.group-id:marketpulse}")
    public void onTicker(ConsumerRecord<String, String> record) {
        try {
            Ticker ticker = GSON.fromJson(record.value(), Ticker.class);
            pushService.pushTicker(ticker);
            Metrics.counter("kafka.consumer", "topic", "ticker").increment();
        } catch (Exception e) {
            log.error("onTicker error: topic={}, offset={}", record.topic(), record.offset(), e);
        } catch (Throwable t) {
            log.error("onTicker fatal: topic={}, offset={}", record.topic(), record.offset(), t);
            HealthCheckHandler.toDie(t.getClass().getSimpleName() + ":" + t.getMessage());
            throw t;
        }
    }

    @KafkaListener(topics = "${marketpulse.kafka.topic.kline:market.kline}", groupId = "${spring.kafka.consumer.group-id:marketpulse}")
    public void onKline(ConsumerRecord<String, String> record) {
        try {
            Kline kline = GSON.fromJson(record.value(), Kline.class);
            pushService.pushKline(kline);
            Metrics.counter("kafka.consumer", "topic", "kline").increment();
        } catch (Exception e) {
            log.error("onKline error: topic={}, offset={}", record.topic(), record.offset(), e);
        } catch (Throwable t) {
            log.error("onKline fatal: topic={}, offset={}", record.topic(), record.offset(), t);
            HealthCheckHandler.toDie(t.getClass().getSimpleName() + ":" + t.getMessage());
            throw t;
        }
    }

    @KafkaListener(topics = "${marketpulse.kafka.topic.depth:market.depth}", groupId = "${spring.kafka.consumer.group-id:marketpulse}")
    public void onDepth(ConsumerRecord<String, String> record) {
        try {
            Depth depth = GSON.fromJson(record.value(), Depth.class);
            pushService.pushDepth(depth);
            Metrics.counter("kafka.consumer", "topic", "depth").increment();
        } catch (Exception e) {
            log.error("onDepth error: topic={}, offset={}", record.topic(), record.offset(), e);
        } catch (Throwable t) {
            log.error("onDepth fatal: topic={}, offset={}", record.topic(), record.offset(), t);
            HealthCheckHandler.toDie(t.getClass().getSimpleName() + ":" + t.getMessage());
            throw t;
        }
    }

    @KafkaListener(topics = "${marketpulse.kafka.topic.depth-update:market.depth.update}", groupId = "${spring.kafka.consumer.group-id:marketpulse}")
    public void onDepthUpdate(ConsumerRecord<String, String> record) {
        try {
            DepthUpdate depthUpdate = GSON.fromJson(record.value(), DepthUpdate.class);
            pushService.pushDepthUpdate(depthUpdate);
            Metrics.counter("kafka.consumer", "topic", "depth_update").increment();
        } catch (Exception e) {
            log.error("onDepthUpdate error: topic={}, offset={}", record.topic(), record.offset(), e);
        } catch (Throwable t) {
            log.error("onDepthUpdate fatal: topic={}, offset={}", record.topic(), record.offset(), t);
            HealthCheckHandler.toDie(t.getClass().getSimpleName() + ":" + t.getMessage());
            throw t;
        }
    }
}
