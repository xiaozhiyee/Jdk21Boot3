package com.jdk21.request;

import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;

public class LockMain {

    public static void main(String[] args) {
//        synchronizedTest();
//         reentrantLockTest();

        long start = System.currentTimeMillis();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1000; i++) {
                executor.submit(() -> new LockMain().doQuery());
            }
        }
        System.out.println("ReentrantLock 总耗时："
                + (System.currentTimeMillis() - start) + "ms");
    }




    public static void synchronizedTest(){
        long start = System.currentTimeMillis();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1000; i++) {
                executor.submit(() -> {
                    // 关键：synchronized 里面做阻塞 IO
                    synchronized (LockMain.class) {
                        try {
                            // 模拟 DB 查询 IO
                            Thread.sleep(100);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                });
            }
        }

        System.out.println("synchronized 总耗时："
                + (System.currentTimeMillis() - start) + "ms");
    }


    private static final ReentrantLock lock = new ReentrantLock();
    public static void reentrantLockTest(){
        long start = System.currentTimeMillis();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1000; i++) {
                executor.submit(() -> new LockMain().doQuery());
            }
        }
        System.out.println("ReentrantLock 总耗时："
                + (System.currentTimeMillis() - start) + "ms");
    }

    public void doQuery() {
        lock.lock();
        try {
            Thread.sleep(100); // IO
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            lock.unlock();
        }
    }
}
