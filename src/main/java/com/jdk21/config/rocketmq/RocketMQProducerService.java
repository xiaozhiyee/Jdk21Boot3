package com.jdk21.config.rocketmq;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class RocketMQProducerService {

    @Resource
    private RocketMQTemplate rocketMQTemplate;


    /**
     * 同步发送消息
     *
     * @param topic   主题名（可携带标签，格式：topic:tag）
     * @param message 消息内容
     * @return 发送结果
     */
    public SendResult sendSyncMessage(String topic, String message) {
        // 构建消息（可添加消息头，如自定义 key）
        Message<String> msg = MessageBuilder.withPayload(message)
                .setHeader(RocketMQHeaders.KEYS, "sync-key-" + System.currentTimeMillis())
                .build();
        // 同步发送
        return rocketMQTemplate.syncSend(topic, msg);
    }


    /**
     * 异步发送消息
     *
     * @param topic   主题名（可携带标签，格式：topic:tag）
     * @param message 消息内容
     */
    public void sendAsyncMessage(String topic, String message) {
        // 构建消息（可添加消息头，如自定义 key）
        Message<String> msg = MessageBuilder.withPayload(message)
                .setHeader(RocketMQHeaders.KEYS, "async-key-" + System.currentTimeMillis())
                .build();
        // 异步发送
        rocketMQTemplate.asyncSend(topic, msg, new MySendCallback());
    }

    /**
     * 自定义异步发送回调
     */
    static class MySendCallback implements SendCallback {
        @Override
        public void onSuccess(SendResult result) {
            log.info("发送成功：{}", result);
        }

        @Override
        public void onException(Throwable exception) {
            log.error("发送失败：{}", exception.getMessage(), exception);
        }
    }


    /**
     * 单向发送消息（不关心发送结果）
     * @param topic 主题名
     * @param message 消息内容
     */
    public void sendOneWayMessage(String topic, String message) {
        Message<String> msg = MessageBuilder.withPayload(message)
                .setHeader(RocketMQHeaders.KEYS, "oneway-key-" + System.currentTimeMillis())
                .build();
        // 单向发送
        rocketMQTemplate.sendOneWay(topic, msg);
    }


}
