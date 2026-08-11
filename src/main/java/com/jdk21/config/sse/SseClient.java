package com.jdk21.config.sse;

import com.alibaba.fastjson2.JSONObject;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;

/**
 * SSE推送信息客户端
 */
@Slf4j
@Component
public class SseClient {

//    @Resource
//    @Lazy
//    private ExecutorService threadPool;
    @Getter
    private static final Map<String, SseEmitterUTF8> sseEmitterMap = new ConcurrentHashMap<>();
    private static final int RECONNECT_DELAY = 5000; // 重连延迟时间，5秒
    /**
     * SSE不要设置永不超时，设置合理超时，触发超时回调；单位ms，30s
     */
    private static final Long SSE_TIMEOUT = 30_000L;
    // 心跳调度池
    private ScheduledExecutorService heartbeatScheduler;

    @PostConstruct
    public void init() {
        heartbeatScheduler = Executors.newSingleThreadScheduledExecutor();
        // 延迟2s启动，每5秒执行一次心跳
        heartbeatScheduler.scheduleAtFixedRate(this::heartbeatTask,
                2,
                5,
                TimeUnit.SECONDS);
    }

    @PreDestroy
    public void destroy() {
        if (heartbeatScheduler != null) {
            heartbeatScheduler.shutdown();
        }
        // 应用关闭，全部关闭sse连接
        List<String> allUid = new ArrayList<>(sseEmitterMap.keySet());
        allUid.forEach(this::closeSseEmitter);
    }

    /**
     * 心跳任务：发送注释心跳，发送IO异常代表连接已死亡，执行关闭
     */
    private void heartbeatTask() {
        List<String> deadUidList = new ArrayList<>();
        for (Map.Entry<String, SseEmitterUTF8> entry : sseEmitterMap.entrySet()) {
            String uid = entry.getKey();
            SseEmitterUTF8 emitter = entry.getValue();
            try {
                // sse协议 :开头为注释，客户端直接忽略，不触发message事件
                emitter.send(SseEmitter.event().comment("heartbeat"));
            } catch (IOException e) {
                deadUidList.add(uid);
            }
        }
        // 批量清理死掉的连接
        deadUidList.forEach(this::closeSseEmitter);
    }

    /**
     * @param uid 用户标识
     * @return SSE连接
     */
    public SseEmitterUTF8 connect(String uid) {
        if (StringUtils.isBlank(uid)){
            return null;
        }
        if (sseEmitterMap.containsKey(uid)) {
            log.info("[{}]此链接已创建！关闭重建", uid);
            closeSseEmitter(uid);
        }
        // 创建一个永不超时的SseEmitter
        SseEmitterUTF8 sseEmitter = new SseEmitterUTF8(SSE_TIMEOUT);
        sseEmitter.onCompletion(() -> {
            log.info("[{}]结束连接...................", uid);
            closeSseEmitter(uid);
        });
        sseEmitter.onTimeout(() -> {
            log.warn("[sse][{}]连接超时触发onTimeout", uid);
            closeSseEmitter(uid);
        });
        sseEmitter.onError(throwable -> {
            log.error("[{}]连接异常,{}", uid, throwable.toString(), throwable);
            closeSseEmitter(uid);
        });
        try {
            // 发送初始化事件，设置重连时间
            sseEmitter.send(SseEmitter.event().reconnectTime(RECONNECT_DELAY).comment("创建连接成功 !!!"));
            sseEmitterMap.put(uid, sseEmitter);
        } catch (IOException e) {
            log.error("[{}]发送初始化事件失败", uid, e);
            closeSseEmitter(uid);
            return null;
        }
        log.info("[{}]创建sse连接成功！", uid);
        return sseEmitter;
    }


    /**
     * 获取sse连接key
     * @return
     */
    public Set<String> getCount() {
        Set<String> strings = sseEmitterMap.keySet();
        log.info("获取sse所有连接:{}", strings);
        return strings;
    }

    /**
     * 异步群发用户
     *
     * @param uid 用户标识
     * @param data 封装数据
     * @return
     */
    @SneakyThrows
    public boolean sendBulkMessage(String uid, List<SseData> data){
        for (SseData sseData : data) {
            CompletableFuture.runAsync(() -> sendMessage(uid, sseData),Executors.newVirtualThreadPerTaskExecutor())
                    .exceptionally(e->{
                        log.error(e.getMessage(),e);
                        return null;
                    });
        }
        return Boolean.TRUE;
    }

    /**
     * 服务端---->至客户端
     *
     * @param uid     用户标识
     * @param data 消息内容 json格式
     * @return 发送结果
     */
    public boolean sendMessage(String uid, SseData data) {
        SseEmitterUTF8 sseEmitter = sseEmitterMap.get(uid);
        if (sseEmitter == null) {
            log.info("消息推送失败uid:[{}],没有创建连接，请重试。", uid);
            return false;
        }
        try {
            sseEmitter.send(SseEmitterUTF8.event().data(data.getValue()));
            log.info("用户{},推送成功:{}", uid, JSONObject.toJSONString(data.getValue()));
            return true;
        } catch (Exception e) {
            log.error("用户{},推送异常:{}", uid, e.getMessage(), e);
            closeSseEmitter(uid);
            return false;
        }
    }


    /**
     * 关闭链接
     * @param uid
     */
    public void closeSseEmitter(String uid) {
        SseEmitterUTF8 sseEmitter = sseEmitterMap.remove(uid);
        if (sseEmitter != null) {
            try {
                sseEmitter.complete();
            } catch (Exception e) {
                log.error("closeSseEmitter complete异常 uid={}", uid, e);
            }
            log.info("用户{} SSE连接已关闭", uid);
        }
    }
}
