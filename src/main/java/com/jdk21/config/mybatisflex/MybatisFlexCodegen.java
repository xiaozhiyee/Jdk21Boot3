package com.jdk21.config.mybatisflex;

import com.alibaba.druid.pool.DruidDataSource;
import com.mybatisflex.codegen.Generator;
import com.mybatisflex.codegen.config.GlobalConfig;

/**
 * MybatisFlex代码生成
 * 
 * @author cyw
 * @create 2024-11-29
 */
public class MybatisFlexCodegen {
        static String basePackage = "com.jimi.server";

        public static void main(String[] args) {
                // 配置数据源
                DruidDataSource dataSource = new DruidDataSource();
                dataSource.setUrl(
                                "jdbc:mysql://39.104.204.78:3306/jimi?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai&allowMultiQueries=true");
                dataSource.setUsername("root");
                dataSource.setPassword("jimi123456");

                // 创建配置内容
                GlobalConfig globalConfig = createGlobalConfigUseStyle2();

                // 通过 datasource 和 globalConfig 创建代码生成器
                Generator generator = new Generator(dataSource, globalConfig);

                // 生成代码
                generator.generate();
        }

        /**
         * 默认不进行覆盖
         * 
         * @return
         */
        public static GlobalConfig createGlobalConfigUseStyle2() {

                // JdbcTypeMapping.registerMapping(BigInteger.class, Long.class);
                // 创建配置内容
                GlobalConfig globalConfig = new GlobalConfig();

                // 设置根包
                globalConfig.getPackageConfig()
                        .setSourceDir(System.getProperty("user.dir")+"/server/src/main/java")
                        .setMapperXmlPath(System.getProperty("user.dir")+"/server/src/main/resources/mapper")
                                .setBasePackage(basePackage);

                // globalConfig.getJavadocConfig().setTableCommentFormat();

                // 设置表前缀和只生成哪些表，setGenerateTable 未配置时，生成所有表
                globalConfig.getStrategyConfig()
                                .setTablePrefix("")
                                .setGenerateTable("j_system");

                // 生成内容 // setOverwriteEnable();是否覆盖原文件
                // 设置生成 entity 并启用 Lombok, 启用 Swagger
                globalConfig.enableEntity()
                                .setWithLombok(true)
                                .setWithSwagger(true)
                                .setOverwriteEnable(true);

                // 设置生成 mapper
                globalConfig.enableMapper();

                // 设置生成 mapper.xml
                globalConfig.enableMapperXml();

                // 设置生成 Service
                globalConfig.enableService()
                                .setClassSuffix("Service");

                // //设置生成 ServiceImpl
                globalConfig.enableServiceImpl()
                                .setClassSuffix("ServiceImpl");

                // 可以单独配置某个列
                // ColumnConfig columnConfig = new ColumnConfig();
                // columnConfig.setColumnName("tenant_id");
                // columnConfig.setLarge(true);
                // columnConfig.setVersion(true);
                // globalConfig.getStrategyConfig()
                // .setColumnConfig("tb_account", columnConfig);

                return globalConfig;
        }
}
