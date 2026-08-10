package com.jdk21.config.thread;

import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.threads.VirtualThreadExecutor;
import org.springframework.boot.web.embedded.tomcat.TomcatProtocolHandlerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
@EnableAsync
@Slf4j
public class VirtualThreadConfig implements WebMvcConfigurer {

    /**
     * spring框架使用虚拟线程池/ 或者手动在yml文件开启
     * 配置虚拟线程池作为全局异步任务执行器
     *
     * @return
     */
    @Bean("asyncTaskExecutor")
    public Executor asyncTaskExecutor() {
        ThreadFactory virtualThreadFactory = Thread.ofVirtual()
                .name("springVir-", 1)
                .uncaughtExceptionHandler((thread, throwable) -> {
                    log.error("虚拟线程 {} 执行异常", thread.getName(), throwable); // 强制打印日志
                })
                .factory();
        return new TaskExecutorAdapter(Executors.newThreadPerTaskExecutor(virtualThreadFactory));
    }


    /**
     * MVC异步使用虚拟线程池
     *
     * @param configurer
     */
    @Override
    public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
        ThreadFactory virtualThreadFactory = Thread.ofVirtual()
                .name("mvcVir-", 1)
                .uncaughtExceptionHandler((thread, throwable) -> {
                    log.error("MVC虚拟线程 {} 执行异常", thread.getName(), throwable); // 强制打印日志
                })
                .factory();
        // 设置异步请求的线程池为虚拟线程池
        configurer.setTaskExecutor(new TaskExecutorAdapter(Executors.newThreadPerTaskExecutor(virtualThreadFactory)));
        // 设置异步请求超时时间（可选）
        configurer.setDefaultTimeout(30_000);
//        WebMvcConfigurer.super.configureAsyncSupport(configurer);
    }


    /**
     * 传统线程池
     *
     * @return
     */
    @Bean("threadPoolUtil")
    public ExecutorService threadPoolUtil() {
        return createFixedThreadPool("jdk21-global");
    }

    /**
     * 传统线程池
     *
     * @param threadName 线程名称
     * @return 线程池
     */
    public static ExecutorService createFixedThreadPool(String threadName) {
        AtomicInteger threadNumber = new AtomicInteger(0);
        return new ThreadPoolExecutor(
                // 核心线程数
                desiredThreadNum(),
                // 最大线程数
                desiredThreadNum() * 2,
                // 空闲线程存活时间
                60L,
                // 空闲线程存活时间单位
                TimeUnit.SECONDS,
                // 工作队列
                new ArrayBlockingQueue<>(200),
                // 线程工厂
                r -> new Thread(r, threadName + "-" + threadNumber.getAndIncrement()),
                // 拒绝策略
                (r, executor) -> {
                    if (!executor.isShutdown()) {
                        try {
                            //尝试阻塞式加入任务队列
                            executor.getQueue().put(r);
                        } catch (Exception e) {
                            //保持线程的中断状态
                            Thread.currentThread().interrupt();
                        }
                    }
                });
    }

    /**
     * 理想的线程数，使用 2倍cpu核心数
     */
    public static int desiredThreadNum() {
        return Runtime.getRuntime().availableProcessors() * 2;
    }

    /**
     * tomcat容器使用虚拟线程池
     *
     * @return
     */
    @Bean
    public TomcatProtocolHandlerCustomizer<?> protocolHandlerVirtualThreadExecutorCustomizer() {
        return protocolHandler -> {
            VirtualThreadExecutor virtualThreadExecutor = new VirtualThreadExecutor(
                    "tomcatVirtual-thread-" // 虚拟线程名称前缀（便于排查）
            );
            protocolHandler.setExecutor(virtualThreadExecutor);
            // 关闭 Tomcat 传统线程池（避免冗余）
//            if (protocolHandler.getExecutor() instanceof StandardThreadExecutor) {
//                ((StandardThreadExecutor) protocolHandler.getExecutor()).shutdown();
//            }
        };

    }

//    @Bean
//    @ConfigurationProperties("spring.datasource.druid")
//    public DruidDataSource dataSource() {
//        return new DruidDataSource(new Druid() {{
//            setThreadFactory(Thread.ofVirtual().factory());
//        }});
//    }

}
