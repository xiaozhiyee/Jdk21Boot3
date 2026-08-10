package com.jdk21.request;

import cn.hutool.core.util.RandomUtil;
import com.alibaba.fastjson2.JSON;
import com.github.xiaoymin.knife4j.annotations.ApiSupport;
import com.jdk21.comment.annotation.ApiLog;
import com.jdk21.comment.enums.OperateEnum;
import com.jdk21.config.rabbitmq.MqMsg;
import com.jdk21.config.rabbitmq.RabbitMqConfig;
import com.jdk21.config.rocketmq.RocketMQProducerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.*;


@RestController
@ApiSupport(author = "xzhi", order = 1)
@Tag(name = "测试接口")
@Slf4j
public class handleRequest {

    @Resource
    private Executor asyncTaskExecutor;
    @Resource
    private RabbitTemplate rabbitTemplate;
    @Resource
    private RocketMQProducerService rocketMQProducerService;

    @Operation(summary = "spring框架使用虚拟线程池")
    @GetMapping("/concurrent")
    @ApiLog(method = "spring框架使用虚拟线程池", type = OperateEnum.QUEY)
    @Async
    public void handleRequest() {
        Thread thread = Thread.currentThread();
        String format = String.format("Thread name: %s, Is virtual: %s", thread.getName(), thread.isVirtual());
        log.info(format);
    }

    @Operation(summary = " MVC 异步请求 + 虚拟线程池")
    @GetMapping("/concurrent2")
    @ApiLog(method = " MVC 异步请求 + 虚拟线程池", type = OperateEnum.QUEY)
    public Callable<String> handleRequest2() {
        return () -> {
            log.info("MVC 异步接口线程：{}，是否虚拟线程：{}",
                    Thread.currentThread().getName(),
                    Thread.currentThread().isVirtual());
            int i = 1 / 0;
            return "异步接口响应（虚拟线程）";
        };
    }

    @Operation(summary = "虚拟线程池异常")
    @GetMapping("/concurrent3")
    @ApiLog(method = "虚拟线程池异常", type = OperateEnum.QUEY)
    public String handleRequest3() {
        asyncTaskExecutor.execute(() -> {
            log.info("虚拟线程池异常：{}，是否虚拟线程：{}",
                    Thread.currentThread().getName(),
                    Thread.currentThread().isVirtual());
            throw new RuntimeException("11111");
        });
        return "1";
    }


    @Operation(summary = "普通body请求")
    @PostMapping("/body")
    @ApiLog
    public ResponseEntity<Object> body(@RequestBody Map fileResp) {
        log.info("虚拟线程池：{}，是否虚拟线程：{}",
                Thread.currentThread().getName(),
                Thread.currentThread().isVirtual());
        return ResponseEntity.ok(fileResp);
    }

    @Operation(summary = "测试rabbitmq发生信息")
    @PostMapping("/rabbit")
    @ApiLog
    public ResponseEntity<Object> rabbit(@RequestParam(value = "param") String param) {
        String queueName = RabbitMqConfig.getQueueName("3481");
        MqMsg msg = new MqMsg();
        msg.setDatatime(new Date().getTime());
        String text = "测试信息";
        msg.setData(text + param);
        msg.setTrcode("test");
        msg.setMsgId(hash(msg.getData()));
        msg.setUuid(RandomUtil.randomNumbers(10));
        log.info("【RabbitMQ】发送消息到队列: {}, 数据: {}", queueName, JSON.toJSONString(msg));
        rabbitTemplate.convertAndSend(queueName, JSON.toJSONString(msg).getBytes(Charset.defaultCharset()));
        return ResponseEntity.ok("");
    }

    @Operation(summary = "测试rocketmq同步发送消息")
    @ApiLog
    @GetMapping("/sync/send")
    public String sendSyncMessage(@RequestParam(value = "msg") String msg) {
        // 主题名：demo-topic，标签：demo-tag（标签用于消息过滤）
        String topic = "demo-topic:demo-tag1";
        SendResult sendResult = rocketMQProducerService.sendSyncMessage(topic, msg);
        return "同步发送消息成功：" + sendResult;
    }


    @Operation(summary = "测试rocketmq异步发送消息")
    @ApiLog
    @GetMapping("/async/send")
    public String sendAsyncMessage(@RequestParam(value = "msg") String msg) {
        String topic = "demo-topic:demo-tag2";
        rocketMQProducerService.sendAsyncMessage(topic, msg);
        return "异步发送消息请求已提交";
    }

