# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 常用命令

### 构建和运行
```bash
# 编译项目
mvn clean compile

# 打包项目
mvn clean package

# 运行项目
mvn spring-boot:run

# 或者直接运行打包后的 jar
java -jar target/jdk21.jar
```

### 代码生成
```bash
# 使用 MyBatis-Flex 代码生成器
# 运行 com.jdk21.config.mybatisflex.MybatisFlexCodegen
```

## 项目架构

### 技术栈
- **JDK**: Java 21（启用虚拟线程）
- **Spring Boot**: 3.2.5
- **ORM**: MyBatis-Flex 1.11.5
- **数据库**: MySQL（主数据源）+ ClickHouse（分析数据源）
- **连接池**: MySQL 使用 Druid，ClickHouse 使用 HikariCP
- **缓存**: Caffeine（本地缓存）+ Redis（分布式缓存）
- **消息队列**: LMAX Disruptor（高性能内存队列）
- **API 文档**: Knife4j 4.4.0（基于 OpenAPI 3）
- **工具库**: Hutool 5.8.38

### 核心模块

#### 1. 多数据源配置
- 使用 `dynamic-datasource-spring-boot-starter` 管理多数据源
- 主数据源：`mysql`（使用 @DS("mysql") 或不使用注解）
- 分析数据源：`clickHouse`（使用 @DS("clickHouse")）
- 配置位置：`application.yml` 下的 `spring.datasource.dynamic`

#### 2. 虚拟线程
- Tomcat 已配置支持虚拟线程
- Spring 框架异步任务启用虚拟线程：`spring.threads.virtual.enabled: true`
- 配置类：`VirtualThreadConfig`

#### 3. 消息队列（Disruptor）
- 高性能无锁内存队列，用于异步处理
- 核心类：
  - `DisMQManager`：Disruptor 队列管理器
  - `MessageModel`：消息模型
  - `DisEventHandler`：事件处理器
- RingBuffer 大小：1024 * 256
- 使用 `DisEventTranslator` 发布消息到队列

#### 4. 缓存系统
- **本地缓存**：Caffeine
  - 配置类：`CaffeineCacheConfig`
  - 管理器：`MyCacheManager`
- **分布式缓存**：Redis
  - 配置类：`RedisConfiguration`
  - 工具类：`RedisUtils`, `RedisCacheUtil`
- **MyBatis 缓存**：`MybatisRedisCache` + `MybatisCacheCleaner`

#### 5. 认证过滤器
- `AuthenticationFilter`：前置过滤器，处理每次请求
- 支持白名单配置（`white` 配置项）
- 白名单路径包括：Swagger UI、API 文档等
- 异常处理：捕获 `CustomException` 和通用异常

#### 6. 接口日志（AOP）
- `@ApiLog` 注解：标记需要记录日志的接口
- `LogAspect`：切面处理器
- 记录内容：请求时间、URL、方法、IP、参数、响应结果、耗时、异常信息
- 使用独立日志文件：`api-log`
- 支持请求体重复读取（解决 ServletInputStream 只能读取一次的问题）

#### 7. API 文档
- Knife4j：增强版 Swagger UI
- 访问地址：`http://localhost:9090/doc.html`
- 需要 Basic 认证：用户名 `user`，密码 `123456`
- 扫描包：`com.jdk21`
- 中文界面

#### 8. 通用组件
- `JsonResult`：统一响应结果封装
- `CustomException`：自定义异常
- `MsgCodeEnum`：错误码枚举
- `RSAUtil`：RSA 加密工具
- `SpringBeanUtils`：Spring Bean 工具类
- `CurrentUser`：当前用户上下文

#### 9. MyBatis-Flex 配置
- `MybatisFlexConfig`：审计配置，打印 SQL 执行日志
- `MybatisFlexCodegen`：代码生成器
- 自动启用 SQL 审计功能

### 包结构
```
com.jdk21
├── comment/           # 通用组件
│   ├── annotation/    # 注解（@ApiLog）
│   ├── cache/         # 缓存工具类
│   ├── contract/      # 契约/常量
│   ├── enums/         # 枚举
│   ├── exception/     # 异常处理
│   ├── result/        # 响应结果
│   └── rsa/           # 加密工具
├── config/            # 配置类
│   ├── aop/           # AOP 配置
│   ├── cache/         # 缓存配置
│   ├── disruptor/     # Disruptor 配置
│   ├── jackson/       # Jackson 配置
│   ├── mybatisflex/   # MyBatis-Flex 配置
│   ├── thread/        # 线程配置
│   └── web/           # Web 配置
├── filter/            # 过滤器
├── request/           # 请求 DTO
└── Jdk21BootApplication.java  # 启动类
```

## 配置说明

### 服务器配置
- 端口：9090
- 上下文路径：`/`

### 数据源切换
- 默认数据源：MySQL
- 使用 `@DS("clickHouse")` 切换到 ClickHouse

### 日志级别
- `com.jdk21`: debug
- `com.baomidou.dynamic`: info
- 接口日志：独立文件 `api-log`

### 白名单配置
在 `application.yml` 中配置 `white` 列表，路径支持 Ant 风格匹配。