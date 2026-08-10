package com.jdk21.config.disruptor;

import lombok.Data;

/**
 *  信息体
 * user: pzy
 * date: 2025/4/28 17:22
 */
@Data
public class MessageModel {

    private String message;

    private String beanName;

    // 重置事件数据（复用对象，减少GC）
    public void clear() {
        this.message = null;
        this.beanName = null;
    }
}
