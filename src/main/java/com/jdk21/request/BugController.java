package com.jdk21.request;


import com.github.xiaoymin.knife4j.annotations.ApiSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 【故意写烂的订单系统】
 * 埋坑：
 * 1. 静态List无限添加对象 → 内存泄漏
 * 2. 双重锁竞争 → 死锁
 * 3. 无限制创建线程池 → 线程耗尽
 * 4. 每次请求创建数据库连接 → 连接泄漏+慢操作
 * 5. 大对象不释放 + 频繁Young GC
 */

@RestController
@ApiSupport(author = "xzhi", order = 1)
@Tag(name = "测试bug接口")
@Slf4j
public class BugController {

    // 坑1：静态集合无限添加对象 → 内存泄漏（永远不会被GC）
    private static final List<Object> memoryLeakList = new ArrayList<>();

    // 锁对象，用于制造死锁
    private static final Object lock1 = new Object();
    private static final Object lock2 = new Object();

    // 坑3：无限创建线程池（正确应该用单例）
    public void createOrder() {
        // 每次请求都新建线程池 → 线程暴涨、资源耗尽
        ExecutorService executor = Executors.newCachedThreadPool();
        executor.submit(() -> {
            // 坑2：加锁顺序相反 → 死锁
            synchronized (lock1) {
                try { Thread.sleep(100); } catch (Exception ignored) {}
                synchronized (lock2) {
                    System.out.println("处理订单");
                }
            }
        });
        executor.submit(() -> {
            synchronized (lock2) {
                try { Thread.sleep(100); } catch (Exception ignored) {}
                synchronized (lock1) {
                    System.out.println("扣减库存");
                }
            }
        });

        // 坑4：每次都创建大对象 → 频繁GC
        for (int i = 0; i < 1000; i++) {
            memoryLeakList.add(new byte[1024 * 1024]); // 1MB对象
        }

        // 坑5：不关闭连接 → 数据库连接泄漏
//        try {
//            Class.forName("com.mysql.cj.jdbc.Driver");
//            Connection conn = DriverManager.getConnection(
//                    "jdbc:mysql://localhost:3306/test", "root", "123456");
//            String sql = "insert into t_order(id,name) values (?,?)";
//            PreparedStatement ps = conn.prepareStatement(sql);
//            ps.setInt(1, 1);
//            ps.setString(2, "测试订单");
//            ps.executeUpdate();
//            // 关键：不关闭conn/ps → 连接泄漏
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
    }

    public static void main(String[] args) {
        BugController system = new BugController();
        // 模拟高并发请求
        while (true) {
            system.createOrder();
            try { Thread.sleep(10); } catch (Exception ignored) {}
        }
    }



}
