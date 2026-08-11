package com.jdk21.config.sse;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;



/**
 *  sse传输数据封装类
 */
@Data
public class SseData {

    /**
     * 唯一标识
     */
    @NotBlank
    private String key;


    /**
     * 传输数据
     */
    @NotBlank
    private String value;


    public SseData(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public SseData(){}

}
