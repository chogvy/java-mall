package com.freshmart.common;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 线程池工具类 — 统一管理项目中所有异步任务线程池。
 *
 * 使用方式:
 *   ThreadPoolUtil.execute(() -> { ... });          // 执行异步任务
 *   ThreadPoolUtil.submit(() -> { return ...; });    // 提交有返回值的任务
 *   ThreadPoolUtil.shutdown();                       // 应用关闭时调用
 */
public final class ThreadPoolUtil {

    private static final Logger log = Logger.getLogger(ThreadPoolUtil.class.getName());

    private ThreadPoolUtil() {}

    /** IO 密集型线程池 — 适用于数据库写入、网络请求等场景 */
    private static final ExecutorService IO_EXECUTOR = new ThreadPoolExecutor(
            8,
            32,
            60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(2000),
            new NamedThreadFactory("io-pool"),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );

    /** 轻量任务线程池 — 适用于短小的异步通知等场景 */
    private static final ExecutorService LIGHT_EXECUTOR = new ThreadPoolExecutor(
            2, 8, 30L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(500),
            new NamedThreadFactory("light-pool"),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );

    /** 提交 IO 密集型任务 */
    public static void execute(Runnable task) {
        IO_EXECUTOR.execute(wrap(task));
    }

    /** 提交有返回值的 IO 任务 */
    public static <T> Future<T> submit(Callable<T> task) {
        return IO_EXECUTOR.submit(wrap(task));
    }

    /** 提交轻量任务 */
    public static void executeLight(Runnable task) {
        LIGHT_EXECUTOR.execute(wrap(task));
    }

    /**
     * 优雅关闭 — 应在应用 @PreDestroy 或 ShutdownHook 中调用
     */
    public static void shutdown() {
        log.info("正在关闭线程池...");
        shutdownGracefully(IO_EXECUTOR, "IO_EXECUTOR");
        shutdownGracefully(LIGHT_EXECUTOR, "LIGHT_EXECUTOR");
    }

    private static void shutdownGracefully(ExecutorService executor, String name) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                log.warning(name + " 未在 10s 内完成，强制关闭");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info(name + " 已关闭");
    }

    /** 包装任务，添加异常日志 */
    private static Runnable wrap(Runnable task) {
        return () -> {
            try {
                task.run();
            } catch (Exception e) {
                log.log(Level.SEVERE, "异步任务执行异常", e);
            }
        };
    }

    private static <T> Callable<T> wrap(Callable<T> task) {
        return () -> {
            try {
                return task.call();
            } catch (Exception e) {
                log.log(Level.SEVERE, "异步任务执行异常", e);
                throw e;
            }
        };
    }

    /** 自定义线程工厂，设置有意义的前缀 */
    private static class NamedThreadFactory implements ThreadFactory {
        private final String prefix;
        private final AtomicInteger counter = new AtomicInteger(1);

        NamedThreadFactory(String prefix) {
            this.prefix = prefix;
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, prefix + "-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        }
    }
}