    @Operation(summary = "测试rocketmq单向发送消息")
    @ApiLog
    @GetMapping("/oneway/send")
    public String sendOneWayMessage(@RequestParam(value = "msg") String msg) {
        String topic = "demo-topic:demo3";
        rocketMQProducerService.sendOneWayMessage(topic, msg);
        return "单向发送消息完成";
    }




    public static String hash(String data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashBytes);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    public static void main(String[] args) throws InterruptedException {
//        long time = new Date().getTime();
//        MqMsg msg = new MqMsg();
//        msg.setDatatime(time);
//        JSONObject object = new JSONObject();
//        object.put("1111", 11111);
//        msg.setData(JSONObject.toJSONString(object));
//        msg.setTrcode("test");
//        String hash = hash(msg.getData());
//        System.out.println("hash1:" + hash);
//
//        MqMsg msg2 = new MqMsg();
//        msg2.setDatatime(time);
//        JSONObject object2 = new JSONObject();
//        object2.put("1111", 11111);
//        msg2.setData(JSONObject.toJSONString(object2));
//        msg2.setTrcode("test");
//        String hash3 = hash(msg2.getData());
//        System.out.println("hash3:" + hash3);

        // 打印初始内存
        printMemory("开始前");

//         使用虚拟线程执行器提交大量任务
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 10_0000; i++) {
                executor.submit(() -> {
                    try {
                        // 模拟I/O阻塞，此时底层操作系统线程会被释放
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return null;
                });
            }
        }
//         执行器自动关闭，等待所有任务完成
//         打印结束内存
        printMemory("结束后");

        System.gc();
        Thread.sleep(2000);
        System.out.println("平台线程池如下");
        testPrint();
    }

    private static void printMemory(String phase) {
        Runtime runtime = Runtime.getRuntime();
        long total = runtime.totalMemory(); // 当前堆总内存
        long free = runtime.freeMemory();   // 当前堆空闲内存
        long used = total - free;           // 当前已用堆内存
        long max = runtime.maxMemory();     // JVM可使用的最大堆内存

        System.out.println("===== 内存使用情况 (" + phase + ") =====");
        System.out.println("总内存: " + bytesToMB(total));
        System.out.println("空闲内存: " + bytesToMB(free));
        System.out.println("已用内存: " + bytesToMB(used));
        System.out.println("最大内存: " + bytesToMB(max));
        System.out.println();
    }

    private static String bytesToMB(long bytes) {
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }


    public static void testPrint() throws InterruptedException {
        // 打印初始内存
        printMemory2("任务开始前");

        // 创建一个固定大小为 10 的平台线程池
        int poolSize = 10;
        int taskCount = 1000; // 任务数可调，避免内存过大
        long l1 = System.currentTimeMillis();
        ExecutorService executorService = Executors.newFixedThreadPool(poolSize);
        try {
            long l = System.currentTimeMillis();
            for (int i = 0; i < taskCount; i++) {
                executorService.submit(() -> {
                    try {
                        // 模拟 I/O 阻塞（与虚拟线程示例保持一致）
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            log.info("✅ 提交{}个任务耗时：{} ms", taskCount, System.currentTimeMillis() - l);
            executorService.shutdown();
            boolean finished = executorService.awaitTermination(120, TimeUnit.SECONDS);
            if (!finished) {
                log.error("❌ 任务超时未完成");
                executorService.shutdownNow();
            }
        }finally {
            if (!executorService.isShutdown()) {
                executorService.shutdownNow();
            }
        }
        // 总耗时：从创建线程池 -> 所有任务执行完成
        long totalCost = System.currentTimeMillis() - l1;
        log.info("======================================");
        log.info("📊 平台线程池 总耗时：{} ms", totalCost);
        log.info("📊 线程池大小：{}，任务数：{}，单任务阻塞：{} ms", poolSize, taskCount, 1000);
        log.info("======================================");

        printMemory2("=== 任务结束后（GC后）");
        // 2. 任务结束后 GC + 等待，获取纯净内存
//        System.gc();
//        Thread.sleep(1000);

    }

    public static void printMemory2(String tag) {
        Runtime runtime = Runtime.getRuntime();
        // 单位：MB
        long maxMemory = runtime.maxMemory() / 1024 / 1024;
        long totalMemory = runtime.totalMemory() / 1024 / 1024;
        long freeMemory = runtime.freeMemory() / 1024 / 1024;
        long usedMemory = totalMemory - freeMemory;

        log.info("【{}】JVM内存统计（MB）：最大={} | 已分配={} | 已使用={} | 空闲={}",
                tag, maxMemory, totalMemory, usedMemory, freeMemory);
    }

}
