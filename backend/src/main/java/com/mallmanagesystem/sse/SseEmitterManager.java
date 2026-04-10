package com.mallmanagesystem.sse;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * SSE 连接管理器
 * <p>
 * 管理 userId → SseEmitter 映射，提供点对点推送和广播能力。
 * 每个 userId 只保留最新连接（旧连接自动关闭）。
 * </p>
 */
@Slf4j
@Component
public class SseEmitterManager {

    /** 用户ID → SseEmitter 映射 */
    private final ConcurrentHashMap<Long, SseEmitter> emitters = new ConcurrentHashMap<Long, SseEmitter>();

    /** 心跳间隔（毫秒） */
    private static final long HEARTBEAT_INTERVAL = 30_000L;

    /**
     * 单线程心跳调度器
     * <p>
     * 早期实现对每个连接 new Thread() 跑 sleep 循环，N 个在线用户就消耗 N 个线程。
     * 现改为单个 ScheduledExecutorService，固定一个 daemon 线程周期性遍历所有 emitter
     * 发送 SSE 注释帧保活，发送失败的连接就地移除。
     * </p>
     */
    private ScheduledExecutorService heartbeatScheduler;

    /** 用于心跳线程命名 */
    private static final AtomicLong HEARTBEAT_THREAD_COUNTER = new AtomicLong(0);

    @PostConstruct
    public void init() {
        heartbeatScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread t = new Thread(runnable,
                    "sse-heartbeat-scheduler-" + HEARTBEAT_THREAD_COUNTER.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
        heartbeatScheduler.scheduleAtFixedRate(
                this::sendHeartbeatToAll,
                HEARTBEAT_INTERVAL,
                HEARTBEAT_INTERVAL,
                TimeUnit.MILLISECONDS
        );
        log.info("SSE 心跳调度器已启动，间隔={}ms", HEARTBEAT_INTERVAL);
    }

    @PreDestroy
    public void shutdown() {
        if (heartbeatScheduler != null) {
            heartbeatScheduler.shutdownNow();
            log.info("SSE 心跳调度器已关闭");
        }
        // 尝试优雅关闭所有活跃连接
        for (Map.Entry<Long, SseEmitter> entry : emitters.entrySet()) {
            try {
                entry.getValue().complete();
            } catch (Exception ignored) {
                // 忽略：关闭失败不影响整体流程
            }
        }
        emitters.clear();
    }

    /**
     * 创建并注册 SseEmitter
     *
     * @param userId 用户ID
     * @return SseEmitter 实例
     */
    public SseEmitter createEmitter(Long userId) {
        // 关闭旧连接
        SseEmitter oldEmitter = emitters.get(userId);
        if (oldEmitter != null) {
            oldEmitter.complete();
        }

        // 0L = 永不超时
        SseEmitter emitter = new SseEmitter(0L);

        emitter.onCompletion(() -> {
            emitters.remove(userId, emitter);
            log.debug("SSE连接完成: userId={}, 当前在线={}", userId, emitters.size());
        });
        emitter.onTimeout(() -> {
            emitters.remove(userId, emitter);
            log.debug("SSE连接超时: userId={}", userId);
        });
        emitter.onError(ex -> {
            emitters.remove(userId, emitter);
            log.debug("SSE连接错误: userId={}, error={}", userId, ex.getMessage());
        });

        emitters.put(userId, emitter);
        log.info("SSE连接建立: userId={}, 当前在线={}", userId, emitters.size());

        // 心跳由全局 ScheduledExecutorService 统一轮询，不再 per-connection new Thread
        return emitter;
    }

    /**
     * 移除指定用户的连接
     */
    public void removeEmitter(Long userId) {
        SseEmitter emitter = emitters.remove(userId);
        if (emitter != null) {
            emitter.complete();
        }
    }

    /**
     * 向指定用户推送消息（仅本地实例）
     *
     * @param userId 目标用户ID
     * @param type   消息类型（NOTIFICATION / MENU_UPDATE）
     * @param data   消息数据
     * @return 是否推送成功（用户在线且连接有效）
     */
    public boolean sendToUser(Long userId, String type, Map<String, Object> data) {
        SseEmitter emitter = emitters.get(userId);
        if (emitter == null) {
            log.debug("SSE推送跳过: userId={} 不在线", userId);
            return false;
        }

        try {
            Map<String, Object> message = new java.util.HashMap<String, Object>();
            message.put("type", type);
            message.put("data", data);
            message.put("timestamp", System.currentTimeMillis());

            emitter.send(SseEmitter.event()
                    .data(JSON.toJSONString(message)));
            return true;
        } catch (IOException e) {
            log.warn("SSE推送失败: userId={}, 移除失效连接", userId);
            emitters.remove(userId, emitter);
            return false;
        }
    }

    /**
     * 向所有在线用户广播消息（仅本地实例）
     *
     * @param type 消息类型
     * @param data 消息数据
     * @return 成功推送的用户数
     */
    public int broadcast(String type, Map<String, Object> data) {
        Map<String, Object> message = new java.util.HashMap<String, Object>();
        message.put("type", type);
        message.put("data", data);
        message.put("timestamp", System.currentTimeMillis());

        String json = JSON.toJSONString(message);
        int success = 0;

        for (Map.Entry<Long, SseEmitter> entry : emitters.entrySet()) {
            try {
                entry.getValue().send(SseEmitter.event().data(json));
                success++;
            } catch (IOException e) {
                log.warn("SSE广播推送失败: userId={}", entry.getKey());
                emitters.remove(entry.getKey(), entry.getValue());
            }
        }

        log.info("SSE广播完成: type={}, 成功={}/总在线={}", type, success, emitters.size());
        return success;
    }

    /**
     * 获取当前在线用户数
     */
    public int getOnlineCount() {
        return emitters.size();
    }

    /**
     * 检查用户是否在线（本实例）
     */
    public boolean isUserOnline(Long userId) {
        return emitters.containsKey(userId);
    }

    /**
     * 统一心跳轮询：由单个 ScheduledExecutorService 线程调度，
     * 周期性遍历所有在线 emitter 发送 SSE 注释帧（:开头，浏览器不会触发 onmessage）。
     * 发送失败的连接就地从 emitters 中移除。
     */
    private void sendHeartbeatToAll() {
        if (emitters.isEmpty()) {
            return;
        }
        int alive = 0;
        int removed = 0;
        for (Map.Entry<Long, SseEmitter> entry : emitters.entrySet()) {
            Long userId = entry.getKey();
            SseEmitter emitter = entry.getValue();
            try {
                emitter.send(SseEmitter.event().comment("heartbeat"));
                alive++;
            } catch (IOException e) {
                // 连接已失效，清理
                if (emitters.remove(userId, emitter)) {
                    removed++;
                }
                log.debug("SSE心跳失败，移除失效连接: userId={}, error={}", userId, e.getMessage());
            } catch (Exception e) {
                // 其他异常（例如 IllegalStateException: ResponseBodyEmitter has already completed）
                if (emitters.remove(userId, emitter)) {
                    removed++;
                }
                log.debug("SSE心跳异常，移除失效连接: userId={}, error={}", userId, e.getMessage());
            }
        }
        if (removed > 0) {
            log.debug("SSE心跳轮询: 存活={}, 已清理={}", alive, removed);
        }
    }
}
