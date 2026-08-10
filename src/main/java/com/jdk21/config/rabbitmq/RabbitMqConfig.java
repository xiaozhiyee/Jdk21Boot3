package com.jdk21.config.rabbitmq;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

/**
 * user: pzy
 * date: 2025/2/24 17:54
 */
@Configuration
@Lazy  // 添加@Lazy注解，使整个配置类延迟加载
@Slf4j
public class RabbitMqConfig {

    public static final String QUEUE_NAME = "SERVER.DOWN";

    @Value("${spring.rabbitmq.host}")
    private String host;
    @Value("${spring.rabbitmq.port}")
    private int port;
    @Value("${spring.rabbitmq.username}")
    private String username;
    @Value("${spring.rabbitmq.password}")
    private String password;

    public static String getQueueName(String siteId) {
        return QUEUE_NAME + "." + siteId;
    }


    @Bean
    @Lazy  // 添加@Lazy注解，使Bean延迟加载
    public Queue queue() {
        log.info("创建RabbitMQ队列: {}", getQueueName("3481"));
        return new Queue(getQueueName("3481"), true);
    }


    @Bean
    @Lazy  // 添加@Lazy注解，使Bean延迟加载
    public ConnectionFactory getConnectionFactory() {
        log.info("创建RabbitMQ连接工厂: host={}, port={}", host, port);
        CachingConnectionFactory connectionFactory = new CachingConnectionFactory();
        connectionFactory.setHost(host);
        connectionFactory.setPort(port);
        connectionFactory.setUsername(username);
        connectionFactory.setPassword(password);
        //自动连接恢复
        connectionFactory.getRabbitConnectionFactory().setAutomaticRecoveryEnabled(true);
        //设置连接恢复间隔时间默认为3秒
        connectionFactory.getRabbitConnectionFactory().setNetworkRecoveryInterval(3000);
        return connectionFactory;
    }


    @Bean
    @Lazy  // 添加@Lazy注解，使Bean延迟加载
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
        log.info("创建RabbitMQ监听容器工厂");
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        // 设置手动确认模式
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        return factory;
    }


}
