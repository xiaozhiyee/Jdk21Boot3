package com.jdk21.config.rabbitmq;

import lombok.Data;

/**
 * user: pzy
 * date: 2025/2/25 10:53
 */
@Data
public class MqMsg {

    //方法名
    private String trcode;
    //数据
    private String data;
    //时间戳
    private Long datatime;
    //唯一标识
    private String uuid;
    //重复数据标识
    private String msgId;
}
