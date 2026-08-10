package com.jdk21.config.rocketmq;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;


/**
 * RocketMQ 消费者服务
 * 注解说明：
 * - consumerGroup：消费者组名，必须唯一
 * - topic：监听的主题名
 * - selectorExpression：标签表达式，* 表示所有标签，也可指定具体标签（如 demo-tag）
 * - messageModel：消息模式，CLUSTERING（集群模式）/BROADCASTING（广播模式），默认集群模式
 * - consumeMode：消费模式，CONCURRENTLY（并发消费）/ORDERLY（顺序消费），默认并发消费
 */
@Component
@RocketMQMessageListener(
        consumerGroup = "demo-consumer-group",
        topic = "demo-topic",
        selectorExpression = "demo-tag1||demo-tag2",
        messageModel = MessageModel.CLUSTERING,
        consumeMode = ConsumeMode.CONCURRENTLY
)
@Slf4j
public class RocketMQConsumerService implements RocketMQListener<String> {


    /**
     * 消息消费处理方法
     * @param s 消息内容
     */
    @Override
    public void onMessage(String s) {
        log.info("接收到消息：{}", s);
    }
}
