package com.jdk21.filter;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * user: pzy
 * date: 2025/8/6 16:57
 */
@Data
@Component
@ConfigurationProperties(prefix = "")
public class WhiteProperties {

    private List<String> white;
}
