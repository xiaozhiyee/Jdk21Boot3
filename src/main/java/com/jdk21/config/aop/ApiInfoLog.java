package com.jdk21.config.aop;


import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ApiInfoLog {

    private LocalDateTime requestTime;

    private String status;
    // 接口路径
    private String requestUrl;
    // 请求方式（GET/POST 等）
    private String requestMethod;
    // 请求IP
    private String requestIp;
    // 请求参数（区分 GET/POST 方式）
    private String requestParams;
    //接口信息
    private String methodName;
    //耗时（ms）
    private long elapsedTime;
    // 返回结果
    private String responseResult;
    // 异常结果
    private String exceptionMsg;

}
