package com.jdk21.config.mybatisflex;

import com.mybatisflex.core.audit.AuditManager;
import com.mybatisflex.core.mybatis.FlexConfiguration;
import com.mybatisflex.spring.boot.ConfigurationCustomizer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

/**
 * user: pzy
 * date: 2025/7/31 16:07
 */
@Configuration
@Slf4j
public class MybatisFlexConfig implements ConfigurationCustomizer {

    public MybatisFlexConfig() {
        //开启审计功能
        AuditManager.setAuditEnable(true);

        //设置 SQL 审计收集器
        AuditManager.setMessageCollector(auditMessage ->
                log.info("Time: {} 【执行SQL】耗时：{}ms, 数量：{},参数：{},SQL语句:\n{};",
                        auditMessage.getQueryTime(),
                        auditMessage.getElapsedTime(),
                        auditMessage.getQueryCount(),
                        auditMessage.getQueryParams(),
                        auditMessage.getFullSql())
        );
    }

    @Override
    public void customize(FlexConfiguration flexConfiguration) {
//        flexConfiguration.setLogImpl(StdOutImpl.class);
    }
}
